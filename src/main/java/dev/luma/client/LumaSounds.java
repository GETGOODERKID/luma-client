package dev.luma.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class LumaSounds {
    private static final Identifier OPEN_ID=Identifier.of("luma_client","ui.menu_open");
    private static final Identifier CLICK_ID=Identifier.of("luma_client","ui.menu_click");
    private static SoundEvent openEvent,clickEvent;

    private LumaSounds(){}

    public static void register(){
        openEvent=Registry.register(Registries.SOUND_EVENT,OPEN_ID,SoundEvent.of(OPEN_ID));
        clickEvent=Registry.register(Registries.SOUND_EVENT,CLICK_ID,SoundEvent.of(CLICK_ID));
    }

    public static void open(){play(openEvent,0.65f,1.05f);}
    public static void click(){play(clickEvent,0.42f,1.0f);}

    private static void play(SoundEvent event,float volume,float pitch){
        if(event!=null&&Luma.uiSounds){
            MinecraftClient client=MinecraftClient.getInstance();
            Vec3d pos=client.player==null?Vec3d.ZERO:client.player.getPos();
            client.getSoundManager().play(new PositionedSoundInstance(
                    event,SoundCategory.MASTER,volume,pitch,Random.create(),pos.x,pos.y,pos.z));
        }
    }
}
