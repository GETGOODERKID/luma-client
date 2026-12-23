package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method="onMouseButton",at=@At("HEAD"))
    private void veyra$countClicks(long window, MouseInput input, int action, CallbackInfo ci) {
        if(action==1) Luma.recordClick(input.button());
    }
}