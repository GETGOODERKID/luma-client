package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies Veyra's chat transform at the ChatHud renderer itself. This is used
 * both by the normal HUD and by the expanded chat screen, so the custom size
 * does not disappear when the player opens chat.
 */
@Mixin(value = ChatHud.class, remap = false)
public abstract class ChatHudMixin {
    @Inject(method = "method_75804", at = @At("HEAD"), remap = false)
    private void veyra$beginChatTransform(DrawContext context, TextRenderer textRenderer,
                                          int currentTick, int mouseX, int mouseY,
                                          boolean interactable, boolean expanded,
                                          CallbackInfo ci) {
        float screenHeight = context.getScaledWindowHeight();
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(
                Veyra.chatOffsetX * context.getScaledWindowWidth(),
                screenHeight + Veyra.chatOffsetY * screenHeight
        );
        context.getMatrices().scale(Veyra.chatScaleX, Veyra.chatScaleY);
        context.getMatrices().translate(0, -screenHeight);
    }

    @Inject(method = "method_75804", at = @At("RETURN"), remap = false)
    private void veyra$endChatTransform(DrawContext context, TextRenderer textRenderer,
                                        int currentTick, int mouseX, int mouseY,
                                        boolean interactable, boolean expanded,
                                        CallbackInfo ci) {
        context.getMatrices().popMatrix();
    }
}
