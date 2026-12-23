package dev.veyra.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Adds the Veyra shortcut only to the title screen and the root Options screen. */
public final class VeyraClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VeyraSounds.register();
        VeyraKeys.register();
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen || screen instanceof OptionsScreen) {
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("V"), button ->
                        client.setScreen(new VeyraScreen())
                    ).dimensions(scaledWidth - 31, 8, 23, 23).build()
                );
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if(VeyraKeys.addWaypoint!=null && VeyraKeys.addWaypoint.wasPressed()) Veyra.addWaypoint(client);
        });
    }
}
