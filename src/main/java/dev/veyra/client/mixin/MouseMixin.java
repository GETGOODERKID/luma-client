package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void veyra$countClicks(long window, MouseInput input, int action, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (action == GLFW.GLFW_PRESS
                && input.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE
                && Veyra.enabled[35]
                && client.player != null && client.world != null
                && client.currentScreen == null) {
            Veyra.addWaypoint(client);
            ci.cancel(); // Use middle click for waypoints instead of creative pick-block.
        }
        if (action == GLFW.GLFW_PRESS
                && input.button() >= 0
                && input.button() <= 1
                && client.player != null
                && client.currentScreen == null) {
            Veyra.recordMouseClick(input.button());
        }
    }
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void veyra$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (Veyra.enabled[33] && Veyra.zoomActive && client.currentScreen == null && vertical != 0) {
            Veyra.adjustZoomFromScroll(vertical);
            ci.cancel();
        }
    }

}