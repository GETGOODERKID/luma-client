package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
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
    @Unique private boolean veyra$wasBright;
    @Unique private int veyra$lastColor;
    @Inject(method="method_3313",at=@At("HEAD"),cancellable=true,remap=false)
    private void veyra$light(float delta, CallbackInfo ci) {
        if(Veyra.enabled[0] && Veyra.blockLight && Veyra.skyLight) {
            int color=Veyra.lightColor();
            if(!veyra$wasBright || color!=veyra$lastColor) {
                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(field_57927,color);
                veyra$lastColor=color;
            }
            veyra$wasBright=true;
            ci.cancel();
        } else if(veyra$wasBright) {
            field_4135=true;
            veyra$wasBright=false;
        }
    }
    @Inject(method="method_42596",at=@At("HEAD"),cancellable=true,remap=false)
    private void veyra$darkness(net.minecraft.entity.LivingEntity entity,float factor,float delta,
                               org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        if(Veyra.enabled[0] && Veyra.hideDarkness) cir.setReturnValue(0f);
    }
    @Inject(method="method_23687",at=@At("RETURN"),cancellable=true,remap=false)
    private static void veyra$pack(int block,int sky,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir) {
        if(Veyra.enabled[0]) cir.setReturnValue(Veyra.lightCoordinates(cir.getReturnValue()));
    }
}
