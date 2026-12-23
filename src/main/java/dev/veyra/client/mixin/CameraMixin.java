package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.render.Camera;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, remap = false)
public abstract class CameraMixin {
    @Shadow
    protected abstract void method_19325(float yaw, float pitch);

    @Inject(method = "method_19321", at = @At("TAIL"), remap = false)
    private void veyra$applyFreeLook(Object world, Object focusedEntity,
                                     boolean thirdPerson, boolean inverseView,
                                     float tickProgress, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (Veyra.freeLookActive && client.player != null && focusedEntity == client.player) {
            method_19325(Veyra.freeLookYaw, Veyra.freeLookPitch);
        }
    }
}