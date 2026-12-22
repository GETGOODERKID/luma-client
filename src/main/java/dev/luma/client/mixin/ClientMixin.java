package dev.luma.client.mixin;
import dev.luma.client.Luma;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=MinecraftClient.class, remap=false)
public class ClientMixin {
    @Inject(method="method_1574",at=@At("HEAD"),remap=false)
    private void luma$tick(CallbackInfo ci) { Luma.tick((MinecraftClient)(Object)this); }
}
