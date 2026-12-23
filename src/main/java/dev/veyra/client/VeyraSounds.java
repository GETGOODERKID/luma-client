package dev.veyra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

/** Uses Minecraft's built-in UI sounds so no missing custom audio files can mute Veyra. */
public final class VeyraSounds {
    private VeyraSounds() {}

    public static void register() {}

    public static void open() { play(SoundEvents.UI_TOAST_IN, 0.72f, 1.0f); }
    public static void close() { play(SoundEvents.UI_TOAST_OUT, 0.62f, 1.0f); }
    public static void click() { play(SoundEvents.UI_BUTTON_CLICK, 0.42f, 1.0f); }
    public static void enable() { play(SoundEvents.UI_BUTTON_CLICK, 0.48f, 1.18f); }
    public static void disable() { play(SoundEvents.UI_BUTTON_CLICK, 0.42f, 0.86f); }

    private static void play(net.minecraft.sound.SoundEvent event, float volume, float pitch) {
        if (!Veyra.uiSounds) return;
        MinecraftClient client = MinecraftClient.getInstance();
        client.getSoundManager().play(PositionedSoundInstance.master(event, pitch));
    }
}