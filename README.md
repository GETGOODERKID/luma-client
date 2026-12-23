# Veyra Client 1.6.0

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


## Luma 1.4.0 — core update

- Added a **Luma Client** button to the Minecraft title screen, so the module browser can be opened before entering a world.
- Added instant module search across names and descriptions.
- Added an independent configurable keybind to every module. Bindings are stored in Luma's own config and do not register entries in Minecraft's Controls screen. Duplicate module bindings are cleared when a key is assigned; Right Shift remains reserved for opening Luma.
- Updated the existing UI palette to dark purple while preserving its layout and lightweight animation style.
- Reworked Armor Durability into a right-side equipment panel with the actual equipped armor icons, remaining durability as current/max, percentage, and green/yellow/red status bar.
- Improved the held-item durability readout to show remaining durability out of maximum durability.

The 3D skin preview continues to use the active local player model when a world/player is loaded. On the title screen, Luma's browser is available, but no in-world player entity exists to render yet.


## Luma 1.5.0 — visual and usability update

Build validation includes the remapped Fabric JAR; runtime testing is still required.

- Added a compact icon-only shortcut in the top-right of the title screen and root Options screen; it does not appear in Video Settings or other submenus.
- Added an Activated tab that filters the browser to enabled modules.
- Added individual module accent colors, separate OFF/ON switch colors, animated state transitions, and distinct enable/disable sounds.
- Made the local Luma player-list badge permanent; it is no longer a user-toggleable module.
- Reworked Armor Durability into a small connected four-slot strip in the bottom-right.
- Moved Keystrokes to the top-left and kept WASD plus Space while removing Shift.
- Added Light Level and Jump Counter HUD modules.


Luma 1.5.0 requires Fabric API and is built for Minecraft 1.21.11 with Java 21 or newer.


## Veyra Client 1.6.0

- Rebranded the display name to Veyra while retaining the internal mod ID for upgrade compatibility.
- Added Zoom with configurable strength and smooth transitions, plus Controls-menu keybinds.
- Added hold-to-look Freelook that keeps player rotation separate from camera rotation.
- Added saved waypoints with a keybind to save the current location and an in-game distance list.
- Changed CPS counting to use actual mouse-button press events rather than polling once per game tick.
- Added temporal frame-history motion blur with adjustable trail strength and full-resolution quality / half-resolution performance profiles. The effect is limited to the 3D world so HUD text remains sharp.
- Fixed Controls category registration for the Minecraft 1.21.11 keybinding API.

Requires Minecraft 1.21.11, Java 21+, Fabric Loader 0.18.6+, and Fabric API.
