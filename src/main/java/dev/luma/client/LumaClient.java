package dev.luma.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Fabric API integration for Luma's title-screen entry point.
 * Using ScreenEvents avoids a fragile mixin into vanilla screen initialization.
 */
public final class LumaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                int x = 10;
                int y = scaledHeight - 30;
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("Luma Client"), button ->
                        client.setScreen(new LumaScreen())
                    ).dimensions(x, y, 100, 20).build()
                );
            }
        });
    }
}
