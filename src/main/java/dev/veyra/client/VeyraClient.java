package dev.veyra.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.util.Formatting;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

/** Adds the Veyra shortcut only to the title screen and the root Options screen. */
public final class VeyraClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Veyra.load();
        VeyraSounds.register();
        VeyraKeys.register();
        WaypointRenderer.register();
        HitboxRenderer.register();
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            Veyra.load();
            if (!Veyra.enabled[27] || !Veyra.foodTooltips) return;
            FoodComponent food = stack.get(DataComponentTypes.FOOD);
            if (food == null) return;
            lines.add(Text.literal(" "));
            lines.add(Text.literal("Food: +" + food.nutrition() + " hunger").formatted(Formatting.GOLD));
            lines.add(Text.literal(String.format(java.util.Locale.ROOT,
                    "Saturation: +%.1f", food.nutrition()*food.saturation()*2.0f)).formatted(Formatting.YELLOW));
        });
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen || screen instanceof OptionsScreen) {
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("✧✦").styled(style -> style.withColor(0xFFC47DFF).withBold(true)), button ->
                        client.setScreen(new VeyraScreen())
                    ).dimensions(scaledWidth - 31, 8, 23, 23).build()
                );
            }
        });
    }
}
