package dev.luma.client.mixin;

import dev.luma.client.Luma;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=Camera.class,remap=false)
public class CameraMixin {
 @ModifyVariable(method="method_19325",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
 private float veyra$cameraYaw(float yaw){
  return Luma.freeLookActive?Luma.freeLookYaw:yaw;
 }

 @ModifyVariable(method="method_19325",at=@At("HEAD"),argsOnly=true,ordinal=1,remap=false)
 private float veyra$cameraPitch(float pitch){
  return Luma.freeLookActive?Luma.freeLookPitch:pitch;
 }
}