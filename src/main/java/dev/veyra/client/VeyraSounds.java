package dev.veyra.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

/** Veyra's original, locally bundled interface sound set. */
public final class VeyraSounds {
 private static final Identifier OPEN_ID=Identifier.of("veyra_client","ui.menu_open");
 private static final Identifier CLOSE_ID=Identifier.of("veyra_client","ui.menu_close");
 private static final Identifier CLICK_ID=Identifier.of("veyra_client","ui.click");
 private static final Identifier ENABLE_ID=Identifier.of("veyra_client","ui.module_on");
 private static final Identifier DISABLE_ID=Identifier.of("veyra_client","ui.module_off");
 private static SoundEvent openEvent,closeEvent,clickEvent,enableEvent,disableEvent;
 private VeyraSounds(){}
 public static void register(){
  openEvent=reg(OPEN_ID);closeEvent=reg(CLOSE_ID);clickEvent=reg(CLICK_ID);
  enableEvent=reg(ENABLE_ID);disableEvent=reg(DISABLE_ID);
 }
 private static SoundEvent reg(Identifier id){return Registry.register(Registries.SOUND_EVENT,id,SoundEvent.of(id));}
 public static void open(){play(openEvent,.48f);}
 public static void close(){play(closeEvent,.42f);}
 public static void click(){play(clickEvent,.32f);}
 public static void enable(){play(enableEvent,.42f);}
 public static void disable(){play(disableEvent,.38f);}
 private static void play(SoundEvent event,float volume){
  if(event==null||!Veyra.uiSounds)return;
  MinecraftClient c=MinecraftClient.getInstance();
  double x=c.player==null?0:c.player.getX(),y=c.player==null?0:c.player.getY(),z=c.player==null?0:c.player.getZ();
  c.getSoundManager().play(new PositionedSoundInstance(event,SoundCategory.MASTER,volume,1f,Random.create(),x,y,z));
 }
}