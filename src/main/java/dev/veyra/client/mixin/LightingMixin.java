package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
import net.minecraft.world.chunk.light.LightingProvider;
import net.minecraft.world.HeightLimitView;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=LightingProvider.class,remap=false)
public abstract class LightingMixin {
    @Shadow(remap=false) @Final protected HeightLimitView field_27339;
    @Inject(method="method_15516",at=@At("HEAD"),cancellable=true,remap=false)
    private void veyra$pause(CallbackInfoReturnable<Integer> cir) {
        if(Veyra.pauseLighting() && field_27339 instanceof ClientWorld) cir.setReturnValue(0);
    }
    @Inject(method="method_15518",at=@At("HEAD"),cancellable=true,remap=false)
    private void veyra$pending(CallbackInfoReturnable<Boolean> cir) {
        if(Veyra.pauseLighting() && field_27339 instanceof ClientWorld) cir.setReturnValue(false);
    }
    @Inject(method="method_22363",at=@At("HEAD"),cancellable=true,remap=false)
    private void veyra$level(net.minecraft.util.math.BlockPos pos,int ambientDarkness,
                            CallbackInfoReturnable<Integer> cir) {
        if(Veyra.enabled[0] && Veyra.blockLight && Veyra.skyLight && field_27339 instanceof ClientWorld)
            cir.setReturnValue(Veyra.lightLevel);
    }
}
