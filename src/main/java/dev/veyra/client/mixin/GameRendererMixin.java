package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=GameRenderer.class,remap=false)
public class GameRendererMixin {
 @Inject(method="method_3188",at=@At("HEAD"),remap=false)
 private void veyra$advanceZoom(net.minecraft.client.render.RenderTickCounter tickCounter,CallbackInfo ci){
  Veyra.updateZoomFrame();
 }
 @Inject(method="method_3196",at=@At("RETURN"),cancellable=true,remap=false)
 private void veyra$zoom(Camera camera,float tickProgress,boolean changingFov,CallbackInfoReturnable<Float> cir){
  if(Veyra.zoomAmount>0.001f){
   float strength=1.0f-(1.0f/Math.max(1.0f,Veyra.zoomFactor));
   cir.setReturnValue(cir.getReturnValue()*(1.0f-strength*Veyra.zoomAmount));
  }
 }
}