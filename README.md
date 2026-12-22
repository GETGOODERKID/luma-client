# Luma Client 1.3.0

Fabric client mod for Minecraft Java 1.21.11, Java 21, Fabric Loader 0.18.6 or newer.

## Install
Remove earlier Luma JARs from the instance's mods folder, then add the new JAR. Press Right Shift in game to open the module browser. Select a category in the sidebar, click a card to toggle it, and use Options for individual settings. Scroll the module list as needed. The Settings tab controls HUD scale, position and UI animation. Settings are saved to config/luma-client.properties.

The custom logo is included in the Fabric mod metadata for compatible mod menus. Illustrated module cards are bundled locally.

Fullbright pauses client-world light propagation and uses a white lightmap. Server lighting remains active. Queued updates may catch up when Fullbright is disabled. Lighting and HUD mods may conflict. Check multiplayer server rules before using Fullbright.

## Build
Use JDK 21 and Gradle 9.9.3, then run gradle build. Install the remapped JAR from build/libs. Mixin selectors use production intermediary names, so test the production JAR in a Fabric instance.

The original UI artwork can be regenerated with Python and Pillow using tools/draw_assets.py.


## Added HUD and player modules (1.2.0)

The client now includes eight additional optional modules:

- **Keystrokes** — W/A/S/D, left Shift, and Space pressed-state display.
- **CPS Counter** — passive left/right mouse click counts over the previous second.
- **Armor Durability** — remaining durability percentages for equipped armor.
- **Potion Effects** — active effects, levels, and remaining timers.
- **Target Info** — name and health of the entity under the crosshair.
- **Held Item** — the currently held item name.
- **Item Durability** — remaining durability percentage of the held item.
- **World Info** — current dimension, in-game day, and time.

All eight are disabled by default and can be enabled separately in the Luma module browser. The modules are read-only HUD information; they do not automate player input or alter combat behavior.


## Luma 1.3.0 additions

- **3D Skin** — renders the current player skin in the menu and as an optional in-game model.
- **XP Info** — current experience level and progress percentage.
- **Inventory Counts** — cached counts for totems, ender pearls, arrows, and firework rockets.
- **Chunk Info** — current chunk coordinates.
- **Block Info** — name and coordinates of the block under the crosshair.
- **Saturation** — current food saturation value.
- **Nearby Players** — number of other players in the current world.
- **Weather** — current rain/thunder state.
- **FPS Graph** — small FPS history graph, sampled every ten client ticks.

The original monochrome module browser remains intact, with a sliding tab indicator, brief staggered card entrance, and optional low-volume UI click sounds. Movable HUD widgets are not included in this release.
