package dev.luma.client.mixin;

import dev.luma.client.Luma;
import dev.luma.client.MotionBlurRenderer;
import net.minecraft.client.MinecraftClient;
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
 @Inject(method="method_3196",at=@At("RETURN"),cancellable=true,remap=false)
 private void veyra$zoom(Camera camera,float tickProgress,boolean changingFov,CallbackInfoReturnable<Float> cir){
  if(Luma.zoomAmount>0.001f){
   float strength=1.0f-(1.0f/Math.max(1.0f,Luma.zoomFactor));
   cir.setReturnValue(cir.getReturnValue()*(1.0f-strength*Luma.zoomAmount));
  }
 }

 @Inject(method="method_3188",at=@At("TAIL"),remap=false)
 private void veyra$motionBlur(RenderTickCounter tickCounter,CallbackInfo ci){
  MotionBlurRenderer.render(MinecraftClient.getInstance());
 }
}