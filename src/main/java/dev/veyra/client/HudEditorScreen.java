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

/** Full-screen pause-style HUD editor. The vanilla hotbar is intentionally not editable. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private int selected=1,scroll;
    private boolean dragging;
    private double lastX,lastY;
    private int listX=10,listY=34,listW=150;
    private final List<Integer> elements=new ArrayList<>();
    private static final int PANEL=0xB910151D, CARD=0xCC202A37, LINE=0xAA718096,
            ACCENT=0xFF62B7F5, WHITE=0xFFF3F6FA, MUTED=0xFFB8C4D4;

    public HudEditorScreen(Screen parent){super(Text.literal("Veyra HUD Editor"));this.parent=parent;}
    private void refresh(){
        elements.clear();
        for(int i=0;i<=32;i++){
            if(i==13)continue;
            if(Veyra.enabled[i])elements.add(i);
        }
        elements.add(38); // Vanilla scoreboard is positioned by its own HUD mixin.
        if(!elements.contains(selected))selected=elements.isEmpty()?38:elements.get(0);
    }
    private boolean stacked(int i){
        return i!=3&&i!=6&&i!=13&&i!=14&&i!=16&&i!=17&&i!=22&&i!=26&&i!=27&&i!=30;
    }
    private int baseX(int i,int sw){
        return switch(i){
            case 3->sw-60; case 6->sw/2; case 14->10; case 16->sw-144;
            case 17->sw-130; case 22->sw-48; case 26->8; case 27->sw/2-91;
            case 30->sw-132; case 38->sw-130;
            default->8+Math.round(Veyra.hudX*Math.max(0,sw-180));
        };
    }
    private int baseY(int i,int sh){
        if(i==6)return sh/2;
        if(i==14)return 10;
        if(i==16)return sh-53;
        if(i==22||i==17||i==30)return 8;
        if(i==27)return sh-39;
        if(i==3)return 26;
        if(i==26)return 8;
        int yy=9+(Veyra.enabled[14]?65:0)+Math.round(Veyra.hudY*Math.max(0,sh-220));
        float global=0.75f+Veyra.hudScale;
        for(int j=1;j<i;j++)if(stacked(j)&&Veyra.enabled[j]){
            float ms=0.75f+Veyra.moduleScale[j]*1.25f;
            yy+=Math.round(18*ms*global);
        }
        return Math.round(yy+(0.75f+Veyra.hudScale)*3f);
    }
    private int elementX(int i,int sw){return baseX(i,sw)+(i==38?Math.round(Veyra.scoreboardOffsetX*sw):Math.round(Veyra.hudElementX[i]*sw));}
    private int elementY(int i,int sh){return baseY(i,sh)+(i==38?Math.round(Veyra.scoreboardOffsetY*sh):Math.round(Veyra.hudElementY[i]*sh));}
    private int elementW(int i){return i==38?128:i==6?30:i==14?66:i==16?144:i==22?42:i==27?172:i==30?124:i==3?88:Math.max(70,Math.min(190,textRenderer.getWidth(Veyra.NAMES[i])+34));}
    private int elementH(int i){return i==38?150:i==6?30:i==14?64:i==16?45:i==22?50:i==27?18:i==30?48:i==3?48:22;}
    private boolean selectedLocked(){return selected==38?Veyra.scoreboardLocked:Veyra.hudElementLocked[selected];}
    private void setLocked(boolean value){if(selected==38)Veyra.scoreboardLocked=value;else Veyra.hudElementLocked[selected]=value;}
    private void reset(){
        if(selected==38){Veyra.scoreboardOffsetX=0;Veyra.scoreboardOffsetY=0;}
        else{Veyra.hudElementX[selected]=0;Veyra.hudElementY[selected]=0;Veyra.hudElementScale[selected]=1;}
        Veyra.save();
    }
    private void label(DrawContext d,String s,int x,int y,int color){d.drawText(textRenderer,s,x,y,color,false);}
    @Override public void render(DrawContext d,int mx,int my,float delta){
        refresh();
        int sw=width,sh=height;
        d.fill(0,0,width,height,0x72000000);
        // Small, unobtrusive pause-style controls; the world and HUD stay visible behind them.
        d.fill(8,8,258,28,PANEL);
        label(d,"HUD EDITOR",16,14,WHITE);
        label(d,"Drag an element · Scroll to resize · Hotbar locked",92,14,MUTED);
        d.fill(width-126,8,width-10,29,PANEL);
        label(d,"SAVE  /  BACK",width-112,15,WHITE);
        d.fill(listX,listY,listX+listW,Math.min(sh-12,listY+190),PANEL);
        label(d,"VISIBLE ELEMENTS",listX+8,listY+8,MUTED);
        int listBottom=Math.min(sh-12,listY+190);
        d.enableScissor(listX+3,listY+25,listX+listW-3,listBottom-4);
        for(int n=0;n<elements.size();n++){
            int id=elements.get(n),yy=listY+27+n*19-scroll;
            if(yy<listY+25||yy>listBottom-20)continue;
            if(id==selected)d.fill(listX+4,yy,listX+listW-4,yy+17,0xCC315477);
            else d.fill(listX+4,yy,listX+listW-4,yy+17,0x88202A37);
            label(d,id==38?"Scoreboard":Veyra.NAMES[id],listX+10,yy+5,id==selected?WHITE:MUTED);
            if(id==selected&&selectedLocked())label(d,"L",listX+listW-17,yy+5,ACCENT);
        }
        d.disableScissor();
        for(int id:elements){
            int ex=elementX(id,sw),ey=elementY(id,sh);
            float scale=id==38?1f:Veyra.hudElementScale[id];
            int ew=Math.round(elementW(id)*scale),eh=Math.round(elementH(id)*scale);
            boolean active=id==selected;
            int fill=active?0x503F9BCF:0x222D9BD0;
            d.fill(ex,ey,ex+ew,ey+eh,fill);
            int c=active?ACCENT:0x778CA5BB;
            d.fill(ex,ey,ex+ew,ey+1,c);d.fill(ex,ey+eh-1,ex+ew,ey+eh,c);
            d.fill(ex,ey,ex+1,ey+eh,c);d.fill(ex+ew-1,ey,ex+ew,ey+eh,c);
            if(active)label(d,id==38?"Scoreboard":Veyra.NAMES[id],ex+4,ey+4,WHITE);
        }
        String lock=selectedLocked()?"UNLOCK":"LOCK";
        d.fill(10,sh-35,80,sh-12,CARD);label(d,lock,27,sh-27,WHITE);
        d.fill(86,sh-35,148,sh-12,CARD);label(d,"RESET",103,sh-27,WHITE);
        label(d,"Selected: "+(selected==38?"Scoreboard":Veyra.NAMES[selected]),160,sh-27,WHITE);
        if(selected==38)label(d,"Scoreboard position",width-160,sh-27,MUTED);
        super.render(d,mx,my,delta);
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        double mx=click.x(),my=click.y();if(click.button()!=0)return super.mouseClicked(click,doubled);
        if(mx>=width-126&&mx<width-10&&my>=8&&my<29){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        if(mx>=10&&mx<80&&my>=height-35&&my<height-12){setLocked(!selectedLocked());Veyra.save();return true;}
        if(mx>=86&&mx<148&&my>=height-35&&my<height-12){reset();return true;}
        int listBottom=Math.min(height-12,listY+190);
        if(mx>=listX&&mx<listX+listW&&my>=listY+25&&my<listBottom-4){
            int n=(int)((my-(listY+27)+scroll)/19);
            if(n>=0&&n<elements.size()){selected=elements.get(n);return true;}
        }
        for(int id:elements){
            int ex=elementX(id,width),ey=elementY(id,height);
            float scale=id==38?1f:Veyra.hudElementScale[id];
            int ew=Math.round(elementW(id)*scale),eh=Math.round(elementH(id)*scale);
            if(mx>=ex&&mx<=ex+ew&&my>=ey&&my<=ey+eh){selected=id;if(!selectedLocked()){dragging=true;lastX=mx;lastY=my;}return true;}
        }
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!dragging||selectedLocked())return super.mouseDragged(click,dx,dy);
        if(selected==38){
            Veyra.scoreboardOffsetX=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetX+(float)(dx/Math.max(1,width))));
            Veyra.scoreboardOffsetY=Math.max(-1f,Math.min(1f,Veyra.scoreboardOffsetY+(float)(dy/Math.max(1,height))));
        }else{
            Veyra.hudElementX[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementX[selected]+(float)(dx/Math.max(1,width))));
            Veyra.hudElementY[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementY[selected]+(float)(dy/Math.max(1,height))));
        }
        lastX=click.x();lastY=click.y();return true;
    }
    @Override public boolean mouseReleased(Click click){if(dragging){dragging=false;Veyra.save();return true;}return super.mouseReleased(click);}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(mx>=listX&&mx<listX+listW&&my>=listY+25&&my<Math.min(height-12,listY+190)){
            scroll=Math.max(0,Math.min(Math.max(0,elements.size()*19-165),scroll-(int)(vertical*38)));return true;
        }
        if(selected!=38&&!selectedLocked()){
            Veyra.hudElementScale[selected]=Math.max(0.5f,Math.min(2.5f,Veyra.hudElementScale[selected]+(vertical>0?0.05f:-0.05f)));
            Veyra.save();return true;
        }
        return super.mouseScrolled(mx,my,horizontal,vertical);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return true;}
}