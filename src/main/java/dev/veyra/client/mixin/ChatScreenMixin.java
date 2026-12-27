package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the chat input and autocomplete UI on the same transform as ChatHud.
 * Mouse coordinates are converted back into the unscaled widget coordinate space.
 */
@Mixin(value = ChatScreen.class, remap = false)
public abstract class ChatScreenMixin {
    private static double veyra$inverseX(double x) {
        return (x - Veyra.chatOffsetX * MinecraftClient.getInstance().getWindow().getScaledWidth())
                / Math.max(0.01f, Veyra.chatScaleX);
    }

    private static double veyra$inverseY(double y) {
        double height = MinecraftClient.getInstance().getWindow().getScaledHeight();
        return height + (y - height - Veyra.chatOffsetY * height)
                / Math.max(0.01f, Veyra.chatScaleY);
    }

    @Inject(method = "method_25394", at = @At("HEAD"), remap = false)
    private void veyra$beginChatScreenTransform(DrawContext context, int mouseX, int mouseY,
                                                float delta, CallbackInfo ci) {
        float height = context.getScaledWindowHeight();
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(
                Veyra.chatOffsetX * context.getScaledWindowWidth(),
                height + Veyra.chatOffsetY * height
        );
        context.getMatrices().scale(Veyra.chatScaleX, Veyra.chatScaleY);
        context.getMatrices().translate(0, -height);
    }

    @Inject(method = "method_25394", at = @At("RETURN"), remap = false)
    private void veyra$endChatScreenTransform(DrawContext context, int mouseX, int mouseY,
                                              float delta, CallbackInfo ci) {
        context.getMatrices().popMatrix();
    }

    @ModifyVariable(method = "method_25394", at = @At("HEAD"), argsOnly = true,
            ordinal = 0, remap = false)
    private int veyra$mapRenderMouseX(int mouseX) {
        return (int) Math.round(veyra$inverseX(mouseX));
    }

    @ModifyVariable(method = "method_25394", at = @At("HEAD"), argsOnly = true,
            ordinal = 1, remap = false)
    private int veyra$mapRenderMouseY(int mouseY) {
        return (int) Math.round(veyra$inverseY(mouseY));
    }

    @ModifyVariable(method = "method_25402", at = @At("HEAD"), argsOnly = true,
            ordinal = 0, remap = false)
    private Click veyra$mapClick(Click click) {
        return new Click(veyra$inverseX(click.x()), veyra$inverseY(click.y()), click.buttonInfo());
    }

    @ModifyVariable(method = "method_25401", at = @At("HEAD"), argsOnly = true,
            ordinal = 0, remap = false)
    private double veyra$mapScrollX(double mouseX) {
        return veyra$inverseX(mouseX);
    }

    @ModifyVariable(method = "method_25401", at = @At("HEAD"), argsOnly = true,
            ordinal = 1, remap = false)
    private double veyra$mapScrollY(double mouseY) {
        return veyra$inverseY(mouseY);
    }
}
