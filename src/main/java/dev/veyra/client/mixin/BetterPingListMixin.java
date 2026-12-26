package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replaces vanilla player-list latency bars with live numerical ping, following Better Ping Display's layout. */
@Mixin(PlayerListHud.class)
public abstract class BetterPingListMixin {
    private static final int PING_TEXT_RENDER_OFFSET = -13;
    private static final int PING_BARS_WIDTH = 11;
    private static final int EXTRA_SLOT_WIDTH = 45;

    @Shadow @Final private MinecraftClient client;

    @ModifyConstant(method = "render", constant = @Constant(intValue = 13))
    private int veyra$expandPlayerSlots(int original) {
        return original + EXTRA_SLOT_WIDTH;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/PlayerListHud;renderLatencyIcon(Lnet/minecraft/client/gui/DrawContext;IIILnet/minecraft/client/network/PlayerListEntry;)V"))
    private void veyra$renderNumericalPing(PlayerListHud hud, DrawContext context, int width, int x, int y, PlayerListEntry entry) {
        int ping = entry.getLatency();
        String value = ping < 0 ? "—" : ping + "ms";
        int valueWidth = client.textRenderer.getWidth(value);
        int textX = width + x - valueWidth + PING_TEXT_RENDER_OFFSET + PING_BARS_WIDTH;
        context.drawTextWithShadow(client.textRenderer, value, textX, y, Veyra.pingColor(ping));
    }
}
