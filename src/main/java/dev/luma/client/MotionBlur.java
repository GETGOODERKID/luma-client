package dev.luma.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/**
 * Previous-frame blending for the HUD render pipeline.
 * Capture happens at GameRenderer.render HEAD, before the next frame clears
 * the main framebuffer. Drawing is queued by DrawContext and therefore must
 * not be followed by a same-frame copy into the sampled texture.
 */
public final class MotionBlur {
    private static final Identifier TEXTURE=Identifier.of("luma_client","motion_blur");
    private static NativeImageBackedTexture history;
    private static int width=-1,height=-1;
    private static boolean ready;
    private MotionBlur() {}

    public static void capture() {
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Luma.enabled[36] || client.player==null || client.options.hudHidden) {
            ready=false;
            return;
        }
        int fw=client.getWindow().getFramebufferWidth(), fh=client.getWindow().getFramebufferHeight();
        if(fw<1 || fh<1) return;
        if(history==null || fw!=width || fh!=height) {
            if(history!=null) client.getTextureManager().destroyTexture(TEXTURE);
            history=new NativeImageBackedTexture("veyra_motion_history",fw,fh,false);
            client.getTextureManager().registerTexture(TEXTURE,history);
            width=fw; height=fh; ready=false;
        }
        if(!(history.getGlTexture() instanceof GlTexture gl)) return;
        int previous=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,gl.getGlId());
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,0,0,fw,fh);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,previous);
        ready=true;
    }

    public static void render(DrawContext context) {
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Luma.enabled[36] || client.player==null || client.options.hudHidden || !ready) return;
        int fw=client.getWindow().getFramebufferWidth(), fh=client.getWindow().getFramebufferHeight();
        if(fw<1 || fh<1) return;
        int alpha=(int)(Math.max(0.02f,Math.min(0.65f,Luma.motionBlurStrength))*255f);
        int tint=(alpha<<24)|0x00FFFFFF;
        context.drawTexture(RenderPipelines.GUI_TEXTURED,TEXTURE,0,0,0,0,
            client.getWindow().getScaledWidth(),client.getWindow().getScaledHeight(),fw,fh,tint);
    }
}