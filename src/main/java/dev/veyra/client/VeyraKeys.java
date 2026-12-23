package dev.veyra.client;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
public final class VeyraKeys {
 private VeyraKeys(){}
 private static final KeyBinding.Category CATEGORY=KeyBinding.Category.create(Identifier.of("veyra_client","veyra"));
 public static KeyBinding zoom,zoomToggle,addWaypoint;
 private static boolean registered;
 public static void register(){
  if(registered)return;registered=true;
  zoom=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.veyra_client.zoom",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_C,CATEGORY));
  zoomToggle=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.veyra_client.zoom_toggle",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,CATEGORY));
  addWaypoint=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.veyra_client.add_waypoint",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,CATEGORY));
 }
}
