package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=WorldRenderer.class,remap=false)
public class WorldLightMixin {
    @Inject(method="method_23793",at=@At("RETURN"),cancellable=true,remap=false)
    private static void veyra$light(CallbackInfoReturnable<Integer> cir) {
        if(Veyra.enabled[0]) cir.setReturnValue(Veyra.lightCoordinates(cir.getReturnValue()));
    }
}
