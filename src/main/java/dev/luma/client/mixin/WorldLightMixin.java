package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=WorldRenderer.class,remap=false)
public class WorldLightMixin {
    @Inject(method="method_23793",at=@At("RETURN"),cancellable=true,remap=false)
    private static void luma$light(CallbackInfoReturnable<Integer> cir) {
        if(Luma.enabled[0]) cir.setReturnValue(Luma.lightCoordinates(cir.getReturnValue()));
    }
}
