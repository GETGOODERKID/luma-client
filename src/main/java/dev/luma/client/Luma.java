package dev.luma.client;

import java.nio.file.*;
import java.util.Properties;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public final class Luma {
    public static final String[] NAMES = {"Fullbright", "FPS counter", "CPS", "Coordinates", "Direction", "Clock", "Speed", "Crosshair", "Hunger", "Biome", "Ping", "Session time", "Motion Blur"};
    public static final String[] DESCRIPTIONS = {"Maximum lightmap brightness", "Frames per second", "Clicks per second", "Position in the world", "Facing direction", "Local time", "Movement in blocks per second", "Minimal center reticle", "Food level", "Current biome", "Connection latency", "Time since client launch", "Frame blending for smoother motion"};
    public static final boolean[] enabled = {false, true, false, false, false, false, false, false, false, false, false, false, false};
    public static int animation = 0;
    public static float motionBlurStrength = 0.22f;
    private static final RollingClickCounter LEFT_CLICKS = new RollingClickCounter();
    private static final RollingClickCounter RIGHT_CLICKS = new RollingClickCounter();
    public static void recordClick(int button) { long now=System.nanoTime(); if(button==0) LEFT_CLICKS.add(now); else if(button==1) RIGHT_CLICKS.add(now); }
    public static int getCps(int button) { long now=System.nanoTime(); return button==0?LEFT_CLICKS.count(now):RIGHT_CLICKS.count(now); }
    private static final class RollingClickCounter {
        private static final long WINDOW=1_000_000_000L;
        private final long[] times=new long[512]; private int start,size;
        synchronized void add(long now) { prune(now); if(size==times.length){start=(start+1)%times.length;size--;} times[(start+size)%times.length]=now;size++; }
        synchronized int count(long now) { prune(now); return size; }
        private void prune(long now) { while(size>0 && now-times[start]>=WINDOW){start=(start+1)%times.length;size--;} }
    }
    // Fullbright controls apply only while the module is enabled.
    public static boolean pauseLight=true, blockLight=true, skyLight=true, hideDarkness=true, brightStatus=false;
    public static int lightLevel=15, tint=0, brightKey=GLFW.GLFW_KEY_G;
    public static int crossSize=5, crossGap=2, crossThickness=1;
    public static final boolean[] moduleBackground=new boolean[NAMES.length], moduleAccent=new boolean[NAMES.length], moduleShadow=new boolean[NAMES.length];
    private static boolean brightHeld;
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
    static {
        java.util.Arrays.fill(moduleScale, 0.2f);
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
    private static final Path FILE = Path.of("config", "luma-client.properties");
    public static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            for (int i = 0; i < enabled.length; i++) enabled[i] = Boolean.parseBoolean(p.getProperty(NAMES[i], "" + enabled[i]));
            animation = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("animation", "0"))));
            motionBlurStrength=readUnit(p,"motion.blur.strength",0.22f);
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
            hudScale=readUnit(p,"hud.scale",hudScale);
            hudX=readUnit(p,"hud.x",hudX); hudY=readUnit(p,"hud.y",hudY);
            for(int i=0;i<moduleScale.length;i++) {
                moduleScale[i]=readUnit(p,"module."+i+".scale",moduleScale[i]);
                moduleBackground[i]=Boolean.parseBoolean(p.getProperty("module."+i+".background","true"));
                moduleAccent[i]=Boolean.parseBoolean(p.getProperty("module."+i+".accent","true"));
                moduleShadow[i]=Boolean.parseBoolean(p.getProperty("module."+i+".shadow","false"));
            }
        } catch (Exception ignored) {}
    }
    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < enabled.length; i++) p.setProperty(NAMES[i], "" + enabled[i]);
        p.setProperty("animation", "" + animation);
        p.setProperty("motion.blur.strength", ""+motionBlurStrength);
        p.setProperty("bright.pause",""+pauseLight); p.setProperty("bright.block",""+blockLight);
        p.setProperty("bright.sky",""+skyLight); p.setProperty("bright.darkness",""+hideDarkness);
        p.setProperty("bright.status",""+brightStatus); p.setProperty("bright.level",""+(lightLevel/15f));
        p.setProperty("bright.tint",""+(tint/2f)); p.setProperty("bright.key.code",""+brightKey);
        p.setProperty("hud.scale",""+hudScale); p.setProperty("hud.x",""+hudX); p.setProperty("hud.y",""+hudY);
        p.setProperty("cross.size",""+((crossSize-1)/7f)); p.setProperty("cross.gap",""+(crossGap/6f));
        p.setProperty("cross.thickness",""+((crossThickness-1)/3f));
        for(int i=0;i<moduleScale.length;i++) {
            p.setProperty("module."+i+".scale",""+moduleScale[i]);
            p.setProperty("module."+i+".background",""+moduleBackground[i]);
            p.setProperty("module."+i+".accent",""+moduleAccent[i]);
            p.setProperty("module."+i+".shadow",""+moduleShadow[i]);
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (var out = Files.newOutputStream(FILE)) { p.store(out, "Luma Client"); }
        } catch (Exception ignored) {}
    }
    public static void tick(MinecraftClient c) {
        load();
        boolean down = GLFW.glfwGetKey(c.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !held && c.currentScreen == null) c.setScreen(new LumaScreen());
        held = down;
        boolean brightDown=brightKey>=32 && GLFW.glfwGetKey(c.getWindow().getHandle(),brightKey)==GLFW.GLFW_PRESS;
        if(brightDown && !brightHeld && c.currentScreen==null && c.world!=null) {
            enabled[0]=!enabled[0]; save();
        }
        brightHeld=brightDown;
    }
    public static void hud(DrawContext d) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden) return;
        var f = c.textRenderer;
        var matrices=d.getMatrices();
        matrices.pushMatrix();
        matrices.translate(8 + hudX * Math.max(0,d.getScaledWindowWidth()-180),
                           9 + hudY * Math.max(0,d.getScaledWindowHeight()-220));
        float scale=0.75f+hudScale;
        matrices.scale(scale,scale);
        int y = 0;
        if(enabled[0] && brightStatus) {
            String text="Fullbright";
            d.fill(0,0,f.getWidth(text)+13,15,0xD0232830);
            d.fill(0,0,2,15,0xFFBFC4CA);
            d.drawText(f,text,6,3,0xFFF0F5FA,false);
            y=18;
        }
        for (int i = 1; i < enabled.length; i++) if (i != 7 && i != 12 && enabled[i]) {
            String value = switch(i) {
                case 1 -> c.getCurrentFps() + " FPS";
                case 2 -> "CPS " + getCps(0) + " | " + getCps(1);
                case 3 -> String.format(java.util.Locale.ROOT, "XYZ %.0f / %.0f / %.0f", c.player.getX(), c.player.getY(), c.player.getZ());
                case 4 -> c.player.getHorizontalFacing().name();
                case 5 -> java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
                case 6 -> String.format(java.util.Locale.ROOT, "%.1f b/s", c.player.getVelocity().horizontalLength() * 20);
                case 8 -> "Food " + c.player.getHungerManager().getFoodLevel();
                case 9 -> c.world == null ? "Biome —" : c.world.getBiome(c.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("Unknown biome");
                case 10 -> {
                    var entry = c.getNetworkHandler() == null ? null : c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
                    yield entry == null ? "Ping —" : "Ping " + entry.getLatency() + " ms";
                }
                case 11 -> {
                    long seconds=(System.currentTimeMillis()-START)/1000;
                    yield String.format(java.util.Locale.ROOT, "Session %02d:%02d", seconds/60, seconds%60);
                }
                default -> "";
            };
            int w = f.getWidth(value) + 13;
            float ms=0.75f + moduleScale[i]*1.25f;
            matrices.pushMatrix(); matrices.translate(0,y); matrices.scale(ms,ms);
            if(moduleBackground[i]) d.fill(0,0,w,15,0xD0232323);
            if(moduleAccent[i]) d.fill(0,0,2,15,0xFFBFC4CA);
            d.drawText(f,value,6,3,0xFFF0F0F0,moduleShadow[i]);
            matrices.popMatrix();
            y += Math.round(18*ms);
        }
        matrices.popMatrix();
    }
    public static void crosshair(DrawContext d) {
        int x = d.getScaledWindowWidth()/2, y = d.getScaledWindowHeight()/2;
        int size=crossSize,gap=crossGap,t=crossThickness,half=t/2;
        int col=0xFFE2E2E2;
        d.fill(x-gap-size,y-half,x-gap,y-half+t,col);
        d.fill(x+gap+1,y-half,x+gap+1+size,y-half+t,col);
        d.fill(x-half,y-gap-size,x-half+t,y-gap,col);
        d.fill(x-half,y+gap+1,x-half+t,y+gap+1+size,col);
    }
}
