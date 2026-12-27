package dev.veyra.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Compact, three-column module browser. */
public final class VeyraScreen extends Screen {
    private static final int BACK=0xFF0B0F14, PANEL=0xFF151A23, CARD=0xFF1E2632,
        OVER=0xFF252F3B, LINE=0xFF26313D, TEXT=0xFFF2F5FA, MUTED=0xFFB4BECC,
        DIM=0xFF8B98AA, WHITE=0xFFFFFFFF, TRACK=0xFF3A4658,
        ACCENT=0xFFB66BEA, ACCENT_HOVER=0xFFD18CFF, OFF=0xFF353E4B;
    private static final String[] TABS={"All","New","HUD","Srv","Mech"};
    private static final Identifier LOGO=Identifier.of("veyra_client","icon.png");
    private static final Identifier[] ART=new Identifier[Veyra.NAMES.length];
    static { for(int i=0;i<ART.length;i++) ART[i]=Identifier.of("veyra_client","textures/gui/module_"+i+".png"); ART[37]=ART[18]; ART[38]=ART[22]; }
    private int tab,detail=-1,scroll,maxScroll,drag=-1,page=-1;
    private boolean scrollbarDragging;
    private int scrollbarTop,scrollbarHeight,scrollbarGrabOffset;
    private int x,y,w,h,cx,cy,cw,ch;
    private boolean bindKey,bindMenuKey,bindFreeLookKey,bindHitboxKey,searchFocused;
    private String search="";
    private final List<Hit> hits=new ArrayList<>();
    private final List<Slider> sliders=new ArrayList<>();
    private final float[] hover=new float[ART.length], switches=new float[ART.length];
    private long lastFrame=System.nanoTime();
    private long detailOpenedAt=System.nanoTime();
    private long categoryChangedAt=System.nanoTime();
    private long pageChangedAt=System.nanoTime();
    private boolean openingSoundPlayed;
    private final long opened=System.nanoTime();
    private float dt;
    private double scrollPos,scrollGoal;
    private record Hit(int x,int y,int w,int h,int id) {
        boolean has(double a,double b){return a>=x && a<x+w && b>=y && b<y+h;}
    }
    private record Slider(int x,int y,int w,int id) {
        boolean has(double a,double b){return a>=x-5 && a<=x+w+5 && b>=y-8 && b<=y+8;}
    }
    public VeyraScreen(){
        super(Text.literal("Veyra Client 1.9"));
        for(int i=0;i<switches.length;i++) switches[i]=Veyra.enabled[i]?1:0;
    }
    public VeyraScreen(boolean openModules){
        this();
        if(openModules) page=0;
    }
    @Override public void init(){
        super.init();
        if(!openingSoundPlayed){VeyraSounds.open();openingSoundPlayed=true;}
    }
    private void box(DrawContext d,int a,int b,int r,int bot,int radius,int color){
        if(r<=a || bot<=b)return;
        int q=Math.min(radius,Math.min((r-a)/2,(bot-b)/2));
        if(q<=0){d.fill(a,b,r,bot,color);return;}
        d.fill(a+q,b,r-q,bot,color); d.fill(a,b+q,r,bot-q,color);
        for(int j=0;j<q;j++){
            int k=q-(int)Math.sqrt(q*q-(q-j-0.5)*(q-j-0.5));
            d.fill(a+k,b+j,r-k,b+j+1,color);
            d.fill(a+k,bot-j-1,r-k,bot-j,color);
        }
    }
    private void text(DrawContext d,String s,int a,int b,int col){d.drawText(textRenderer,s,a,b,col,false);}
    private String fit(String s,int width){
        if(width<=0)return "";
        if(textRenderer.getWidth(s)<=width)return s;
        while(!s.isEmpty() && textRenderer.getWidth(s+"…")>width)s=s.substring(0,s.length()-1);
        return s.isEmpty()?"":s+"…";
    }
    private void center(DrawContext d,String s,int mid,int b,int col){text(d,s,mid-textRenderer.getWidth(s)/2,b,col);}
    private void textLarge(DrawContext d,String s,int a,int b,int col){
        var matrices=d.getMatrices();matrices.pushMatrix();matrices.translate(a,b);matrices.scale(1.12f,1.12f);
        text(d,s,0,0,col);matrices.popMatrix();
    }
    private void centerLarge(DrawContext d,String s,int mid,int b,int col){
        var matrices=d.getMatrices();matrices.pushMatrix();matrices.translate(mid,b);matrices.scale(1.12f,1.12f);
        text(d,s,-textRenderer.getWidth(s)/2,0,col);matrices.popMatrix();
    }
    private void art(DrawContext d,Identifier id,int a,int b,int aw,int ah,int tw,int th){
        d.drawTexture(RenderPipelines.GUI_TEXTURED,id,a,b,0f,0f,aw,ah,tw,th,tw,th);
    }
    private static float ease(float v,float target,float rate){return v+(target-v)*rate;}
    private static int shade(int a,int b,float t){
        int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int g=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int bl=(int)((a&255)*(1-t)+(b&255)*t);
        return 0xFF000000|r<<16|g<<8|bl;
    }
    private void layout(){
        w=Math.min(510,width-24);h=Math.min(330,height-24);
        x=(width-w)/2;y=(height-h)/2;
        cx=x+124;cy=y+66;cw=w-138;ch=Math.max(1,h-98);
    }
    private int navX(){return x+w-181;}
    private int navButtonX(int index){
        int[] widths={42,56,68};
        int result=navX();
        for(int i=0;i<index;i++)result+=widths[i]+4;
        return result;
    }
    @Override public void render(DrawContext d,int mx,int my,float delta){
        long now=System.nanoTime();
        dt=Math.min(0.05f,Math.max(0,(now-lastFrame)/1_000_000_000f));lastFrame=now;
        float speed=Veyra.animation==0?14f:Veyra.animation==1?21f:30f;
        scrollPos+=(scrollGoal-scrollPos)*(1-Math.exp(-dt*speed));scroll=(int)Math.round(scrollPos);
        layout();hits.clear();sliders.clear();
        float open=Math.min(1f,Math.max(0f,(now-opened)/340_000_000f));
        // Slight overshoot gives the panel a deliberate, weighty arrival.
        float eased=open<0.82f ? 1f-(float)Math.pow(1f-open/0.82f,3f)
            : 1f+0.035f*(float)Math.sin((open-0.82f)/0.18f*Math.PI)*(1f-open);
        // Keep the live game and HUD fully visible behind the client menu; no dim overlay.
        var matrices=d.getMatrices();matrices.pushMatrix();
        float uiScale=0.88f+0.12f*eased;
        matrices.translate(width/2f,height/2f+12f*(1f-eased));matrices.scale(uiScale,uiScale);matrices.translate(-width/2f,-height/2f);
        if(page==-1){
            int bw=96,bh=18,ba=(width-bw)/2,bb=height/2-9;

            box(d,ba,bb,ba+bw,bb+bh,2,mx>=ba&&mx<ba+bw&&my>=bb&&my<bb+bh?OVER:CARD);
            center(d,"Mods",width/2,bb+6,WHITE);
            matrices.popMatrix();
            return;
        }
        box(d,x-1,y-1,x+w+1,y+h+1,7,0xFF07090D);
        box(d,x,y,x+w,y+h,6,PANEL);
        centerLarge(d,"✦",x+21,y+9,0xFFC47DFF);
        textLarge(d,"VEYRA CLIENT",x+37,y+8,TEXT);
        text(d,"CLIENT MENU",x+38,y+21,DIM);
        String[] pages={"MODS","SETTINGS","WAYPOINTS"};
        int[] pageWidths={42,56,68};
        if(page>=0) for(int i=0;i<pages.length;i++){
            int a=navButtonX(i),b=y+7;
            boolean over=mx>=a&&mx<a+pageWidths[i]&&my>=b&&my<b+22;
            box(d,a,b,a+pageWidths[i],b+22,3,page==i?(over?ACCENT_HOVER:ACCENT):over?OVER:PANEL);
            center(d,pages[i],a+pageWidths[i]/2,b+7,page==i?WHITE:MUTED);
        }
        if(page>=0){
            int ex=x+w-253,ey=y+7;
            boolean over=mx>=ex&&mx<ex+66&&my>=ey&&my<ey+22;
            box(d,ex,ey,ex+66,ey+22,2,over?OVER:CARD);
            center(d,"EDIT HUD",ex+33,ey+7,WHITE);
        }
        d.fill(x+10,y+34,x+w-10,y+35,LINE);
        float pageT=Math.min(1f,Math.max(0f,(now-pageChangedAt)/190_000_000f));
        float pageEase=1f-(float)Math.pow(1f-pageT,3f);
        matrices.pushMatrix();
        matrices.translate(7f*(1f-pageEase),0f);
        matrices.scale(0.992f+0.008f*pageEase,0.992f+0.008f*pageEase);
        if(page==0){
            d.enableScissor(x+10,y+36,x+112,y+h-32);
            box(d,x+10,y+41,x+112,y+h-18,5,BACK);
            text(d,"CATEGORIES",x+18,y+49,DIM);
            String[] sideNames={"All","Recent","HUD","Server","Mechanics"};
            for(int i=0;i<TABS.length;i++){
                int sy=y+68+i*31; boolean over=mx>=x+15&&mx<x+107&&my>=sy&&my<sy+26;
                box(d,x+15,sy,x+107,sy+26,4,tab==i?(over?ACCENT_HOVER:ACCENT):over?OVER:BACK);
                text(d,sideNames[i],x+23,sy+8,tab==i?WHITE:MUTED);
            }
            d.disableScissor();
            int searchX=cx+cw-142,searchY=y+40;
            box(d,searchX,searchY,cx+cw,searchY+22,4,searchFocused?OVER:BACK);
            text(d,search.isEmpty()?"⌕  Search modules":search,searchX+8,searchY+7,search.isEmpty()?DIM:TEXT);
            text(d,detail>=0?"MODULE SETTINGS":"MODULES",cx,y+44,TEXT);
            if(detail<0) renderGrid(d,mx,my); else renderOptions(d,mx,my);
        }else if(page==1) renderSettings(d);
        else renderWaypoints(d);
        matrices.popMatrix();
        d.fill(x+10,y+h-30,x+w-10,y+h-29,LINE);
        if(bindMenuKey||bindKey||bindFreeLookKey||bindHitboxKey){
            text(d,"Press a key to bind · Esc cancels",x+14,y+h-19,MUTED);
        }else if(detail>=0){
            text(d,"‹  Back to modules",x+14,y+h-19,MUTED);
        }else{
            int fy=y+h-23;
            box(d,x+w-142,fy,x+w-83,fy+17,3,CARD);
            center(d,"RIGHT SHIFT",x+w-112,fy+5,MUTED);
            text(d,"CLOSE",x+w-78,fy+5,DIM);
            box(d,x+w-48,fy,x+w-26,fy+17,3,CARD);
            center(d,"ESC",x+w-37,fy+5,MUTED);
        }
        matrices.popMatrix();
    }
    private boolean included(int i){
        String name=Veyra.NAMES[i].toLowerCase(java.util.Locale.ROOT);
        if(i==13 || i==7 || i==8 || i==9 || i==10 || i==19 || i==21 || i==29 || i==30 || i==32)return false;
        if(!search.isBlank() && !name.contains(search.toLowerCase(java.util.Locale.ROOT)) && !Veyra.DESCRIPTIONS[i].toLowerCase(java.util.Locale.ROOT).contains(search.toLowerCase(java.util.Locale.ROOT)))return false;
        return switch(tab){
            case 0 -> true;
            case 1 -> i>=14 && i<=20;
            case 2 -> i<=6 || (i>=14 && i<=20) || (i>=22 && i<=32);
            case 3 -> i==11 || i==21 || i==25 || i==26 || i==29;
            case 4 -> i==3 || i==4 || i==5 || i==33 || i==34 || i==35 || i==37;
            default -> true;
        };
    }
    private boolean visible(int b,int height){return b<cy+ch && b+height>cy;}
    private void renderGrid(DrawContext d,int mx,int my){
        int cols=3,gap=7,card=(cw-gap*(cols-1))/cols,row=108;
        int count=0;for(int i=0;i<ART.length;i++)if(included(i))count++;
        maxScroll=Math.max(0,((count+cols-1)/cols)*row-gap-ch);scroll=Math.min(scroll,maxScroll);
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        int n=0;
        for(int i=0;i<ART.length;i++)if(included(i)){
            int a=cx+(n%cols)*(card+gap),baseY=cy+(n/cols)*row-scroll;
            int order=n++;
            float enter=Math.max(0f,Math.min(1f,((System.nanoTime()-categoryChangedAt)/1_000_000f-order*24f)/230f));
            float entrance=1f-(float)Math.pow(1f-enter,3f);
            int b=baseY+Math.round((1f-entrance)*13f);
            if(!visible(b,row-gap))continue;
            boolean over=mx>=a&&mx<a+card&&my>=Math.max(cy,b)&&my<Math.min(cy+ch,b+row-gap);
            float rate=1f-(float)Math.exp(-dt*18f);
            hover[i]=ease(hover[i],over?1f:0f,rate);
            switches[i]=ease(switches[i],Veyra.enabled[i]?1f:0f,1f-(float)Math.exp(-dt*15f));
            var cardMatrices=d.getMatrices();cardMatrices.pushMatrix();
            float pop=1f+hover[i]*0.018f;
            cardMatrices.translate(a+card/2f,b+(row-gap)/2f);cardMatrices.scale(pop,pop);cardMatrices.translate(-(a+card/2f),-(b+(row-gap)/2f));
            box(d,a,b,a+card,b+row-gap,5,shade(LINE,ACCENT_HOVER,hover[i]*0.35f));
            box(d,a+1,b+1,a+card-1,b+row-gap-1,4,shade(CARD,OVER,hover[i]));
            int aw=34;
            art(d,ART[i],a+(card-aw)/2,b+5,aw,29,64,56);
            centerLarge(d,fit(Veyra.NAMES[i],card-12),a+card/2,b+39,TEXT);
            box(d,a+4,b+57,a+card-4,b+79,3,shade(OVER,ACCENT,hover[i]*0.35f));
            centerLarge(d,"OPTIONS",a+card/2,b+64,0xFFF4F6FA);
            box(d,a+4,b+82,a+card-4,b+104,3,shade(OFF,ACCENT,switches[i]));
            centerLarge(d,Veyra.enabled[i]?"ENABLED":"DISABLED",a+card/2,b+89,0xFFFFFFFF);
            hits.add(new Hit(a+4,b+82,card-8,22,i));
            hits.add(new Hit(a+4,b+57,card-8,22,600+i));
            cardMatrices.popMatrix();
        }
        d.disableScissor();bar(d);
    }
    private void drawSwitch(DrawContext d,int a,int b,float on){
        box(d,a,b,a+23,b+12,6,shade(TRACK,ACCENT,on));
        int k=a+2+Math.round(10*on);
        box(d,k,b+2,k+9,b+10,4,shade(MUTED,TEXT,on));
    }
    private void bar(DrawContext d){
        if(maxScroll<=0){scrollbarHeight=0;return;}
        int total=ch+maxScroll;
        scrollbarHeight=Math.max(18,ch*ch/total);
        int travel=Math.max(1,ch-scrollbarHeight);
        scrollbarTop=cy+(int)Math.round((double)travel*scroll/maxScroll);
        box(d,cx+cw-3,cy,cx+cw,cy+ch,2,0xFF273140);
        box(d,cx+cw-4,scrollbarTop,cx+cw,scrollbarTop+scrollbarHeight,2,scrollbarDragging?WHITE:DIM);
    }
    private int optionY;
    private void heading(DrawContext d,String s){
        text(d,s,cx+6,optionY+4,DIM);optionY+=20;
    }
    private void toggleRow(DrawContext d,String title,String desc,boolean value,int id){
        int b=optionY;
        box(d,cx+3,b,cx+cw-4,b+34,5,CARD);
        textLarge(d,fit(title,cw-58),cx+10,b+4,TEXT);
        text(d,fit(desc,cw-50),cx+10,b+19,MUTED);
        drawSwitch(d,cx+cw-32,b+11,value?1:0);
        hits.add(new Hit(cx+3,b,cw-7,34,id));optionY+=39;
    }
    private void choiceRow(DrawContext d,String title,String value,int id){
        int b=optionY;
        box(d,cx+3,b,cx+cw-4,b+29,5,CARD);
        textLarge(d,fit(title,cw-100),cx+10,b+8,TEXT);
        textLarge(d,value,cx+cw-12-Math.round(textRenderer.getWidth(value)*1.12f),b+8,MUTED);
        hits.add(new Hit(cx+3,b,cw-7,29,id));optionY+=34;
    }
    private void slider(DrawContext d,String title,String value,float unit,int id){
        int b=optionY, a=cx+12, sw=Math.max(20,cw-24), sy=b+23;
        box(d,cx+3,b,cx+cw-4,b+35,5,CARD);
        textLarge(d,title,a,b+4,TEXT);
        textLarge(d,value,a+sw-Math.round(textRenderer.getWidth(value)*1.12f),b+4,MUTED);
        box(d,a,sy,a+sw,sy+3,2,TRACK);
        int k=a+Math.round(unit*sw);
        box(d,a,sy,Math.max(a+2,k),sy+3,2,ACCENT);
        box(d,k-4,sy-3,k+5,sy+6,4,WHITE);
        sliders.add(new Slider(a,sy+1,sw,id));optionY+=40;
    }
    private String keyName(){
        return keyName(Veyra.brightKey);
    }
    private String keyName(int key){
        if(key<0)return "Unbound";
        if(key==GLFW.GLFW_KEY_RIGHT_SHIFT)return "Right Shift";
        if(key==GLFW.GLFW_KEY_LEFT_SHIFT)return "Left Shift";
        if(key==GLFW.GLFW_KEY_RIGHT_CONTROL)return "Right Ctrl";
        if(key==GLFW.GLFW_KEY_LEFT_CONTROL)return "Left Ctrl";
        if(key==GLFW.GLFW_KEY_RIGHT_ALT)return "Right Alt";
        if(key==GLFW.GLFW_KEY_LEFT_ALT)return "Left Alt";
        String name=GLFW.glfwGetKeyName(key,0);
        return name==null?"Key "+key:name.toUpperCase(java.util.Locale.ROOT);
    }
    private void drawInfoSidebar(DrawContext d,String heading,String[] rows){
        // Keep the sidebar strictly above the footer separator.
        int sidebarBottom=y+h-32;
        d.enableScissor(x+10,y+36,x+112,sidebarBottom);
        box(d,x+10,y+41,x+112,sidebarBottom,5,BACK);
        text(d,heading,x+18,y+49,DIM);
        int yy=y+70;
        for(String row:rows){
            box(d,x+15,yy,x+107,yy+31,4,CARD);
            text(d,fit(row,80),x+22,yy+11,TEXT);
            yy+=36;
        }
        d.disableScissor();
    }
    private void renderSettings(DrawContext d){
        drawInfoSidebar(d,"SETTINGS",new String[]{
            "Menu: "+keyName(Veyra.menuKey),
            "Sounds: "+(Veyra.uiSounds?"On":"Off"),
            "Motion: "+new String[]{"Low","Medium","High"}[Veyra.animation],
            "HUD: "+Math.round((0.75f+Veyra.hudScale)*100)+"%"
        });
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        optionY=cy+3-scroll;
        heading(d,"Interface");
        choiceRow(d,"Open menu key",bindMenuKey?"Press a key…":keyName(Veyra.menuKey),803);
        toggleRow(d,"UI sounds","Play menu and module feedback sounds",Veyra.uiSounds,802);
        choiceRow(d,"Animation speed",new String[]{"Low","Medium","High"}[Veyra.animation],900);
        heading(d,"HUD");
        slider(d,"HUD scale",String.format(java.util.Locale.ROOT,"%.2fx",0.75f+Veyra.hudScale),Veyra.hudScale,0);
        slider(d,"Horizontal position",Math.round(Veyra.hudX*100)+"%",Veyra.hudX,1);
        slider(d,"Vertical position",Math.round(Veyra.hudY*100)+"%",Veyra.hudY,2);
        d.disableScissor();
        finishOptionsScroll(d);
    }
    private void renderWaypoints(DrawContext d){
        var client=net.minecraft.client.MinecraftClient.getInstance();
        String dimension=client.world==null?"Not in a world":client.world.getRegistryKey().getValue().getPath();
        String coordinates=client.player==null?"XYZ: —":String.format(java.util.Locale.ROOT,"XYZ: %.0f %.0f %.0f",client.player.getX(),client.player.getY(),client.player.getZ());
        drawInfoSidebar(d,"CURRENT WORLD",new String[]{
            fit(dimension,80),
            coordinates,
            "Saved: "+Veyra.waypoints().size()+"/32"
        });
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        optionY=cy+6-scroll;
        heading(d,"Saved waypoints");
        List<Veyra.Waypoint> points=Veyra.waypoints();
        if(points.isEmpty()){
            text(d,"No saved waypoints yet.",cx+8,optionY+5,MUTED);
            optionY+=24;
        }else for(Veyra.Waypoint wp:points){
            box(d,cx+3,optionY,cx+cw-4,optionY+30,5,CARD);
            text(d,fit(wp.name()+" · "+wp.x()+" "+wp.y()+" "+wp.z(),cw-20),cx+10,optionY+10,TEXT);
            optionY+=35;
        }
        toggleRow(d,"In-world markers","Show saved locations in the world",Veyra.enabled[35],805);
        choiceRow(d,"Marker color",Veyra.waypointColorName(),806);
        choiceRow(d,"Add current location","Save waypoint",800);
        choiceRow(d,"Clear all waypoints","",801);
        d.disableScissor();
        finishOptionsScroll(d);
    }
    private void finishOptionsScroll(DrawContext d){
        maxScroll=Math.max(0,optionY+scroll-cy-ch+5);scroll=Math.min(scroll,maxScroll);
        bar(d);
    }
    private void renderOptions(DrawContext d,int mx,int my){
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        boolean detailTransition=detail>=0;
        if(detailTransition){
            float t=Math.min(1f,Math.max(0f,(System.nanoTime()-detailOpenedAt)/260_000_000f));
            float eased=1f-(float)Math.pow(1f-t,3);
            var m=d.getMatrices();m.pushMatrix();
            m.translate((1f-eased)*18f,(1f-eased)*5f);
            float scale=0.965f+0.035f*eased;
            m.scale(scale,scale);
        }
        optionY=cy+3-scroll;
        if(detail>=0){
            choiceRow(d,"‹  Back to modules",Veyra.NAMES[detail],700);
            int b=optionY;
            art(d,ART[detail],cx+5,b,42,37,64,56);
            text(d,Veyra.NAMES[detail],cx+54,b+5,TEXT);
            text(d,fit(Veyra.DESCRIPTIONS[detail],cw-60),cx+54,b+19,MUTED);
            optionY+=43;
            toggleRow(d,"Enabled","Module visibility",Veyra.enabled[detail],710);
            if(detail>=0 && detail<=32 && detail!=13 && detail!=22 && detail!=27)
                choiceRow(d,"Text color",Veyra.moduleTextColorName(detail),960);
            if(detail==0){
                heading(d,"Fullbright settings");
                toggleRow(d,"Pause light updates","Requires both light channels",Veyra.pauseLight,200);
                toggleRow(d,"Force block light","Override block brightness",Veyra.blockLight,201);
                toggleRow(d,"Force sky light","Override sunlight brightness",Veyra.skyLight,202);
                slider(d,"Light level",""+Veyra.lightLevel,Veyra.lightLevel/15f,10);
                choiceRow(d,"Lightmap tint",new String[]{"Neutral","Cool","Warm"}[Veyra.tint],205);
                toggleRow(d,"Suppress darkness","Ignore lightmap darkness effect",Veyra.hideDarkness,203);
                toggleRow(d,"Status indicator","Show Fullbright on HUD",Veyra.brightStatus,204);
                choiceRow(d,"Toggle key",bindKey?"Press a key…":keyName(),206);
            } else if(detail==27){
                heading(d,"AppleSkin-style food HUD");
                toggleRow(d,"Saturation overlay","Show stored saturation over the hunger bar",Veyra.foodSaturationOverlay,971);
                toggleRow(d,"Food preview","Preview hunger and saturation from held food",Veyra.foodPreview,972);
                toggleRow(d,"Exhaustion meter","Show progress toward the next exhaustion tick",Veyra.foodExhaustionBar,973);
                toggleRow(d,"Food tooltips","Show nutrition and saturation on food items",Veyra.foodTooltips,974);
            } else if(detail==38){
                heading(d,"3D Skin Layers");
                toggleRow(d,"Quality mode","Per-pixel voxel geometry; turn off for the faster performance mode",Veyra.skinLayerQuality,989);
                toggleRow(d,"Head / hat","Give the outer head layer extra depth",Veyra.skinLayerHead,990);
                toggleRow(d,"Jacket","Give the jacket layer extra depth",Veyra.skinLayerJacket,991);
                toggleRow(d,"Left sleeve","Give the left sleeve extra depth",Veyra.skinLayerLeftSleeve,992);
                toggleRow(d,"Right sleeve","Give the right sleeve extra depth",Veyra.skinLayerRightSleeve,993);
                toggleRow(d,"Left pants","Give the left pants layer extra depth",Veyra.skinLayerLeftPants,994);
                toggleRow(d,"Right pants","Give the right pants layer extra depth",Veyra.skinLayerRightPants,995);
                slider(d,"Layer depth",String.format(java.util.Locale.ROOT,"%.2f",Veyra.skinLayerDepth), (Veyra.skinLayerDepth-0.05f)/0.95f,43);
                choiceRow(d,"Apply changes","Rebuild player models",979);
                text(d,"Apply after changing depth or individual layers. This adjusts the thickness of each selected outer skin part.",cx+8,optionY+4,MUTED);
                optionY+=28;
            } else if(detail==37){
                heading(d,"Entity categories");
                String[] hitboxLabels={"Players","Hostile mobs","Passive mobs","Dropped items","Projectiles","Vehicles / boats","Armor stands","Other entities"};
                String[] hitboxDescriptions={"Player hitboxes only","Zombies, skeletons and other hostile mobs","Animals and other passive mobs","Dropped item entities","Arrows, tridents and other projectiles","Boats and minecarts","Armor stand hitboxes","Entities not covered above"};
                for(int i=0;i<hitboxLabels.length;i++) toggleRow(d,hitboxLabels[i],hitboxDescriptions[i],Veyra.hitboxTypes[i],980+i);
                heading(d,"Appearance");
                choiceRow(d,"Toggle key",bindHitboxKey?"Press a key…":keyName(Veyra.moduleKeys[37]),976);
                choiceRow(d,"Entity outline color",Veyra.hitboxColorName(),977);
                slider(d,"Outline thickness",String.format(java.util.Locale.ROOT,"%.1f px",Veyra.hitboxThickness),(Veyra.hitboxThickness-1f)/4f,44);
                choiceRow(d,"Block outline color",Veyra.blockOutlineColorName(),978);
                text(d,"Only selected categories are drawn. Entity lists refresh every 4 ticks to reduce overhead.",cx+8,optionY+4,MUTED);
                optionY+=24;
            } else if(detail==36){
                heading(d,"Motion Blur");
                slider(d,"Blur strength",String.format(java.util.Locale.ROOT,"%.2f",Veyra.motionBlurStrength),(Veyra.motionBlurStrength-0.05f)/0.8f,37);
                String blurPreset = Veyra.motionBlurPerformance <= 20 ? "Performance"
                    : Veyra.motionBlurPerformance <= 55 ? "Balanced"
                    : Veyra.motionBlurPerformance <= 80 ? "Quality"
                    : Veyra.motionBlurPerformance >= 100 ? "Maximum" : "Custom";
                choiceRow(d,"Performance preset",blurPreset,951);
                slider(d,"Performance / quality",Veyra.motionBlurPerformance+"%",Veyra.motionBlurPerformance/100f,42);
                text(d,"Higher values use more samples for smoother blur, at a higher GPU cost.",cx+8,optionY+3,MUTED);
                optionY+=22;
            } else if(detail==11){
                heading(d,"Ping display");
                int ping=Veyra.pingValue();
                String status=ping<0?"Waiting for server latency…":"Current ping: "+ping+" ms";
                box(d,cx+3,optionY,cx+cw-4,optionY+32,5,CARD);
                textLarge(d,status,cx+10,optionY+9,ping<0?MUTED:TEXT);
                optionY+=39;
                text(d,"Uses the latest latency sample received from the server, without an extra one-second HUD cache.",cx+8,optionY+3,MUTED);
                optionY+=34;
            } else if(detail==6){
                heading(d,"Crosshair presets");
                int previewY=optionY;
                box(d,cx+3,previewY,cx+cw-4,previewY+48,5,CARD);
                text(d,"LIVE PREVIEW",cx+10,previewY+19,MUTED);
                Veyra.crosshairPreview(d,cx+cw-28,previewY+24,2);
                optionY+=54;
                choiceRow(d,"Preset",Veyra.crosshairPresetName(),60);
                choiceRow(d,"Color",Veyra.crosshairColorName(),61);
                toggleRow(d,"Player target corners","Show corner marks over players",Veyra.crosshairPlayerCorners,62);
                heading(d,"Custom sizing");
                slider(d,"Arm length",""+Veyra.crossSize,(Veyra.crossSize-1)/7f,11);
                slider(d,"Center gap",""+Veyra.crossGap,Veyra.crossGap/6f,12);
                slider(d,"Thickness",""+Veyra.crossThickness,(Veyra.crossThickness-1)/3f,13);
            } else if(detail==17){
                heading(d,"Potion timer display");
                text(d,"Shows remaining time beside vanilla effect icons.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==16){
                heading(d,"Armor durability display");
                text(d,"Shows equipped armor condition and durability bars.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==33){
                heading(d,"Zoom settings");
                slider(d,"Zoom strength",String.format(java.util.Locale.ROOT,"%.1fx",Veyra.zoomFactor),(Veyra.zoomFactor-1.25f)/28.75f,33);
                slider(d,"Scroll step",String.format(java.util.Locale.ROOT,"%.0f%%",Veyra.zoomScrollStep*100f), (Veyra.zoomScrollStep-0.05f)/0.45f,41);
                slider(d,"Smooth transition",String.format(java.util.Locale.ROOT,"%.2fs",Veyra.zoomSmooth),Veyra.zoomSmooth,34);
                toggleRow(d,"Toggle mode","Press Zoom to switch it on or off; off uses hold-to-zoom",Veyra.zoomToggleMode,935);
                choiceRow(d,"Transition curve",new String[]{"Linear","Smooth","Exponential"}[Veyra.zoomEasing],950);
            } else if(detail==34){
                heading(d,"Freelook controls");
                choiceRow(d,"Freelook bind",bindFreeLookKey?"Press a key…":keyName(Veyra.freeLookKey),804);
                text(d,"Hold this key to look around without turning your player.",cx+8,optionY+4,MUTED);
                optionY+=20;
            } else if(detail==35){
                heading(d,"Saved waypoints");
                choiceRow(d,"Marker color",Veyra.waypointColorName(),806);
                choiceRow(d,"Add current location","Use middle mouse button in-game",800);
                for(var wp:Veyra.waypoints()){text(d,fit(wp.name()+" · "+wp.x()+" "+wp.y()+" "+wp.z(),cw-20),cx+8,optionY+4,TEXT);optionY+=17;}
                choiceRow(d,"Clear all waypoints","",801);
            } else {
                heading(d,"HUD appearance");
                slider(d,"Module scale",String.format(java.util.Locale.ROOT,"%.2fx",0.75f+Veyra.moduleScale[detail]*1.25f),Veyra.moduleScale[detail],100+detail);
                toggleRow(d,"Background","Draw a dark panel",Veyra.moduleBackground[detail],300+detail);
                toggleRow(d,"Text shadow","Add a text shadow",Veyra.moduleShadow[detail],500+detail);
            }
        } else {
            heading(d,"HUD settings");
            slider(d,"HUD scale",String.format(java.util.Locale.ROOT,"%.2fx",0.75f+Veyra.hudScale),Veyra.hudScale,0);
            slider(d,"Horizontal position",Math.round(Veyra.hudX*100)+"%",Veyra.hudX,1);
            slider(d,"Vertical position",Math.round(Veyra.hudY*100)+"%",Veyra.hudY,2);
            heading(d,"Interface");
            slider(d,"Animation speed",new String[]{"Low","Medium","High"}[Veyra.animation],Veyra.animation/2f,3);
        }
        if(detailTransition)d.getMatrices().popMatrix();
        d.disableScissor();
        finishOptionsScroll(d);
    }
    private void setSlider(int id,float v){
        v=Math.max(0,Math.min(1,v));
        switch(id){
            case 0 -> Veyra.hudScale=v;
            case 1 -> Veyra.hudX=v;
            case 2 -> Veyra.hudY=v;
            case 3 -> Veyra.animation=Math.round(v*2);
            case 10 -> Veyra.lightLevel=Math.round(v*15);
            case 11 -> Veyra.crossSize=1+Math.round(v*7);
            case 12 -> Veyra.crossGap=Math.round(v*6);
            case 13 -> Veyra.crossThickness=1+Math.round(v*3);
            case 37 -> Veyra.motionBlurStrength=0.05f+v*0.8f;
            case 42 -> Veyra.motionBlurPerformance=Math.round(v*100f);
            case 43 -> Veyra.skinLayerDepth=0.05f+v*0.95f;
            case 44 -> Veyra.hitboxThickness=1.0f+v*4.0f;
            case 33 -> Veyra.zoomFactor=1.25f+v*28.75f;
            case 41 -> Veyra.zoomScrollStep=0.05f+v*0.45f;
            case 34 -> Veyra.zoomSmooth=v;
            default -> {if(id>=100 && id<100+ART.length)Veyra.moduleScale[id-100]=v;}
        }
    }
    private void action(int id){
        if(id>=600 && id<600+ART.length){detail=id-600;detailOpenedAt=System.nanoTime();scroll=0;scrollPos=scrollGoal=0;VeyraSounds.click();return;}
        if(id>=500 && id<500+ART.length){int i=id-500;Veyra.moduleShadow[i]=!Veyra.moduleShadow[i];}
        else if(id>=400 && id<400+ART.length){int i=id-400;Veyra.moduleAccent[i]=!Veyra.moduleAccent[i];}
        else if(id>=300 && id<300+ART.length){int i=id-300;Veyra.moduleBackground[i]=!Veyra.moduleBackground[i];}
        else switch(id){
            case 200 -> Veyra.pauseLight=!Veyra.pauseLight;
            case 201 -> Veyra.blockLight=!Veyra.blockLight;
            case 202 -> Veyra.skyLight=!Veyra.skyLight;
            case 203 -> Veyra.hideDarkness=!Veyra.hideDarkness;
            case 204 -> Veyra.brightStatus=!Veyra.brightStatus;
            case 205 -> Veyra.tint=(Veyra.tint+1)%3;
            case 206 -> {bindKey=true;return;}
            case 900 -> Veyra.animation=(Veyra.animation+1)%3;
            case 60 -> Veyra.crosshairPreset=(Veyra.crosshairPreset+1)%6;
            case 61 -> Veyra.crosshairColor=(Veyra.crosshairColor+1)%8;
            case 62 -> Veyra.crosshairPlayerCorners=!Veyra.crosshairPlayerCorners;
            case 935 -> {Veyra.zoomToggleMode=!Veyra.zoomToggleMode;Veyra.zoomActive=false;VeyraSounds.select();}
            case 950 -> Veyra.zoomEasing=(Veyra.zoomEasing+1)%3;
            case 800 -> Veyra.addWaypointAtPlayer(net.minecraft.client.MinecraftClient.getInstance());
            case 801 -> Veyra.clearWaypoints();
            case 805 -> {Veyra.enabled[35]=!Veyra.enabled[35];if(Veyra.enabled[35])VeyraSounds.enable();else VeyraSounds.disable();}
            case 806 -> Veyra.waypointColorIndex=(Veyra.waypointColorIndex+1)%7;
            case 802 -> Veyra.uiSounds=!Veyra.uiSounds;
            case 803 -> {bindMenuKey=true;return;}
            case 804 -> {bindFreeLookKey=true;return;}
            // Waypoint clearing is handled by the dedicated action above.
            case 39 -> Veyra.motionBlurQuality=!Veyra.motionBlurQuality;
            case 951 -> Veyra.motionBlurPerformance = Veyra.motionBlurPerformance <= 20 ? 55
                : Veyra.motionBlurPerformance <= 55 ? 80
                : Veyra.motionBlurPerformance <= 80 ? 100 : 20;
            case 960 -> {if(detail>=0 && detail<Veyra.moduleTextColors.length)Veyra.moduleTextColors[detail]=(Veyra.moduleTextColors[detail]+1)%7;}
            case 971 -> Veyra.foodSaturationOverlay=!Veyra.foodSaturationOverlay;
            case 972 -> Veyra.foodPreview=!Veyra.foodPreview;
            case 973 -> Veyra.foodExhaustionBar=!Veyra.foodExhaustionBar;
            case 974 -> Veyra.foodTooltips=!Veyra.foodTooltips;
            case 976 -> {bindHitboxKey=true;return;}
            case 977 -> Veyra.hitboxColorIndex=(Veyra.hitboxColorIndex+1)%6;
            case 978 -> Veyra.blockOutlineColorIndex=(Veyra.blockOutlineColorIndex+1)%7;
            case 979 -> net.minecraft.client.MinecraftClient.getInstance().reloadResources();
            case 990 -> Veyra.skinLayerHead=!Veyra.skinLayerHead;
            case 991 -> Veyra.skinLayerJacket=!Veyra.skinLayerJacket;
            case 992 -> Veyra.skinLayerLeftSleeve=!Veyra.skinLayerLeftSleeve;
            case 993 -> Veyra.skinLayerRightSleeve=!Veyra.skinLayerRightSleeve;
            case 994 -> Veyra.skinLayerLeftPants=!Veyra.skinLayerLeftPants;
            case 995 -> Veyra.skinLayerRightPants=!Veyra.skinLayerRightPants;
             case 989 -> Veyra.skinLayerQuality=!Veyra.skinLayerQuality;
            case 980,981,982,983,984,985,986,987 -> Veyra.hitboxTypes[id-980]=!Veyra.hitboxTypes[id-980];
            case 700 -> {detail=-1;detailOpenedAt=System.nanoTime();scroll=0;scrollPos=scrollGoal=0;return;}
            case 710 -> {Veyra.enabled[detail]=!Veyra.enabled[detail];if(Veyra.enabled[detail])VeyraSounds.enable();else VeyraSounds.disable();}
            default -> {if(id>=0 && id<ART.length){Veyra.enabled[id]=!Veyra.enabled[id];if(Veyra.enabled[id])VeyraSounds.enable();else VeyraSounds.disable();}else VeyraSounds.click();}
        }
        Veyra.save();
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double a=click.x(),b=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        if(page==-1){
            int bw=190,bh=20,ba=(width-bw)/2,bb=height/2-10;
            if(a>=ba&&a<ba+bw&&b>=bb&&b<bb+bh){page=0;pageChangedAt=System.nanoTime();categoryChangedAt=pageChangedAt;VeyraSounds.navigate();return true;}
        }
        if(page>=0 && a>=x+w-253 && a<x+w-187 && b>=y+7 && b<y+29){
            net.minecraft.client.MinecraftClient.getInstance().setScreen(new HudEditorScreen(this));return true;
        }
        if(page>=0 && b>=y+7&&b<y+29){
            int[] widths={42,56,68};
            for(int i=0;i<widths.length;i++)if(a>=navButtonX(i)&&a<navButtonX(i)+widths[i]){
                page=i;pageChangedAt=System.nanoTime();categoryChangedAt=pageChangedAt;detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;bindMenuKey=false;bindFreeLookKey=false;bindHitboxKey=false;searchFocused=false;
                VeyraSounds.navigate();return true;
            }
        }
        if(page==0&&a>=x+15&&a<x+107&&b>=y+68&&b<y+68+TABS.length*31){
            tab=Math.max(0,Math.min(TABS.length-1,(int)((b-(y+68))/31)));categoryChangedAt=System.nanoTime();detail=-1;scroll=0;scrollPos=scrollGoal=0;searchFocused=false;VeyraSounds.select();return true;
        }
        if(page==0&&b>=y+40&&b<y+62&&a>=cx+cw-142&&a<=cx+cw){searchFocused=true;return true;}
        if(searchFocused){searchFocused=false;}
        if(detail>=0 && b>=y+h-28 && b<y+h && a>=x+10 && a<x+w-40){detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;return true;}
        if(b>=cy && b<cy+ch){
            if(maxScroll>0 && a>=cx+cw-8 && a<=cx+cw+2){
                scrollbarDragging=true;
                scrollbarGrabOffset=(int)b>=scrollbarTop && (int)b<scrollbarTop+scrollbarHeight?(int)b-scrollbarTop:scrollbarHeight/2;
                updateScrollbarDrag(b);
                return true;
            }
            for(Slider s:sliders)if(s.has(a,b)){
                drag=s.id;setSlider(drag,(float)((a-s.x)/s.w));Veyra.save();return true;
            }
            // Options buttons take priority over their containing cards.
            for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(hit.has(a,b)){action(hit.id);return true;}}
        }
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(scrollbarDragging){updateScrollbarDrag(click.y());return true;}
        if(drag>=0){for(Slider s:sliders)if(s.id==drag){setSlider(drag,(float)((click.x()-s.x)/s.w));return true;}}
        return super.mouseDragged(click,dx,dy);
    }
    @Override public boolean mouseReleased(Click click){
        if(scrollbarDragging){scrollbarDragging=false;return true;}
        if(drag>=0){drag=-1;Veyra.save();return true;}return super.mouseReleased(click);
    }
    private void updateScrollbarDrag(double mouseY){
        int travel=Math.max(1,ch-scrollbarHeight);
        double ratio=Math.max(0,Math.min(1,(mouseY-cy-scrollbarGrabOffset)/(double)travel));
        scrollGoal=ratio*maxScroll;
    }
    @Override public boolean mouseScrolled(double a,double b,double horizontal,double vertical){
        if(a>=cx && a<cx+cw && b>=cy && b<cy+ch){
            scrollGoal=Math.max(0,Math.min(maxScroll,scrollGoal-vertical*54));return true;
        }
        return super.mouseScrolled(a,b,horizontal,vertical);
    }
    @Override public boolean charTyped(net.minecraft.client.input.CharInput input){
        if(searchFocused){if(input.codepoint()==8){if(!search.isEmpty())search=search.substring(0,search.length()-1);}else if(!Character.isISOControl(input.codepoint()))search+=new String(Character.toChars(input.codepoint()));scroll=0;scrollPos=scrollGoal=0;return true;}
        return super.charTyped(input);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(searchFocused && key.getKeycode()==GLFW.GLFW_KEY_BACKSPACE){if(!search.isEmpty())search=search.substring(0,search.length()-1);return true;}
        if(searchFocused && key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){searchFocused=false;return true;}
        if(bindHitboxKey){
            bindHitboxKey=false;
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE)return true;
            int code=key.getKeycode();
            if(code!=GLFW.GLFW_KEY_BACKSPACE && (code<32 || code>348))return true;
            Veyra.moduleKeys[37]=code==GLFW.GLFW_KEY_BACKSPACE?GLFW.GLFW_KEY_UNKNOWN:code;
            Veyra.save();return true;
        }
        if(bindKey){
            bindKey=false;
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE)return true;
            int code=key.getKeycode();
            if(code!=GLFW.GLFW_KEY_BACKSPACE && (code<32 || code>348))return true;
            Veyra.brightKey=code==GLFW.GLFW_KEY_BACKSPACE?-1:code;
            Veyra.save();return true;
        }
        if(bindFreeLookKey){
            bindFreeLookKey=false;
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE)return true;
            int code=key.getKeycode();
            if(code!=GLFW.GLFW_KEY_BACKSPACE&&(code<32||code>348))return true;
            Veyra.freeLookKey=code==GLFW.GLFW_KEY_BACKSPACE?-1:code;
            Veyra.save();return true;
        }
        if(bindMenuKey){
            bindMenuKey=false;
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE)return true;
            int code=key.getKeycode();
            if(code!=GLFW.GLFW_KEY_BACKSPACE&&(code<32||code>348))return true;
            Veyra.menuKey=code==GLFW.GLFW_KEY_BACKSPACE?-1:code;
            Veyra.save();return true;
        }
        if(key.getKeycode()==Veyra.menuKey){beginClose();return true;}
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE && detail>=0){detail=-1;detailOpenedAt=System.nanoTime();scroll=0;scrollPos=scrollGoal=0;VeyraSounds.click();return true;}
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){beginClose();return true;}
        return super.keyPressed(key);
    }
    private void beginClose(){
        VeyraSounds.close();
        net.minecraft.client.MinecraftClient.getInstance().setScreen(null);
    }
    @Override public boolean shouldPause(){return false;}
}
