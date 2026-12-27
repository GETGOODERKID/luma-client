package dev.veyra.client.mixin;

import dev.veyra.client.MotionBlur;
import dev.veyra.client.Veyra;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the world before the first-person hand and HUD are drawn. */
@Mixin(value=WorldRenderer.class,remap=false)
public abstract class WorldRendererMixin {
    @Inject(method="method_22710",at=@At("TAIL"),remap=false)
    private void veyra$captureWorldForMotionBlur(CallbackInfo ci){
        MotionBlur.captureWorld();
    }

    @ModifyVariable(method="method_22712",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
    private int veyra$customBlockOutlineColor(int vanillaColor){
        return Veyra.blockOutlineColorIndex==0?vanillaColor:Veyra.blockOutlineColor();
    }
}