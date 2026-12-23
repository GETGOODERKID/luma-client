package dev.luma.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Adds the Veyra shortcut only to the title screen and the root Options screen. */
public final class LumaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VeyraKeys.register();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MotionBlurRenderer.close());
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen || screen instanceof OptionsScreen) {
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("✦"), button ->
                        client.setScreen(new LumaScreen())
                    ).dimensions(scaledWidth - 31, 8, 23, 23).build()
                );
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if(VeyraKeys.addWaypoint!=null && VeyraKeys.addWaypoint.wasPressed()) Luma.addWaypoint(client);
        });
    }
}
