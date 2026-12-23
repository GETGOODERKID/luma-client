package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.Mouse;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.MouseInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Mouse.class,remap=false)
public class MouseMixin {
 @Inject(method="method_1601",at=@At("HEAD"),remap=false)
 private void veyra$countClicks(long window,MouseInput input,int action,CallbackInfo ci){
  MinecraftClient client=MinecraftClient.getInstance();
  if(action==GLFW.GLFW_PRESS && input.button()>=0 && input.button()<=1 && client.player!=null && client.currentScreen==null)
   Luma.recordMouseClick(input.button());
 }
}
