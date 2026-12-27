package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
import dev.veyra.client.MotionBlur;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=InGameHud.class,remap=false)
public class HudMixin {
 @Inject(method="method_1753",at=@At("HEAD"),remap=false)
 private void veyra$motionBlur(DrawContext d,RenderTickCounter t,CallbackInfo ci){MotionBlur.render(d);}
 @Inject(method="method_1753",at=@At("TAIL"),remap=false)
 private void veyra$hud(DrawContext d,RenderTickCounter t,CallbackInfo ci){Veyra.hud(d);}

 @Inject(method="method_1757",at=@At("HEAD"),remap=false)
 private void veyra$scoreboardPosition(DrawContext d,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){
  Veyra.updateScoreboardBounds(objective);
  d.getMatrices().pushMatrix();
  float sw=d.getScaledWindowWidth();
  d.getMatrices().translate(sw+Veyra.scoreboardOffsetX*sw,Veyra.scoreboardOffsetY*d.getScaledWindowHeight());
  d.getMatrices().scale(Veyra.scoreboardScale*Veyra.scoreboardWidthScale,Veyra.scoreboardScale*Veyra.scoreboardHeightScale);
  d.getMatrices().translate(-sw,0);
 }
 @Inject(method="method_1757",at=@At("TAIL"),remap=false)
 private void veyra$scoreboardPositionEnd(DrawContext d,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){
  d.getMatrices().popMatrix();
 }

 // Chat has its own transform, independent of the custom HUD modules.
 @Inject(method="method_55802",at=@At("HEAD"),remap=false)
 private void veyra$chatTransform(DrawContext d,RenderTickCounter t,CallbackInfo ci){
  float sh=d.getScaledWindowHeight();
  d.getMatrices().pushMatrix();
  d.getMatrices().translate(Veyra.chatOffsetX*d.getScaledWindowWidth(),sh+Veyra.chatOffsetY*sh);
  d.getMatrices().scale(Veyra.chatScaleX,Veyra.chatScaleY);
  d.getMatrices().translate(0,-sh);
 }
 @Inject(method="method_55802",at=@At("TAIL"),remap=false)
 private void veyra$chatTransformEnd(DrawContext d,RenderTickCounter t,CallbackInfo ci){
  d.getMatrices().popMatrix();
 }

 @Inject(method="method_1736",at=@At("HEAD"),cancellable=true,remap=false)
 private void veyra$crosshair(DrawContext d,RenderTickCounter t,CallbackInfo ci){
  if(Veyra.enabled[6]&&MinecraftClient.getInstance().options.getPerspective().isFirstPerson()){Veyra.crosshair(d);ci.cancel();}
 }
}
