package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.render.LightmapTextureManager;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.*;

import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=LightmapTextureManager.class,remap=false)
public abstract class LightmapMixin {
    @Shadow(remap=false) @Final private GpuTexture field_57927;
    @Shadow(remap=false) private boolean field_4135;
    @Unique private boolean luma$wasBright;
    @Unique private int luma$lastColor;
    @Inject(method="method_3313",at=@At("HEAD"),cancellable=true,remap=false)
    private void luma$light(float delta, CallbackInfo ci) {
        if(Luma.enabled[0] && Luma.blockLight && Luma.skyLight) {
            int color=Luma.lightColor();
            if(!luma$wasBright || color!=luma$lastColor) {
                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(field_57927,color);
                luma$lastColor=color;
            }
            luma$wasBright=true;
            ci.cancel();
        } else if(luma$wasBright) {
            field_4135=true;
            luma$wasBright=false;
        }
    }
    @Inject(method="method_42596",at=@At("HEAD"),cancellable=true,remap=false)
    private void luma$darkness(net.minecraft.entity.LivingEntity entity,float factor,float delta,
                               org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        if(Luma.enabled[0] && Luma.hideDarkness) cir.setReturnValue(0f);
    }
    @Inject(method="method_23687",at=@At("RETURN"),cancellable=true,remap=false)
    private static void luma$pack(int block,int sky,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir) {
        if(Luma.enabled[0]) cir.setReturnValue(Luma.lightCoordinates(cir.getReturnValue()));
    }
}
