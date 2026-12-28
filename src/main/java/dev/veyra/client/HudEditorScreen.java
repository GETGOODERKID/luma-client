package dev.veyra.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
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
    private final HudLayoutController layout = new HudLayoutController();
    private boolean syncingFields;
    private boolean resetConfirm;
    private TextFieldWidget widthField,heightField;
    private static final int PANEL=0xD910151D, LINE=0xD08091A5,
            ACCENT=0xFFB77CFF, WHITE=0xFFF3F6FA, MUTED=0xFFB8C4D4;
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
        if(selected!=-1&&!elements.contains(selected)){selected=-1;layout.clearSelection();}
        syncLayoutElements();
    }

    /** Build one adapter per rendered HUD item; input and geometry share this registry. */
    private void syncLayoutElements(){
        List<HudLayoutController.Element> items=new ArrayList<>();
        for(int id:elements){
            items.add(new HudLayoutController.Element(){
                public int id(){return id;}
                public HudLayoutController.Bounds bounds(){
                    Bounds b=HudEditorScreen.this.bounds(id);
                    return new HudLayoutController.Bounds(b.x,b.y,b.w,b.h);
                }
                public boolean locked(){return isLocked(id);}
                public float offsetX(){return HudEditorScreen.this.offsetX(id);}
                public float offsetY(){return HudEditorScreen.this.offsetY(id);}
                public float widthScale(){return HudEditorScreen.this.widthScale(id);}
                public float heightScale(){return HudEditorScreen.this.heightScale(id);}
                public void offsetX(float value){HudEditorScreen.this.offsetX(id,value);}
                public void offsetY(float value){HudEditorScreen.this.offsetY(id,value);}
                public void widthScale(float value){HudEditorScreen.this.widthScale(id,value);}
                public void heightScale(float value){HudEditorScreen.this.heightScale(id,value);}
            });
        }
        layout.setElements(items);
        selected=layout.selectedId();
    }
    private float widthScale(int id){return id==38?Veyra.scoreboardWidthScale:id==39?Veyra.chatScaleX:Veyra.hudElementWidthScale[id];}
    private float heightScale(int id){return id==38?Veyra.scoreboardHeightScale:id==39?Veyra.chatScaleY:Veyra.hudElementHeightScale[id];}
    private void widthScale(int id,float v){if(id==38)Veyra.scoreboardWidthScale=v;else if(id==39)Veyra.chatScaleX=v;else Veyra.hudElementWidthScale[id]=v;}
    private void heightScale(int id,float v){if(id==38)Veyra.scoreboardHeightScale=v;else if(id==39)Veyra.chatScaleY=v;else Veyra.hudElementHeightScale[id]=v;}

    private Bounds bounds(int id){
        int sw=width,sh=height,x,y,w,h;
        if(id==39){
            var options=MinecraftClient.getInstance().options;
            int chatWidth=ChatHud.getWidth(options.getChatWidth().getValue());
            int chatHeight=ChatHud.getHeight(options.getChatHeightUnfocused().getValue());
            float sx=Veyra.chatScaleX,sy=Veyra.chatScaleY;
            // Include the ChatHud background, message inset, and fractional-scale
            // rounding on every edge. A small outer allowance is intentional:
            // the editor hitbox should cover the complete visible chat surface.
            // ChatHud's message background spans the text column plus its
            // vanilla two-pixel side padding. Match that rendered rectangle
            // rather than adding a large editor-only hitbox around it.
            x=Math.round(Veyra.chatOffsetX*sw+2*sx);
            y=Math.round(sh+Veyra.chatOffsetY*sh-(40+chatHeight)*sy-2*sy);
            return new Bounds(x,y,Math.max(1,Math.round((chatWidth+12)*sx)),Math.max(1,Math.round((chatHeight+2)*sy)));
        }
        if(id==38){
            float sx=Veyra.scoreboardScale*Veyra.scoreboardWidthScale;
            float sy=Veyra.scoreboardScale*Veyra.scoreboardHeightScale;
            int contentW=Veyra.scoreboardContentWidth,contentH=Veyra.scoreboardContentHeight;
            // Match the sidebar panel's actual fill rectangle: the preview and
            // vanilla sidebar both extend two pixels beyond the content box.
            // Avoid the previous oversized padding that made selection feel offset.
            // Match the sidebar's right-edge anchored transform exactly.
            x=Math.round((sw-(contentW+10))*sx+(1f-sx)*sw+Veyra.scoreboardOffsetX*sw);
            y=Math.round(sh/2f-(contentH/2f+2)*sy+Veyra.scoreboardOffsetY*sh);
            return new Bounds(x,y,Math.max(1,Math.round((contentW+10)*sx)),Math.max(1,Math.round((contentH+2)*sy)));
        }
        float scale=Veyra.hudElementScale[id];
        if(id==0){
            float global=0.75f+Veyra.hudScale;
            x=Math.round(8+Veyra.hudX*Math.max(0,sw-180)+Veyra.hudElementX[id]*sw);
            y=Math.round(9+(Veyra.enabled[14]?65:0)+Veyra.hudY*Math.max(0,sh-220)+Veyra.hudElementY[id]*sh);
            float total=global*scale;
            return new Bounds(x,y,Math.max(1,Math.round(Veyra.hudPanelWidth(Veyra.hudEditorText(id))*total*widthScale(id))),Math.max(1,Math.round(Veyra.HUD_PANEL_HEIGHT*total*heightScale(id))));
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
            w=Math.round(Veyra.hudPanelWidth(label)*total*widthScale(id));
            h=Math.round(Veyra.HUD_PANEL_HEIGHT*total*heightScale(id));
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
    private boolean isLocked(int id){return id==38?Veyra.scoreboardLocked:id==39?Veyra.chatLocked:id>=0&&Veyra.hudElementLocked[id];}
    private boolean locked(){return isLocked(selected);}
    private void setLocked(boolean value){if(selected==38)Veyra.scoreboardLocked=value;else if(selected==39)Veyra.chatLocked=value;else if(selected>=0)Veyra.hudElementLocked[selected]=value;}
    /** Restore only the selected element's default screen position. */
    private void home(){
        if(selected==38){Veyra.scoreboardOffsetX=0f;Veyra.scoreboardOffsetY=0f;}
        else if(selected==39){Veyra.chatOffsetX=0f;Veyra.chatOffsetY=0f;}
        else if(selected>=0){Veyra.hudElementX[selected]=0f;Veyra.hudElementY[selected]=0f;}
        syncFields();Veyra.save();
    }
    /** Restore the selected element's original dimensions without moving it. */
    private void originalSize(){
        if(selected==38){Veyra.scoreboardScale=1f;Veyra.scoreboardWidthScale=1f;Veyra.scoreboardHeightScale=1f;}
        else if(selected==39){Veyra.chatScaleX=1f;Veyra.chatScaleY=1f;}
        else if(selected>=0){Veyra.hudElementScale[selected]=1f;Veyra.hudElementWidthScale[selected]=1f;Veyra.hudElementHeightScale[selected]=1f;}
        syncFields();Veyra.save();
    }
    /** Reset combines Home and Original Size and also unlocks the element. */
    private void reset(){
        home();
        originalSize();
        if(selected==38)Veyra.scoreboardLocked=false;
        else if(selected==39)Veyra.chatLocked=false;
        else if(selected>=0)Veyra.hudElementLocked[selected]=false;
        Veyra.save();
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
            float oldX=offsetX(selected),oldY=offsetY(selected);
            if(widthDimension)widthScale(selected,next);else heightScale(selected,next);
            Bounds resized=bounds(selected);
            offsetX(selected,Math.max(-1f,Math.min(1f,oldX+(b.x-resized.x)/(float)Math.max(1,width))));
            offsetY(selected,Math.max(-1f,Math.min(1f,oldY+(b.y-resized.y)/(float)Math.max(1,height))));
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
        if(selected!=39){d.fill(x1,y1,x1+1,y2,color);d.fill(x2-1,y1,x2,y2,color);}
    }
    private void handle(DrawContext d,int x,int y){
        d.fill(x-3,y-3,x+4,y+4,0xFF0A0D13);
        d.fill(x-2,y-2,x+3,y+3,0xFFE6C8FF);
        d.fill(x-1,y-1,x+2,y+2,ACCENT);
    }
    private int hitResize(Bounds b,double mx,double my){
        // Corners take priority; edge midpoints provide independent width/height resizing.
        double[][] points={{b.x,b.y},{b.x+b.w,b.y},{b.x,b.y+b.h},{b.x+b.w,b.y+b.h},
                {b.x+b.w/2.0,b.y},{b.x+b.w/2.0,b.y+b.h},{b.x,b.y+b.h/2.0},{b.x+b.w,b.y+b.h/2.0}};
        int[] masks={5,6,9,10,4,8,1,2};
        double radius=8.0,best=radius*radius;int result=0;
        for(int i=0;i<points.length;i++){
            double dx=mx-points[i][0],dy=my-points[i][1],distance=dx*dx+dy*dy;
            if(distance<=best){best=distance;result=masks[i];}
        }
        return result;
    }
    private void drawLock(DrawContext d,int x,int y,boolean isLocked){
        int metal=0xFFE7EAF0,body=isLocked?0xFF9B62D0:0xFF68788C;
        if(isLocked){d.fill(x+4,y+1,x+12,y+9,metal);d.fill(x+6,y+3,x+10,y+9,0xFF17202B);}
        else{d.fill(x+4,y+1,x+7,y+8,metal);d.fill(x+4,y+1,x+12,y+4,metal);d.fill(x+10,y+4,x+13,y+8,metal);d.fill(x+6,y+3,x+10,y+8,0xFF17202B);}
        d.fill(x+2,y+7,x+14,y+16,0xFF111722);d.fill(x+3,y+8,x+13,y+15,body);
        d.fill(x+3,y+8,x+13,y+9,0xFFE7DDF2);d.fill(x+7,y+10,x+9,y+13,0xFF202633);d.fill(x+7,y+13,x+9,y+14,metal);
    }
    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta){}

    @Override public void render(DrawContext d,int mx,int my,float delta){
        refresh();
        // Render the actual HUD, then provide a selectable sample if no scoreboard is active.
        Veyra.hud(d);
        Veyra.drawScoreboardEditorPreview(d);
        // Render the real ChatHud through its own renderer and mixin transform.
        // This makes the editor outline selectable against the exact live chat
        // content, instead of asking the user to align an invisible placeholder.
        MinecraftClient client=MinecraftClient.getInstance();
        if(client.player!=null&&client.inGameHud!=null){
            client.inGameHud.getChatHud().render(d,client.textRenderer,
                    client.inGameHud.getTicks(),mx,my,false,false);
        }
        // Keep the editor clean: show handles only for the selected element,
        // and hide its guide lines while it is actively being moved/resized.
        if(selected>=0){
            Bounds b=bounds(selected);
            // Keep the resize grips visible throughout a move; hide only the
            // rectangular guide outline while the element is being dragged.
            if(!layout.dragging())outline(d,b,ACCENT);
            handle(d,b.x,b.y);handle(d,b.x+b.w,b.y);handle(d,b.x,b.y+b.h);handle(d,b.x+b.w,b.y+b.h);
            handle(d,b.x+b.w/2,b.y);handle(d,b.x+b.w/2,b.y+b.h);
            handle(d,b.x,b.y+b.h/2);handle(d,b.x+b.w,b.y+b.h/2);
        }
        if(selected>=0){
            int toolbarY=32, toolbarX=width/2-160, lockX=toolbarX;
            int sizeX=toolbarX+138, homeX=toolbarX+222, resetButtonX=toolbarX+266;
            d.fill(toolbarX,toolbarY,toolbarX+320,toolbarY+22,0xE5101722);
            d.fill(toolbarX,toolbarY,toolbarX+320,toolbarY+1,ACCENT);
            d.fill(lockX+2,toolbarY+1,lockX+24,toolbarY+21,PANEL);
            drawLock(d,lockX+6,toolbarY+2,locked());
            d.drawText(textRenderer,selectedName(),toolbarX+31,toolbarY+7,WHITE,false);
            if(!locked()){
                button(d,sizeX,toolbarY+1,80,20,"ORIGINAL SIZE",mx>=sizeX&&mx<sizeX+80&&my>=toolbarY+1&&my<toolbarY+21);
                button(d,homeX,toolbarY+1,42,20,"HOME",mx>=homeX&&mx<homeX+42&&my>=toolbarY+1&&my<toolbarY+21);
                button(d,resetButtonX,toolbarY+1,48,20,"RESET",mx>=resetButtonX&&mx<resetButtonX+48&&my>=toolbarY+1&&my<toolbarY+21);
            }
        }
        int resetX=width-112,saveX=width-51,modsX=width/2-29;
        button(d,modsX,8,58,17,"MODS",mx>=modsX&&mx<modsX+58&&my>=8&&my<25);
        button(d,resetX,8,55,17,"RESET ALL",mx>=resetX&&mx<resetX+55&&my>=8&&my<25);
        button(d,saveX,8,42,17,"SAVE",mx>=saveX&&mx<saveX+42&&my>=8&&my<25);
        if(resetConfirm){
            int bx=width/2-112,by=height/2-34;
            d.fill(0,0,width,height,0x99000000);d.fill(bx,by,bx+224,by+68,0xF018202C);
            d.fill(bx,by,bx+224,by+1,ACCENT);
            d.drawText(textRenderer,"Reset every HUD position and size?",bx+12,by+13,WHITE,false);
            button(d,bx+12,by+38,88,20,"RESET",mx>=bx+12&&mx<bx+100&&my>=by+38&&my<by+58);
            button(d,bx+124,by+38,88,20,"CANCEL",mx>=bx+124&&mx<bx+212&&my>=by+38&&my<by+58);
        }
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
        if(resetConfirm){
            int bx=width/2-112,by=height/2-34;
            if(mx>=bx+12&&mx<bx+100&&my>=by+38&&my<by+58){resetConfirm=false;resetAll();return true;}
            if(mx>=bx+124&&mx<bx+212&&my>=by+38&&my<by+58){resetConfirm=false;return true;}
            return true;
        }
        int resetX=width-112,saveX=width-51,modsX=width/2-29;
        // Handle editor chrome first, but do not let generic child widgets consume
        // a press on a HUD element. A HUD press must capture the mouse immediately.
        if(mx>=modsX&&mx<modsX+58&&my>=8&&my<25){MinecraftClient.getInstance().setScreen(new VeyraScreen(true));return true;}
        if(mx>=saveX&&mx<saveX+42&&my>=8&&my<25){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        if(mx>=resetX&&mx<resetX+55&&my>=8&&my<25){resetConfirm=true;return true;}
        if(selected>=0){
            int toolbarY=32, toolbarX=width/2-160, lockX=toolbarX;
            int sizeX=toolbarX+138, homeX=toolbarX+222, resetButtonX=toolbarX+266;
            if(mx>=lockX+2&&mx<lockX+26&&my>=toolbarY+1&&my<toolbarY+21){setLocked(!locked());Veyra.save();return true;}
            if(!locked()&&my>=toolbarY+1&&my<toolbarY+21){
                if(mx>=sizeX&&mx<sizeX+80){originalSize();return true;}
                if(mx>=homeX&&mx<homeX+42){home();return true;}
                if(mx>=resetButtonX&&mx<resetButtonX+48){reset();return true;}
            }
        }
        boolean hitElement=layout.press(mx,my);
        selected=layout.selectedId();
        setDragging(layout.dragging());
        if(hitElement){
            syncFields();
            return true;
        }
        if(super.mouseClicked(click,doubled))return true;
        selected=-1;layout.clearSelection();setDragging(false);return true;
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!layout.drag(click.x(),click.y(),width,height))
            return super.mouseDragged(click,dx,dy);
        selected=layout.selectedId();
        syncFields();
        return true;
    }
    @Override public boolean mouseReleased(Click click){
        if(layout.release()){
            setDragging(false);
            selected=layout.selectedId();
            syncFields();
            Veyra.save();
            return true;
        }
        return super.mouseReleased(click);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){if(resetConfirm){resetConfirm=false;return true;}Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}
