package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
public class EntityMixin {
    @Inject(method = "method_5872", at = @At("HEAD"), cancellable = true, remap = false)
    private void veyra$freeLook(double deltaX, double deltaY, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (Veyra.freeLookActive
                && entity == net.minecraft.client.MinecraftClient.getInstance().player) {
            Veyra.applyFreeLookDelta(entity, deltaX, deltaY);
            ci.cancel();
        }
    }
}