package dev.veyra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Single-pass camera-vector blur.
 *
 * Captures the already-rendered world directly into a texture with
 * glCopyTexSubImage2D, then samples along the measured camera movement.
 * It does not allocate or switch to a second framebuffer, which avoids
 * the fragile framebuffer blit path used by the previous implementation.
 * The pass runs before first-person hand and HUD rendering.
 */
public final class MotionBlur {
    private static int texture, program, vao, width=-1, height=-1;
    private static boolean cameraValid, shaderFailed;
    private static float previousYaw, previousPitch;
    private MotionBlur() {}

    private static float wrapDegrees(float value) {
        value%=360f;
        if(value>=180f)value-=360f;
        if(value< -180f)value+=360f;
        return value;
    }

    private static int compileShader(int type,String source) {
        int shader=GL20.glCreateShader(type);
        GL20.glShaderSource(shader,source);
        GL20.glCompileShader(shader);
        if(GL20.glGetShaderi(shader,GL20.GL_COMPILE_STATUS)==0) {
            String log=GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Veyra motion blur shader compile failed: "+log);
        }
        return shader;
    }

    private static void createProgram() {
        if(program!=0 || shaderFailed)return;
        int vertex=0,fragment=0;
        try {
            vertex=compileShader(GL20.GL_VERTEX_SHADER,
                "#version 150\n"+
                "out vec2 texCoord;\n"+
                "void main(){\n"+
                " vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));\n"+
                " texCoord=p*0.5;\n"+
                " gl_Position=vec4(p*2.0-1.0,0.0,1.0);\n"+
                "}\n");
            fragment=compileShader(GL20.GL_FRAGMENT_SHADER,
                "#version 150\n"+
                "uniform sampler2D uScene;\n"+
                "uniform vec2 uMotion;\n"+
                "uniform int uSamples;\n"+
                "in vec2 texCoord;\n"+
                "out vec4 fragColor;\n"+
                "void main(){\n"+
                " vec4 total=vec4(0.0); float weight=0.0;\n"+
                " for(int i=0;i<24;i++){\n"+
                "  if(i>=uSamples) break;\n"+
                "  float t=(float(i)/float(max(1,uSamples-1)))-0.5;\n"+
                "  vec2 uv=clamp(texCoord+uMotion*t,vec2(0.001),vec2(0.999));\n"+
                "  float w=1.0-abs(t)*0.18; total+=texture(uScene,uv)*w; weight+=w;\n"+
                " }\n"+
                " fragColor=total/max(weight,0.001);\n"+
                "}\n");
            program=GL20.glCreateProgram();
            GL20.glAttachShader(program,vertex);
            GL20.glAttachShader(program,fragment);
            GL20.glLinkProgram(program);
            if(GL20.glGetProgrami(program,GL20.GL_LINK_STATUS)==0)
                throw new IllegalStateException("Veyra motion blur shader link failed: "+GL20.glGetProgramInfoLog(program));
            vao=GL30.glGenVertexArrays();
        } catch(RuntimeException e) {
            shaderFailed=true;
            if(program!=0){GL20.glDeleteProgram(program);program=0;}
            throw e;
        } finally {
            if(vertex!=0)GL20.glDeleteShader(vertex);
            if(fragment!=0)GL20.glDeleteShader(fragment);
        }
    }

    private static boolean prepare(int w,int h) {
        if(texture!=0 && w==width && h==height)return true;
        if(texture!=0){GL11.glDeleteTextures(texture);texture=0;}
        int oldActive=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int oldTexture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            texture=GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,0x812F);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,0x812F);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,w,h,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,(java.nio.ByteBuffer)null);
            width=w;height=h;
            return true;
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTexture);
            GL13.glActiveTexture(oldActive);
        }
    }

    private static void releaseTexture() {
        if(texture!=0){GL11.glDeleteTextures(texture);texture=0;}
        width=height=-1;
    }

    /** Called after world rendering and before the first-person hand/HUD. */
    public static void captureWorld() {
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Veyra.enabled[36] || client.player==null) {cameraValid=false;return;}
        Camera camera=client.gameRenderer.getCamera();
        if(camera==null || !camera.isReady() || camera.isThirdPerson()) {cameraValid=false;return;}

        float yaw=camera.getYaw(),pitch=camera.getPitch();
        if(!cameraValid){previousYaw=yaw;previousPitch=pitch;cameraValid=true;return;}
        float dyaw=wrapDegrees(yaw-previousYaw),dpitch=pitch-previousPitch;
        previousYaw=yaw;previousPitch=pitch;

        // 1.21.11 uses GPU-backed framebuffer attachments. Only run the legacy
        // OpenGL fullscreen pass when the active target is the actual main scene
        // target, never an intermediate frame-graph attachment.
        var mainColor=client.getFramebuffer().getColorAttachment();
        if(!(mainColor instanceof GlTexture mainGlTexture)){cameraValid=false;return;}
        int mainColorId=mainGlTexture.getGlId();
        int w=client.getWindow().getFramebufferWidth(),h=client.getWindow().getFramebufferHeight();
        if(w<1||h<1)return;
        if(Math.abs(dyaw)<0.035f && Math.abs(dpitch)<0.035f)return;

        int oldRead=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int oldReadBuffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        int oldProgram=GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int oldVao=GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int oldActive=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        var viewport=BufferUtils.createIntBuffer(4);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT,viewport);
        boolean blend=GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean cull=GL11.glIsEnabled(GL11.GL_CULL_FACE);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int oldTexture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            createProgram();
            if(program==0 || !prepare(w,h))return;

            double px=-dyaw*w/360.0,py=dpitch*h/180.0;
            double magnitude=Math.sqrt(px*px+py*py);
            if(magnitude<0.1)return;
            float maxPixels=Math.min((float)magnitude*1.35f,h*0.09f)*(Veyra.motionBlurStrength/0.85f);
            float motionX=(float)(px/magnitude*maxPixels/w);
            float motionY=(float)(py/magnitude*maxPixels/h);

            // Read from the exact active draw target and its current read-buffer
            // selection. No temporary framebuffer is created or blitted.
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldDraw);
            // Read-buffer selection is framebuffer state. Query it only after binding
            // the source draw target as the read target; GL_DRAW_BUFFER is not a
            // portable substitute for GL_READ_BUFFER here.
            int sourceReadBuffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
            if(sourceReadBuffer==GL11.GL_NONE){cameraValid=false;return;}
            if(oldDraw!=0){
                int attachedColor=GL30.glGetFramebufferAttachmentParameteri(
                    GL30.GL_READ_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME);
                if(attachedColor!=mainColorId){cameraValid=false;return;}
            }
            GL11.glReadBuffer(sourceReadBuffer);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,0,0,w,h);

            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
            GL11.glViewport(0,0,w,h);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
            GL20.glUniform1i(GL20.glGetUniformLocation(program,"uScene"),0);
            GL20.glUniform2f(GL20.glGetUniformLocation(program,"uMotion"),motionX,motionY);
            GL20.glUniform1i(GL20.glGetUniformLocation(program,"uSamples"),Veyra.motionBlurQuality?20:10);
            GL11.glDrawArrays(GL11.GL_TRIANGLES,0,3);
        } catch(RuntimeException ignored) {
            // Disable the effect after a graphics failure rather than leaving a
            // partially modified render state or taking down the whole client.
            shaderFailed=true;
            cameraValid=false;
        } finally {
            GL20.glUseProgram(oldProgram);
            GL30.glBindVertexArray(oldVao);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTexture);
            GL13.glActiveTexture(oldActive);
            GL11.glViewport(viewport.get(0),viewport.get(1),viewport.get(2),viewport.get(3));
            if(blend)GL11.glEnable(GL11.GL_BLEND);else GL11.glDisable(GL11.GL_BLEND);
            if(depth)GL11.glEnable(GL11.GL_DEPTH_TEST);else GL11.glDisable(GL11.GL_DEPTH_TEST);
            if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);else GL11.glDisable(GL11.GL_SCISSOR_TEST);
            if(cull)GL11.glEnable(GL11.GL_CULL_FACE);else GL11.glDisable(GL11.GL_CULL_FACE);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
            GL11.glReadBuffer(oldReadBuffer);
        }
    }

    /** The world pass handles blur; this hook intentionally does nothing. */
    public static void render(DrawContext context) {}
}
