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
 * World-only one-frame temporal blending. At HUD head the world has finished
 * rendering but the current HUD has not. Capture the clean world into the
 * back texture, composite the previous world frame, then swap the two.
 */
public final class MotionBlur {
    private static final Identifier TEXTURE_A=Identifier.of("luma_client","motion_blur_a");
    private static final Identifier TEXTURE_B=Identifier.of("luma_client","motion_blur_b");
    private static NativeImageBackedTexture textureA,textureB;
    private static NativeImageBackedTexture historyTexture,captureTexture;
    private static Identifier historyId,captureId;
    private static int textureWidth=-1,textureHeight=-1,captureFbo;
    private static boolean historyReady;
    private MotionBlur(){}

    private static void setLinear(NativeImageBackedTexture texture){
        if(texture.getGlTexture() instanceof GlTexture gl){
            int old=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,gl.getGlId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,old);
        }
    }

    private static void ensureTextures(MinecraftClient client,int frameWidth,int frameHeight){
        int wantedWidth=Luma.motionBlurQuality?frameWidth:Math.max(1,frameWidth/2);
        int wantedHeight=Luma.motionBlurQuality?frameHeight:Math.max(1,frameHeight/2);
        if(textureA!=null&&wantedWidth==textureWidth&&wantedHeight==textureHeight)return;
        historyReady=false;
        if(textureA!=null){
            client.getTextureManager().destroyTexture(TEXTURE_A);
            client.getTextureManager().destroyTexture(TEXTURE_B);
        }
        textureA=new NativeImageBackedTexture("veyra_motion_history_a",wantedWidth,wantedHeight,false);
        textureB=new NativeImageBackedTexture("veyra_motion_history_b",wantedWidth,wantedHeight,false);
        client.getTextureManager().registerTexture(TEXTURE_A,textureA);
        client.getTextureManager().registerTexture(TEXTURE_B,textureB);
        textureWidth=wantedWidth;
        textureHeight=wantedHeight;
        historyTexture=textureA; historyId=TEXTURE_A;
        captureTexture=textureB; captureId=TEXTURE_B;
        if(captureFbo==0)captureFbo=GL30.glGenFramebuffers();
        setLinear(textureA); setLinear(textureB);
    }

    private static boolean captureWorld(int frameWidth,int frameHeight){
        if(!(captureTexture.getGlTexture() instanceof GlTexture gl)||captureFbo==0)return false;
        int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,captureFbo);
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D,gl.getGlId(),0);
        boolean complete=GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER)==GL30.GL_FRAMEBUFFER_COMPLETE;
        if(complete){
            GL30.glBlitFramebuffer(0,0,frameWidth,frameHeight,0,0,textureWidth,textureHeight,
                    GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);
        }
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
        return complete;
    }

    public static void render(DrawContext context){
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Luma.enabled[36]||client.player==null||client.options.hudHidden){
            historyReady=false;
            return;
        }
        int fw=client.getWindow().getFramebufferWidth(),fh=client.getWindow().getFramebufferHeight();
        if(fw<1||fh<1)return;
        ensureTextures(client,fw,fh);
        if(!captureWorld(fw,fh)){
            historyReady=false;
            return;
        }
        if(historyReady){
            int alpha=Math.round(Math.max(0.02f,Math.min(0.65f,Luma.motionBlurStrength))*255f);
            int tint=(alpha<<24)|0x00FFFFFF;
            context.drawTexture(RenderPipelines.GUI_TEXTURED,historyId,0,0,0,0,
                    client.getWindow().getScaledWidth(),client.getWindow().getScaledHeight(),
                    textureWidth,textureHeight,tint);
        }
        NativeImageBackedTexture oldTexture=historyTexture;
        historyTexture=captureTexture;
        captureTexture=oldTexture;
        Identifier oldId=historyId;
        historyId=captureId;
        captureId=oldId;
        historyReady=true;
    }
}
