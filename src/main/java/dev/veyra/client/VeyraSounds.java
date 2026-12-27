package dev.veyra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.random.Random;

/** Distinct, lightweight UI feedback using Minecraft's built-in sound bank. */
public final class VeyraSounds {
    private VeyraSounds() {}

    public static void register() {}

    public static void open() {
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.42f, 1.32f);
        play(SoundEvents.UI_TOAST_IN, 0.18f, 1.38f);
    }
    public static void close() { play(SoundEvents.UI_TOAST_OUT, 0.42f, 1.12f); }
    public static void click() { play(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.22f, 1.55f); }
    public static void navigate() { play(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.28f, 1.22f); }
    public static void select() { play(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 0.30f, 1.48f); }
    public static void enable() { play(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.34f, 1.35f); }
    public static void disable() { play(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.28f, 0.92f); }
    public static void back() { play(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.22f, 0.86f); }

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