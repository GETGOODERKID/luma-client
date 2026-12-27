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

/** Live editor for movable Veyra HUD elements. Fixed-position vanilla overlays are intentionally excluded. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final List<Integer> elements = new ArrayList<>();
    private int selected = -1;
    private boolean dragging;
    private int resizeEdges;
    private double dragTotalX,dragTotalY;
    private Bounds dragStartBounds;
    private float dragStartOffsetX,dragStartOffsetY,dragStartWidthScale,dragStartHeightScale;
    private boolean syncingFields;
    private int snapGuideX=-1,snapGuideY=-1;
    private TextFieldWidget widthField,heightField;
    private static final int PANEL=0xD910151D, LINE=0xD08091A5,
            ACCENT=0xFFB77CFF, WHITE=0xFFF3F6FA, MUTED=0xFFB8C4D4;
    private static final int HANDLE_RADIUS=2;
    private record Bounds(int x,int y,int w,int h) {
        boolean contains(double px,double py){return px>=x&&py>=y&&px<=x+w&&py<=y+h;}
    }

    public HudEditorScreen(Screen parent){super(Text.literal("Veyra HUD Editor"));this.parent=parent;}

    @Override protected void init(){
        widthField=new TextFieldWidget(textRenderer,width/2-75,8,42,16,Text.literal("Width"));
        heightField=new TextFieldWidget(textRenderer,width/2+33,8,42,16,Text.literal("Height"));
        widthField.setMaxLength(4);heightField.setMaxLength(4);
        widthField.setTextPredicate(s->s.isEmpty()||s.chars().allMatch(Character::isDigit));
        heightField.setTextPredicate(s->s.isEmpty()||s.chars().allMatch(Character::isDigit));
        widthField.setChangedListener(s->{if(!syncingFields)applyDimension(true,s);});
        heightField.setChangedListener(s->{if(!syncingFields)applyDimension(false,s);});
        addDrawableChild(widthField);addDrawableChild(heightField);
        refresh();syncFields();
    }

    private boolean stacked(int i){
        return i!=3&&i!=6&&i!=13&&i!=14&&i!=16&&i!=17&&i!=22&&i!=26&&i!=27&&i!=30&&i<33;
    }
    private void refresh(){
        elements.clear();
        for(int i=0;i<=32;i++){
            // Crosshair and food/saturation overlays are anchored to vanilla HUD positions.
            if(i==6||i==13||i==27||!Veyra.enabled[i])continue;
            if(i==0&&!Veyra.brightStatus)continue;
            elements.add(i);
        }
        elements.add(38);
        elements.add(39);
        if(selected!=-1&&!elements.contains(selected)){selected=-1;dragging=false;}
    }
    private float widthScale(int id){return id==38?Veyra.scoreboardWidthScale:id==39?Veyra.chatScaleX:Veyra.hudElementWidthScale[id];}
    private float heightScale(int id){return id==38?Veyra.scoreboardHeightScale:id==39?Veyra.chatScaleY:Veyra.hudElementHeightScale[id];}
    private void widthScale(int id,float v){if(id==38)Veyra.scoreboardWidthScale=v;else if(id==39)Veyra.chatScaleX=v;else Veyra.hudElementWidthScale[id]=v;}
    private void heightScale(int id,float v){if(id==38)Veyra.scoreboardHeightScale=v;else if(id==39)Veyra.chatScaleY=v;else Veyra.hudElementHeightScale[id]=v;}

    private Bounds bounds(int id){
        int sw=width,sh=height,x,y,w,h;
        if(id==39){
            float sx=Veyra.chatScaleX,sy=Veyra.chatScaleY;
            x=Math.round(4*sx+Veyra.chatOffsetX*sw);
            y=Math.round(sh-120*sy+Veyra.chatOffsetY*sh);
            return new Bounds(x,y,Math.max(1,Math.round(320*sx)),Math.max(1,Math.round(90*sy)));
        }
        if(id==38){
            float sx=Veyra.scoreboardScale*Veyra.scoreboardWidthScale;
            float sy=Veyra.scoreboardScale*Veyra.scoreboardHeightScale;
            int contentW=Veyra.scoreboardContentWidth,contentH=Veyra.scoreboardContentHeight;
            // Vanilla's sidebar is right-aligned and vertically centered; mirror its real content size.
            x=Math.round(sw+Veyra.scoreboardOffsetX*sw-(contentW+12)*sx);
            y=Math.round((sh/2f-contentH/2f)*sy+Veyra.scoreboardOffsetY*sh);
            return new Bounds(x,y,Math.max(1,Math.round((contentW+8)*sx)),Math.max(1,Math.round(contentH*sy)));
        }
        float scale=Veyra.hudElementScale[id];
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
            String label=Veyra.hudEditorText(id);
            w=Math.round((textRenderer.getWidth(label)+13)*total*widthScale(id));
            h=Math.round(15*total*heightScale(id));
            return new Bounds(x,y,Math.max(12,w),Math.max(10,h));
        }
        switch(id){
            case 3 -> {x=sw-62;y=18;w=54;h=66;}
            case 14 -> {x=10;y=10;w=64;h=58;}
            case 16 -> {x=sw-152;y=sh-53;w=144;h=45;}
            case 17 -> {
                int widest=0,shown=0;
                var client=MinecraftClient.getInstance();
                if(client.player!=null)for(var effect:client.player.getStatusEffects()){
                    int ticks=effect.getDuration();
                    String timer=ticks<0?"∞":String.format(java.util.Locale.ROOT,"%d:%02d",ticks/1200,(ticks/20)%60);
                    widest=Math.max(widest,textRenderer.getWidth(timer));
                    if(++shown>=8)break;
                }
                w=shown==0?24:widest+6;h=shown==0?14:(shown-1)*17+14;
                x=sw-10-w;y=8;
            }
            case 22 -> {x=sw-74;y=sh-140;w=60;h=80;}
            case 26 -> {x=8;y=8;w=136;h=32;}
            case 30 -> {x=sw-132;y=8;w=124;h=48;}
            default -> {x=8;y=8;w=80;h=20;}
        }
        // pushHudElement scales around each module's original anchor point.
        int anchorX=switch(id){case 3->sw-60;case 14->10;case 16->sw-144;case 22->sw-74;case 30->sw-132;case 17->sw-130;case 26->8;default->x;};
        int anchorY=switch(id){case 3->26;case 14->10;case 16->sh-53;case 22->sh-140;case 17,30,26->8;default->y;};
        float sx=scale*widthScale(id),sy=scale*heightScale(id);
        x=Math.round(anchorX+Veyra.hudElementX[id]*sw+(x-anchorX)*sx);
        y=Math.round(anchorY+Veyra.hudElementY[id]*sh+(y-anchorY)*sy);
        return new Bounds(x,y,Math.max(1,Math.round(w*sx)),Math.max(1,Math.round(h*sy)));
    }

    private float offsetX(int id){return id==38?Veyra.scoreboardOffsetX:id==39?Veyra.chatOffsetX:Veyra.hudElementX[id];}
    private float offsetY(int id){return id==38?Veyra.scoreboardOffsetY:id==39?Veyra.chatOffsetY:Veyra.hudElementY[id];}
    private void offsetX(int id,float v){if(id==38)Veyra.scoreboardOffsetX=v;else if(id==39)Veyra.chatOffsetX=v;else Veyra.hudElementX[id]=v;}
    private void offsetY(int id,float v){if(id==38)Veyra.scoreboardOffsetY=v;else if(id==39)Veyra.chatOffsetY=v;else Veyra.hudElementY[id]=v;}
    private boolean locked(){return selected==38?Veyra.scoreboardLocked:selected==39?Veyra.chatLocked:selected>=0&&Veyra.hudElementLocked[selected];}
    private void setLocked(boolean value){if(selected==38)Veyra.scoreboardLocked=value;else if(selected==39)Veyra.chatLocked=value;else if(selected>=0)Veyra.hudElementLocked[selected]=value;}
    private void reset(){
        if(selected==38){
            Veyra.scoreboardOffsetX=0;Veyra.scoreboardOffsetY=0;Veyra.scoreboardScale=1f;
            Veyra.scoreboardWidthScale=1f;Veyra.scoreboardHeightScale=1f;Veyra.scoreboardLocked=false;
        }else if(selected==39){
            Veyra.chatOffsetX=0;Veyra.chatOffsetY=0;Veyra.chatScaleX=1f;Veyra.chatScaleY=1f;Veyra.chatLocked=false;
        }else if(selected>=0){
            Veyra.hudElementX[selected]=0;Veyra.hudElementY[selected]=0;
            Veyra.hudElementScale[selected]=1f;Veyra.hudElementWidthScale[selected]=1f;
            Veyra.hudElementHeightScale[selected]=1f;Veyra.hudElementLocked[selected]=false;
        }
        syncFields();Veyra.save();
    }
    private void resetAll(){
        Veyra.hudX=0f;Veyra.hudY=0f;Veyra.hudScale=0.25f;
        for(int i=0;i<Veyra.NAMES.length;i++){
            Veyra.hudElementX[i]=0f;Veyra.hudElementY[i]=0f;
            Veyra.hudElementScale[i]=1f;Veyra.hudElementWidthScale[i]=1f;
            Veyra.hudElementHeightScale[i]=1f;Veyra.hudElementLocked[i]=false;
        }
        Veyra.scoreboardOffsetX=0f;Veyra.scoreboardOffsetY=0f;Veyra.scoreboardScale=1f;
        Veyra.scoreboardWidthScale=1f;Veyra.scoreboardHeightScale=1f;Veyra.scoreboardLocked=false;
        Veyra.chatOffsetX=0f;Veyra.chatOffsetY=0f;Veyra.chatScaleX=1f;Veyra.chatScaleY=1f;Veyra.chatLocked=false;
        syncFields();Veyra.save();
    }
    private String selectedName(){return selected==38?"Scoreboard":selected==39?"Chat":selected>=0?Veyra.NAMES[selected]:"HUD element";}
    private void syncFields(){
        if(selected<0)return;
        Bounds b=bounds(selected);
        if(widthField!=null){syncingFields=true;widthField.setText(Integer.toString(b.w));heightField.setText(Integer.toString(b.h));syncingFields=false;}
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
    private void button(DrawContext d,int x,int y,int w,int h,String label,boolean hover){
        d.fill(x,y,x+w,y+h,hover?0xE02B3B4D:PANEL);
        d.fill(x,y,x+w,y+1,LINE);
        int tx=x+(w-textRenderer.getWidth(label))/2;
        d.drawText(textRenderer,label,tx,y+(h-8)/2,WHITE,false);
    }
    private void outline(DrawContext d,Bounds b,int color){
        int x1=Math.max(0,b.x),y1=Math.max(0,b.y),x2=Math.min(width,b.x+b.w),y2=Math.min(height,b.y+b.h);
        if(x2<=x1||y2<=y1)return;
        d.fill(x1,y1,x2,y1+1,color);d.fill(x1,y2-1,x2,y2,color);
        d.fill(x1,y1,x1+1,y2,color);d.fill(x2-1,y1,x2,y2,color);
    }
    private void handle(DrawContext d,int x,int y){
        d.fill(x-3,y-3,x+4,y+4,0xFF0A0D13);
        d.fill(x-2,y-2,x+3,y+3,0xFFE6C8FF);
        d.fill(x-1,y-1,x+2,y+2,ACCENT);
    }
    private int hitResize(Bounds b,double mx,double my){
        // Circular 15px targets; choose the closest corner to avoid ambiguous edge hits.
        double[][] corners={{b.x,b.y},{b.x+b.w,b.y},{b.x,b.y+b.h},{b.x+b.w,b.y+b.h}};
        int[] edges={5,6,9,10};
        double radius=Math.min(7.0,Math.max(3.0,Math.min(b.w,b.h)*0.25));
        double best=radius*radius;int result=0;
        for(int i=0;i<corners.length;i++){
            double dx=mx-corners[i][0],dy=my-corners[i][1],distance=dx*dx+dy*dy;
            if(distance<=best){best=distance;result=edges[i];}
        }
        return result;
    }
    private int snapCoordinate(int position,int extent,boolean horizontal){
        int screen=horizontal?width:height,best=position,bestDistance=6;
        int[] lines={8,screen/2,screen-8};
        for(int line:lines)for(int candidate:new int[]{line,line-extent,line-extent/2}){
            int distance=Math.abs(candidate-position);if(distance<bestDistance){best=candidate;bestDistance=distance;}
        }
        for(int id:elements){
            if(id==selected)continue;
            Bounds other=bounds(id);int start=horizontal?other.x:other.y,size=horizontal?other.w:other.h;
            for(int candidate:new int[]{start,start+size-extent,start+size/2-extent/2,start-extent-8,start+size+8}){
                int distance=Math.abs(candidate-position);if(distance<bestDistance){best=candidate;bestDistance=distance;}
            }
        }
        return best;
    }
    private int lockX(Bounds b){return Math.max(4,Math.min(width-22,b.x));}
    private int lockY(Bounds b){return Math.max(28,b.y-19);}
    private void drawLock(DrawContext d,int x,int y,boolean isLocked){
        int metal=0xFFE4D6F2,body=isLocked?0xFF9C5FC7:0xFF596778;
        d.fill(x+4,y+1,x+11,y+3,metal);
        d.fill(x+3,y+3,x+5,y+8,metal);d.fill(x+10,y+3,x+12,y+8,metal);
        d.fill(x+5,y+3,x+10,y+5,0xFF1B202B);
        d.fill(x+2,y+7,x+13,y+15,0xFF111722);
        d.fill(x+3,y+7,x+12,y+14,body);
        d.fill(x+3,y+7,x+12,y+8,0xFFDCCBEA);
        d.fill(x+7,y+9,x+9,y+12,0xFF202633);
        d.fill(x+7,y+12,x+9,y+13,metal);
        if(!isLocked){d.fill(x+10,y+1,x+13,y+3,metal);d.fill(x+11,y+3,x+13,y+7,metal);}
    }
    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta){}

    @Override public void render(DrawContext d,int mx,int my,float delta){
        refresh();
        for(int id:elements){
            Bounds b=bounds(id);
            outline(d,b,(id==selected||id==38)?ACCENT:0x887C91A8);
            if(id==selected){
                handle(d,b.x,b.y);handle(d,b.x+b.w,b.y);handle(d,b.x,b.y+b.h);handle(d,b.x+b.w,b.y+b.h);
                int lx=lockX(b),ly=lockY(b);
                d.fill(lx,ly,lx+20,ly+18,PANEL);
                drawLock(d,lx+3,ly+1,locked());
                d.drawText(textRenderer,selectedName(),lx+23,ly+5,WHITE,false);
                int homeX=lx+25+textRenderer.getWidth(selectedName());
                button(d,homeX,ly,35,18,"HOME",mx>=homeX&&mx<homeX+35&&my>=ly&&my<ly+18);
            }
        }
        if(snapGuideX>=0)d.fill(snapGuideX,0,snapGuideX+1,height,0xCCB77CFF);
        if(snapGuideY>=0)d.fill(0,snapGuideY,width,snapGuideY+1,0xCCB77CFF);
        int resetX=width-112,saveX=width-51,modsX=width/2-29;
        button(d,modsX,8,58,17,"MODS",mx>=modsX&&mx<modsX+58&&my>=8&&my<25);
        button(d,resetX,8,55,17,"RESET ALL",mx>=resetX&&mx<resetX+55&&my>=8&&my<25);
        button(d,saveX,8,42,17,"SAVE",mx>=saveX&&mx<saveX+42&&my>=8&&my<25);
        if(selected>=0){
            d.drawText(textRenderer,"W",width/2-79,13,MUTED,false);
            d.drawText(textRenderer,"H",width/2+29,13,MUTED,false);
            d.drawText(textRenderer,bounds(selected).w+" × "+bounds(selected).h,width/2+80,13,MUTED,false);
        }
        super.render(d,mx,my,delta);
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double mx=click.x(),my=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        int resetX=width-112,saveX=width-51,modsX=width/2-29;
        if(selected>=0){
            Bounds chosen=bounds(selected);int handle=hitResize(chosen,mx,my);
            if(handle!=0){
                if(locked())return true;
                beginDrag(selected,chosen,handle);return true;
            }
        }
        if(super.mouseClicked(click,doubled))return true;
        if(mx>=modsX&&mx<modsX+58&&my>=8&&my<25){MinecraftClient.getInstance().setScreen(new VeyraScreen(true));return true;}
        if(mx>=saveX&&mx<saveX+42&&my>=8&&my<25){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        if(mx>=resetX&&mx<resetX+55&&my>=8&&my<25){resetAll();return true;}
        if(selected>=0){
            Bounds current=bounds(selected);int lx=lockX(current),ly=lockY(current);
            if(mx>=lx&&mx<lx+20&&my>=ly&&my<ly+18){setLocked(!locked());Veyra.save();return true;}
            int homeX=lx+25+textRenderer.getWidth(selectedName());
            if(mx>=homeX&&mx<homeX+35&&my>=ly&&my<ly+18){reset();return true;}
        }
        for(int n=elements.size()-1;n>=0;n--){
            int id=elements.get(n);Bounds b=bounds(id);
            if(!b.contains(mx,my))continue;
            if(selected!=id){selected=id;syncFields();}
            if(locked()){dragging=false;return true;}
            beginDrag(id,b,hitResize(b,mx,my));
            return true;
        }
        selected=-1;dragging=false;return true;
    }
    private void beginDrag(int id,Bounds bounds,int handle){
        if(selected!=id){selected=id;syncFields();}
        resizeEdges=handle;dragging=true;dragTotalX=0;dragTotalY=0;
        dragStartBounds=bounds;dragStartOffsetX=offsetX(id);dragStartOffsetY=offsetY(id);
        dragStartWidthScale=widthScale(id);dragStartHeightScale=heightScale(id);
        snapGuideX=-1;snapGuideY=-1;
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!dragging||selected<0||locked())return super.mouseDragged(click,dx,dy);
        // Minecraft supplies per-frame cursor deltas. Accumulate them, then always
        // apply the total displacement to the original press snapshot.
        dragTotalX+=dx;dragTotalY+=dy;
        double totalX=dragTotalX,totalY=dragTotalY;
        if(resizeEdges==0){
            int proposedX=dragStartBounds.x+(int)Math.round(totalX),proposedY=dragStartBounds.y+(int)Math.round(totalY);
            int targetX=snapCoordinate(proposedX,dragStartBounds.w,true),targetY=snapCoordinate(proposedY,dragStartBounds.h,false);
            snapGuideX=targetX==proposedX?-1:targetX;snapGuideY=targetY==proposedY?-1:targetY;
            offsetX(selected,Math.max(-1f,Math.min(1f,dragStartOffsetX+(float)((targetX-dragStartBounds.x)/Math.max(1,width)))));
            offsetY(selected,Math.max(-1f,Math.min(1f,dragStartOffsetY+(float)((targetY-dragStartBounds.y)/Math.max(1,height)))));
        }else{
            snapGuideX=-1;snapGuideY=-1;
            boolean left=(resizeEdges&1)!=0,right=(resizeEdges&2)!=0,top=(resizeEdges&4)!=0,bottom=(resizeEdges&8)!=0;
            if(left||right){
                float next=Math.max(0.35f,Math.min(3f,dragStartWidthScale+(float)(totalX*(right?1:-1)/Math.max(12,dragStartBounds.w))*dragStartWidthScale));
                widthScale(selected,next);
            }
            if(top||bottom){
                float next=Math.max(0.35f,Math.min(3f,dragStartHeightScale+(float)(totalY*(bottom?1:-1)/Math.max(10,dragStartBounds.h))*dragStartHeightScale));
                heightScale(selected,next);
            }
            Bounds resized=bounds(selected);
            if(left)offsetX(selected,dragStartOffsetX+(float)((dragStartBounds.x+totalX-resized.x)/Math.max(1,width)));
            else offsetX(selected,dragStartOffsetX);
            if(top)offsetY(selected,dragStartOffsetY+(float)((dragStartBounds.y+totalY-resized.y)/Math.max(1,height)));
            else offsetY(selected,dragStartOffsetY);
        }
        return true;
    }
    @Override public boolean mouseReleased(Click click){
        if(dragging){dragging=false;resizeEdges=0;snapGuideX=-1;snapGuideY=-1;syncFields();Veyra.save();return true;}
        return super.mouseReleased(click);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}
