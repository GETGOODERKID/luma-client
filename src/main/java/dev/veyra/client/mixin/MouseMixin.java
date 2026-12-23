package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
import net.minecraft.client.Mouse;
import net.minecraft.entity.Entity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.MouseInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mouse.class)
public class MouseMixin {
 @Redirect(method="updateMouse",at=@At(value="INVOKE",target="Lnet/minecraft/entity/Entity;changeLookDirection(DD)V"))
 private void veyra$redirectLook(Entity entity,double dx,double dy){
  if(Veyra.freeLookActive) Veyra.applyFreeLookDelta(entity,dx,dy);
  else entity.changeLookDirection(dx,dy);
 }
 @Inject(method="onMouseButton",at=@At("HEAD"))
 private void veyra$countClicks(long window,MouseInput input,int action,CallbackInfo ci){
  MinecraftClient client=MinecraftClient.getInstance();
  if(action==GLFW.GLFW_PRESS && input.button()>=0 && input.button()<=1 && client.player!=null && client.currentScreen==null)
   Veyra.recordMouseClick(input.button());
 }
}
