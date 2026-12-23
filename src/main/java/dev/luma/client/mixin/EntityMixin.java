package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Entity.class,remap=false)
public class EntityMixin {
 @Inject(method="method_5872",at=@At("HEAD"),cancellable=true,remap=false)
 private void veyra$freeLook(double dx,double dy,CallbackInfo ci){
  if(Luma.freeLookActive && (Object)this==net.minecraft.client.MinecraftClient.getInstance().player){
   Luma.applyFreeLookDelta((Entity)(Object)this,dx,dy);ci.cancel();
  }
 }
}
