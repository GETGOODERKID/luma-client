package dev.luma.client.mixin;

import dev.luma.client.LumaScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Shadow protected abstract <T extends Element & Drawable & Selectable> T addDrawableChild(T child);

    @Inject(method="init", at=@At("TAIL"))
    private void luma$addMainMenuButton(CallbackInfo ci) {
        int x=10;
        int y=MinecraftClient.getInstance().getWindow().getScaledHeight()-30;
        addDrawableChild(ButtonWidget.builder(Text.literal("Luma Client"), button ->
            MinecraftClient.getInstance().setScreen(new LumaScreen())
        ).dimensions(x,y,100,20).build());
    }
}
