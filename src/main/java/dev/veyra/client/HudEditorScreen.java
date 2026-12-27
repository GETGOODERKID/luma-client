package dev.veyra.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Live in-world HUD editor. The vanilla inventory and hotbar are intentionally fixed. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final List<Integer> elements=new ArrayList<>();
    private int selected=-1;
    private boolean dragging;
    private static final int PANEL=0xB910151D, LINE=0xD08091A5,
            ACCENT=0xFF62B7F5, WHITE=0xFFF3F6FA, MUTED=0xFFB8C4D4;
    private record Bounds(int x,int y,int w,int h) {
        boolean contains(double px,double py){return px>=x&&px<=x+w&&py>=y&&py<=y+h;}
    }
    public HudEditorScreen(Screen parent){super(Text.literal("Veyra HUD Editor"));this.parent=parent;}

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
    private Bounds bounds(int id){
        int sw=width,sh=height;
        float scale=id==38?Veyra.scoreboardScale:Veyra.hudElementScale[id];
        int x,y,w,h;
        if(id==38){
            w=Math.round(128*scale);h=Math.round(150*scale);
            x=Math.round(sw-130*scale+Veyra.scoreboardOffsetX*sw);
            y=Math.round(8+Veyra.scoreboardOffsetY*sh);
            return new Bounds(x,y,w,h);
        }
        if(id==0){
            float global=0.75f+Veyra.hudScale;
            x=Math.round(8+Veyra.hudX*Math.max(0,sw-180)+Veyra.hudElementX[id]*sw);
            y=Math.round(9+(Veyra.enabled[14]?65:0)+Veyra.hudY*Math.max(0,sh-220)+Veyra.hudElementY[id]*sh);
            float total=global*scale;
            return new Bounds(x,y,Math.round((textRenderer.getWidth("Fullbright")+13)*total),Math.round(15*total));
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
            w=Math.round(Math.min(220,textRenderer.getWidth(Veyra.NAMES[id])+34)*total);
            h=Math.round(17*total);
            return new Bounds(x,y,Math.max(38,w),Math.max(12,h));
        }
        switch(id){
            case 3 -> {x=sw-60;y=26;w=44;h=28;}
            case 6 -> {x=sw/2-16;y=sh/2-16;w=32;h=32;}
            case 14 -> {x=10;y=10;w=64;h=58;}
            case 16 -> {x=sw-144;y=sh-53;w=144;h=45;}
            case 17 -> {x=sw-130;y=8;w=122;h=136;}
            case 22 -> {x=sw-48;y=8;w=40;h=50;}
            case 26 -> {x=8;y=8;w=184;h=44;}
            case 27 -> {x=sw/2+10;y=sh-43;w=81;h=12;}
            case 30 -> {x=sw-132;y=8;w=124;h=48;}
            default -> {x=8;y=8;w=80;h=20;}
        }
        x+=Math.round(Veyra.hudElementX[id]*sw);
        y+=Math.round(Veyra.hudElementY[id]*sh);
        return new Bounds(x,y,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
    }
    private boolean locked(){return selected==38?Veyra.scoreboardLocked:selected>=0&&Veyra.hudElementLocked[selected];}
    private void setLocked(boolean value){if(selected==38)Veyra.scoreboardLocked=value;else if(selected>=0)Veyra.hudElementLocked[selected]=value;}
    private void reset(){
        if(selected==38){Veyra.scoreboardOffsetX=0;Veyra.scoreboardOffsetY=0;Veyra.scoreboardScale=1f;}
        else if(selected>=0){Veyra.hudElementX[selected]=0;Veyra.hudElementY[selected]=0;Veyra.hudElementScale[selected]=1f;}
        Veyra.save();
    }
    private String selectedName(){return selected==38?"Scoreboard":selected>=0?Veyra.NAMES[selected]:"Select a HUD element";}
    private void drawButton(DrawContext d,int x,int y,int w,String label,boolean hover){
        d.fill(x,y,x+w,y+19,hover?0xE02B3B4D:PANEL);
        d.fill(x,y,x+w,y+1,LINE);
        d.drawText(textRenderer,label,x+6,y+6,WHITE,false);
    }
    @Override public void render(DrawContext d,int mx,int my,float delta){
        refresh();
        // Thin outlines only: the live world and actual HUD stay visible underneath.
        for(int id:elements){
            Bounds b=bounds(id);
            boolean active=id==selected;
            int color=active?ACCENT:0x997C91A8;
            d.fill(b.x,b.y,b.x+b.w,b.y+1,color);
            d.fill(b.x,b.y+b.h-1,b.x+b.w,b.y+b.h,color);
            d.fill(b.x,b.y,b.x+1,b.y+b.h,color);
            d.fill(b.x+b.w-1,b.y,b.x+b.w,b.y+b.h,color);
            if(active){
                int labelWidth=Math.min(Math.max(48,textRenderer.getWidth(selectedName())+10),Math.max(48,width-b.x));
                d.fill(b.x,b.y-10,b.x+labelWidth,b.y-1,0xCC17212C);
                d.drawText(textRenderer,selectedName(),b.x+4,b.y-8,WHITE,false);
            }
        }
        d.fill(8,8,Math.min(width-8,340),28,PANEL);
        d.drawText(textRenderer,"HUD EDITOR  ·  Click select  ·  Drag move  ·  Scroll resize",14,14,MUTED,false);
        int saveX=width-58,resetX=width-112,lockX=width-174;
        drawButton(d,lockX,8,56,locked()?"UNLOCK":"LOCK",mx>=lockX&&mx<lockX+56&&my>=8&&my<27);
        drawButton(d,resetX,8,50,"RESET",mx>=resetX&&mx<resetX+50&&my>=8&&my<27);
        drawButton(d,saveX,8,50,"SAVE",mx>=saveX&&mx<saveX+50&&my>=8&&my<27);
        d.drawText(textRenderer,"Hotbar / inventory stay fixed",14,height-17,MUTED,false);
        super.render(d,mx,my,delta);
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double mx=click.x(),my=click.y();
        if(click.button()!=0)return super.mouseClicked(click,doubled);
        int saveX=width-58,resetX=width-112,lockX=width-174;
        if(mx>=saveX&&mx<saveX+50&&my>=8&&my<27){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        if(mx>=resetX&&mx<resetX+50&&my>=8&&my<27){if(selected>=0)reset();return true;}
        if(mx>=lockX&&mx<lockX+56&&my>=8&&my<27){if(selected>=0){setLocked(!locked());Veyra.save();}return true;}
        for(int n=elements.size()-1;n>=0;n--){
            int id=elements.get(n);
            if(bounds(id).contains(mx,my)){selected=id;dragging=!locked();return true;}
        }
        selected=-1;
        return true;
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!dragging||selected<0||locked())return super.mouseDragged(click,dx,dy);
        if(selected==38){
            Veyra.scoreboardOffsetX=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetX+(float)(dx/Math.max(1,width))));
            Veyra.scoreboardOffsetY=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetY+(float)(dy/Math.max(1,height))));
        }else{
            Veyra.hudElementX[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementX[selected]+(float)(dx/Math.max(1,width))));
            Veyra.hudElementY[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementY[selected]+(float)(dy/Math.max(1,height))));
        }
        return true;
    }
    @Override public boolean mouseReleased(Click click){
        if(dragging){dragging=false;Veyra.save();return true;}
        return super.mouseReleased(click);
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(selected<0||locked()||!bounds(selected).contains(mx,my))return super.mouseScrolled(mx,my,horizontal,vertical);
        if(selected==38)Veyra.scoreboardScale=Math.max(0.5f,Math.min(2.5f,Veyra.scoreboardScale+(vertical>0?0.05f:-0.05f)));
        else Veyra.hudElementScale[selected]=Math.max(0.5f,Math.min(2.5f,Veyra.hudElementScale[selected]+(vertical>0?0.05f:-0.05f)));
        Veyra.save();return true;
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}