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
            Text.literal(" ✧✦").styled(style -> style.withColor(0xFFC47DFF).withBold(true));

    @Inject(method = "method_1918", at = @At("RETURN"), cancellable = true, remap = false)
    private void veyra$appendClientBadge(PlayerListEntry entry,
                                        CallbackInfoReturnable<Text> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entry == null) {
            return;
        }

        Text currentName = cir.getReturnValue();
        if (currentName == null) return;

        var displayName = currentName.copy();
        if (entry.getProfile().id().equals(client.player.getUuid())
                && !currentName.getString().contains("✦")) {
            displayName.append(VEYRA_BADGE);
        }

        cir.setReturnValue(displayName);
    }
}
