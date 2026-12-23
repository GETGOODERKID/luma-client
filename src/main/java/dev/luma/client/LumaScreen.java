package dev.luma.client;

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

/** Monochrome, four-column module browser. */
public final class LumaScreen extends Screen {
    private static final int BACK=0xFF111111, PANEL=0xFF191919, CARD=0xFF242424,
        OVER=0xFF303030, LINE=0xFF393939, TEXT=0xFFE7E7E7, MUTED=0xFFA4A4A4,
        DIM=0xFF777777, WHITE=0xFFD3D3D3, TRACK=0xFF404040;
    private static final String[] TABS={"All","New","HUD","Server","Mechanic"};
    private static final Identifier LOGO=Identifier.of("luma_client","icon.png");
    private static final Identifier[] ART=new Identifier[Luma.NAMES.length];
    static { for(int i=0;i<ART.length;i++) ART[i]=Identifier.of("luma_client","textures/gui/module_"+i+".png"); }
    private int tab,detail=-1,scroll,maxScroll,drag=-1;
    private int x,y,w,h,cx,cy,cw,ch;
    private boolean bindKey,searchFocused;
    private String search="";
    private final List<Hit> hits=new ArrayList<>();
    private final List<Slider> sliders=new ArrayList<>();
    private final float[] hover=new float[ART.length], switches=new float[ART.length];
    private long lastFrame=System.nanoTime();
    private final long opened=System.nanoTime();
    private float dt;
    private double scrollPos,scrollGoal;
    private record Hit(int x,int y,int w,int h,int id) {
        boolean has(double a,double b){return a>=x && a<x+w && b>=y && b<y+h;}
    }
    private record Slider(int x,int y,int w,int id) {
        boolean has(double a,double b){return a>=x-5 && a<=x+w+5 && b>=y-8 && b<=y+8;}
    }
    public LumaScreen(){
        super(Text.literal("Luma Client"));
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
    private static float ease(float v,float target,float rate){return v+(target-v)*rate;}
    private static int shade(int a,int b,float t){
        int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int g=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int bl=(int)((a&255)*(1-t)+(b&255)*t);
        return 0xFF000000|r<<16|g<<8|bl;
    }
    private void layout(){
        w=Math.min(760,width-24);h=Math.min(430,height-24);
        x=(width-w)/2;y=(height-h)/2;
        cx=x+154;cy=y+105;cw=w-166;ch=Math.max(1,h-132);
    }
    @Override public void render(DrawContext d,int mx,int my,float delta){
        long now=System.nanoTime();
        dt=Math.min(0.05f,Math.max(0,(now-lastFrame)/1_000_000_000f));lastFrame=now;
        float speed=Luma.animation==0?10f:Luma.animation==1?15f:22f;
        scrollPos+=(scrollGoal-scrollPos)*(1-Math.exp(-dt*speed));scroll=(int)Math.round(scrollPos);
        layout();hits.clear();sliders.clear();
        d.fill(0,0,width,height,0x78000000);
        box(d,x-1,y-1,x+w+1,y+h+1,7,0xFF07090D);
        box(d,x,y,x+w,y+h,6,0xFF17191E);
        art(d,LOGO,x+12,y+9,23,23,128,128);
        text(d,"VEYRA CLIENT",x+42,y+10,TEXT);
        text(d,"MODS",x+w-206,y+15,WHITE);
        text(d,"SETTINGS",x+w-146,y+15,MUTED);
        text(d,"WAYPOINTS",x+w-73,y+15,MUTED);
        d.fill(x+10,y+38,x+w-10,y+39,LINE);
        // Lunar-style profile rail.
        box(d,x+9,y+47,x+143,y+h-10,4,0xFF111318);
        text(d,"PROFILES",x+18,y+57,DIM);
        String[] profiles={"Default","UHC","Hypixel Skyblock","Arena PvP"};
        for(int i=0;i<profiles.length;i++){
            int py=y+76+i*27;
            box(d,x+15,py,x+137,py+22,3,i==0?0xFF30343C:0xFF191C22);
            text(d,profiles[i],x+22,py+7,i==0?TEXT:MUTED);
        }
        box(d,x+15,y+h-68,x+137,y+h-43,3,0xFF20242B);
        center(d,"SAVE PROFILE",x+76,y+h-59,DIM);
        box(d,x+15,y+h-37,x+137,y+h-15,3,0xFF477DBD);
        center(d,"EDIT HUD LAYOUT",x+76,y+h-30,0xFFFFFFFF);
        int navX=cx,navY=y+46,navW=Math.min(68,(cw-200)/TABS.length);
        for(int i=0;i<TABS.length;i++){
            int a=navX+i*(navW+4);
            boolean over=mx>=a&&mx<a+navW&&my>=navY&&my<navY+21;
            int color=tab==i?0xFF477DBD:over?0xFF30343C:0xFF22262D;
            box(d,a,navY,a+navW,navY+21,3,color);
            center(d,TABS[i].toUpperCase(java.util.Locale.ROOT),a+navW/2,navY+7,0xFFFFFFFF);
        }
        int searchX=cx+cw-155,searchY=navY;
        box(d,searchX,searchY, cx+cw,searchY+21,3,searchFocused?0xFF303945:0xFF101318);
        text(d,search.isEmpty()?"⌕  Search mods":search,searchX+7,searchY+7,search.isEmpty()?DIM:TEXT);
        if(detail<0) renderGrid(d,mx,my); else renderOptions(d,mx,my);
        d.fill(x+10,y+h-9,x+w-10,y+h-8,LINE);
        text(d,bindKey?"Press a key to bind · Esc cancels":detail>=0?"Back to modules":"Right Shift opens Veyra",x+12,y+h-19,MUTED);
        text(d,"ESC",x+w-30,y+h-19,DIM);
    }
    private boolean included(int i){
        String name=Luma.NAMES[i].toLowerCase(java.util.Locale.ROOT);
        if(i==7 || i==8 || i==13)return false;
        if(!search.isBlank() && !name.contains(search.toLowerCase(java.util.Locale.ROOT)) && !Luma.DESCRIPTIONS[i].toLowerCase(java.util.Locale.ROOT).contains(search.toLowerCase(java.util.Locale.ROOT)))return false;
        return switch(tab){
            case 0 -> true;
            case 1 -> i>=14 && i<=20;
            case 2 -> i<=6 || (i>=14 && i<=20) || (i>=22 && i<=32);
            case 3 -> i==11 || i==21 || i==25 || i==26 || i==29;
            case 4 -> i==3 || i==4 || i==5 || i==33 || i==34 || i==35;
            default -> true;
        };
    }
    private boolean visible(int b,int height){return b<cy+ch && b+height>cy;}
    private void renderGrid(DrawContext d,int mx,int my){
        int cols=3,gap=7,card=(cw-gap*(cols-1))/cols,row=119;
        int count=0;for(int i=0;i<ART.length;i++)if(included(i))count++;
        maxScroll=Math.max(0,((count+cols-1)/cols)*row-gap-ch);scroll=Math.min(scroll,maxScroll);
        d.enableScissor(cx,cy,cx+cw,cy+ch);
        int n=0;
        for(int i=0;i<ART.length;i++)if(included(i)){
            int a=cx+(n%cols)*(card+gap),b=cy+(n/cols)*row-scroll;n++;
            if(!visible(b,row-gap))continue;
            boolean over=mx>=a&&mx<a+card&&my>=Math.max(cy,b)&&my<Math.min(cy+ch,b+row-gap);
            box(d,a,b,a+card,b+row-gap,4,0xFF41454D);
            box(d,a+1,b+1,a+card-1,b+row-gap-1,3,over?0xFF282D35:0xFF202329);
            int aw=34;
            art(d,ART[i],a+(card-aw)/2,b+7,aw,30,64,56);
            center(d,fit(Luma.NAMES[i],card-10),a+card/2,b+43,TEXT);
            // Options strip and gear, like Lunar's individual module tiles.
            box(d,a+2,b+62,a+card-2,b+86,2,0xFF3B3F46);
            center(d,"OPTIONS",a+card/2-9,b+71,0xFFE0E2E5);
            text(d,"⚙",a+card-17,b+70,WHITE);
            box(d,a+2,b+88,a+card-2,b+row-gap-2,2,Luma.enabled[i]?0xFF178A54:0xFF9D2444);
            center(d,Luma.enabled[i]?"ENABLED":"DISABLED",a+card/2,b+98,0xFFFFFFFF);
            hits.add(new Hit(a+2,b+88,card-4,row-gap-90,i));
            hits.add(new Hit(a+2,b+62,card-4,24,600+i));
        }
        d.disableScissor();bar(d);
    }
    private void drawSwitch(DrawContext d,int a,int b,float on){
        box(d,a,b,a+23,b+12,6,shade(TRACK,0xFF777777,on));
        int k=a+2+Math.round(10*on);
        box(d,k,b+2,k+9,b+10,4,shade(MUTED,TEXT,on));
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
        box(d,cx+3,b,cx+cw-4,b+34,5,CARD);
        text(d,fit(title,cw-48),cx+10,b+5,TEXT);
        text(d,fit(desc,cw-50),cx+10,b+18,MUTED);
        drawSwitch(d,cx+cw-32,b+11,value?1:0);
        hits.add(new Hit(cx+3,b,cw-7,34,id));optionY+=39;
    }
    private void choiceRow(DrawContext d,String title,String value,int id){
        int b=optionY;
        box(d,cx+3,b,cx+cw-4,b+29,5,CARD);
        text(d,title,cx+10,b+10,TEXT);
        text(d,value,cx+cw-12-textRenderer.getWidth(value),b+10,MUTED);
        hits.add(new Hit(cx+3,b,cw-7,29,id));optionY+=34;
    }
    private void slider(DrawContext d,String title,String value,float unit,int id){
        int b=optionY, a=cx+12, sw=Math.max(20,cw-24), sy=b+23;
        box(d,cx+3,b,cx+cw-4,b+35,5,CARD);
        text(d,title,a,b+6,TEXT);
        text(d,value,a+sw-textRenderer.getWidth(value),b+6,MUTED);
        box(d,a,sy,a+sw,sy+3,2,TRACK);
        int k=a+Math.round(unit*sw);
        box(d,a,sy,Math.max(a+2,k),sy+3,2,DIM);
        box(d,k-4,sy-3,k+5,sy+6,4,WHITE);
        sliders.add(new Slider(a,sy+1,sw,id));optionY+=40;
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
            } else if(detail==36){
                heading(d,"Motion Blur");
                slider(d,"Blur strength",String.format(java.util.Locale.ROOT,"%.2f",Luma.motionBlurStrength),Luma.motionBlurStrength,37);
                toggleRow(d,"Quality profile","Full-resolution history; off uses half-res",Luma.motionBlurQuality,39);
            } else if(detail==6){
                heading(d,"Crosshair shape");
                slider(d,"Arm length",""+Luma.crossSize,(Luma.crossSize-1)/7f,11);
                slider(d,"Center gap",""+Luma.crossGap,Luma.crossGap/6f,12);
                slider(d,"Thickness",""+Luma.crossThickness,(Luma.crossThickness-1)/3f,13);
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
                slider(d,"Zoom strength",String.format(java.util.Locale.ROOT,"%.1fx",Luma.zoomFactor),(Luma.zoomFactor-2f)/18f,33);
                slider(d,"Smooth transition",String.format(java.util.Locale.ROOT,"%.2fs",Luma.zoomSmooth),Luma.zoomSmooth,34);
                toggleRow(d,"Toggle mode","Use a toggle key instead of hold-to-zoom",Luma.zoomToggleMode,35);
            } else if(detail==34){
                heading(d,"Freelook controls");
                text(d,"Freelook key is also available in Controls.",cx+8,optionY+5,MUTED);
                optionY+=20;
            } else if(detail==35){
                heading(d,"Saved waypoints");
                for(var wp:Luma.waypoints()){text(d,fit(wp.name()+" · "+wp.x()+" "+wp.y()+" "+wp.z(),cw-20),cx+8,optionY+4,TEXT);optionY+=17;}
                choiceRow(d,"Clear all waypoints","",38);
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
            case 11 -> Luma.crossSize=1+Math.round(v*7);
            case 12 -> Luma.crossGap=Math.round(v*6);
            case 13 -> Luma.crossThickness=1+Math.round(v*3);
            case 37 -> Luma.motionBlurStrength=0.05f+v*0.8f;
            case 33 -> Luma.zoomFactor=2f+v*18f;
            case 34 -> Luma.zoomSmooth=v;
            default -> {if(id>=100 && id<100+ART.length)Luma.moduleScale[id-100]=v;}
        }
    }
    private void action(int id){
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
            case 35 -> Luma.zoomToggleMode=!Luma.zoomToggleMode;
            case 38 -> Luma.clearWaypoints();
            case 39 -> Luma.motionBlurQuality=!Luma.motionBlurQuality;
            case 700 -> {detail=-1;scroll=0;scrollPos=scrollGoal=0;return;}
            case 710 -> Luma.enabled[detail]=!Luma.enabled[detail];
            default -> {if(id>=0 && id<ART.length)Luma.enabled[id]=!Luma.enabled[id];}
        }
        Luma.save();
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double a=click.x(),b=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        int navW=(w-20)/TABS.length;
        if(b>=y+46 && b<y+67 && a>=cx && a<cx+Math.min(68,(cw-200)/TABS.length)*TABS.length+(TABS.length-1)*4){
            int nw=Math.min(68,(cw-200)/TABS.length);tab=Math.max(0,Math.min(TABS.length-1,(int)((a-cx)/(nw+4))));detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;searchFocused=false;return true;
        }
        if(b>=y+46&&b<y+67&&a>=cx+cw-155&&a<=cx+cw){searchFocused=true;return true;}
        if(searchFocused){searchFocused=false;}
        if(detail>=0 && b>=y+h-28 && b<y+h && a>=x+10 && a<x+w-40){detail=-1;scroll=0;scrollPos=scrollGoal=0;bindKey=false;return true;}
        if(b>=cy && b<cy+ch){
            for(Slider s:sliders)if(s.has(a,b)){
                drag=s.id;setSlider(drag,(float)((a-s.x)/s.w));Luma.save();return true;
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
        if(searchFocused){if(input.codepoint()==8){if(!search.isEmpty())search=search.substring(0,search.length()-1);}else if(!Character.isISOControl(input.codepoint()))search+=new String(Character.toChars(input.codepoint()));scroll=0;scrollPos=scrollGoal=0;return true;}
        return super.charTyped(input);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(searchFocused && key.getKeycode()==GLFW.GLFW_KEY_BACKSPACE){if(!search.isEmpty())search=search.substring(0,search.length()-1);return true;}
        if(searchFocused && key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){searchFocused=false;return true;}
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
