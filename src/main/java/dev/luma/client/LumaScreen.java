package dev.luma.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Monochrome, four-column module browser. */
public final class LumaScreen extends Screen {
    private static final int BACK=0x8C17202A, PANEL=0x501B2632, CARD=0x402B3946,
        OVER=0x704A5B69, LINE=0x668FA4B5, TEXT=0xFFF1F6FA, MUTED=0xFFC0CCD5,
        DIM=0xFFA1B2BF, WHITE=0xFFEAF4FA, TRACK=0x66778B99;
    private static final String[] TABS={"All","HUD","Visuals","Player","Activated","Settings"};
    private static final int[] MODULE_COLORS={0xFFFFC857,0xFF66D9EF,0xFF70D6A2,0xFFB49CFF,0xFFFFA6D6,0xFF73B9FF,0xFFE8A0FF,0xFFFF7E79,0xFF7ED6C3,0xFFFFCB77,0xFF8DD6FF,0xFF7DB8FF,0xFFC7A6FF,0xFF45D6E8,0xFFFFA36C,0xFFE69CFF,0xFF72D6A4,0xFF9EC5FF,0xFFFF8F9B,0xFFB7A1FF,0xFFFFD166,0xFF81D8E0,0xFFC6A0FF,0xFF9CE6A4,0xFFFFB48F,0xFF82B9FF,0xFFE8A0C8,0xFFB0D99A,0xFF8EC5D8,0xFFFFA58F,0xFF9DB8FF,0xFF9BE6D4,0xFFFFA6C9};
        private static final Identifier[] ART=new Identifier[Luma.NAMES.length];
    static { for(int i=0;i<ART.length;i++) ART[i]=Identifier.of("luma_client","textures/gui/module_"+(i%13)+".png"); }
    private int tab,detail=-1,scroll,maxScroll,drag=-1;
    private int x,y,w,h,cx,cy,cw,ch;
    private boolean bindKey,searchFocused,bindingFreelook;
    private int bindingModule=-1;
    private String searchQuery="";
    private final List<Hit> hits=new ArrayList<>();
    private final List<Slider> sliders=new ArrayList<>();
    private final float[] hover=new float[ART.length], switches=new float[ART.length];
    private long lastFrame=System.nanoTime();
    private final long opened=System.nanoTime();
    private long pageStarted=System.nanoTime();
    private float tabUnderlineX=-1;
    private float dt;
    private double scrollPos,scrollGoal;
    private record Hit(int x,int y,int w,int h,int id) {
        boolean has(double a,double b){return a>=x && a<x+w && b>=y && b<y+h;}
    }
    private record Slider(int x,int y,int w,int id) {
        boolean has(double a,double b){return a>=x-5 && a<=x+w+5 && b>=y-8 && b<=y+8;}
    }
    public LumaScreen(){
        super(Text.literal("Veyra Client"));
        for(int i=0;i<switches.length;i++) switches[i]=Luma.enabled[i]?1:0;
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
    private void art(DrawContext d,Identifier id,int a,int b,int aw,int ah,int tw,int th){
        d.drawTexture(RenderPipelines.GUI_TEXTURED,id,a,b,0f,0f,aw,ah,tw,th,tw,th);
    }
    private void drawBrandMark(DrawContext d,int a,int b,int size){
        box(d,a,b,a+size,b+size,7,0xFF222631);
        int steps=Math.max(7,size/3);
        for(int i=0;i<steps;i++){
            float t=i/(float)(steps-1);
            int left=shade(0xFF43D6D0,0xFF9B83F4,t);
            int right=shade(0xFF9B83F4,0xFF43D6D0,t);
            int yy=b+size/6+i*(size*2/3)/steps;
            int lx=a+size/5+i*(size*3/10)/steps;
            int rx=a+size-size/5-3-i*(size*3/10)/steps;
            d.fill(lx,yy,lx+Math.max(2,size/8),yy+Math.max(2,size/8),left);
            d.fill(rx,yy,rx+Math.max(2,size/8),yy+Math.max(2,size/8),right);
        }
    }
    private static float ease(float v,float target,float rate){return v+(target-v)*rate;}
    private static int overGlass(float t){return (int)(0x40+0x30*t)<<24 | 0x344552;}
    private static int shade(int a,int b,float t){
        int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int g=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int bl=(int)((a&255)*(1-t)+(b&255)*t);
        return 0xFF000000|r<<16|g<<8|bl;
    }
    private void layout(){
        w=Math.max(1,Math.min(Math.min(1480,(int)Math.round(width*0.78)),width-32));
        h=Math.max(1,Math.min(Math.min(680,(int)Math.round(height*0.62)),height-32));
        x=(width-w)/2;y=(height-h)/2;
        cx=x+200;cy=y+64;cw=Math.max(120,w-212);ch=Math.max(1,h-86);
    }
    @Override public void render(DrawContext d,int mx,int my,float delta){
        long now=System.nanoTime();
        dt=Math.min(0.05f,Math.max(0,(now-lastFrame)/1_000_000_000f));lastFrame=now;
        float speed=Luma.animation==0?10f:Luma.animation==1?15f:22f;
        scrollPos+=(scrollGoal-scrollPos)*(1-Math.exp(-dt*speed));
        scroll=(int)Math.round(scrollPos);
        layout();hits.clear();sliders.clear();
        d.fill(0,0,width,height,0xA0080808);
        box(d,x-1,y-1,x+w+1,y+h+2,9,LINE);
        box(d,x,y,x+w,y+h,9,BACK);
        box(d,x+1,y+1,x+190,y+h-1,8,PANEL);
        drawBrandMark(d,x+11,y+10,27);
        text(d,"VEYRA",x+45,y+13,TEXT);
        text(d,"CLIENT",x+45,y+24,DIM);
        text(d,"v1.8",x+12,y+43,DIM);
        d.fill(x+8,y+57,x+102,y+58,LINE);
        for(int i=0;i<TABS.length;i++){
            int a=x+12,b=y+65+i*28;
            boolean over=mx>=a && mx<a+160 && my>=b && my<b+24;
            if(tab==i) {
                box(d,a,b,a+160,b+24,5,OVER);
                d.fill(a,b+5,a+2,b+19,WHITE);
            } else if(over) box(d,a,b,a+160,b+24,5,CARD);
            text(d,TABS[i],a+10,b+7,tab==i?TEXT:MUTED);
        }
        d.fill(x+190,y+8,x+191,y+h-8,LINE);
        text(d,detail>=0?Luma.NAMES[detail]:tab==5?"Settings":TABS[tab],cx,y+13,TEXT);
        text(d,"Veyra Client",x+w-94,y+15,DIM);
        drawSearch(d,mx,my);
        if(detail<0 && tab==5) renderOptions(d,mx,my);
        else if(detail<0 && tab!=5) renderGrid(d,mx,my);
        else renderOptions(d,mx,my);
        d.fill(x+142,y+h-22,x+w-10,y+h-21,LINE);
        text(d,bindingFreelook?"Press a key for Freelook · Esc cancels":bindingModule>=0?"Press a key for "+Luma.NAMES[bindingModule]+" · Esc cancels":bindKey?"Press a key to bind · Esc cancels":searchFocused?"Type to filter modules · Esc clears search":"Right Shift opens Veyra",x+146,y+h-15,MUTED);
        text(d,"ESC",x+w-30,y+h-15,DIM);
        float open=Math.min(1f,(now-opened)/1_000_000_000f*speed);
        if(open<1f) {
            float eased=open*open*(3-2*open);
            d.fill(0,0,width,height,((int)(90*(1-eased)))<<24);
        }
    }
    private void drawSearch(DrawContext d,int mx,int my){
        int sy=y+39;
        box(d,cx,sy,cx+cw,sy+23,5,searchFocused?0x80566A79:0x402B3946);
        d.fill(cx,sy,cx+2,sy+23,searchFocused?0xFF9C8BEA:LINE);
        text(d,"⌕",cx+10,sy+7,DIM);
        String shown=searchQuery.isEmpty()?"Search modules…":searchQuery;
        text(d,fit(shown,cw-48),cx+26,sy+7,searchQuery.isEmpty()?DIM:TEXT);
        if(!searchQuery.isEmpty()) text(d,"×",cx+cw-17,sy+6,MUTED);
    }
    private boolean included(int i){
        boolean category=switch(tab){
            case 0 -> true;
            case 1 -> i!=0 && i!=6 && i!=13 && i!=14 && i!=22 && i<33;
            case 2 -> i==0 || i==6 || i==22 || i==33 || i==36;
            case 3 -> i==5 || i==7 || i==8 || i==9 || i==13 || i==14 || i==22 || i==24 || i==28 || i==34 || i==35;
            case 4 -> Luma.enabled[i] && i!=13;
            default -> false;
        };
        if(i==7 || i==8 || i==13 || i==36) return false;
        if(!searchQuery.isBlank() && tab!=4) category=true;
        if(!category) return false;
        if(searchQuery.isBlank()) return true;
        String q=searchQuery.toLowerCase(java.util.Locale.ROOT);
        return Luma.NAMES[i].toLowerCase(java.util.Locale.ROOT).contains(q) || Luma.DESCRIPTIONS[i].toLowerCase(java.util.Locale.ROOT).contains(q);
    }
    private boolean visible(int b,int height){return b<cy+ch && b+height>cy;}
    private void renderGrid(DrawContext d,int mx,int my){
        int cols=cw>=760?3:cw>=390?2:1,gap=9,card=(cw-gap*(cols-1))/cols,row=58;
        int count=0;for(int i=0;i<ART.length;i++)if(included(i))count++;
        maxScroll=Math.max(0,((count+cols-1)/cols)*row-gap-ch);scroll=Math.min(scroll,maxScroll);
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        int n=0;
        float rate=1f-(float)Math.exp(-dt/(Luma.animation==0?0.065:Luma.animation==1?0.12:0.20));
        for(int i=0;i<ART.length;i++)if(included(i)){
            int a=cx+(n%cols)*(card+gap), b=cy+(n/cols)*row-scroll;
            int order=n++;
            float reveal=Math.max(0f,Math.min(1f,(System.nanoTime()-pageStarted-order*5_000_000L)/150_000_000f));
            b+=Math.round((1f-reveal)*3f);
            if(!visible(b,row-5))continue;
            boolean over=mx>=a && mx<a+card && my>=Math.max(cy,b) && my<Math.min(cy+ch,b+row-5);
            hover[i]=ease(hover[i],over?1:0,rate);
            switches[i]=ease(switches[i],Luma.enabled[i]?1:0,rate);
            int accent=MODULE_COLORS[i%MODULE_COLORS.length];
            box(d,a,b,a+card,b+row-5,5,overGlass(hover[i]));
            int iconSize=28;
            box(d,a+8,b+9,a+8+iconSize,b+9+iconSize,5,0x403D5361);
            art(d,ART[i],a+10,b+11,24,24,64,56);
            text(d,fit(Luma.NAMES[i],card-94),a+43,b+12,TEXT);
            text(d,fit(Luma.DESCRIPTIONS[i],card-100),a+43,b+27,MUTED);
            drawSwitch(d,a+card-31,b+20,switches[i],0xFFB7D0DF);
            hits.add(new Hit(a,b,card-44,row-5,600+i));
            hits.add(new Hit(a+card-42,b+10,38,38,i));
        }
        d.disableScissor();bar(d);
    }
    private void drawSwitch(DrawContext d,int a,int b,float on){ drawSwitch(d,a,b,on,0xFFB58BEA); }
    private void drawSwitch(DrawContext d,int a,int b,float on,int accent){
        int off=0x665C6D79;
        box(d,a,b,a+23,b+12,6,shade(off,accent,on));
        int k=a+2+Math.round(10*on);
        box(d,k,b+2,k+9,b+10,4,shade(0xFFC0B4C9,0xFFFFFFFF,on));
    }
    private void bar(DrawContext d){
        if(maxScroll<=0)return;
        int total=ch+maxScroll, bh=Math.max(12,ch*ch/total), by=cy+(ch-bh)*scroll/maxScroll;
        box(d,cx+cw-2,by,cx+cw,by+bh,1,DIM);
    }
    private int optionY;
    private void heading(DrawContext d,String s){
        text(d,s,cx+6,optionY+4,DIM);optionY+=20;
    }
    private void toggleRow(DrawContext d,String title,String desc,boolean value,int id){
        int b=optionY;
        box(d,cx+3,b,cx+cw-4,b+34,5,0x402B3946);
        text(d,fit(title,cw-48),cx+10,b+5,TEXT);
        text(d,fit(desc,cw-50),cx+10,b+18,MUTED);
        drawSwitch(d,cx+cw-32,b+11,value?1:0,detail>=0?MODULE_COLORS[detail%MODULE_COLORS.length]:0xFFB58BEA);
        hits.add(new Hit(cx+3,b,cw-7,34,id));optionY+=39;
    }
    private void choiceRow(DrawContext d,String title,String value,int id){
        int b=optionY;
        box(d,cx+3,b,cx+cw-4,b+29,5,0x402B3946);
        text(d,title,cx+10,b+10,TEXT);
        text(d,value,cx+cw-12-textRenderer.getWidth(value),b+10,MUTED);
        hits.add(new Hit(cx+3,b,cw-7,29,id));optionY+=34;
    }
    private void slider(DrawContext d,String title,String value,float unit,int id){
        int b=optionY, a=cx+12, sw=Math.max(20,cw-24), sy=b+23;
        box(d,cx+3,b,cx+cw-4,b+35,5,0x402B3946);
        text(d,title,a,b+6,TEXT);
        text(d,value,a+sw-textRenderer.getWidth(value),b+6,MUTED);
        box(d,a,sy,a+sw,sy+3,2,TRACK);
        int k=a+Math.round(unit*sw);
        box(d,a,sy,Math.max(a+2,k),sy+3,2,DIM);
        box(d,k-4,sy-3,k+5,sy+6,4,WHITE);
        sliders.add(new Slider(a,sy+1,sw,id));optionY+=40;
    }
    private String moduleKeyName(int index){
        int key=Luma.moduleKeys[index];
        if(key==GLFW.GLFW_KEY_UNKNOWN)return "Unbound";
        String name=GLFW.glfwGetKeyName(key,0);
        return name==null?"Key "+key:name.toUpperCase(java.util.Locale.ROOT);
    }
    private String keyName(){
        if(Luma.brightKey<0)return "Unbound";
        String name=GLFW.glfwGetKeyName(Luma.brightKey,0);
        return name==null?"Key "+Luma.brightKey:name.toUpperCase(java.util.Locale.ROOT);
    }
    private void renderOptions(DrawContext d,int mx,int my){
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        optionY=cy+3-scroll;
        if(detail>=0){
            choiceRow(d,"‹  Back to modules",Luma.NAMES[detail],700);
            int b=optionY;
            art(d,ART[detail],cx+5,b,42,37,64,56);
            text(d,Luma.NAMES[detail],cx+54,b+5,TEXT);
            text(d,fit(Luma.DESCRIPTIONS[detail],cw-60),cx+54,b+19,MUTED);
            optionY+=43;
            toggleRow(d,"Enabled","Module visibility",Luma.enabled[detail],710);
            choiceRow(d,"Module keybind",bindingModule==detail?"Press a key…":moduleKeyName(detail),800);
            if(detail==0){
                heading(d,"Fullbright settings");
                toggleRow(d,"Pause light updates","Requires both light channels",Luma.pauseLight,200);
                toggleRow(d,"Force block light","Override block brightness",Luma.blockLight,201);
                toggleRow(d,"Force sky light","Override sunlight brightness",Luma.skyLight,202);
                slider(d,"Light level",""+Luma.lightLevel,Luma.lightLevel/15f,10);
                choiceRow(d,"Lightmap tint",new String[]{"Neutral","Cool","Warm"}[Luma.tint],205);
                toggleRow(d,"Suppress darkness","Ignore lightmap darkness effect",Luma.hideDarkness,203);
                toggleRow(d,"Status indicator","Show Fullbright on HUD",Luma.brightStatus,204);
                choiceRow(d,"Toggle key",bindKey?"Press a key…":keyName(),206);
            } else if(detail==6){
                heading(d,"Crosshair shape");
                slider(d,"Arm length",""+Luma.crossSize,(Luma.crossSize-1)/7f,11);
                slider(d,"Center gap",""+Luma.crossGap,Luma.crossGap/6f,12);
                slider(d,"Thickness",""+Luma.crossThickness,(Luma.crossThickness-1)/3f,13);
            } else if(detail==13){
                heading(d,"Player list indicator");
                text(d,"Shows a small Luma badge beside your own",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"name when the multiplayer player list is open.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==16){
                heading(d,"Armor durability panel");
                text(d,"Equipped armor appears on the right side",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"with its icon, remaining/max durability, and",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"a green, yellow, or red condition bar.",cx+8,optionY+5,MUTED);
                optionY+=21;
            } else if(detail==20){
                heading(d,"Held item durability");
                text(d,"Shows remaining durability out of the item's",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"maximum durability, plus its percentage.",cx+8,optionY+5,MUTED);
                optionY+=21;
            } else if(detail==14){
                heading(d,"Keystrokes display");
                text(d,"Shows W A S D, left Shift and Space",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"with a pressed-state highlight near the bottom-left.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==22){
                heading(d,"3D skin preview");
                text(d,"Uses your currently loaded Minecraft skin.",cx+8,optionY+5,MUTED);
                optionY+=17;
                text(d,"The in-game model stays fixed in the top-right.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==33){
                heading(d,"Zoom settings");
                slider(d,"Zoom strength",String.format(java.util.Locale.ROOT,"%.1fx",Luma.zoomFactor),(Luma.zoomFactor-2f)/18f,33);
                slider(d,"Smooth transition",String.format(java.util.Locale.ROOT,"%.2fs",Luma.zoomSmooth),Luma.zoomSmooth,34);
                toggleRow(d,"Toggle mode","Use a toggle key instead of hold-to-zoom",Luma.zoomToggleMode,35);
                text(d,"Zoom keys are also available in Controls.",cx+8,optionY+5,MUTED);optionY+=20;
            } else if(detail==34){
                heading(d,"Freelook controls");
                choiceRow(d,"Hold key",bindingFreelook?"Press a key…":VeyraKeys.freeLook.getBoundKeyLocalizedText().getString(),801);
                text(d,"Hold the key to look around without changing",cx+8,optionY+5,MUTED);optionY+=17;
                text(d,"your player rotation. The key also appears in Controls.",cx+8,optionY+5,MUTED);optionY+=20;
            } else if(detail==35){
                heading(d,"Saved waypoints");
                text(d,"Use Add Waypoint in Controls to save this spot.",cx+8,optionY+5,MUTED);optionY+=18;
                for(var wp:Luma.waypoints()){text(d,fit(wp.name()+" · "+wp.x()+" "+wp.y()+" "+wp.z(),cw-20),cx+8,optionY+4,TEXT);optionY+=17;}
                choiceRow(d,"Clear all waypoints","",38);
            } else if(detail==36){
                heading(d,"Trail controls");
                slider(d,"Trail strength",Math.round(Luma.motionBlurStrength*100)+"%",(Luma.motionBlurStrength-0.05f)/0.8f,37);
                toggleRow(d,"Quality profile","Full-resolution history; off uses half-res",Luma.motionBlurQuality,39);
                text(d,"Applies to the 3D world only; HUD stays sharp.",cx+8,optionY+5,MUTED);optionY+=20;
                text(d,"Performance mode uses a smaller history texture.",cx+8,optionY+5,MUTED);optionY+=20;
            } else if(detail==30){
                heading(d,"FPS history");
                text(d,"A small graph updates every half second.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else {
                heading(d,"HUD appearance");
                slider(d,"Module scale",String.format(java.util.Locale.ROOT,"%.2fx",0.75f+Luma.moduleScale[detail]*1.25f),Luma.moduleScale[detail],100+detail);
                toggleRow(d,"Background","Draw a dark panel",Luma.moduleBackground[detail],300+detail);
                toggleRow(d,"Edge marker","Draw a left border",Luma.moduleAccent[detail],400+detail);
                toggleRow(d,"Text shadow","Add a text shadow",Luma.moduleShadow[detail],500+detail);
            }
        } else {
            heading(d,"HUD settings");
            slider(d,"HUD scale",String.format(java.util.Locale.ROOT,"%.2fx",0.75f+Luma.hudScale),Luma.hudScale,0);
            slider(d,"Horizontal position",Math.round(Luma.hudX*100)+"%",Luma.hudX,1);
            slider(d,"Vertical position",Math.round(Luma.hudY*100)+"%",Luma.hudY,2);
            heading(d,"Interface");
            slider(d,"Animation speed",new String[]{"Low","Medium","High"}[Luma.animation],Luma.animation/2f,3);
            toggleRow(d,"UI sounds","Play a quiet click on menu actions",Luma.uiSounds,4);
        }
        d.disableScissor();
        maxScroll=Math.max(0,optionY+scroll-cy-ch+5);scroll=Math.min(scroll,maxScroll);
        bar(d);
    }
    private void setSlider(int id,float v){
        v=Math.max(0,Math.min(1,v));
        switch(id){
            case 0 -> Luma.hudScale=v;
            case 1 -> Luma.hudX=v;
            case 2 -> Luma.hudY=v;
            case 3 -> Luma.animation=Math.round(v*2);
            case 10 -> Luma.lightLevel=Math.round(v*15);
            case 33 -> Luma.zoomFactor=2f+v*18f;
            case 34 -> Luma.zoomSmooth=v;
            case 37 -> Luma.motionBlurStrength=0.05f+v*0.8f;
            case 11 -> Luma.crossSize=1+Math.round(v*7);
            case 12 -> Luma.crossGap=Math.round(v*6);
            case 13 -> Luma.crossThickness=1+Math.round(v*3);
            default -> {if(id>=100 && id<100+ART.length)Luma.moduleScale[id-100]=v;}
        }
    }
    private void playClickSound(float pitch){
        if(Luma.uiSounds && client!=null) client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK.value(),pitch,0.45f));
    }
    private void playToggleSound(boolean enabled,int module){
        if(!Luma.uiSounds || client==null) return;
        var sound=enabled?SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP:SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
        float pitch=enabled?0.92f+(module%7)*0.035f:0.78f+(module%5)*0.04f;
        client.getSoundManager().play(PositionedSoundInstance.ui(sound,pitch,0.36f));
    }
    private void action(int id){
        if(id>=0 && id<Luma.NAMES.length && id!=13) playToggleSound(!Luma.enabled[id],id);
        else if(id==710 && detail>=0) playToggleSound(!Luma.enabled[detail],detail);
        else playClickSound(0.96f + (id%5)*0.035f);
        if(id>=600 && id<600+ART.length){detail=id-600;scroll=0;scrollPos=scrollGoal=0;return;}
        if(id>=500 && id<500+ART.length){int i=id-500;Luma.moduleShadow[i]=!Luma.moduleShadow[i];}
        else if(id>=400 && id<400+ART.length){int i=id-400;Luma.moduleAccent[i]=!Luma.moduleAccent[i];}
        else if(id>=300 && id<300+ART.length){int i=id-300;Luma.moduleBackground[i]=!Luma.moduleBackground[i];}
        else switch(id){
            case 200 -> Luma.pauseLight=!Luma.pauseLight;
            case 201 -> Luma.blockLight=!Luma.blockLight;
            case 202 -> Luma.skyLight=!Luma.skyLight;
            case 203 -> Luma.hideDarkness=!Luma.hideDarkness;
            case 204 -> Luma.brightStatus=!Luma.brightStatus;
            case 205 -> Luma.tint=(Luma.tint+1)%3;
            case 206 -> {bindKey=true;return;}
            case 800 -> {bindingModule=detail;return;}
            case 801 -> {bindingFreelook=true;return;}
            case 35 -> {Luma.zoomToggleMode=!Luma.zoomToggleMode;}
            case 38 -> {Luma.clearWaypoints();}
            case 39 -> {Luma.motionBlurQuality=!Luma.motionBlurQuality;}
            case 4 -> Luma.uiSounds=!Luma.uiSounds;
            case 700 -> {detail=-1;scroll=0;scrollPos=scrollGoal=0;return;}
            case 710 -> {if(detail!=13)Luma.enabled[detail]=!Luma.enabled[detail];}
            default -> {if(id>=0 && id<ART.length)Luma.enabled[id]=!Luma.enabled[id];}
        }
        Luma.save();
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double a=click.x(),b=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        if(b>=y+39 && b<y+62 && a>=cx && a<cx+cw){
            searchFocused=true;
            if(a>=cx+cw-24 && !searchQuery.isEmpty()) searchQuery="";
            return true;
        }
        searchFocused=false;
        if(a>=x+12 && a<x+184 && b>=y+76 && b<y+76+TABS.length*31){
            tab=Math.min(TABS.length-1,(int)((b-y-76)/31));detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;bindingFreelook=false;pageStarted=System.nanoTime();playClickSound(1.04f);return true;
        }
        if(detail>=0 && b>=y+h-21 && b<y+h && a>=x+10 && a<x+w-40){detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;return true;}
        if(b>=cy && b<cy+ch){
            for(Slider s:sliders)if(s.has(a,b)){
                drag=s.id;setSlider(drag,(float)((a-s.x)/s.w));Luma.save();playClickSound(1.08f);return true;
            }
            // Options buttons take priority over their containing cards.
            for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(hit.has(a,b)){action(hit.id);return true;}}
        }
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(drag>=0){for(Slider s:sliders)if(s.id==drag){setSlider(drag,(float)((click.x()-s.x)/s.w));return true;}}
        return super.mouseDragged(click,dx,dy);
    }
    @Override public boolean mouseReleased(Click click){
        if(drag>=0){drag=-1;Luma.save();return true;}return super.mouseReleased(click);
    }
    @Override public boolean mouseScrolled(double a,double b,double horizontal,double vertical){
        if(a>=cx && a<cx+cw && b>=cy && b<cy+ch){
            scrollGoal=Math.max(0,Math.min(maxScroll,scrollGoal-vertical*38));return true;
        }
        return super.mouseScrolled(a,b,horizontal,vertical);
    }
    @Override public boolean charTyped(net.minecraft.client.input.CharInput input){
        if(searchFocused && input.isValidChar() && searchQuery.length()<48){searchQuery+=input.asString();scroll=0;scrollPos=scrollGoal=0;return true;}
        return super.charTyped(input);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(bindingFreelook){
            bindingFreelook=false;
            int code=key.getKeycode();
            if(code==GLFW.GLFW_KEY_ESCAPE)return true;
            if(code==GLFW.GLFW_KEY_BACKSPACE) VeyraKeys.freeLook.setBoundKey(net.minecraft.client.util.InputUtil.UNKNOWN_KEY);
            else if(code>=32 && code<=348) VeyraKeys.freeLook.setBoundKey(net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(code));
            if(client!=null) client.options.write();
            return true;
        }
        if(bindingModule>=0){
            int index=bindingModule; bindingModule=-1;
            int code=key.getKeycode();
            if(code==GLFW.GLFW_KEY_ESCAPE)return true;
            if(code==GLFW.GLFW_KEY_BACKSPACE){Luma.moduleKeys[index]=GLFW.GLFW_KEY_UNKNOWN;Luma.save();return true;}
            if(code>=32 && code<=348 && code!=GLFW.GLFW_KEY_RIGHT_SHIFT && code!=Luma.brightKey){
                for(int i=0;i<Luma.moduleKeys.length;i++) if(i!=index && Luma.moduleKeys[i]==code)Luma.moduleKeys[i]=GLFW.GLFW_KEY_UNKNOWN;
                Luma.moduleKeys[index]=code;Luma.save();
            }
            return true;
        }
        if(searchFocused){
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){searchFocused=false;searchQuery="";return true;}
            if(key.getKeycode()==GLFW.GLFW_KEY_BACKSPACE){if(!searchQuery.isEmpty())searchQuery=searchQuery.substring(0,searchQuery.length()-1);scroll=0;scrollPos=scrollGoal=0;return true;}
            if(key.getKeycode()==GLFW.GLFW_KEY_ENTER){searchFocused=false;return true;}
        }
        if(bindKey){
            bindKey=false;
            if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE)return true;
            int code=key.getKeycode();
            if(code!=GLFW.GLFW_KEY_BACKSPACE && (code<32 || code>348))return true;
            Luma.brightKey=code==GLFW.GLFW_KEY_BACKSPACE?-1:code;
            Luma.save();return true;
        }
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE && detail>=0){detail=-1;scroll=0;scrollPos=scrollGoal=0;return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}
