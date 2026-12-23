package dev.luma.client.mixin;
import dev.luma.client.Luma;
import dev.luma.client.MotionBlur;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=InGameHud.class,remap=false)
public class HudMixin {
    @Inject(method="method_1753",at=@At("HEAD"),remap=false)
    private void veyra$motionBlur(DrawContext d, RenderTickCounter t, CallbackInfo ci) { MotionBlur.render(d); }
    @Inject(method="method_1753",at=@At("TAIL"),remap=false)
    private void luma$hud(DrawContext d, RenderTickCounter t, CallbackInfo ci) { Luma.hud(d); }
    @Inject(method="method_1736",at=@At("HEAD"),cancellable=true,remap=false)
    private void luma$crosshair(DrawContext d, RenderTickCounter t, CallbackInfo ci) {
        if(Luma.enabled[7] && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            Luma.crosshair(d);
            ci.cancel();
        }
    }
}
