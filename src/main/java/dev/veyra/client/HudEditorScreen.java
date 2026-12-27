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

/** Per-module HUD placement, scale, and lock editor. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private int x,y,w,h,listX,listY,listW,canvasX,canvasY,canvasW,canvasH;
    private int selected=1,scroll;
    private boolean dragging;
    private double lastMouseX,lastMouseY;
    private final List<Integer> visibleModules=new ArrayList<>();
    private static final int PANEL=0xF0141922,CARD=0xFF202A37,LINE=0xFF344255,ACCENT=0xFF55B5FF,WHITE=0xFFF3F6FA,MUTED=0xFFB8C4D4;

    public HudEditorScreen(Screen parent){super(Text.literal("Veyra HUD Editor"));this.parent=parent;}
    private void layout(){
        w=Math.min(650,width-20);h=Math.min(460,height-20);x=(width-w)/2;y=(height-h)/2;
        listX=x+12;listY=y+52;listW=154;
        canvasX=x+178;canvasY=y+52;canvasW=w-190;canvasH=h-102;
    }
    private void box(DrawContext d,int a,int b,int r,int bot,int color){d.fill(a,b,r,bot,color);}
    private void label(DrawContext d,String s,int a,int b,int color){d.drawText(textRenderer,s,a,b,color,false);}
    private boolean editorModule(int i){
        return i>=0&&i<=32&&i!=13;
    }
    private void refreshModules(){
        visibleModules.clear();
        for(int i=0;i<Veyra.NAMES.length;i++)if(editorModule(i))visibleModules.add(i);
        if(!visibleModules.contains(selected))selected=visibleModules.isEmpty()?0:visibleModules.get(0);
    }
    private int baseX(int i){
        int sw=MinecraftClient.getInstance().getWindow().getScaledWidth(),sh=MinecraftClient.getInstance().getWindow().getScaledHeight();
        return switch(i){
            case 3 -> sw-60;
            case 6 -> sw/2;
            case 14 -> 10;
            case 16 -> sw-144;
            case 17 -> sw-130;
            case 22 -> sw-48;
            case 26 -> 8;
            case 27 -> sw/2-91;
            case 30 -> sw-132;
            default -> i==0||isStacked(i)?8+Math.round(Veyra.hudX*Math.max(0,sw-180)):8;
        };
    }
    private int baseY(int i){
        int sh=MinecraftClient.getInstance().getWindow().getScaledHeight();
        if(i==6)return sh/2;
        if(i==14)return 10;
        if(i==16)return sh-53;
        if(i==22||i==17||i==30)return 8;
        if(i==27)return sh-39;
        if(i==3)return 26;
        if(i==26)return 8;
        int y0=9+(Veyra.enabled[14]?65:0)+Math.round(Veyra.hudY*Math.max(0,sh-220));
        float global=0.75f+Veyra.hudScale;
        for(int j=1;j<i;j++)if(isStacked(j)&&Veyra.enabled[j]){
            float ms=0.75f+Veyra.moduleScale[j]*1.25f;
            y0+=Math.round(18*ms*global);
        }
        return Math.round(y0+(0.75f+Veyra.hudScale)*3f);
    }
    private boolean isStacked(int i){
        return i!=3&&i!=6&&i!=13&&i!=14&&i!=16&&i!=17&&i!=22&&i!=26&&i!=27&&i!=30&&i!=33&&i!=34&&i!=35&&i!=36&&i!=37;
    }
    private int elementX(int i){return baseX(i)+Math.round(Veyra.hudElementX[i]*MinecraftClient.getInstance().getWindow().getScaledWidth());}
    private int elementY(int i){return baseY(i)+Math.round(Veyra.hudElementY[i]*MinecraftClient.getInstance().getWindow().getScaledHeight());}
    private int elementW(int i){return i==6?28:Math.max(54,Math.min(190,textRenderer.getWidth(Veyra.NAMES[i])+30));}
    private int elementH(int i){return i==6?28:i==14?64:i==16?45:i==22?50:i==27?18:i==30?48:i==3?48:28;}
    @Override public void render(DrawContext d,int mx,int my,float delta){
        layout();refreshModules();
        d.fill(0,0,width,height,0xA9000000);
        box(d,x,y,x+w,y+h,PANEL);
        box(d,x,y,x+w,y+2,ACCENT);
        label(d,"HUD EDITOR",x+14,y+15,WHITE);
        label(d,"Select an element, drag it to move, scroll to resize.",x+112,y+16,MUTED);
        box(d,x+w-72,y+9,x+w-12,y+32,CARD);
        label(d,"BACK",x+w-54,y+17,WHITE);
        box(d,listX,listY,listX+listW,y+h-42,0xFF10151D);
        label(d,"ELEMENTS",listX+8,listY+8,MUTED);
        d.enableScissor(listX+3,listY+27,listX+listW-3,y+h-45);
        for(int n=0;n<visibleModules.size();n++){
            int i=visibleModules.get(n),yy=listY+28+n*19-scroll;
            if(yy<listY+27||yy>y+h-65)continue;
            box(d,listX+5,yy,listX+listW-5,yy+17,i==selected?0xFF315477:CARD);
            label(d,Veyra.NAMES[i],listX+11,yy+5,i==selected?WHITE:MUTED);
            if(Veyra.hudElementLocked[i])label(d,"L",listX+listW-17,yy+5,ACCENT);
        }
        d.disableScissor();
        box(d,canvasX,canvasY,canvasX+canvasW,canvasY+canvasH,0xFF0C1118);
        for(int gx=canvasX+10;gx<canvasX+canvasW;gx+=20)for(int gy=canvasY+10;gy<canvasY+canvasH;gy+=20)
            d.fill(gx,gy,gx+1,gy+1,0xFF293544);
        int ex=elementX(selected),ey=elementY(selected);
        int ew=Math.round(elementW(selected)*Veyra.hudElementScale[selected]),eh=Math.round(elementH(selected)*Veyra.hudElementScale[selected]);
        // Preview positions are mapped from the actual screen into the editor canvas.
        int sw=MinecraftClient.getInstance().getWindow().getScaledWidth(),sh=MinecraftClient.getInstance().getWindow().getScaledHeight();
        float sx=canvasW/(float)Math.max(1,sw),sy=canvasH/(float)Math.max(1,sh);
        int px=canvasX+Math.round(ex*sx),py=canvasY+Math.round(ey*sy);
        int pw=Math.max(24,Math.round(ew*sx)),ph=Math.max(15,Math.round(eh*sy));
        box(d,px,py,px+pw,py+ph,0xAA315477);
        box(d,px,py,px+pw,py+1,ACCENT);box(d,px,py+ph-1,px+pw,py+ph,ACCENT);
        box(d,px,py,px+1,py+ph,ACCENT);box(d,px+pw-1,py,px+pw,py+ph,ACCENT);
        label(d,Veyra.NAMES[selected],px+4,py+4,WHITE);
        label(d,"Selected: "+Veyra.NAMES[selected],canvasX+10,canvasY+canvasH+9,WHITE);
        label(d,String.format(java.util.Locale.ROOT,"Scale %.2fx",Veyra.hudElementScale[selected]),canvasX+190,canvasY+canvasH+9,MUTED);
        label(d,Veyra.hudElementLocked[selected]?"LOCKED":"UNLOCKED",canvasX+canvasW-82,canvasY+canvasH+9,Veyra.hudElementLocked[selected]?ACCENT:MUTED);
        int by=y+h-31;
        box(d,x+12,by,x+100,by+20,CARD);label(d,Veyra.hudElementLocked[selected]?"UNLOCK":"LOCK",x+26,by+6,WHITE);
        box(d,x+106,by,x+174,by+20,CARD);label(d,"RESET",x+124,by+6,WHITE);
        label(d,"Drag preview to move  ·  Scroll over preview to resize",x+190,by+6,MUTED);
    }
    @Override public boolean mouseClicked(Click click,boolean doubled){
        layout();double mx=click.x(),my=click.y();
        if(click.button()==GLFW.GLFW_MOUSE_BUTTON_RIGHT)return super.mouseClicked(click,doubled);
        if(mx>=x+w-72&&mx<x+w-12&&my>=y+9&&my<y+32){Veyra.save();MinecraftClient.getInstance().setScreen(parent);return true;}
        int by=y+h-31;
        if(mx>=x+12&&mx<x+100&&my>=by&&my<by+20){Veyra.hudElementLocked[selected]=!Veyra.hudElementLocked[selected];Veyra.save();return true;}
        if(mx>=x+106&&mx<x+174&&my>=by&&my<by+20){Veyra.hudElementX[selected]=0;Veyra.hudElementY[selected]=0;Veyra.hudElementScale[selected]=1;Veyra.save();return true;}
        if(mx>=listX&&mx<listX+listW&&my>=listY+27&&my<y+h-45){
            int n=(int)((my-(listY+28)+scroll)/19);
            if(n>=0&&n<visibleModules.size()){selected=visibleModules.get(n);return true;}
        }
        int ex=elementX(selected),ey=elementY(selected),ew=Math.round(elementW(selected)*Veyra.hudElementScale[selected]),eh=Math.round(elementH(selected)*Veyra.hudElementScale[selected]);
        int sw=MinecraftClient.getInstance().getWindow().getScaledWidth(),sh=MinecraftClient.getInstance().getWindow().getScaledHeight();
        float sx=canvasW/(float)Math.max(1,sw),sy=canvasH/(float)Math.max(1,sh);
        int px=canvasX+Math.round(ex*sx),py=canvasY+Math.round(ey*sy),pw=Math.max(24,Math.round(ew*sx)),ph=Math.max(15,Math.round(eh*sy));
        if(mx>=px&&mx<=px+pw&&my>=py&&my<=py+ph&&!Veyra.hudElementLocked[selected]){dragging=true;lastMouseX=mx;lastMouseY=my;return true;}
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!dragging||Veyra.hudElementLocked[selected])return super.mouseDragged(click,dx,dy);
        int sw=MinecraftClient.getInstance().getWindow().getScaledWidth(),sh=MinecraftClient.getInstance().getWindow().getScaledHeight();
        Veyra.hudElementX[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementX[selected]+(float)(dx/Math.max(1,canvasW)*canvasW/Math.max(1,sw))));
        Veyra.hudElementY[selected]=Math.max(-1f,Math.min(1f,Veyra.hudElementY[selected]+(float)(dy/Math.max(1,canvasH)*canvasH/Math.max(1,sh))));
        lastMouseX=click.x();lastMouseY=click.y();return true;
    }
    @Override public boolean mouseReleased(Click click){if(dragging){dragging=false;Veyra.save();return true;}return super.mouseReleased(click);}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        layout();
        if(mx>=canvasX&&mx<canvasX+canvasW&&my>=canvasY&&my<canvasY+canvasH&&!Veyra.hudElementLocked[selected]){
            Veyra.hudElementScale[selected]=Math.max(0.5f,Math.min(2.5f,Veyra.hudElementScale[selected]+(vertical>0?0.05f:-0.05f)));
            Veyra.save();return true;
        }
        if(mx>=listX&&mx<listX+listW){scroll=Math.max(0,Math.min(Math.max(0,visibleModules.size()*19-(h-110)),scroll-(int)(vertical*38)));return true;}
        return super.mouseScrolled(mx,my,horizontal,vertical);
    }
    @Override public boolean keyPressed(KeyInput key){
        if(key.getKeycode()==GLFW.GLFW_KEY_ESCAPE){MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(key);
    }
    @Override public boolean shouldPause(){return false;}
}
