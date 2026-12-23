package dev.veyra.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Temporal frame blending at HUD start. Quality=true uses full resolution; off downsamples to half. */
public final class MotionBlur {
 private static final Identifier TEXTURE=Identifier.of("veyra_client","motion_blur_history");
 private static NativeImageBackedTexture history;
 private static int fbo,sourceW=-1,sourceH=-1,texW=-1,texH=-1;
 private static boolean ready;
 private MotionBlur(){}
 private static boolean prepare(MinecraftClient c,int w,int h){
  int scale=Veyra.motionBlurQuality?1:2,tw=Math.max(1,w/scale),th=Math.max(1,h/scale);
  if(history!=null&&fbo!=0&&w==sourceW&&h==sourceH&&tw==texW&&th==texH)return true;
  release(c);
  history=new NativeImageBackedTexture("veyra_1_9_motion_history",tw,th,false);
  c.getTextureManager().registerTexture(TEXTURE,history);
  sourceW=w;sourceH=h;texW=tw;texH=th;
  if(!(history.getGlTexture() instanceof GlTexture tex))return false;
  int oldTex=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
  GL11.glBindTexture(GL11.GL_TEXTURE_2D,tex.getGlId());
  GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
  GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
  GL11.glBindTexture(GL11.GL_TEXTURE_2D,oldTex);
  fbo=GL30.glGenFramebuffers();
  int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
  GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER,fbo);
  GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,GL11.GL_TEXTURE_2D,tex.getGlId(),0);
  boolean ok=GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER)==GL30.GL_FRAMEBUFFER_COMPLETE;
  GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
  GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
  ready=false;
  return ok;
 }
 private static void release(MinecraftClient c){
  if(fbo!=0){GL30.glDeleteFramebuffers(fbo);fbo=0;}
  if(history!=null){c.getTextureManager().destroyTexture(TEXTURE);history=null;}
  sourceW=sourceH=texW=texH=-1;ready=false;
 }
 private static void capture(int w,int h){
  if(fbo==0)return;
  int oldRead=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),oldDraw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
  int oldReadBuffer=GL11.glGetInteger(GL11.GL_READ_BUFFER),oldDrawBuffer=GL11.glGetInteger(GL11.GL_DRAW_BUFFER);
  boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
  GL11.glDisable(GL11.GL_SCISSOR_TEST);
  GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldDraw);
  GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,fbo);
  GL11.glReadBuffer(oldDraw==0?GL11.GL_BACK:GL30.GL_COLOR_ATTACHMENT0);
  GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
  GL30.glBlitFramebuffer(0,0,w,h,0,0,texW,texH,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_LINEAR);
  GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
  GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
  GL11.glReadBuffer(oldReadBuffer);GL11.glDrawBuffer(oldDrawBuffer);
  if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);
  ready=true;
 }
 public static void render(DrawContext d){
  MinecraftClient c=MinecraftClient.getInstance();
  if(!Veyra.enabled[36]||c.player==null||c.options.hudHidden){ready=false;return;}
  int w=c.getWindow().getFramebufferWidth(),h=c.getWindow().getFramebufferHeight();
  if(w<1||h<1||!prepare(c,w,h))return;
  if(ready){
   // Keep enough of the previous frame to create a visible trail instead of a barely-visible ghost.
   int alpha=Math.round(Math.max(.35f,Math.min(.88f,0.45f+Veyra.motionBlurStrength*0.45f))*255f);
   d.drawTexture(RenderPipelines.GUI_TEXTURED,TEXTURE,0,0,0,0,c.getWindow().getScaledWidth(),c.getWindow().getScaledHeight(),texW,texH,(alpha<<24)|0x00FFFFFF);
   // DrawContext records GUI draw commands; Minecraft flushes them in the normal HUD render pass.
  }
  capture(w,h);
 }
}