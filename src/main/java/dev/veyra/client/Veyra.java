package dev.veyra.client;

import java.nio.file.*;
import java.util.Properties;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.Items;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public final class Veyra {
    public static final String[] NAMES = {"Fullbright", "FPS counter", "Coordinates", "Direction", "Clock", "Speed", "Crosshair", "Health", "Armor", "Hunger", "Biome", "Ping", "Session time", "Client badge", "Keystrokes", "CPS Counter", "Armor Durability", "Potion Timers", "Target Info", "Held Item", "Item Durability", "World Info", "Player Preview", "XP Info", "Inventory Counts", "Chunk Info", "Block Info", "Saturation", "Nearby Players", "Weather", "FPS Graph", "Light Level", "Jump Counter", "Zoom", "Freelook", "Waypoints", "Motion Blur", "Hitboxes", "3D Skin Layers"};
    public static final String[] DESCRIPTIONS = {"Maximum lightmap brightness", "Frames per second", "Position in the world", "Facing direction", "Local time", "Movement in blocks per second", "Minimal center reticle", "Current health", "Armor points", "Food level", "Current biome", "Connection latency", "Time since client launch", "Permanent Veyra badge on your nametag and player-list name", "Show pressed movement keys", "Count left and right mouse clicks per second", "Show remaining durability for equipped armor", "Show remaining time for active effects", "Show the name and health of the entity under your crosshair", "Show your currently held item", "Show remaining durability of your held item", "Show the current dimension and in-game time", "Show a live 3D preview of your player skin on the HUD", "Show XP level and progress to the next level", "Count totems, pearls, arrows and rockets in your inventory", "Show the chunk coordinates you are standing in", "Show a Jade-style block or dropped-item information panel", "Show your current food saturation", "Count other players in the current world", "Show whether it is raining or thundering", "Show a compact live FPS history graph", "Show the current block light level at your position", "Count jumps during this play session", "Zoom with configurable strength and smooth transitions", "Hold a key to look around without changing player rotation", "Save and display locations in your current world", "Camera-motion directional blur with adjustable strength and sample quality", "Thin entity bounding boxes with optional look-direction rays", "Add adjustable depth to the head, jacket, sleeves and pants of player skins"};
    public static final boolean[] enabled = {false, true, false, false, false, false, false, false, false, false, false, false, false, true, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false, false};
    public static final int HUD_PANEL_HEIGHT = 16;
    /** Compact panel width: actual label width plus the same six-pixel inset on each side. */
    public static int hudPanelWidth(String value) {
        return Math.max(24, MinecraftClient.getInstance().textRenderer.getWidth(hudFontText(value)) + 12);
    }
    private static final net.minecraft.util.Identifier HUD_SMOOTH_FONT =
            net.minecraft.util.Identifier.of("veyra_client", "hud_smooth");
    public static net.minecraft.text.Text hudFontText(String value) {
        return net.minecraft.text.Text.literal(value)
                .setStyle(net.minecraft.text.Style.EMPTY.withFont(
                        new net.minecraft.text.StyleSpriteSource.Font(HUD_SMOOTH_FONT)));
    }
    public static int animation = 0;
    // Fullbright controls apply only while the module is enabled.
    public static boolean pauseLight=true, blockLight=true, skyLight=true, hideDarkness=true, brightStatus=false;
    public static int lightLevel=15, tint=0, brightKey=GLFW.GLFW_KEY_G;
    public static int menuKey=GLFW.GLFW_KEY_RIGHT_SHIFT;
    public static int freeLookKey=GLFW.GLFW_KEY_LEFT_ALT;
    public static int crossSize=5, crossGap=2, crossThickness=1;
    public static int crosshairPreset=0, crosshairColor=0;
    public static boolean crosshairPlayerCorners=true;
    public static final boolean[] moduleBackground=new boolean[NAMES.length], moduleAccent=new boolean[NAMES.length], moduleShadow=new boolean[NAMES.length];
    public static final int[] moduleTextColors=new int[NAMES.length];
    private static final int[] HUD_TEXT_COLORS={0xFF55E7FF,0xFF55E878,0xFFFFD34E,0xFFFF6262,0xFFB77CFF,0xFFFFFFFF};
    private static final String[] HUD_TEXT_COLOR_NAMES={"Auto","Cyan","Green","Gold","Red","Purple","White"};
    public static int moduleTextColor(int module,int ping){
        if(module<0||module>=moduleTextColors.length)return 0xFFF0F0F0;
        int choice=Math.max(0,Math.min(HUD_TEXT_COLOR_NAMES.length-1,moduleTextColors[module]));
        if(choice==0)return module==11?pingColor(ping):0xFFF0F0F0;
        return HUD_TEXT_COLORS[choice-1];
    }
    public static String moduleTextColorName(int module){
        int choice=(module<0||module>=moduleTextColors.length)?0:Math.max(0,Math.min(HUD_TEXT_COLOR_NAMES.length-1,moduleTextColors[module]));
        return HUD_TEXT_COLOR_NAMES[choice];
    }
    private static boolean brightHeld, leftMouseHeld, rightMouseHeld;
    public static boolean zoomActive, freeLookActive, zoomToggleMode;
    public static float zoomFactor=4.0f, zoomSmooth=0.35f, zoomAmount, freeLookYaw, freeLookPitch;
    public static float zoomScrollStep=0.18f;
    public static int zoomEasing=2;
    public static float motionBlurStrength=0.28f;
    public static boolean motionBlurQuality=false;
    // 0 = lowest GPU cost, 100 = maximum blur sampling quality.
    public static int motionBlurPerformance=55;
    public static boolean foodSaturationOverlay=true, foodPreview=true, foodExhaustionBar=true, foodTooltips=true;
    // Optional eye ray; disabled by default so outlines remain pure hitboxes.
    public static final float[] hudElementX=new float[NAMES.length], hudElementY=new float[NAMES.length], hudElementScale=new float[NAMES.length], hudElementWidthScale=new float[NAMES.length], hudElementHeightScale=new float[NAMES.length];
    public static final boolean[] hudElementLocked=new boolean[NAMES.length];
    public static float scoreboardOffsetX=0f,scoreboardOffsetY=0f,scoreboardScale=1f,scoreboardWidthScale=1f,scoreboardHeightScale=1f;
    public static boolean scoreboardLocked=false;
    public static int scoreboardContentWidth=128,scoreboardContentHeight=150;
    public static long scoreboardLastRenderNanos;
    public static void updateScoreboardBounds(net.minecraft.scoreboard.ScoreboardObjective objective){
        if(objective==null)return;
        scoreboardLastRenderNanos=System.nanoTime();
        var renderer=MinecraftClient.getInstance().textRenderer;
        var entries=objective.getScoreboard().getScoreboardEntries(objective).stream()
            .filter(entry->!entry.hidden())
            .sorted(java.util.Comparator.comparingInt(net.minecraft.scoreboard.ScoreboardEntry::value).reversed()
                .thenComparing(net.minecraft.scoreboard.ScoreboardEntry::owner))
            .limit(15).toList();
        int titleWidth=renderer.getWidth(objective.getDisplayName()),nameWidth=0,scoreWidth=0;
        for(var entry:entries){
            var name=entry.display()!=null?entry.display():entry.name();
            nameWidth=Math.max(nameWidth,renderer.getWidth(name));
            scoreWidth=Math.max(scoreWidth,renderer.getWidth(Integer.toString(entry.value())));
        }
        scoreboardContentWidth=Math.max(32,Math.max(titleWidth,nameWidth+scoreWidth+12));
        scoreboardContentHeight=Math.max(22,(entries.size()+1)*9+12);
    }
    public static float chatOffsetX=0f,chatOffsetY=0f,chatScaleX=1f,chatScaleY=1f;
    public static boolean chatLocked=false;
    static { java.util.Arrays.fill(hudElementScale,1.0f); java.util.Arrays.fill(hudElementWidthScale,1.0f); java.util.Arrays.fill(hudElementHeightScale,1.0f); }
    // Players, hostile mobs, passive mobs, dropped items, projectiles, vehicles, armor stands, and other entities.
    public static final boolean[] hitboxTypes={true,false,false,true,true,false,false,false};
    public static float hitboxThickness=2.0f;
    private static boolean hitboxDefaultsMigrated;
    public static int hitboxColorIndex=0;
    // 0 keeps Minecraft's default block-selection outline color.
    public static int blockOutlineColorIndex=0;
    public static boolean skinLayerHead=true,skinLayerJacket=true,skinLayerLeftSleeve=true,skinLayerRightSleeve=true,skinLayerLeftPants=true,skinLayerRightPants=true;
    public static float skinLayerDepth=0.35f;
    public static boolean skinLayerQuality=false;
    private static final int[] BLOCK_OUTLINE_COLORS={0xFFFFFFFF,0xFFB77CFF,0xFF55E7FF,0xFFFF6262,0xFF55E878,0xFFFFD34E};
    private static final String[] BLOCK_OUTLINE_COLOR_NAMES={"Vanilla","White","Purple","Cyan","Red","Green","Gold"};
    public static int blockOutlineColor(){return BLOCK_OUTLINE_COLORS[Math.max(0,Math.min(BLOCK_OUTLINE_COLORS.length-1,blockOutlineColorIndex-1))];}
    public static String blockOutlineColorName(){return BLOCK_OUTLINE_COLOR_NAMES[Math.max(0,Math.min(BLOCK_OUTLINE_COLOR_NAMES.length-1,blockOutlineColorIndex))];}
    private static final int[] HITBOX_COLORS={0xFFFFFFFF,0xFF55E7FF,0xFFFF6262,0xFF55E878,0xFFFFD34E,0xFFB77CFF};
    private static final String[] HITBOX_COLOR_NAMES={"White","Cyan","Red","Green","Gold","Purple"};
    public static int hitboxColor(){return HITBOX_COLORS[Math.max(0,Math.min(5,hitboxColorIndex))];}
    public static String hitboxColorName(){return HITBOX_COLOR_NAMES[Math.max(0,Math.min(5,hitboxColorIndex))];}
    private static boolean freeLookWasActive;
    private static final java.util.List<Waypoint> WAYPOINTS=new java.util.ArrayList<>();
    private static boolean waypointsLoaded;
    public static boolean uiSounds = true;
    public static int waypointColorIndex = 0;
    private static final int[] WAYPOINT_COLORS = {0xFF55E7FF, 0xFF36A3FF, 0xFF55E878, 0xFFFFD34E, 0xFFFF6262, 0xFFB77CFF, 0xFFFFFFFF};
    public static int waypointColor() { return WAYPOINT_COLORS[Math.max(0, Math.min(WAYPOINT_COLORS.length - 1, waypointColorIndex))]; }
    public static String waypointColorName() { return new String[]{"Diamond Blue", "Sky Blue", "Green", "Gold", "Red", "Purple", "White"}[Math.max(0, Math.min(6, waypointColorIndex))]; }
    public static int pingColor(int ping) {
        if (ping < 0) return 0xFF535353;
        final int green=0xFF00E676, yellow=0xFFD6CD30, red=0xFFE53935;
        if (ping < 150) return interpolatePingColor(green, yellow, ping / 150.0f);
        return interpolatePingColor(yellow, red, Math.min(1.0f, (ping - 150) / 150.0f));
    }
    private static int interpolatePingColor(int a, int b, float t) {
        int r=Math.round(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int g=Math.round(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int bl=Math.round((a&255)*(1-t)+(b&255)*t);
        return 0xFF000000|(r<<16)|(g<<8)|bl;
    }
    private static final RollingClickCounter leftClicks = new RollingClickCounter();
    private static final RollingClickCounter rightClicks = new RollingClickCounter();
    private static int inventoryScanTicks, cachedTotems, cachedPearls, cachedArrows, cachedRockets;
    private static int fpsSampleTicks, fpsSampleIndex;
    public static int jumpCount;
    private static boolean wasGrounded;
    private static final int[] fpsSamples = new int[30];
    public static boolean pauseLighting() { return enabled[0] && pauseLight && blockLight && skyLight; }
    public static int lightCoordinates(int packed) {
        if(!enabled[0]) return packed;
        if(blockLight) packed=(packed & ~0xF0) | (lightLevel << 4);
        if(skyLight) packed=(packed & ~0xF00000) | (lightLevel << 20);
        return packed;
    }
    public static int lightColor() {
        int v=Math.round(lightLevel*255f/15f);
        int r=v,g=v,b=v;
        if(tint==1) { r=Math.round(v*0.87f); g=Math.round(v*0.94f); }
        if(tint==2) { g=Math.round(v*0.92f); b=Math.round(v*0.80f); }
        return 0xFF000000 | (r<<16) | (g<<8) | b;
    }
    public static float hudScale = 0.25f, hudX = 0f, hudY = 0f;
    public static final float[] moduleScale = new float[NAMES.length];
    public static final int[] moduleKeys = new int[NAMES.length];
    private static final boolean[] moduleKeyHeld = new boolean[NAMES.length];
    static {
        java.util.Arrays.fill(moduleScale, 0.2f);
        java.util.Arrays.fill(moduleKeys, GLFW.GLFW_KEY_UNKNOWN);
        moduleKeys[37]=GLFW.GLFW_KEY_H;
        java.util.Arrays.fill(moduleBackground,true); java.util.Arrays.fill(moduleAccent,true);
    }
    private static float readUnit(Properties p, String key, float fallback) {
        try {
            float v=Float.parseFloat(p.getProperty(key, ""+fallback));
            return Float.isFinite(v) ? Math.max(0f,Math.min(1f,v)) : fallback;
        } catch (NumberFormatException e) { return fallback; }
    }
    private static boolean held, loaded;
    private static final long START = System.currentTimeMillis();
    private static final Path FILE = Path.of("config", "veyra-client.properties");
    public static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            for (int i = 0; i < enabled.length; i++) enabled[i] = Boolean.parseBoolean(p.getProperty(NAMES[i], "" + enabled[i]));
            enabled[13] = true; // Permanent identity marker, not a toggleable module.
            enabled[7]=false; enabled[8]=false; enabled[9]=false; enabled[10]=false; enabled[19]=false; enabled[21]=false; enabled[29]=false; enabled[30]=false; enabled[32]=false;
            animation = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("animation", "0"))));
            waypointColorIndex = Math.max(0, Math.min(6, Integer.parseInt(p.getProperty("waypoint.color", "0"))));
            uiSounds = Boolean.parseBoolean(p.getProperty("ui.sounds", "true"));
            try {
                int key=Integer.parseInt(p.getProperty("menu.key.code",""+GLFW.GLFW_KEY_RIGHT_SHIFT));
                menuKey=(key==-1 || (key>=32 && key<=348))?key:GLFW.GLFW_KEY_RIGHT_SHIFT;
            } catch(NumberFormatException ignored) { menuKey=GLFW.GLFW_KEY_RIGHT_SHIFT; }
            zoomFactor=Math.max(1.25f,Math.min(30f,Float.parseFloat(p.getProperty("zoom.factor","4.0"))));
            zoomSmooth=Math.max(0f,Math.min(1f,Float.parseFloat(p.getProperty("zoom.smooth","0.35"))));
            boolean zoomModeMigrated=Boolean.parseBoolean(p.getProperty("zoom.mode.migrated","false"));
            zoomToggleMode=zoomModeMigrated && Boolean.parseBoolean(p.getProperty("zoom.toggle","false"));
            zoomEasing=Math.max(0,Math.min(2,Integer.parseInt(p.getProperty("zoom.easing","2"))));
            zoomScrollStep=Math.max(0.05f,Math.min(0.5f,Float.parseFloat(p.getProperty("zoom.scroll.step","0.18"))));
            try { int k=Integer.parseInt(p.getProperty("freelook.key.code",""+GLFW.GLFW_KEY_LEFT_ALT)); freeLookKey=(k==-1 || (k>=32 && k<=348))?k:GLFW.GLFW_KEY_LEFT_ALT; } catch(NumberFormatException ignored) { freeLookKey=GLFW.GLFW_KEY_LEFT_ALT; }
            motionBlurStrength=Math.max(0.05f,Math.min(0.85f,Float.parseFloat(p.getProperty("motionblur.strength","0.28"))));
            motionBlurQuality=Boolean.parseBoolean(p.getProperty("motionblur.quality","false"));
            motionBlurPerformance=Math.max(0,Math.min(100,Integer.parseInt(p.getProperty("motionblur.performance","55"))));
            foodSaturationOverlay=Boolean.parseBoolean(p.getProperty("food.saturation.overlay","true"));
            foodPreview=Boolean.parseBoolean(p.getProperty("food.preview","true"));
            foodExhaustionBar=Boolean.parseBoolean(p.getProperty("food.exhaustion.bar","true"));
            foodTooltips=Boolean.parseBoolean(p.getProperty("food.tooltips","true"));
            String[] hitboxKeys={"players","hostile","passive","items","projectiles","vehicles","armorstands","other"};
            for(int i=0;i<hitboxTypes.length;i++) {
                boolean enabledByDefault=i==0||i==3||i==4;
                hitboxTypes[i]=Boolean.parseBoolean(p.getProperty("hitbox."+hitboxKeys[i],Boolean.toString(enabledByDefault)));
            }
            hitboxDefaultsMigrated=Boolean.parseBoolean(p.getProperty("hitbox.defaults.migrated","false"));
            if(!hitboxDefaultsMigrated) {
                boolean legacyAllOn=true;
                for(boolean enabled:hitboxTypes) legacyAllOn&=enabled;
                if(legacyAllOn) {
                    for(int i=0;i<hitboxTypes.length;i++) hitboxTypes[i]=i==0||i==3||i==4;
                }
                hitboxDefaultsMigrated=true;
            }
            hitboxColorIndex=Math.max(0,Math.min(5,Integer.parseInt(p.getProperty("hitbox.color","0"))));
            hitboxThickness=Math.max(1.0f,Math.min(5.0f,Float.parseFloat(p.getProperty("hitbox.thickness","2.0"))));
            blockOutlineColorIndex=Math.max(0,Math.min(6,Integer.parseInt(p.getProperty("block.outline.color","0"))));
            skinLayerHead=Boolean.parseBoolean(p.getProperty("skinlayers.head","true"));
            skinLayerJacket=Boolean.parseBoolean(p.getProperty("skinlayers.jacket","true"));
            skinLayerLeftSleeve=Boolean.parseBoolean(p.getProperty("skinlayers.left_sleeve","true"));
            skinLayerRightSleeve=Boolean.parseBoolean(p.getProperty("skinlayers.right_sleeve","true"));
            skinLayerLeftPants=Boolean.parseBoolean(p.getProperty("skinlayers.left_pants","true"));
            skinLayerRightPants=Boolean.parseBoolean(p.getProperty("skinlayers.right_pants","true"));
            skinLayerDepth=Math.max(0.05f,Math.min(1f,Float.parseFloat(p.getProperty("skinlayers.depth","0.35"))));
            skinLayerQuality=Boolean.parseBoolean(p.getProperty("skinlayers.quality","false"));
            pauseLight=Boolean.parseBoolean(p.getProperty("bright.pause","true"));
            blockLight=Boolean.parseBoolean(p.getProperty("bright.block","true"));
            skyLight=Boolean.parseBoolean(p.getProperty("bright.sky","true"));
            hideDarkness=Boolean.parseBoolean(p.getProperty("bright.darkness","true"));
            brightStatus=Boolean.parseBoolean(p.getProperty("bright.status","false"));
            lightLevel= Math.max(0,Math.min(15,Math.round(readUnit(p,"bright.level",1f)*15)));
            tint=Math.round(readUnit(p,"bright.tint",0f)*2);
            try {
                int k=Integer.parseInt(p.getProperty("bright.key.code",""+GLFW.GLFW_KEY_G));
                brightKey=(k==-1 || (k>=32 && k<=348))?k:GLFW.GLFW_KEY_G;
            } catch(NumberFormatException ignored) { brightKey=GLFW.GLFW_KEY_G; }
            crossSize=1+Math.round(readUnit(p,"cross.size",4/7f)*7);
            crossGap=Math.round(readUnit(p,"cross.gap",2/6f)*6);
            crossThickness=1+Math.round(readUnit(p,"cross.thickness",0f)*3);
            crosshairPreset=Math.max(0,Math.min(5,Integer.parseInt(p.getProperty("cross.preset","0"))));
            crosshairColor=Math.max(0,Math.min(7,Integer.parseInt(p.getProperty("cross.color","0"))));
            crosshairPlayerCorners=Boolean.parseBoolean(p.getProperty("cross.player.corners","true"));
            scoreboardOffsetX=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("scoreboard.x","0"))));
            scoreboardOffsetY=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("scoreboard.y","0"))));
            scoreboardLocked=Boolean.parseBoolean(p.getProperty("scoreboard.locked","false"));
            try { scoreboardScale=Math.max(0.5f,Math.min(2.5f,Float.parseFloat(p.getProperty("scoreboard.scale","1")))); } catch(NumberFormatException ignored) { scoreboardScale=1f; }
            try { scoreboardWidthScale=Math.max(0.35f,Math.min(3f,Float.parseFloat(p.getProperty("scoreboard.width","1")))); } catch(NumberFormatException ignored) { scoreboardWidthScale=1f; }
            try { scoreboardHeightScale=Math.max(0.35f,Math.min(3f,Float.parseFloat(p.getProperty("scoreboard.height","1")))); } catch(NumberFormatException ignored) { scoreboardHeightScale=1f; }
            chatOffsetX=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("chat.x","0"))));
            chatOffsetY=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("chat.y","0"))));
            chatScaleX=Math.max(0.5f,Math.min(2.5f,Float.parseFloat(p.getProperty("chat.width","1"))));
            chatScaleY=Math.max(0.5f,Math.min(2.5f,Float.parseFloat(p.getProperty("chat.height","1"))));
            chatLocked=Boolean.parseBoolean(p.getProperty("chat.locked","false"));
            hudScale=readUnit(p,"hud.scale",hudScale);
            hudX=readUnit(p,"hud.x",hudX); hudY=readUnit(p,"hud.y",hudY);
            for(int i=0;i<moduleScale.length;i++) {
                try { int key=Integer.parseInt(p.getProperty("module."+i+".key",i==37?""+GLFW.GLFW_KEY_H:"-1")); moduleKeys[i]=(key==-1 || (key>=32 && key<=348))?key:GLFW.GLFW_KEY_UNKNOWN; } catch(NumberFormatException ignored) { moduleKeys[i]=i==37?GLFW.GLFW_KEY_H:GLFW.GLFW_KEY_UNKNOWN; }
                moduleScale[i]=readUnit(p,"module."+i+".scale",moduleScale[i]);
                try { hudElementX[i]=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("hud.element."+i+".x","0")))); } catch(NumberFormatException ignored) { hudElementX[i]=0f; }
                try { hudElementY[i]=Math.max(-1f,Math.min(1f,Float.parseFloat(p.getProperty("hud.element."+i+".y","0")))); } catch(NumberFormatException ignored) { hudElementY[i]=0f; }
                try { hudElementScale[i]=Math.max(0.5f,Math.min(2.5f,Float.parseFloat(p.getProperty("hud.element."+i+".scale","1")))); } catch(NumberFormatException ignored) { hudElementScale[i]=1f; }
                try { hudElementWidthScale[i]=Math.max(0.35f,Math.min(3f,Float.parseFloat(p.getProperty("hud.element."+i+".width","1")))); } catch(NumberFormatException ignored) { hudElementWidthScale[i]=1f; }
                try { hudElementHeightScale[i]=Math.max(0.35f,Math.min(3f,Float.parseFloat(p.getProperty("hud.element."+i+".height","1")))); } catch(NumberFormatException ignored) { hudElementHeightScale[i]=1f; }
                hudElementLocked[i]=Boolean.parseBoolean(p.getProperty("hud.element."+i+".locked","false"));
                moduleBackground[i]=Boolean.parseBoolean(p.getProperty("module."+i+".background","true"));
                moduleAccent[i]=Boolean.parseBoolean(p.getProperty("module."+i+".accent","true"));
                moduleShadow[i]=Boolean.parseBoolean(p.getProperty("module."+i+".shadow","false"));
                try { moduleTextColors[i]=Math.max(0,Math.min(HUD_TEXT_COLOR_NAMES.length-1,Integer.parseInt(p.getProperty("module."+i+".text.color","0")))); } catch(NumberFormatException ignored) { moduleTextColors[i]=0; }
            }
            moduleKeys[13]=GLFW.GLFW_KEY_UNKNOWN;
        } catch (Exception ignored) {}
    }
    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < enabled.length; i++) p.setProperty(NAMES[i], "" + enabled[i]);
        p.setProperty("waypoints.marker.migrated", "true");
        p.setProperty("animation", "" + animation);
        p.setProperty("waypoint.color", Integer.toString(waypointColorIndex));
        p.setProperty("ui.sounds", "" + uiSounds);
        p.setProperty("menu.key.code", "" + menuKey);
        p.setProperty("zoom.factor",Float.toString(zoomFactor));
        p.setProperty("zoom.smooth",Float.toString(zoomSmooth));
        p.setProperty("zoom.toggle",Boolean.toString(zoomToggleMode));
        p.setProperty("zoom.mode.migrated","true");
        p.setProperty("zoom.easing",Integer.toString(zoomEasing));
        p.setProperty("zoom.scroll.step",Float.toString(zoomScrollStep));
        p.setProperty("freelook.key.code",Integer.toString(freeLookKey));
        p.setProperty("motionblur.strength",Float.toString(motionBlurStrength));
        p.setProperty("motionblur.quality",Boolean.toString(motionBlurQuality));
        p.setProperty("motionblur.performance",Integer.toString(motionBlurPerformance));
        p.setProperty("food.saturation.overlay",Boolean.toString(foodSaturationOverlay));
        p.setProperty("food.preview",Boolean.toString(foodPreview));
        p.setProperty("food.exhaustion.bar",Boolean.toString(foodExhaustionBar));
        p.setProperty("food.tooltips",Boolean.toString(foodTooltips));
        String[] hitboxKeys={"players","hostile","passive","items","projectiles","vehicles","armorstands","other"};
        for(int i=0;i<hitboxTypes.length;i++) p.setProperty("hitbox."+hitboxKeys[i],Boolean.toString(hitboxTypes[i]));
        p.setProperty("hitbox.color",Integer.toString(hitboxColorIndex));
        p.setProperty("hitbox.thickness",Float.toString(hitboxThickness));
        p.setProperty("hitbox.defaults.migrated",Boolean.toString(hitboxDefaultsMigrated));
        p.setProperty("block.outline.color",Integer.toString(blockOutlineColorIndex));
        p.setProperty("skinlayers.head",Boolean.toString(skinLayerHead));
        p.setProperty("skinlayers.jacket",Boolean.toString(skinLayerJacket));
        p.setProperty("skinlayers.left_sleeve",Boolean.toString(skinLayerLeftSleeve));
        p.setProperty("skinlayers.right_sleeve",Boolean.toString(skinLayerRightSleeve));
        p.setProperty("skinlayers.left_pants",Boolean.toString(skinLayerLeftPants));
        p.setProperty("skinlayers.right_pants",Boolean.toString(skinLayerRightPants));
        p.setProperty("skinlayers.depth",Float.toString(skinLayerDepth));
        p.setProperty("skinlayers.quality",Boolean.toString(skinLayerQuality));
        p.setProperty("bright.pause",""+pauseLight); p.setProperty("bright.block",""+blockLight);
        p.setProperty("bright.sky",""+skyLight); p.setProperty("bright.darkness",""+hideDarkness);
        p.setProperty("bright.status",""+brightStatus); p.setProperty("bright.level",""+(lightLevel/15f));
        p.setProperty("bright.tint",""+(tint/2f)); p.setProperty("bright.key.code",""+brightKey);
        p.setProperty("scoreboard.x",Float.toString(scoreboardOffsetX));
        p.setProperty("scoreboard.y",Float.toString(scoreboardOffsetY));
        p.setProperty("scoreboard.locked",Boolean.toString(scoreboardLocked));
        p.setProperty("scoreboard.scale",Float.toString(scoreboardScale));
        p.setProperty("scoreboard.width",Float.toString(scoreboardWidthScale));
        p.setProperty("scoreboard.height",Float.toString(scoreboardHeightScale));
        p.setProperty("chat.x",Float.toString(chatOffsetX));
        p.setProperty("chat.y",Float.toString(chatOffsetY));
        p.setProperty("chat.width",Float.toString(chatScaleX));
        p.setProperty("chat.height",Float.toString(chatScaleY));
        p.setProperty("chat.locked",Boolean.toString(chatLocked));
        p.setProperty("hud.scale",""+hudScale); p.setProperty("hud.x",""+hudX); p.setProperty("hud.y",""+hudY);
        p.setProperty("cross.size",""+((crossSize-1)/7f)); p.setProperty("cross.gap",""+(crossGap/6f));
        p.setProperty("cross.thickness",""+((crossThickness-1)/3f));
        p.setProperty("cross.preset",Integer.toString(crosshairPreset));
        p.setProperty("cross.color",Integer.toString(crosshairColor));
        p.setProperty("cross.player.corners",Boolean.toString(crosshairPlayerCorners));
        for(int i=0;i<moduleScale.length;i++) {
            p.setProperty("module."+i+".key",""+(moduleKeys[i]==GLFW.GLFW_KEY_UNKNOWN?-1:moduleKeys[i]));
            p.setProperty("module."+i+".scale",""+moduleScale[i]);
            p.setProperty("hud.element."+i+".x",Float.toString(hudElementX[i]));
            p.setProperty("hud.element."+i+".y",Float.toString(hudElementY[i]));
            p.setProperty("hud.element."+i+".scale",Float.toString(hudElementScale[i]));
            p.setProperty("hud.element."+i+".width",Float.toString(hudElementWidthScale[i]));
            p.setProperty("hud.element."+i+".height",Float.toString(hudElementHeightScale[i]));
            p.setProperty("hud.element."+i+".locked",Boolean.toString(hudElementLocked[i]));
            p.setProperty("module."+i+".background",""+moduleBackground[i]);
            p.setProperty("module."+i+".accent",""+moduleAccent[i]);
            p.setProperty("module."+i+".shadow",""+moduleShadow[i]);
            p.setProperty("module."+i+".text.color",Integer.toString(moduleTextColors[i]));
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (var out = Files.newOutputStream(FILE)) { p.store(out, "Veyra Client"); }
        } catch (Exception ignored) {}
    }
    // Read the latest latency value maintained by Minecraft's active network handler.
    // Do not add another one-second client-side cache on top of Minecraft's ping updates.
    public static int pingValue(){
        MinecraftClient client=MinecraftClient.getInstance();
        var handler=client.getNetworkHandler();
        if(client.player==null || handler==null)return -1;
        var entry=handler.getPlayerListEntry(client.player.getUuid());
        return entry==null?-1:Math.max(-1,entry.getLatency());
    }

    public static void tick(MinecraftClient c) {
        load();
        boolean down = menuKey >= 32 && GLFW.glfwGetKey(c.getWindow().getHandle(), menuKey) == GLFW.GLFW_PRESS;
        if (down && !held && c.currentScreen == null && c.player != null && c.world != null) c.setScreen(new HudEditorScreen(null));
        held = down;
        updateFreeLook(c);
        if (c.player != null) {
            boolean grounded = c.player.isOnGround();
            if (wasGrounded && !grounded && c.player.getVelocity().y > 0.0) jumpCount++;
            wasGrounded = grounded;
        } else wasGrounded = false;
        boolean brightDown=brightKey>=32 && GLFW.glfwGetKey(c.getWindow().getHandle(),brightKey)==GLFW.GLFW_PRESS;
        if(brightDown && !brightHeld && c.currentScreen==null && c.world!=null) {
            enabled[0]=!enabled[0]; save();
        }
        brightHeld=brightDown;
        for(int i=0;i<moduleKeys.length;i++) {
            if(i==13) { moduleKeyHeld[i]=false; continue; }
            int key=moduleKeys[i];
            boolean keyDown=key!=GLFW.GLFW_KEY_UNKNOWN && c.player!=null && c.currentScreen==null && GLFW.glfwGetKey(c.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
            if(keyDown && !moduleKeyHeld[i]) { enabled[i]=!enabled[i]; save(); }
            moduleKeyHeld[i]=keyDown;
        }

        // Small, throttled inventory and FPS samples keep HUD rendering inexpensive.
        if (c.player != null && ++inventoryScanTicks >= 10) {
            inventoryScanTicks = 0;
            int totems=0, pearls=0, arrows=0, rockets=0;
            for (int slot=0; slot<c.player.getInventory().size(); slot++) {
                var stack=c.player.getInventory().getStack(slot);
                if (stack.isOf(Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
                else if (stack.isOf(Items.ENDER_PEARL)) pearls += stack.getCount();
                else if (stack.isOf(Items.ARROW)) arrows += stack.getCount();
                else if (stack.isOf(Items.FIREWORK_ROCKET)) rockets += stack.getCount();
            }
            cachedTotems=totems; cachedPearls=pearls; cachedArrows=arrows; cachedRockets=rockets;
        }
        if (++fpsSampleTicks >= 5) {
            fpsSampleTicks=0;
            int sample=c.getCurrentFps();
            if(fpsSampleIndex==0) java.util.Arrays.fill(fpsSamples,sample);
            fpsSamples[fpsSampleIndex++ % fpsSamples.length]=sample;
        }

        // Passive click sampling for the CPS HUD. No synthetic input is generated.
        boolean inGame = c.currentScreen == null && c.player != null;
        boolean leftDown = inGame && GLFW.glfwGetMouseButton(c.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rightDown = inGame && GLFW.glfwGetMouseButton(c.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        leftMouseHeld = leftDown;
        rightMouseHeld = rightDown;
    }

    public static void recordMouseClick(int button) {
        long now=System.nanoTime();
        if(button==0) leftClicks.record(now);
        else if(button==1) rightClicks.record(now);
    }

    /**
     * A rolling one-second click window. Unlike the old fixed timestamp scan,
     * this never counts stale clicks and does not silently cap normal CPS at 64.
     */
    private static final class RollingClickCounter {
        private static final long WINDOW_NANOS=1_000_000_000L;
        private static final int CAPACITY=256;
        private final long[] timestamps=new long[CAPACITY];
        private int head,size;

        synchronized void record(long now) {
            prune(now);
            if(size>0 && now-timestamps[(head+size-1)%CAPACITY]<8_000_000L)return;
            if(size==CAPACITY) {
                head=(head+1)%CAPACITY;
                size--;
            }
            timestamps[(head+size)%CAPACITY]=now;
            size++;
        }

        synchronized int cps(long now) {
            prune(now);
            return size;
        }

        private void prune(long now) {
            while(size>0 && now-timestamps[head]>=WINDOW_NANOS) {
                head=(head+1)%CAPACITY;
                size--;
            }
        }
    }
    public record Waypoint(String name,String dimension,int x,int y,int z) {}
    public static java.util.List<Waypoint> waypoints(){loadWaypoints();return java.util.List.copyOf(WAYPOINTS);}
    public static void addWaypoint(MinecraftClient c) {
        if(c.player==null || c.world==null)return;
        loadWaypoints();
        // Middle-click placement is tied to the block actually under the crosshair.
        if (!(c.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) return;
        addWaypointAtBlock(c, hit.getBlockPos());
    }
    public static void addWaypointAtPlayer(MinecraftClient c) {
        if(c.player==null || c.world==null)return;
        loadWaypoints();
        addWaypointAtBlock(c, c.player.getBlockPos());
    }
    private static void addWaypointAtBlock(MinecraftClient c, net.minecraft.util.math.BlockPos p) {
        String dimension=c.world.getRegistryKey().getValue().toString();

        // Adding a waypoint at an already-saved block toggles that marker off.
        for(int i=0;i<WAYPOINTS.size();i++){
            Waypoint existing=WAYPOINTS.get(i);
            if(existing.dimension().equals(dimension)
                    && existing.x()==p.getX()
                    && existing.y()==p.getY()
                    && existing.z()==p.getZ()){
                WAYPOINTS.remove(i);
                saveWaypoints();
                return;
            }
        }

        if(WAYPOINTS.size()>=32) WAYPOINTS.remove(0);
        WAYPOINTS.add(new Waypoint("Waypoint "+(WAYPOINTS.size()+1),dimension,p.getX(),p.getY(),p.getZ()));
        saveWaypoints();
    }
    public static void clearWaypoints(){WAYPOINTS.clear();saveWaypoints();}
    private static void loadWaypoints(){
        if(waypointsLoaded)return;
        waypointsLoaded=true;
        Properties p=new Properties();
        Path path=Path.of("config","veyra-waypoints.properties");
        try(var in=Files.newInputStream(path)){
            p.load(in);
            int count=Math.min(32,Integer.parseInt(p.getProperty("count","0")));
            for(int i=0;i<count;i++){
                String[] v=p.getProperty("waypoint."+i,"").split("\\|",5);
                if(v.length==5)WAYPOINTS.add(new Waypoint(v[0],v[1],Integer.parseInt(v[2]),Integer.parseInt(v[3]),Integer.parseInt(v[4])));
            }
        }catch(Exception ignored){}
    }
    private static void saveWaypoints(){
        Properties p=new Properties();
        p.setProperty("count",Integer.toString(WAYPOINTS.size()));
        for(int i=0;i<WAYPOINTS.size();i++){
            Waypoint w=WAYPOINTS.get(i);
            p.setProperty("waypoint."+i,w.name()+"|"+w.dimension()+"|"+w.x()+"|"+w.y()+"|"+w.z());
        }
        try{
            Path path=Path.of("config","veyra-waypoints.properties");
            Files.createDirectories(path.getParent());
            try(var out=Files.newOutputStream(path)){p.store(out,"Veyra Waypoints");}
        }catch(Exception ignored){}
    }
    public static void updateFreeLook(MinecraftClient c){
        boolean freeLookDown=freeLookKey>=32 && GLFW.glfwGetKey(c.getWindow().getHandle(),freeLookKey)==GLFW.GLFW_PRESS;
        freeLookActive=enabled[34] && freeLookDown && c.player!=null && c.currentScreen==null;
        if(freeLookActive && !freeLookWasActive){freeLookYaw=c.player.getYaw();freeLookPitch=c.player.getPitch();}
        freeLookWasActive=freeLookActive;
        boolean zoomPressed=VeyraKeys.zoom!=null && VeyraKeys.zoom.wasPressed();
        boolean canZoom=enabled[33] && c.player!=null && c.currentScreen==null && VeyraKeys.zoom!=null;
        if(!canZoom){
            zoomActive=false;
        }else if(zoomToggleMode){
            if(zoomPressed) zoomActive=!zoomActive;
        }else{
            zoomActive=VeyraKeys.zoom.isPressed();
        }
    }
    private static long lastZoomFrameNanos;
    public static void adjustZoomFromScroll(double amount){
        if(!zoomActive || amount==0)return;
        zoomFactor=(float)Math.max(1.25,Math.min(30.0,zoomFactor*Math.pow(1.0+zoomScrollStep,amount)));
        save();
    }
    public static void updateZoomFrame() {
        long now=System.nanoTime();
        float dt=lastZoomFrameNanos==0?0.016f:Math.min(0.05f,(now-lastZoomFrameNanos)/1_000_000_000f);
        lastZoomFrameNanos=now;
        float target=zoomActive?1f:0f;
        float raw=zoomSmooth<=0.001f?1f:1f-(float)Math.exp(-dt/zoomSmooth);
        float blend=switch(zoomEasing){case 0 -> Math.min(1f,dt/Math.max(0.001f,zoomSmooth));case 1 -> raw*raw*(3f-2f*raw);default -> raw;};
        zoomAmount+=(target-zoomAmount)*blend;
        if(Math.abs(target-zoomAmount)<0.0005f) zoomAmount=target;
    }
    public static void applyFreeLookDelta(net.minecraft.entity.Entity entity,double dx,double dy){
        MinecraftClient c=MinecraftClient.getInstance();
        if(!freeLookActive || c.player!=entity)return;
        freeLookYaw+=(float)(dx*0.15);
        freeLookPitch+=(float)(dy*0.15);
        freeLookPitch=Math.max(-90f,Math.min(90f,freeLookPitch));
    }
    public static void hud(DrawContext d) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden) return;
        var f = c.textRenderer;
        var matrices=d.getMatrices();
        matrices.pushMatrix();
        matrices.translate(8 + hudX * Math.max(0,d.getScaledWindowWidth()-180),
                           9 + (enabled[14] ? 65 : 0) + hudY * Math.max(0,d.getScaledWindowHeight()-220));
        float scale=0.75f+hudScale;
        matrices.scale(scale,scale);
        int y = 0;
        if(enabled[0] && brightStatus) {
            String text="Fullbright";
            matrices.pushMatrix();
            matrices.translate(hudElementX[0]*d.getScaledWindowWidth()/scale,hudElementY[0]*d.getScaledWindowHeight()/scale);
            matrices.scale(hudElementScale[0]*hudElementWidthScale[0],hudElementScale[0]*hudElementHeightScale[0]);
            d.fill(0,0,hudPanelWidth(text),HUD_PANEL_HEIGHT,0xD0232830);
            d.drawText(f,hudFontText(text),6,4,moduleTextColor(0,-1),false);
            matrices.popMatrix();
            y=18;
        }
        for (int i = 1; i < enabled.length; i++) if (i != 3 && i != 6 && i != 13 && i != 14 && i != 16 && i != 17 && i != 22 && i != 26 && i != 27 && i != 30 && i != 33 && i != 34 && i != 35 && i != 36 && i != 37 && i != 38 && enabled[i]) {
            String value = switch(i) {
                case 1 -> c.getCurrentFps() + " FPS";
                case 2 -> String.format(java.util.Locale.ROOT, "XYZ %.0f / %.0f / %.0f", c.player.getX(), c.player.getY(), c.player.getZ());
                case 3 -> c.player.getHorizontalFacing().name();
                case 4 -> java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"));
                case 5 -> String.format(java.util.Locale.ROOT, "%.1f b/s", c.player.getVelocity().horizontalLength() * 20);
                case 7 -> String.format(java.util.Locale.ROOT, "HP %.1f", c.player.getHealth());
                case 8 -> "Armor " + c.player.getArmor();
                case 9 -> "Food " + c.player.getHungerManager().getFoodLevel();
                case 10 -> c.world == null ? "Biome —" : c.world.getBiome(c.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("Unknown biome");
                case 11 -> {
                    int ping=pingValue();
                    yield ping<0?"Ping —":"Ping "+ping+" ms";
                }
                case 12 -> {
                    long seconds=(System.currentTimeMillis()-START)/1000;
                    yield String.format(java.util.Locale.ROOT, "Session %02d:%02d", seconds/60, seconds%60);
                }
                case 15 -> {
                    long now=System.nanoTime();
                    yield "CPS  L " + leftClicks.cps(now) + "  R " + rightClicks.cps(now);
                }
                case 16 -> {
                    StringBuilder armorLine=new StringBuilder("Armor ");
                    for (int slot=0;slot<4;slot++) {
                        if (slot>0) armorLine.append("  ");
                        var equipmentSlot=switch(slot) {
                            case 0 -> EquipmentSlot.HEAD;
                            case 1 -> EquipmentSlot.CHEST;
                            case 2 -> EquipmentSlot.LEGS;
                            default -> EquipmentSlot.FEET;
                        };
                        var stack=c.player.getEquippedStack(equipmentSlot);
                        if (stack.isEmpty()) armorLine.append("--");
                        else if (stack.isDamageable()) armorLine.append(Math.max(0,100-(stack.getDamage()*100/stack.getMaxDamage()))).append('%');
                        else armorLine.append("∞");
                    }
                    yield armorLine.toString();
                }
                case 17 -> {
                    StringBuilder effectsLine=new StringBuilder("Effects ");
                    int shown=0;
                    for (var effect : c.player.getStatusEffects()) {
                        if (shown>0) effectsLine.append("  ·  ");
                        effectsLine.append(effect.getEffectType().value().getName().getString());
                        if (effect.getAmplifier()>0) effectsLine.append(' ').append(effect.getAmplifier()+1);
                        int seconds=Math.max(0,effect.getDuration()/20);
                        effectsLine.append(' ').append(seconds/60).append(':')
                             .append(String.format(java.util.Locale.ROOT,"%02d",seconds%60));
                        if (++shown>=3) break;
                    }
                    yield shown==0 ? "Effects None" : effectsLine.toString();
                }
                case 18 -> {
                    if(c.crosshairTarget instanceof EntityHitResult hit) {
                        var target=hit.getEntity();
                        if(target instanceof LivingEntity living) {
                            yield "Target " + target.getName().getString() + "  "
                                + String.format(java.util.Locale.ROOT,"%.1f/%.1f HP",living.getHealth(),living.getMaxHealth());
                        }
                        yield "Target " + target.getName().getString();
                    }
                    yield "Target —";
                }
                case 19 -> {
                    var stack=c.player.getMainHandStack();
                    yield stack.isEmpty() ? "Held Empty" : "Held " + stack.getName().getString();
                }
                case 20 -> {
                    var stack=c.player.getMainHandStack();
                    if(!stack.isDamageable() || stack.getMaxDamage()<=0) yield "Durability —";
                    int max=stack.getMaxDamage(), remaining=Math.max(0,max-stack.getDamage());
                    int percent=Math.round(remaining*100f/max);
                    yield "Durability " + remaining + " / " + max + " (" + percent + "%)";
                }
                case 21 -> {
                    long dayTime=c.world==null?0:c.world.getTimeOfDay();
                    long clock=Math.floorMod(dayTime+6000L,24000L);
                    int hour=(int)(clock/1000L), minute=(int)((clock%1000L)*60L/1000L);
                    String dimension=c.world==null?"—":c.world.getRegistryKey().getValue().getPath();
                    yield String.format(java.util.Locale.ROOT,"%s  Day %d  %02d:%02d",dimension,dayTime/24000L+1,hour,minute);
                }
                case 23 -> String.format(java.util.Locale.ROOT,"XP %d  %d%%",c.player.experienceLevel,Math.round(c.player.experienceProgress*100f));
                case 24 -> "Items  T"+cachedTotems+"  P"+cachedPearls+"  A"+cachedArrows+"  R"+cachedRockets;
                case 25 -> {
                    var pos=c.player.getBlockPos();
                    yield "Chunk "+Math.floorDiv(pos.getX(),16)+" / "+Math.floorDiv(pos.getZ(),16);
                }
                case 26 -> {
                    if(c.world!=null && c.crosshairTarget instanceof BlockHitResult hit) {
                        var pos=hit.getBlockPos();
                        yield c.world.getBlockState(pos).getBlock().getName().getString()+"  "+pos.getX()+" "+pos.getY()+" "+pos.getZ();
                    }
                    yield "Block —";
                }
                case 27 -> String.format(java.util.Locale.ROOT,"Saturation %.1f",c.player.getHungerManager().getSaturationLevel());
                case 28 -> "Players "+(c.world==null?0:Math.max(0,c.world.getPlayers().size()-1));
                case 29 -> c.world==null?"Weather —":c.world.isThundering()?"Thunder":c.world.isRaining()?"Rain":"Clear";
                case 31 -> "Light " + (c.world==null ? "—" : c.world.getLightLevel(c.player.getBlockPos()) + "/15");
                case 32 -> "Jumps " + jumpCount;
                default -> "";
            };
            float ms=0.75f + moduleScale[i]*1.25f;
            matrices.pushMatrix();
            matrices.translate(hudElementX[i]*d.getScaledWindowWidth()/scale,
                    y+hudElementY[i]*d.getScaledWindowHeight()/scale);
            matrices.scale(ms*hudElementScale[i]*hudElementWidthScale[i],ms*hudElementScale[i]*hudElementHeightScale[i]);
            if(moduleBackground[i]) d.fill(0,0,hudPanelWidth(value),HUD_PANEL_HEIGHT,0xD0232323);
            int pingForColor=i==11?pingValue():-1;
            d.drawText(f,hudFontText(value),6,4,moduleTextColor(i,pingForColor),moduleShadow[i]);
            matrices.popMatrix();
            y += Math.round(18*ms);
        }
        matrices.popMatrix();
        if(enabled[3]) { pushHudElement(d,3,d.getScaledWindowWidth()-60,26); drawDirectionCompass(d,c); d.getMatrices().popMatrix(); }
        if(enabled[14]) { pushHudElement(d,14,10,10); drawKeystrokes(d,c); d.getMatrices().popMatrix(); }
        if(enabled[16]) { pushHudElement(d,16,d.getScaledWindowWidth()-144,d.getScaledWindowHeight()-53); drawArmorDurability(d,c); d.getMatrices().popMatrix(); }
        if(enabled[22]) {
            // InventoryScreen.drawEntity renders through Minecraft's entity GUI path,
            // not the ordinary DrawContext matrix stack. Pass it the transformed
            // screen-space rectangle directly so the editor and the rendered model
            // always use the same coordinates.
            int sw=d.getScaledWindowWidth(),sh=d.getScaledWindowHeight();
            int anchorX=sw-74,anchorY=sh-140;
            float sx=hudElementScale[22]*hudElementWidthScale[22];
            float sy=hudElementScale[22]*hudElementHeightScale[22];
            int x=Math.round(anchorX+hudElementX[22]*sw);
            int previewTop=Math.round(anchorY+hudElementY[22]*sh);
            int w=Math.max(1,Math.round(60*sx));
            int h=Math.max(1,Math.round(80*sy));
            int size=Math.max(8,Math.round(34*Math.min(sx,sy)));
            drawSkin(d,c,x,previewTop,x+w,previewTop+h,size,0,0);
        }
        if(enabled[30]) { pushHudElement(d,30,d.getScaledWindowWidth()-132,8); drawFpsGraph(d,c); d.getMatrices().popMatrix(); }
        if(enabled[17]) { pushHudElement(d,17,d.getScaledWindowWidth()-130,8); drawPotionTimers(d,c); d.getMatrices().popMatrix(); }
        if(enabled[27]) { pushHudElement(d,27,d.getScaledWindowWidth()/2-91,d.getScaledWindowHeight()-39); drawFoodHud(d,c); d.getMatrices().popMatrix(); }
        if(enabled[26]) { pushHudElement(d,26,8,8); drawBlockInfo(d,c); d.getMatrices().popMatrix(); }
    }

    /**
     * Draw a sample sidebar while editing if the server is not currently drawing one.
     * The sample uses the exact same origin and transform as HudMixin's vanilla sidebar
     * wrapper, so its selection rectangle remains aligned with the live scoreboard.
     */
    public static void drawScoreboardEditorPreview(DrawContext d){
        if(System.nanoTime()-scoreboardLastRenderNanos<200_000_000L)return;
        MinecraftClient c=MinecraftClient.getInstance();
        if(c.player==null)return;
        String title="Veyra Scoreboard";
        String[] names={"Veyra Player","Example Player","Another Player","Fourth Player"};
        String[] scores={"120","84","32","8"};
        int nameWidth=0,scoreWidth=0;
        for(int i=0;i<names.length;i++){
            nameWidth=Math.max(nameWidth,c.textRenderer.getWidth(names[i]));
            scoreWidth=Math.max(scoreWidth,c.textRenderer.getWidth(scores[i]));
        }
        scoreboardContentWidth=Math.max(c.textRenderer.getWidth(title),nameWidth+scoreWidth+12);
        scoreboardContentHeight=(names.length+1)*9+12;
        int sw=d.getScaledWindowWidth(),sh=d.getScaledWindowHeight();
        int boxWidth=scoreboardContentWidth+8;
        int x=sw-boxWidth,y=sh/2-scoreboardContentHeight/2;
        var matrices=d.getMatrices();
        matrices.pushMatrix();
        float sx=scoreboardScale*scoreboardWidthScale;
        float sy=scoreboardScale*scoreboardHeightScale;
        // Keep the sidebar's right edge anchored while scaling, using the
        // same transform as the live scoreboard mixin and editor hitbox.
        matrices.translate((1f-sx)*sw+scoreboardOffsetX*sw,(1f-sy)*sh*0.5f+scoreboardOffsetY*sh);
        matrices.scale(sx,sy);
        d.fill(x-2,y-2,x+boxWidth,y+scoreboardContentHeight,0x990E131B);
        d.fill(x-2,y-2,x+boxWidth,y-1,0xFFB77CFF);
        d.fill(x-2,y+10,x+boxWidth,y+11,0x704F5B6D);
        int titleX=x+(boxWidth-c.textRenderer.getWidth(title))/2;
        d.drawText(c.textRenderer,title,titleX,y+2,0xFFF3F6FA,false);
        for(int i=0;i<names.length;i++){
            int rowY=y+14+i*9;
            d.drawText(c.textRenderer,names[i],x+4,rowY,0xFFE5EAF2,false);
            int scoreX=x+boxWidth-4-c.textRenderer.getWidth(scores[i]);
            d.drawText(c.textRenderer,scores[i],scoreX,rowY,0xFFFF6A6A,false);
        }
        matrices.popMatrix();
    }

    /** Exact live text used by the HUD editor to size the outline around text modules. */
    public static String hudEditorText(int i) {
        MinecraftClient c=MinecraftClient.getInstance();
        if(c.player==null)return i>=0&&i<NAMES.length?NAMES[i]:"";
        return switch(i) {
            case 1 -> c.getCurrentFps()+" FPS";
            case 2 -> String.format(java.util.Locale.ROOT,"XYZ %.0f / %.0f / %.0f",c.player.getX(),c.player.getY(),c.player.getZ());
            case 4 -> java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"));
            case 5 -> String.format(java.util.Locale.ROOT,"%.1f b/s",c.player.getVelocity().horizontalLength()*20);
            case 7 -> String.format(java.util.Locale.ROOT,"HP %.1f",c.player.getHealth());
            case 8 -> "Armor "+c.player.getArmor();
            case 9 -> "Food "+c.player.getHungerManager().getFoodLevel();
            case 10 -> c.world==null?"Biome —":c.world.getBiome(c.player.getBlockPos()).getKey().map(k->k.getValue().getPath()).orElse("Unknown biome");
            case 11 -> {int ping=pingValue();yield ping<0?"Ping —":"Ping "+ping+" ms";}
            case 12 -> {long seconds=(System.currentTimeMillis()-START)/1000;yield String.format(java.util.Locale.ROOT,"Session %02d:%02d",seconds/60,seconds%60);}
            case 15 -> {long now=System.nanoTime();yield "CPS  L "+leftClicks.cps(now)+"  R "+rightClicks.cps(now);}
            case 18 -> {
                if(c.crosshairTarget instanceof EntityHitResult hit){
                    var target=hit.getEntity();
                    if(target instanceof LivingEntity living)yield "Target "+target.getName().getString()+"  "+String.format(java.util.Locale.ROOT,"%.1f/%.1f HP",living.getHealth(),living.getMaxHealth());
                    yield "Target "+target.getName().getString();
                }
                yield "Target —";
            }
            case 20 -> {
                var stack=c.player.getMainHandStack();
                if(!stack.isDamageable()||stack.getMaxDamage()<=0)yield "Durability —";
                int max=stack.getMaxDamage(),remaining=Math.max(0,max-stack.getDamage());
                yield "Durability "+remaining+" / "+max+" ("+Math.round(remaining*100f/max)+"%)";
            }
            case 23 -> String.format(java.util.Locale.ROOT,"XP %d  %d%%",c.player.experienceLevel,Math.round(c.player.experienceProgress*100f));
            case 24 -> "Items  T"+cachedTotems+"  P"+cachedPearls+"  A"+cachedArrows+"  R"+cachedRockets;
            case 25 -> {var pos=c.player.getBlockPos();yield "Chunk "+Math.floorDiv(pos.getX(),16)+" / "+Math.floorDiv(pos.getZ(),16);}
            case 28 -> "Players "+(c.world==null?0:Math.max(0,c.world.getPlayers().size()-1));
            case 29 -> c.world==null?"Weather —":c.world.isThundering()?"Thunder":c.world.isRaining()?"Rain":"Clear";
            case 31 -> "Light "+(c.world==null?"—":c.world.getLightLevel(c.player.getBlockPos())+"/15");
            case 32 -> "Jumps "+jumpCount;
            default -> i>=0&&i<NAMES.length?NAMES[i]:"";
        };
    }

    private static void pushHudElement(DrawContext d,int module,int anchorX,int anchorY){
        var m=d.getMatrices();m.pushMatrix();
        m.translate(anchorX+hudElementX[module]*d.getScaledWindowWidth(),
                anchorY+hudElementY[module]*d.getScaledWindowHeight());
        m.scale(hudElementScale[module]*hudElementWidthScale[module],hudElementScale[module]*hudElementHeightScale[module]);
        m.translate(-anchorX,-anchorY);
    }

    private static void drawBlockInfo(DrawContext d,MinecraftClient c){
        if(c.crosshairTarget==null)return;
        int x=8,y=8,w=136,h=32;
        String title=null,detail=null;
        net.minecraft.item.ItemStack icon=net.minecraft.item.ItemStack.EMPTY;
        if(c.crosshairTarget instanceof BlockHitResult hit && c.world!=null){
            var pos=hit.getBlockPos();
            var state=c.world.getBlockState(pos);
            title=state.getBlock().getName().getString();
            detail="XYZ  "+pos.getX()+"  "+pos.getY()+"  "+pos.getZ();
            icon=state.getBlock().asItem().getDefaultStack();
        }else if(c.crosshairTarget instanceof EntityHitResult hit){
            var entity=hit.getEntity();
            if(entity instanceof net.minecraft.entity.ItemEntity item){
                var stack=item.getStack();
                title=stack.getName().getString();
                detail="Dropped item  ×"+stack.getCount();
                icon=stack.copy();
            }else{
                title=entity.getName().getString();
                detail=entity instanceof LivingEntity living
                        ?String.format(java.util.Locale.ROOT,"%.1f / %.1f HP",living.getHealth(),living.getMaxHealth())
                        :"Entity";
            }
        }
        if(title==null)return;
        d.fill(x,y,x+w,y+h,0xE8141922);
        d.fill(x,y,x+1,y+h,0xFF61B5FF);
        if(!icon.isEmpty())d.drawItem(icon,x+5,y+7);
        int tx=x+(icon.isEmpty()?7:25);
        d.drawText(c.textRenderer,title,tx,y+5,0xFFF3F6FA,false);
        d.drawText(c.textRenderer,detail,tx,y+19,0xFFB8C4D4,false);
    }

    private static void drawFoodHud(DrawContext d,MinecraftClient c) {
        if(c.player==null || c.player.isSpectator() || c.player.getAbilities().creativeMode)return;
        var hunger=c.player.getHungerManager();
        int foodLevel=Math.max(0,Math.min(20,hunger.getFoodLevel()));
        float saturation=Math.max(0f,Math.min(foodLevel,hunger.getSaturationLevel()));
        int center=d.getScaledWindowWidth()/2;
        int foodY=d.getScaledWindowHeight()-39;
        int right=center+91;

        if(foodPreview){
            var held=c.player.getMainHandStack();
            FoodComponent food=held.get(DataComponentTypes.FOOD);
            if(food==null)food=c.player.getOffHandStack().get(DataComponentTypes.FOOD);
            if(food!=null && (foodLevel<20 || food.canAlwaysEat())){
                int nutrition=Math.max(0,Math.min(food.nutrition(),20-foodLevel));
                for(int point=foodLevel;point<foodLevel+nutrition;point++)
                    drawFoodPoint(d,right,foodY,point,0xA89FC9A8);
                // Saturation can still increase at a full hunger bar for foods
                // that are always edible, so use the food's full nutrition here.
                float saturationGain=food.nutrition()*food.saturation()*2.0f;
                float predictedSaturation=Math.min(Math.min(20,foodLevel+nutrition),saturation+saturationGain);
                for(int point=(int)Math.floor(saturation);point<(int)Math.ceil(predictedSaturation);point++)
                    drawFoodPoint(d,right,foodY,point,0xD9FFB52E);
            }
        }
        if(foodSaturationOverlay){
            int icons=(int)Math.ceil(saturation/2f);
            for(int icon=0;icon<icons;icon++){
                float remaining=saturation-icon*2f;
                if(remaining<=0f)continue;
                int x=right-9-icon*8;
                var sprite=net.minecraft.util.Identifier.of("minecraft",remaining>=2f?"hud/food_full":"hud/food_half");
                d.drawGuiTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,sprite,x,foodY,9,9,0xEFFFAD24);
            }
        }
        if(foodExhaustionBar){
            float exhaustion=0f;
            try { exhaustion=((dev.veyra.client.mixin.HungerManagerAccessor)hunger).veyra$getExhaustion(); }
            catch(Throwable ignored) {}
            int left=center+10,width=81;
            // Removed the grey exhaustion-bar track above the food icons.
            int fill=Math.round(width*Math.max(0f,Math.min(1f,exhaustion/4f)));
            if(fill>0)d.fill(left,foodY-4,left+fill,foodY-2,0xD9D4A66A);
        }
    }

    // Drumstick silhouette, mirrored to match the vanilla HUD's facing direction.
    private static final int[][] FOOD_ICON={
        {0,0,0,1,1,0,0,0,0},{0,0,1,1,1,1,0,0,0},{0,1,1,1,1,1,1,0,0},
        {0,1,1,1,1,1,1,1,0},{0,0,1,1,1,1,1,1,1},{0,0,0,0,1,1,1,1,1},
        {0,0,0,0,0,1,1,1,0},{0,0,0,0,0,0,1,0,0},{0,0,0,0,0,0,0,0,0}
    };
    private static void drawFoodPoint(DrawContext d,int right,int y,int point,int color){
        if(point<0||point>=20)return;
        int icon=point/2,x=right-9-icon*8;
        var sprite=net.minecraft.util.Identifier.of("minecraft",(point%2==0)?"hud/food_full":"hud/food_half");
        d.drawGuiTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,sprite,x,y,9,9,color);
    }

    private static void drawArmorDurability(DrawContext d,MinecraftClient c) {
        if(c.player==null) return;
        EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        final int cell=34, panelW=cell*4+8, panelH=45;
        int x=d.getScaledWindowWidth()-panelW-8, y=d.getScaledWindowHeight()-panelH-8;
        d.fill(x,y,x+panelW,y+panelH,0xD91A1D23);
        d.fill(x,y,x+panelW,y+1,0xFF555B66);
        for(int i=0;i<4;i++) {
            int px=x+4+i*cell;
            var stack=c.player.getEquippedStack(slots[i]);
            if(!stack.isEmpty()) d.drawItem(stack,px+8,y+2);
            String amount="—";
            int pct=-1;
            if(!stack.isEmpty()) {
                if(stack.isDamageable() && stack.getMaxDamage()>0) {
                    int max=stack.getMaxDamage();
                    int remaining=Math.max(0,max-stack.getDamage());
                    pct=Math.round(remaining*100f/max);
                    amount=pct+"%";
                } else amount="∞";
            }
            int color=moduleTextColors[16]==0?(pct<0?0xFFB8BEC8:pct>60?0xFF55D69A:pct>30?0xFFFFC95C:0xFFFF6874):moduleTextColor(16,-1);
            int tw=c.textRenderer.getWidth(amount);
            d.drawText(c.textRenderer,amount,px+(cell-tw)/2,y+22,color,true);
            d.fill(px+4,y+36,px+cell-4,y+39,0xFF3A3E46);
            if(pct>=0 && pct>0) d.fill(px+4,y+36,px+4+Math.max(1,(cell-8)*pct/100),y+39,color);
        }
    }

    private static void drawPotionTimers(DrawContext d,MinecraftClient c) {
        if(c.player==null) return;
        int right=d.getScaledWindowWidth()-8, y=8, shown=0;
        for(var effect:c.player.getStatusEffects()) {
            int ticks=effect.getDuration();
            String timer=ticks<0?"∞":String.format(java.util.Locale.ROOT,"%d:%02d",ticks/1200,(ticks/20)%60);
            int width=c.textRenderer.getWidth(timer);
            int left=right-width-8;
            int color=moduleTextColors[17]==0?(ticks>=0 && ticks<=200?0xFFFF7373:ticks>=0 && ticks<=1200?0xFFFFD166:0xFFE8EDF5):moduleTextColor(17,-1);
            d.fill(left,y,left+width+6,y+14,0xB8171A20);
            d.fill(left,y,left+2,y+14,color);
            d.drawText(c.textRenderer,timer,left+5,y+3,color,true);
            y+=17;
            if(++shown>=8) break;
        }
    }

    private static void drawKey(DrawContext d,int x,int y,int width,String label,boolean pressed) {
        int fill=pressed?0xFF667F72:0xD923252A;
        d.fill(x,y,x+width,y+18,0xFF555B64);
        d.fill(x+1,y+1,x+width-1,y+17,fill);
        d.drawText(MinecraftClient.getInstance().textRenderer,label,
            x+(width-MinecraftClient.getInstance().textRenderer.getWidth(label))/2,
            y+5,Veyra.moduleTextColors[14]==0?0xFFF2F2F2:Veyra.moduleTextColor(14,-1),false);
    }

    private static void drawKeystrokes(DrawContext d,MinecraftClient c) {
        long window=c.getWindow().getHandle();
        int x=10,y=10;
        drawKey(d,x+22,y,20,"W",GLFW.glfwGetKey(window,GLFW.GLFW_KEY_W)==GLFW.GLFW_PRESS);
        drawKey(d,x,y+20,20,"A",GLFW.glfwGetKey(window,GLFW.GLFW_KEY_A)==GLFW.GLFW_PRESS);
        drawKey(d,x+22,y+20,20,"S",GLFW.glfwGetKey(window,GLFW.GLFW_KEY_S)==GLFW.GLFW_PRESS);
        drawKey(d,x+44,y+20,20,"D",GLFW.glfwGetKey(window,GLFW.GLFW_KEY_D)==GLFW.GLFW_PRESS);
        drawKey(d,x,y+40,64,"SPACE",GLFW.glfwGetKey(window,GLFW.GLFW_KEY_SPACE)==GLFW.GLFW_PRESS);
    }

    public static void drawSkin(DrawContext d,MinecraftClient c,int x1,int y1,int x2,int y2,int size,float mouseX,float mouseY) {
        if(c.player!=null) {
            // Keep the preview synchronized with the player's live look direction.
            // InventoryScreen uses mouse offsets to rotate its render pose, so convert
            // the player's head/body yaw difference and pitch into equivalent offsets.
            float pitch = c.player.getPitch();
            float localX = (float)Math.tan(Math.toRadians(Math.max(-80f,Math.min(80f,c.player.getYaw()))/20f)) * 40f;
            float localY = (float)Math.tan(Math.toRadians(Math.max(-80f,Math.min(80f,pitch))/20f)) * 40f;
            InventoryScreen.drawEntity(d,x1,y1,x2,y2,size,0.0625f,localX,localY,c.player);
        }
    }

    private static void drawDirectionCompass(DrawContext d,MinecraftClient c){
        if(c.player==null)return;
        int cx=d.getScaledWindowWidth()-42, cy=39, radius=13;
        float yaw=c.player.getYaw();
        d.fill(cx-radius-1,cy-radius-1,cx+radius+2,cy+radius+2,0x70202732);
        for(int i=0;i<48;i++){
            double a=Math.PI*2*i/48.0;
            int px=cx+(int)Math.round(Math.sin(a)*radius);
            int py=cy-(int)Math.round(Math.cos(a)*radius);
            d.fill(px,py,px+1,py+1,0xCFE5EAF2);
        }
        String[] dirs={"N","NE","E","SE","S","SW","W","NW"};
        double[] bearings={180.0,225.0,270.0,315.0,0.0,45.0,90.0,135.0};
        for(int i=0;i<dirs.length;i++){
            double a=Math.toRadians(bearings[i]-yaw);
            int px=cx+(int)Math.round(Math.sin(a)*20.0);
            int py=cy-(int)Math.round(Math.cos(a)*20.0);
            String label=dirs[i];
            int col=moduleTextColors[3]==0?(i==0?0xFFFF7373:0xFFF1F4F8):moduleTextColor(3,-1);
            d.drawText(c.textRenderer,label,px-c.textRenderer.getWidth(label)/2,py-3,col,true);
        }
        d.fill(cx-2,cy-2,cx+2,cy+2,0xFF5FA8FF);
        int facingIndex=Math.floorMod(Math.round((180.0f-yaw)/45.0f),8);
        String[] facingNames={"North","Northeast","East","Southeast","South","Southwest","West","Northwest"};
        String facingName=facingNames[facingIndex];
        String facing=facingName;
        int labelWidth=c.textRenderer.getWidth(facing);
        d.fill(cx-labelWidth/2-3,cy+30,cx+labelWidth/2+4,cy+43,0xB0202732);
        d.drawText(c.textRenderer,facing,cx-labelWidth/2,cy+33,moduleTextColors[3]==0?0xFFEAF0F8:moduleTextColor(3,-1),false);
    }

    private static void drawFpsGraph(DrawContext d,MinecraftClient c) {
        int x=d.getScaledWindowWidth()-132, y=8, w=124, h=48;
        d.fill(x,y,x+w,y+h,0xD9181D25);
        d.fill(x,y,x+w,y+1,0xFF5688C9);
        int textColor=moduleTextColors[30]==0?0xFFE8EDF5:moduleTextColor(30,-1);
        int graphColor=moduleTextColors[30]==0?0xFF80B8F2:textColor;
        d.drawText(c.textRenderer,"FPS",x+6,y+5,textColor,false);
        d.drawText(c.textRenderer,Integer.toString(c.getCurrentFps()),x+w-30,y+5,textColor,false);
        int max=60;
        for(int value:fpsSamples)max=Math.max(max,value);
        int base=y+h-6, graphH=27, bars=30, barW=3, gap=1;
        for(int i=0;i<bars;i++) {
            int index=Math.floorMod(fpsSampleIndex-bars+i,fpsSamples.length);
            int value=fpsSamples[index];
            int barHeight=value<=0?1:Math.max(1,Math.min(graphH,Math.round(value*(float)graphH/max)));
            int bx=x+6+i*(barW+gap);
            d.fill(bx,base-barHeight,bx+barW,base,graphColor);
        }
    }

    private static final String[] CROSSHAIR_PRESETS={"Lunar","Dot","Classic","Brackets","Outlined","Compact"};
    private static final String[] CROSSHAIR_COLORS={"White","Cyan","Lime","Red","Yellow","Purple","Pink","Orange"};
    private static final int[] CROSSHAIR_COLOR_VALUES={0xFFF4F6FA,0xFF55E7FF,0xFF7CFF72,0xFFFF626D,0xFFFFD65C,0xFFB68CFF,0xFFFF80C8,0xFFFFA45C};
    public static String crosshairPresetName(){return CROSSHAIR_PRESETS[Math.max(0,Math.min(CROSSHAIR_PRESETS.length-1,crosshairPreset))];}
    public static String crosshairColorName(){return CROSSHAIR_COLORS[Math.max(0,Math.min(CROSSHAIR_COLORS.length-1,crosshairColor))];}
    private static int crosshairColorValue(){return CROSSHAIR_COLOR_VALUES[Math.max(0,Math.min(CROSSHAIR_COLOR_VALUES.length-1,crosshairColor))];}
    private static void crossRect(DrawContext d,int x1,int y1,int x2,int y2,int color){if(x2>x1&&y2>y1)d.fill(x1,y1,x2,y2,color);}
    private static void crosshairAt(DrawContext d,int x,int y,int scale){
        int col=crosshairColorValue(),size=Math.max(2,crossSize*scale),gap=crossGap*scale,t=Math.max(1,crossThickness*scale);
        int half=t/2;
        if(crosshairPreset==1){
            crossRect(d,x-scale,y-scale,x+2*scale,y+2*scale,col);
            return;
        }
        if(crosshairPreset==3){
            int arm=Math.max(3,size),outer=gap+arm,len=Math.max(3,3*scale);
            crossRect(d,x-outer,y-outer,x-outer+len,y-outer+t,col);
            crossRect(d,x-outer,y-outer,x-outer+t,y-outer+len,col);
            crossRect(d,x+outer-len,y-outer,x+outer,y-outer+t,col);
            crossRect(d,x+outer-t,y-outer,x+outer,y-outer+len,col);
            crossRect(d,x-outer,y+outer-t,x-outer+len,y+outer,col);
            crossRect(d,x-outer,y+outer-len,x-outer+t,y+outer,col);
            crossRect(d,x+outer-len,y+outer-t,x+outer,y+outer,col);
            crossRect(d,x+outer-t,y+outer-len,x+outer,y+outer,col);
            return;
        }
        int length=crosshairPreset==2?size+2*scale:crosshairPreset==5?Math.max(3,size-2*scale):size;
        if(crosshairPreset==4){
            int outline=0xE8000000,ot=t+2*scale;
            crossRect(d,x-gap-length,y-half-ot,x-gap,y-half+t+ot,outline);
            crossRect(d,x+gap+1,y-half-ot,x+gap+1+length,y-half+t+ot,outline);
            crossRect(d,x-half-ot,y-gap-length,x-half+t+ot,y-gap,outline);
            crossRect(d,x-half-ot,y+gap+1,x-half+t+ot,y+gap+1+length,outline);
        }
        crossRect(d,x-gap-length,y-half,x-gap,y-half+t,col);
        crossRect(d,x+gap+1,y-half,x+gap+1+length,y-half+t,col);
        crossRect(d,x-half,y-gap-length,x-half+t,y-gap,col);
        crossRect(d,x-half,y+gap+1,x-half+t,y+gap+1+length,col);
        if(crosshairPreset==2)crossRect(d,x-scale,y-scale,x+2*scale,y+2*scale,col);
    }
    public static void crosshairPreview(DrawContext d,int x,int y,int scale){crosshairAt(d,x,y,scale);}
    private static int crosshairOuterExtent(){
        int size=Math.max(2,crossSize);
        int gap=Math.max(0,crossGap);
        if(crosshairPreset==1) return 2;
        if(crosshairPreset==3) return gap+Math.max(3,size)+1;
        int length=crosshairPreset==2?size+2:crosshairPreset==5?Math.max(3,size-2):size;
        return gap+length+2;
    }
    private static void drawPlayerTargetCorners(DrawContext d,int x,int y){
        // The brackets track the actual configured crosshair footprint instead
        // of staying at one fixed radius for every crosshair size and preset.
        int radius=crosshairOuterExtent();
        int len=Math.max(2,Math.min(6,Math.round(radius*0.32f)));
        int thickness=Math.max(1,Math.min(3,crossThickness));
        int left=x-radius,right=x+radius,top=y-radius,bottom=y+radius;
        int color=0xFF55E7FF;
        crossRect(d,left,top,left+len,top+thickness,color);
        crossRect(d,left,top,left+thickness,top+len,color);
        crossRect(d,right-len,top,right,top+thickness,color);
        crossRect(d,right-thickness,top,right,top+len,color);
        crossRect(d,left,bottom-thickness,left+len,bottom,color);
        crossRect(d,left,bottom-len,left+thickness,bottom,color);
        crossRect(d,right-len,bottom-thickness,right,bottom,color);
        crossRect(d,right-thickness,bottom-len,right,bottom,color);
    }
    public static void crosshair(DrawContext d) {
        int x=d.getScaledWindowWidth()/2,y=d.getScaledWindowHeight()/2;
        var m=d.getMatrices();m.pushMatrix();
        m.translate(x+hudElementX[6]*d.getScaledWindowWidth(),y+hudElementY[6]*d.getScaledWindowHeight());
        m.scale(hudElementScale[6]*hudElementWidthScale[6],hudElementScale[6]*hudElementHeightScale[6]);m.translate(-x,-y);
        crosshairAt(d,x,y,1);
        MinecraftClient client=MinecraftClient.getInstance();
        if(crosshairPlayerCorners && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof PlayerEntity target && target!=client.player){
            drawPlayerTargetCorners(d,x,y);
        }
        m.popMatrix();
    }
}
