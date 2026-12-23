package dev.veyra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.random.Random;

/** Uses Minecraft's built-in UI sounds; no external audio files are required. */
public final class VeyraSounds {
    private VeyraSounds() {}

    public static void register() {}

    public static void open() {
        // A two-layer crystalline chime gives Veyra its own opening identity.
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME.value(), 0.48f, 1.28f);
        play(SoundEvents.UI_TOAST_IN, 0.22f, 1.42f);
    }
    public static void close() { play(SoundEvents.UI_TOAST_OUT, 0.62f, 1.0f); }
    public static void click() { play(SoundEvents.UI_BUTTON_CLICK.value(), 0.42f, 1.0f); }
    public static void enable() { play(SoundEvents.UI_BUTTON_CLICK.value(), 0.48f, 1.18f); }
    public static void disable() { play(SoundEvents.UI_BUTTON_CLICK.value(), 0.42f, 0.86f); }

    private static void play(SoundEvent event, float volume, float pitch) {
        if (!Veyra.uiSounds) return;
        MinecraftClient client = MinecraftClient.getInstance();
        double x = client.player == null ? 0 : client.player.getX();
        double y = client.player == null ? 0 : client.player.getY();
        double z = client.player == null ? 0 : client.player.getZ();
        client.getSoundManager().play(new PositionedSoundInstance(
                event, SoundCategory.MASTER, volume, pitch, Random.create(), x, y, z));
    }
}