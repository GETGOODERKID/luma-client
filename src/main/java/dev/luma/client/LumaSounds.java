package dev.luma.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

/** Veyra's signature UI soundscape: layered chimes, clicks and distinct module state cues. */
public final class LumaSounds {
    private static final Identifier OPEN_ID=Identifier.of("luma_client","ui.menu_open");
    private static final Identifier CLICK_ID=Identifier.of("luma_client","ui.menu_click");
    private static final Identifier ENABLE_ID=Identifier.of("luma_client","ui.module_enable");
    private static final Identifier DISABLE_ID=Identifier.of("luma_client","ui.module_disable");
    private static SoundEvent openEvent,clickEvent,enableEvent,disableEvent;

    private LumaSounds(){}

    public static void register(){
        openEvent=Registry.register(Registries.SOUND_EVENT,OPEN_ID,SoundEvent.of(OPEN_ID));
        clickEvent=Registry.register(Registries.SOUND_EVENT,CLICK_ID,SoundEvent.of(CLICK_ID));
        enableEvent=Registry.register(Registries.SOUND_EVENT,ENABLE_ID,SoundEvent.of(ENABLE_ID));
        disableEvent=Registry.register(Registries.SOUND_EVENT,DISABLE_ID,SoundEvent.of(DISABLE_ID));
    }

    public static void open(){play(openEvent,0.68f,1.0f);}
    public static void click(){play(clickEvent,0.42f,1.0f);}
    public static void toggle(boolean enabled){play(enabled?enableEvent:disableEvent,0.48f,enabled?1.16f:0.82f);}

    private static void play(SoundEvent event,float volume,float pitch){
        if(event!=null&&Luma.uiSounds){
            MinecraftClient client=MinecraftClient.getInstance();
            double x=client.player==null?0:client.player.getX();
            double y=client.player==null?0:client.player.getY();
            double z=client.player==null?0:client.player.getZ();
            client.getSoundManager().play(new PositionedSoundInstance(
                    event,SoundCategory.MASTER,volume,pitch,Random.create(),x,y,z));
        }
    }
}
