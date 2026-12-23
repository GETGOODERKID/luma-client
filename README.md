# Luma Client 1.1.0

Fabric client mod for Minecraft Java 1.21.11, Java 21, Fabric Loader 0.18.6 or newer.

## Install
Remove earlier Luma JARs from the instance's mods folder, then add the new JAR. Press Right Shift in game to open the module browser. Select a category in the sidebar, click a card to toggle it, and use Options for individual settings. Scroll the module list as needed. The Settings tab controls HUD scale, position and UI animation. Settings are saved to config/luma-client.properties.

The custom logo is included in the Fabric mod metadata for compatible mod menus. Illustrated module cards are bundled locally.

Fullbright pauses client-world light propagation and uses a white lightmap. Server lighting remains active. Queued updates may catch up when Fullbright is disabled. Lighting and HUD mods may conflict. Check multiplayer server rules before using Fullbright.

## Build
Use JDK 21 and Gradle 9.9.3, then run gradle build. Install the remapped JAR from build/libs. Mixin selectors use production intermediary names, so test the production JAR in a Fabric instance.

The original UI artwork can be regenerated with Python and Pillow using tools/draw_assets.py.


## Veyra Client 1.2.0

The main branch includes a compact Lunar-inspired module overlay, searchable module categories, a rolling CPS counter, and an optional motion-blur module. Build with Java 21 using `gradle build`.
