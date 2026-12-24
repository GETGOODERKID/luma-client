package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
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
 * Adds a Veyra marker to the local player's name in the vanilla multiplayer
 * player list. Other clients can only be marked when a server explicitly
 * relays verified client-brand information.
 */
@Mixin(value = PlayerListHud.class, remap = false)
public abstract class PlayerListHudMixin {
    private static final Text VEYRA_BADGE =
            Text.literal(" ◆").formatted(Formatting.AQUA, Formatting.BOLD);

    @Inject(method = "method_1918", at = @At("RETURN"), cancellable = true, remap = false)
    private void veyra$appendClientBadge(PlayerListEntry entry,
                                        CallbackInfoReturnable<Text> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entry == null) {
            return;
        }

        Text currentName = cir.getReturnValue();
        if (currentName == null) return;

        Text displayName = currentName.copy();
        if (client.player.getUuid().equals(entry.getProfile().id())) {
            displayName.append(VEYRA_BADGE);
        }

        // Show the latest latency supplied by the vanilla player-list entry.
        int latency = entry.getLatency();
        if (latency > 0) {
            Formatting color = latency < 80 ? Formatting.GREEN
                    : latency < 150 ? Formatting.YELLOW : Formatting.RED;
            displayName.append(Text.literal("  " + latency + "ms").formatted(color));
        }
        cir.setReturnValue(displayName);
    }
}
