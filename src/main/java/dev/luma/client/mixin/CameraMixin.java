package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
@Mixin(value=Camera.class,remap=false)
public class CameraMixin {
 @ModifyArgs(method="method_19325",at=@At("HEAD"),remap=false)
 private void veyra$cameraRotation(Args args){
  if(Luma.freeLookActive){args.set(0,Luma.freeLookYaw);args.set(1,Luma.freeLookPitch);}
 }
}
