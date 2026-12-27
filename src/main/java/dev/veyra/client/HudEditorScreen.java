package dev.veyra.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Live HUD editor with direct move/resize handles. The vanilla hotbar and inventory stay fixed. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final List<Integer> elements = new ArrayList<>();
    private int selected = -1, lastSelected = -2;
    private boolean dragging;
    private int resizeEdges;
    private int snapGuideX=-1,snapGuideY=-1;
    private double lastMouseX, lastMouseY;
    private TextFieldWidget widthField, heightField;
    private static final int PANEL=0xD910151D, LINE=0xD08091A5,
            ACCENT=0xFF62B7F5, WHITE=0xFFF3F6FA, MUTED=0xFFB8C4D4;
    private record Bounds(int x,int y,int w,int h) {
        boolean contains(double px,double py){return px>=x&&py>=y&&px<=x+w&&py<=y+h;}
    }
    public HudEditorScreen(Screen parent){super(Text.literal("Veyra HUD Editor"));this.parent=parent;}

    @Override protected void init() {
        widthField = new TextFieldWidget(textRenderer, width/2-47, 8, 48, 17, Text.literal("Width"));
        heightField = new TextFieldWidget(textRenderer, width/2+5, 8, 48, 17, Text.literal("Height"));
        widthField.setMaxLength(4); heightField.setMaxLength(4);
        widthField.setTextPredicate(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        heightField.setTextPredicate(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        widthField.setChangedListener(s -> applyDimension(true,s));
        heightField.setChangedListener(s -> applyDimension(false,s));
        addDrawableChild(widthField); addDrawableChild(heightField);
        refresh();
        syncFields();
    }

    private boolean stacked(int i){
        return i!=3&&i!=6&&i!=13&&i!=14&&i!=16&&i!=17&&i!=22&&i!=26&&i!=27&&i!=30&&i<33;
    }
    private void refresh(){
        elements.clear();
        for(int i=0;i<=32;i++){
            if(i==13||!Veyra.enabled[i])continue;
            if(i==0&&!Veyra.brightStatus)continue;
            elements.add(i);
        }
        elements.add(38);
        if(selected!=-1&&!elements.contains(selected))selected=-1;
    }
    private float widthScale(int id){return id==38?Veyra.scoreboardWidthScale:Veyra.hudElementWidthScale[id];}
    private float heightScale(int id){return id==38?Veyra.scoreboardHeightScale:Veyra.hudElementHeightScale[id];}
    private void widthScale(int id,float v){if(id==38)Veyra.scoreboardWidthScale=v;else Veyra.hudElementWidthScale[id]=v;}
    private void heightScale(int id,float v){if(id==38)Veyra.scoreboardHeightScale=v;else Veyra.hudElementHeightScale[id]=v;}
    private Bounds bounds(int id){
        int sw=width,sh=height,x,y,w,h;
        float scale=id==38?Veyra.scoreboardScale:Veyra.hudElementScale[id];
        if(id==38){
            w=Math.round(128*scale*widthScale(id));h=Math.round(150*scale*heightScale(id));
            x=Math.round(sw-130*scale+Veyra.scoreboardOffsetX*sw);
            y=Math.round(8+Veyra.scoreboardOffsetY*sh);
            return new Bounds(x,y,w,h);
        }
        if(id==0){
            float global=0.75f+Veyra.hudScale;
            x=Math.round(8+Veyra.hudX*Math.max(0,sw-180)+Veyra.hudElementX[id]*sw);
            y=Math.round(9+(Veyra.enabled[14]?65:0)+Veyra.hudY*Math.max(0,sh-220)+Veyra.hudElementY[id]*sh);
            float total=global*scale;
            return new Bounds(x,y,Math.max(1,Math.round((textRenderer.getWidth("Fullbright")+13)*total*widthScale(id))),Math.max(1,Math.round(15*total*heightScale(id))));
        }
        if(stacked(id)){
            float global=0.75f+Veyra.hudScale;
            int row=Veyra.enabled[0]&&Veyra.brightStatus?18:0;
            for(int j=1;j<id;j++)if(stacked(j)&&Veyra.enabled[j])
                row+=Math.round(18*(0.75f+Veyra.moduleScale[j]*1.25f));
            float module=0.75f+Veyra.moduleScale[id]*1.25f;
            float total=global*module*scale;
            x=Math.round(8+Veyra.hudX*Math.max(0,sw-180)+Veyra.hudElementX[id]*sw);
            y=Math.round(9+(Veyra.enabled[14]?65:0)+Veyra.hudY*Math.max(0,sh-220)+row*global+Veyra.hudElementY[id]*sh);
            w=Math.round(Math.min(220,textRenderer.getWidth(Veyra.NAMES[id])+34)*total*widthScale(id));
            h=Math.round(17*total*heightScale(id));
            return new Bounds(x,y,Math.max(12,w),Math.max(10,h));
        }
        switch(id){
            case 3 -> {x=sw-60;y=26;w=44;h=28;}
            case 6 -> {x=sw/2-16;y=sh/2-16;w=32;h=32;}
            case 14 -> {x=10;y=10;w=64;h=58;}
            case 16 -> {x=sw-144;y=sh-53;w=144;h=45;}
            case 17 -> {x=sw-130;y=8;w=122;h=136;}
            case 22 -> {x=sw-48;y=8;w=40;h=50;}
            case 26 -> {x=8;y=8;w=136;h=32;}
            case 27 -> {x=sw/2+10;y=sh-43;w=81;h=12;}
            case 30 -> {x=sw-132;y=8;w=124;h=48;}
            default -> {x=8;y=8;w=80;h=20;}
        }
        x+=Math.round(Veyra.hudElementX[id]*sw); y+=Math.round(Veyra.hudElementY[id]*sh);
        return new Bounds(x,y,Math.max(1,Math.round(w*scale*widthScale(id))),Math.max(1,Math.round(h*scale*heightScale(id))));
    }
    private boolean locked(){return selected==38?Veyra.scoreboardLocked:selected>=0&&Veyra.hudElementLocked[selected];}
    private void setLocked(boolean value){if(selected==38)Veyra.scoreboardLocked=value;else if(selected>=0)Veyra.hudElementLocked[selected]=value;}
    private void reset(){
        if(selected==38){Veyra.scoreboardOffsetX=0;Veyra.scoreboardOffsetY=0;Veyra.scoreboardScale=1f;Veyra.scoreboardWidthScale=1f;Veyra.scoreboardHeightScale=1f;}
        else if(selected>=0){Veyra.hudElementX[selected]=0;Veyra.hudElementY[selected]=0;Veyra.hudElementScale[selected]=1f;Veyra.hudElementWidthScale[selected]=1f;Veyra.hudElementHeightScale[selected]=1f;}
        syncFields(); Veyra.save();
    }
    private String selectedName(){return selected==38?"Scoreboard":selected>=0?Veyra.NAMES[selected]:"HUD element";}
    private void syncFields(){
        if(selected<0)return;
        Bounds b=bounds(selected);
        if(widthField!=null){widthField.setText(Integer.toString(b.w));heightField.setText(Integer.toString(b.h));}
    }
    private void applyDimension(boolean widthDimension,String value){
        if(selected<0||value==null||value.isEmpty())return;
        try{
            int target=Math.max(8,Math.min(900,Integer.parseInt(value)));
            Bounds b=bounds(selected);
            float current=widthDimension?widthScale(selected):heightScale(selected);
            int actual=widthDimension?b.w:b.h;
            float base=actual/Math.max(0.01f,current);
            float next=Math.max(0.35f,Math.min(3f,target/Math.max(1f,base)));
            if(widthDimension)widthScale(selected,next);else heightScale(selected,next);
            Veyra.save();
        }catch(NumberFormatException ignored){}
    }
    private void drawButton(DrawContext d,int x,int y,int w,String label,boolean hover){
        d.fill(x,y,x+w,y+17,hover?0xE02B3B4D:PANEL);
        d.fill(x,y,x+w,y+1,LINE);
        d.drawText(textRenderer,label,x+5,y+5,WHITE,false);
    }
    private void outline(DrawContext d,Bounds b,int color){
        int x1=Math.max(0,b.x),y1=Math.max(0,b.y),x2=Math.min(width,b.x+b.w),y2=Math.min(height,b.y+b.h);
        if(x2<=x1||y2<=y1)return;
        d.fill(x1,y1,x2,y1+1,color);d.fill(x1,y2-1,x2,y2,color);
        d.fill(x1,y1,x1+1,y2,color);d.fill(x2-1,y1,x2,y2,color);
    }
    private void handle(DrawContext d,int x,int y,int mx,int my){
        d.fill(x-3,y-3,x+4,y+4,0xFF101820);
        d.fill(x-2,y-2,x+3,y+3,ACCENT);
    }
    private int hitResize(Bounds b,double mx,double my){
        int edge=6, bits=0;
        if(Math.abs(mx-b.x)<=edge)bits|=1;
        else if(Math.abs(mx-(b.x+b.w))<=edge)bits|=2;
        if(Math.abs(my-b.y)<=edge)bits|=4;
        else if(Math.abs(my-(b.y+b.h))<=edge)bits|=8;
        return bits;
    }
    private int snapCoordinate(int position,int extent,boolean horizontal){
        int screen=horizontal?width:height;
        int best=position,bestDistance=6;
        int[] screenLines={8,screen/2,screen-8};
        for(int line:screenLines){
            int[] candidates={line,line-extent,line-extent/2};
            for(int candidate:candidates){int distance=Math.abs(candidate-position);if(distance<bestDistance){best=candidate;bestDistance=distance;}}
        }
        for(int id:elements){
            if(id==selected)continue;
            Bounds other=bounds(id);
            int start=horizontal?other.x:other.y;
            int size=horizontal?other.w:other.h;
            int[] candidates={start,start+size-extent,start+size/2-extent/2,
                    start-extent-8,start+size+8};
            for(int candidate:candidates){int distance=Math.abs(candidate-position);if(distance<bestDistance){best=candidate;bestDistance=distance;}}
        }
        return best;
    }
    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta){ /* Keep the live game fully visible: no blur or dark overlay. */ }

    @Override public void render(DrawContext d,int mx,int my,float delta){
        refresh();
        for(int id:elements){
            Bounds b=bounds(id);
            outline(d,b,id==selected?ACCENT:0x887C91A8);
            if(id==selected){
                handle(d,b.x,b.y,mx,my);handle(d,b.x+b.w/2,b.y,mx,my);handle(d,b.x+b.w,b.y,mx,my);
                handle(d,b.x,b.y+b.h/2,mx,my);handle(d,b.x+b.w,b.y+b.h/2,mx,my);
                handle(d,b.x,b.y+b.h,mx,my);handle(d,b.x+b.w/2,b.y+b.h,mx,my);handle(d,b.x+b.w,b.y+b.h,mx,my);
                int labelX=Math.max(4,Math.min(width-126,b.x));
                int labelY=Math.max(30,b.y-20);
                d.fill(labelX,labelY,labelX+122,labelY+17,PANEL);
                d.drawText(textRenderer,selectedName(),labelX+4,labelY+5,WHITE,false);
                d.fill(labelX+98,labelY+2,labelX+120,labelY+15,locked()?0xFF7C4545:0xFF285A78);
                d.drawText(textRenderer,locked()?"L":"U",labelX+106,labelY+5,WHITE,false);
                if(mx>=labelX+98&&mx<labelX+122&&my>=labelY+2&&my<labelY+17){d.fill(labelX+98,labelY+2,labelX+120,labelY+3,0xFFFFFFFF);d.fill(labelX+98,labelY+14,labelX+120,labelY+15,0xFFFFFFFF);}
            }
        }
        if(snapGuideX>=0)d.fill(snapGuideX,0,snapGuideX+1,height,0xCCB77CFF);
        if(snapGuideY>=0)d.fill(0,snapGuideY,width,snapGuideY+1,0xCCB77CFF);
        int resetX=width-104,saveX=width-50;
        drawButton(d,resetX,8,48,"RESET",mx>=resetX&&mx<resetX+48&&my>=8&&my<25);
        drawButton(d,saveX,8,42,"SAVE",mx>=saveX&&mx<saveX+42&&my>=8&&my<25);
        if(selected>=0){
            d.drawText(textRenderer,"W",width/2-57,13,MUTED,false);
            d.drawText(textRenderer,"H",width/2-5,13,MUTED,false);
            d.drawText(textRenderer,bounds(selected).w+" × "+bounds(selected).h,width/2+62,13,MUTED,false);
        }
        super.render(d,mx,my,delta);
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double mx=click.x(),my=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        if(super.mouseClicked(click,doubled))return true;
        int resetX=width-104,saveX=width-50;
        if(mx>=saveX&&mx<saveX+42&&my>=8&&my<25){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        if(mx>=resetX&&mx<resetX+48&&my>=8&&my<25){if(selected>=0)reset();return true;}
        if(selected>=0){
            Bounds current=bounds(selected);int labelX=Math.max(4,Math.min(width-126,current.x)),labelY=Math.max(30,current.y-20);
            if(mx>=labelX+98&&mx<labelX+122&&my>=labelY+2&&my<labelY+17){setLocked(!locked());Veyra.save();return true;}
        }
        for(int n=elements.size()-1;n>=0;n--){
            int id=elements.get(n);Bounds b=bounds(id);
            if(b.contains(mx,my)){
                if(selected!=id){selected=id;syncFields();}
                if(locked()){dragging=false;return true;}
                resizeEdges=hitResize(b,mx,my);
                dragging=true;lastMouseX=mx;lastMouseY=my;return true;
            }
        }
        selected=-1;return true;
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!dragging||selected<0||locked())return super.mouseDragged(click,dx,dy);
        Bounds b=bounds(selected);
        if(resizeEdges==0){
            int proposedX=b.x+(int)Math.round(dx),proposedY=b.y+(int)Math.round(dy);
            int targetX=snapCoordinate(proposedX,b.w,true);
            int targetY=snapCoordinate(proposedY,b.h,false);
            snapGuideX=targetX==proposedX?-1:targetX;
            snapGuideY=targetY==proposedY?-1:targetY;
            float moveX=(float)((targetX-b.x)/Math.max(1,width));
            float moveY=(float)((targetY-b.y)/Math.max(1,height));
            if(selected==38){
                Veyra.scoreboardOffsetX=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetX+moveX));
                Veyra.scoreboardOffsetY=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetY+moveY));
            }else{
                Veyra.hudElementX[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementX[selected]+moveX));
                Veyra.hudElementY[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementY[selected]+moveY));
            }
        }else{
            snapGuideX=-1;snapGuideY=-1;
            float dw=(float)(dx/Math.max(12,b.w)),dh=(float)(dy/Math.max(10,b.h));
            if((resizeEdges&1)!=0){widthScale(selected,Math.max(0.35f,Math.min(3f,widthScale(selected)-dw)));if(selected==38)Veyra.scoreboardOffsetX+=(float)(dx/width);else Veyra.hudElementX[selected]+=(float)(dx/width);}
            if((resizeEdges&2)!=0)widthScale(selected,Math.max(0.35f,Math.min(3f,widthScale(selected)+dw)));
            if((resizeEdges&4)!=0){heightScale(selected,Math.max(0.35f,Math.min(3f,heightScale(selected)-dh)));if(selected==38)Veyra.scoreboardOffsetY+=(float)(dy/height);else Veyra.hudElementY[selected]+=(float)(dy/height);}
            if((resizeEdges&8)!=0)heightScale(selected,Math.max(0.35f,Math.min(3f,heightScale(selected)+dh)));
        }
        lastMouseX=click.x();lastMouseY=click.y();return true;
    }
    @Override public boolean mouseReleased(Click click){
        if(dragging){dragging=false;snapGuideX=-1;snapGuideY=-1;syncFields();Veyra.save();return true;}
        return super.mouseReleased(click);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}