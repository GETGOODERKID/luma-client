package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    private static final Text VEYRA_NAMETAG_BADGE =
            Text.literal("  ✧✦").styled(style -> style.withColor(0xFFC47DFF).withBold(true));

    @Inject(method="getDisplayName", at=@At("RETURN"), cancellable=true)
    private void veyra$appendNametagBadge(T entity, CallbackInfoReturnable<Text> cir) {
        MinecraftClient client=MinecraftClient.getInstance();
        if(entity instanceof PlayerEntity player && client.player!=null
                && player.getUuid().equals(client.player.getUuid())) {
            Text displayName=cir.getReturnValue();
            if(displayName!=null && !displayName.getString().contains("✦"))cir.setReturnValue(displayName.copy().append(VEYRA_NAMETAG_BADGE));
        }
    }
}
