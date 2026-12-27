package dev.veyra.client.mixin;
import dev.veyra.client.Veyra;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=MinecraftClient.class, remap=false)
public class ClientMixin {
    @Inject(method="method_1574",at=@At("HEAD"),remap=false)
    private void veyra$tick(CallbackInfo ci) { Veyra.tick((MinecraftClient)(Object)this); }
}
