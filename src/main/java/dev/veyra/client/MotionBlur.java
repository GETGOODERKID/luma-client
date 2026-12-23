package dev.veyra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Lightweight temporal world-frame blending. The world is captured before
 * the hand and HUD render, so interface elements are never fed back into the
 * history texture.
 */
public final class MotionBlur {
    private static final Identifier A_ID=Identifier.of("veyra_client","motion_history_a");
    private static final Identifier B_ID=Identifier.of("veyra_client","motion_history_b");
    private static NativeImageBackedTexture a,b;
    private static int fbo,sourceW=-1,sourceH=-1,texW=-1,texH=-1;
    private static boolean readA=true,historyValid,drawPrevious,frameCaptured;
    private MotionBlur(){}

    private static int textureId(NativeImageBackedTexture texture){
        return texture!=null && texture.getGlTexture() instanceof GlTexture gl ? gl.getGlId() : 0;
    }
    private static void release(MinecraftClient c){
        if(fbo!=0){GL30.glDeleteFramebuffers(fbo);fbo=0;}
        if(a!=null){c.getTextureManager().destroyTexture(A_ID);a=null;}
        if(b!=null){c.getTextureManager().destroyTexture(B_ID);b=null;}
        sourceW=sourceH=texW=texH=-1;
        historyValid=false;drawPrevious=false;frameCaptured=false;readA=true;
    }
    private static boolean prepare(MinecraftClient c,int w,int h){
        int scale=Veyra.motionBlurQuality?1:2;
        int tw=Math.max(1,w/scale),th=Math.max(1,h/scale);
        if(a!=null&&b!=null&&fbo!=0&&w==sourceW&&h==sourceH&&tw==texW&&th==texH)return true;
        release(c);
        a=new NativeImageBackedTexture("veyra_motion_history_a",tw,th,false);
        b=new NativeImageBackedTexture("veyra_motion_history_b",tw,th,false);
        c.getTextureManager().registerTexture(A_ID,a);
        c.getTextureManager().registerTexture(B_ID,b);
        sourceW=w;sourceH=h;texW=tw;texH=th;
        for(NativeImageBackedTexture texture:new NativeImageBackedTexture[]{a,b}){
            int old=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            int id=textureId(texture);
            if(id==0)return false;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,old);
        }
        fbo=GL30.glGenFramebuffers();
        return fbo!=0;
    }
    private static void attachWriteTexture(){
        int writeId=textureId(readA?b:a);
        int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER,fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,GL11.GL_TEXTURE_2D,writeId,0);
        boolean complete=GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER)==GL30.GL_FRAMEBUFFER_COMPLETE;
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
        if(!complete)fbo=0;
    }

    /** Called at the end of world rendering, before first-person hand and HUD. */
    public static void captureWorld(){
        MinecraftClient c=MinecraftClient.getInstance();
        if(!Veyra.enabled[36]||c.player==null||c.options.hudHidden){
            drawPrevious=false;historyValid=false;return;
        }
        int w=c.getWindow().getFramebufferWidth(),h=c.getWindow().getFramebufferHeight();
        if(w<1||h<1||!prepare(c,w,h)){drawPrevious=false;return;}
        attachWriteTexture();
        if(fbo==0){drawPrevious=false;return;}

        drawPrevious=historyValid;
        int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int oldReadBuffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        int oldDrawBuffer=GL11.glGetInteger(GL11.GL_DRAW_BUFFER);
        boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldDraw);
        GL11.glReadBuffer(oldDraw==0?GL11.GL_BACK:GL30.GL_COLOR_ATTACHMENT0);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,fbo);
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        // Flip vertically while copying: OpenGL's framebuffer origin is bottom-left,
        // whereas Minecraft's GUI texture coordinates are top-left.
        GL30.glBlitFramebuffer(0,0,w,h,0,texH,texW,0,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);

        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
        GL11.glReadBuffer(oldReadBuffer);
        GL11.glDrawBuffer(oldDrawBuffer);
        if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);
        historyValid=true;
        frameCaptured=true;
    }

    /** Draw the previous world frame over the current world; HUD stays crisp. */
    public static void render(DrawContext d){
        MinecraftClient c=MinecraftClient.getInstance();
        if(!Veyra.enabled[36]||c.player==null||c.options.hudHidden||!frameCaptured)return;
        if(drawPrevious){
            Identifier previous=readA?A_ID:B_ID;
            int alpha=Math.round(Math.max(0.05f,Math.min(0.85f,Veyra.motionBlurStrength))*190f);
            d.drawTexture(RenderPipelines.GUI_TEXTURED,previous,0,0,0,0,
                c.getWindow().getScaledWidth(),c.getWindow().getScaledHeight(),texW,texH,
                (alpha<<24)|0x00FFFFFF);
        }
        // The just-captured write texture becomes the read texture next frame.
        readA=!readA;
        drawPrevious=false;
        frameCaptured=false;
    }
}
