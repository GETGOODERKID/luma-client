package dev.luma.client;

import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.texture.GlTexture;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

/** Temporal world-frame blending. HUD is drawn after renderWorld and stays crisp. */
public final class MotionBlurRenderer {
    private static int historyTexture, historyFbo, outputTexture, outputFbo;
    private static int program, vao, width, height, historyWidth, historyHeight;
    private static int currentSampler, historySampler, strengthUniform;
    private static boolean historyValid, failed;
    private static Object lastWorld;

    private static final String VERTEX = """
        #version 150
        out vec2 uv;
        void main() {
            vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
            uv = p;
            gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
        }
        """;
    private static final String FRAGMENT = """
        #version 150
        uniform sampler2D CurrentFrame;
        uniform sampler2D HistoryFrame;
        uniform float TrailStrength;
        in vec2 uv;
        out vec4 fragColor;
        void main() {
            vec4 current = texture(CurrentFrame, uv);
            vec3 previous = texture(HistoryFrame, uv).rgb;
            fragColor = vec4(mix(current.rgb, previous, TrailStrength), current.a);
        }
        """;

    private MotionBlurRenderer() {}

    public static void render(MinecraftClient client) {
        if (!Luma.enabled[36] || client.world == null || client.player == null
                || client.currentScreen != null || failed) {
            historyValid = false;
            lastWorld = client.world;
            return;
        }
        if (lastWorld != client.world) {
            historyValid = false;
            lastWorld = client.world;
        }

        Framebuffer main = client.getFramebuffer();
        GpuTexture attachment = main.getColorAttachment();
        if (!(attachment instanceof GlTexture source)) {
            historyValid = false;
            return;
        }
        int frameW = client.getWindow().getFramebufferWidth();
        int frameH = client.getWindow().getFramebufferHeight();
        if (frameW < 1 || frameH < 1) return;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer vp = stack.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
            int vx=vp.get(0), vy=vp.get(1), vw=vp.get(2), vh=vp.get(3);
            int readFbo=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            int drawFbo=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            int oldProgram=GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            int oldVao=GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            int oldActive=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);

            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            int oldTex0=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            int oldTex1=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

            boolean blend=GL11.glIsEnabled(GL11.GL_BLEND);
            boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            int srcRgb=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
            int dstRgb=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
            int srcAlpha=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
            int dstAlpha=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

            try {
                ensureResources(frameW, frameH, Luma.motionBlurQuality);
                if (drawFbo == outputFbo || drawFbo == historyFbo) {
                    historyValid=false;
                    return;
                }

                if (!historyValid) {
                    GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFbo);
                    GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, historyFbo);
                    GL30.glBlitFramebuffer(0,0,frameW,frameH,0,0,historyWidth,historyHeight,
                            GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);
                    historyValid=true;
                    return;
                }

                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, outputFbo);
                GL11.glViewport(0,0,width,height);
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                GL20.glUseProgram(program);

                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,source.getGlId());
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,historyTexture);
                GL20.glUniform1i(currentSampler,0);
                GL20.glUniform1i(historySampler,1);
                GL20.glUniform1f(strengthUniform,Luma.motionBlurStrength);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLES,0,3);

                // Feed the composite back into history for a soft exponential trail.
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,outputFbo);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,historyFbo);
                GL30.glBlitFramebuffer(0,0,width,height,0,0,historyWidth,historyHeight,
                        GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);

                // Replace only the 3D world image; Minecraft draws HUD afterward.
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,outputFbo);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,drawFbo);
                GL30.glBlitFramebuffer(0,0,width,height,0,0,frameW,frameH,
                        GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);
            } finally {
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,readFbo);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,drawFbo);
                GL11.glViewport(vx,vy,vw,vh);

                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTex0);
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTex1);
                GL13.glActiveTexture(oldActive);
                GL30.glBindVertexArray(oldVao);
                GL20.glUseProgram(oldProgram);
                GL14.glBlendFuncSeparate(srcRgb,dstRgb,srcAlpha,dstAlpha);
                setEnabled(GL11.GL_BLEND,blend);
                setEnabled(GL11.GL_DEPTH_TEST,depth);
                setEnabled(GL11.GL_SCISSOR_TEST,scissor);
            }
        } catch (Throwable error) {
            failed=true;
            historyValid=false;
            System.err.println("[Veyra] Motion blur disabled after renderer error: "+error.getMessage());
            closeResources();
        }
    }

    private static void ensureResources(int w,int h,boolean quality) {
        int hw=quality?w:Math.max(1,w/2);
        int hh=quality?h:Math.max(1,h/2);
        if(width==w && height==h && historyWidth==hw && historyHeight==hh
                && program!=0 && historyFbo!=0 && outputFbo!=0) return;
        closeResources();
        width=w; height=h; historyWidth=hw; historyHeight=hh;
        program=createProgram();
        currentSampler=GL20.glGetUniformLocation(program,"CurrentFrame");
        historySampler=GL20.glGetUniformLocation(program,"HistoryFrame");
        strengthUniform=GL20.glGetUniformLocation(program,"TrailStrength");
        vao=GL30.glGenVertexArrays();
        historyTexture=createTexture(hw,hh);
        historyFbo=createFramebuffer(historyTexture);
        outputTexture=createTexture(w,h);
        outputFbo=createFramebuffer(outputTexture);
        historyValid=false;
    }

    private static int createTexture(int w,int h) {
        int id=GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,w,h,0,GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,(java.nio.ByteBuffer)null);
        return id;
    }

    private static int createFramebuffer(int texture) {
        int id=GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER,id);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D,texture,0);
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        int status=GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if(status!=GL30.GL_FRAMEBUFFER_COMPLETE)
            throw new IllegalStateException("Incomplete motion blur framebuffer: 0x"+Integer.toHexString(status));
        return id;
    }

    private static int createProgram() {
        int vs=compile(GL20.GL_VERTEX_SHADER,VERTEX);
        int fs=compile(GL20.GL_FRAGMENT_SHADER,FRAGMENT);
        int id=GL20.glCreateProgram();
        GL20.glAttachShader(id,vs);
        GL20.glAttachShader(id,fs);
        GL20.glLinkProgram(id);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if(GL20.glGetProgrami(id,GL20.GL_LINK_STATUS)==GL11.GL_FALSE) {
            String log=GL20.glGetProgramInfoLog(id);
            GL20.glDeleteProgram(id);
            throw new IllegalStateException("Motion blur shader link failed: "+log);
        }
        return id;
    }

    private static int compile(int type,String source) {
        int id=GL20.glCreateShader(type);
        GL20.glShaderSource(id,source);
        GL20.glCompileShader(id);
        if(GL20.glGetShaderi(id,GL20.GL_COMPILE_STATUS)==GL11.GL_FALSE) {
            String log=GL20.glGetShaderInfoLog(id);
            GL20.glDeleteShader(id);
            throw new IllegalStateException("Motion blur shader compile failed: "+log);
        }
        return id;
    }

    private static void setEnabled(int cap,boolean enabled) {
        if(enabled) GL11.glEnable(cap); else GL11.glDisable(cap);
    }

    private static void closeResources() {
        if(historyTexture!=0) GL11.glDeleteTextures(historyTexture);
        if(outputTexture!=0) GL11.glDeleteTextures(outputTexture);
        if(historyFbo!=0) GL30.glDeleteFramebuffers(historyFbo);
        if(outputFbo!=0) GL30.glDeleteFramebuffers(outputFbo);
        if(program!=0) GL20.glDeleteProgram(program);
        if(vao!=0) GL30.glDeleteVertexArrays(vao);
        historyTexture=historyFbo=outputTexture=outputFbo=program=vao=0;
        width=height=historyWidth=historyHeight=0;
        historyValid=false;
    }

    public static void close() {
        closeResources();
        failed=false;
        lastWorld=null;
    }
}