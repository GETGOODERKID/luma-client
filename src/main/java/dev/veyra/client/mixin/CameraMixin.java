package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=Camera.class,remap=false)
public class CameraMixin {
 @ModifyVariable(method="method_19325",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
 private float veyra$cameraYaw(float yaw){
  return Veyra.freeLookActive?Veyra.freeLookYaw:yaw;
 }

 @ModifyVariable(method="method_19325",at=@At("HEAD"),argsOnly=true,ordinal=1,remap=false)
 private float veyra$cameraPitch(float pitch){
  return Veyra.freeLookActive?Veyra.freeLookPitch:pitch;
 }
}