package dev.luma.client.mixin;

import dev.luma.client.Luma;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds a Luma marker to the local player's name in the vanilla multiplayer
 * player list. Other clients can only be marked when a server explicitly
 * relays verified client-brand information.
 */
@Mixin(value = PlayerListHud.class, remap = false)
public abstract class PlayerListHudMixin {
    private static final Text LUMA_BADGE =
            Text.literal(" ◆").formatted(Formatting.AQUA, Formatting.BOLD);

    @Inject(method = "method_1918", at = @At("RETURN"), cancellable = true, remap = false)
    private void luma$appendClientBadge(PlayerListEntry entry,
                                        CallbackInfoReturnable<Text> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Luma.enabled[13] || client.player == null || entry == null) {
            return;
        }

        if (client.player.getUuid().equals(entry.getProfile().getId())) {
            Text currentName = cir.getReturnValue();
            if (currentName != null) {
                cir.setReturnValue(currentName.copy().append(LUMA_BADGE));
            }
        }
    }
}
