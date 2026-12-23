package dev.luma.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * One-frame temporal blending. The previous frame is copied into a texture
 * before GameRenderer starts drawing the next frame, then composited at HUD
 * head. The quality switch controls the actual history texture resolution.
 */
public final class MotionBlur {
    private static final Identifier TEXTURE=Identifier.of("luma_client","motion_blur");
    private static NativeImageBackedTexture history;
    private static int textureWidth=-1,textureHeight=-1,captureFbo;
    private static boolean ready;
    private MotionBlur() {}

    private static void ensureTexture(MinecraftClient client,int frameWidth,int frameHeight){
        int wantedWidth=Luma.motionBlurQuality?frameWidth:Math.max(1,frameWidth/2);
        int wantedHeight=Luma.motionBlurQuality?frameHeight:Math.max(1,frameHeight/2);
        if(history!=null && wantedWidth==textureWidth && wantedHeight==textureHeight)return;
        ready=false;
        if(history!=null)client.getTextureManager().destroyTexture(TEXTURE);
        history=new NativeImageBackedTexture("veyra_motion_history",wantedWidth,wantedHeight,false);
        client.getTextureManager().registerTexture(TEXTURE,history);
        textureWidth=wantedWidth;
        textureHeight=wantedHeight;
        if(captureFbo==0)captureFbo=GL30.glGenFramebuffers();
        if(history.getGlTexture() instanceof GlTexture gl){
            int oldTexture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,gl.getGlId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTexture);
        }
    }

    public static void capture(){
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Luma.enabled[36] || client.player==null || client.options.hudHidden){
            ready=false;
            return;
        }
        int fw=client.getWindow().getFramebufferWidth(),fh=client.getWindow().getFramebufferHeight();
        if(fw<1||fh<1)return;
        ensureTexture(client,fw,fh);
        if(!(history.getGlTexture() instanceof GlTexture gl) || captureFbo==0)return;

        int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,captureFbo);
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D,gl.getGlId(),0);
        int status=GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER);
        if(status==GL30.GL_FRAMEBUFFER_COMPLETE){
            GL30.glBlitFramebuffer(0,0,fw,fh,0,0,textureWidth,textureHeight,
                    GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);
            ready=true;
        }else{
            ready=false;
        }
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
    }

    public static void render(DrawContext context){
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Luma.enabled[36] || client.player==null || client.options.hudHidden || !ready)return;
        int alpha=Math.round(Math.max(0.02f,Math.min(0.65f,Luma.motionBlurStrength))*255f);
        int tint=(alpha<<24)|0x00FFFFFF;
        context.drawTexture(RenderPipelines.GUI_TEXTURED,TEXTURE,0,0,0,0,
                client.getWindow().getScaledWidth(),client.getWindow().getScaledHeight(),
                textureWidth,textureHeight,tint);
    }
}
