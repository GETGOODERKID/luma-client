package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.util.List;

/** Clean, depth-tested wireframe entity hitboxes. */
public final class HitboxRenderer {
 private static final double MAX_DISTANCE=48.0D;
 private HitboxRenderer(){}
 public static void register(){WorldRenderEvents.END_MAIN.register(HitboxRenderer::render);}
 private static void render(WorldRenderContext context){
  Veyra.load(); if(!Veyra.enabled[37])return;
  MinecraftClient client=MinecraftClient.getInstance(); if(client.player==null||client.world==null)return;
  var camera=client.gameRenderer.getCamera(); if(camera==null)return; Vec3d pos=camera.getCameraPos();
  Box search=new Box(pos.x-MAX_DISTANCE,pos.y-MAX_DISTANCE,pos.z-MAX_DISTANCE,pos.x+MAX_DISTANCE,pos.y+MAX_DISTANCE,pos.z+MAX_DISTANCE);
  List<Entity> entities=client.world.getEntitiesByClass(Entity.class,search,Entity::isAlive);
  var queue=context.commandQueue(); var matrices=context.matrices(); if(queue==null||matrices==null)return;
  int color=Veyra.hitboxColor(); float r=((color>>>16)&255)/255f,g=((color>>>8)&255)/255f,b=(color&255)/255f;
  for(Entity entity:entities){
   if(entity==client.player&&client.options.getPerspective().isFirstPerson())continue;
   if(entity.squaredDistanceTo(pos)>MAX_DISTANCE*MAX_DISTANCE)continue;
   Box box=entity.getBoundingBox().offset(-pos.x,-pos.y,-pos.z); matrices.push();
   queue.submitCustom(matrices,RenderLayer.getLines(),(entry,consumer)->{
    drawBox(entry,consumer,box,r,g,b);
    if(Veyra.hitboxEyeLine&&entity instanceof LivingEntity living)drawLook(entry,consumer,living,pos,r,g,b);
   }); matrices.pop();
  }
 }
 private static void drawBox(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Box q,float r,float g,float b){
  double a=q.minX,c=q.minY,d=q.minZ,x=q.maxX,y=q.maxY,z=q.maxZ;
  line(m,v,a,c,d,x,c,d,r,g,b); line(m,v,a,c,d,a,c,z,r,g,b); line(m,v,x,c,d,x,c,z,r,g,b); line(m,v,a,c,z,x,c,z,r,g,b);
  line(m,v,a,y,d,x,y,d,r,g,b); line(m,v,a,y,d,a,y,z,r,g,b); line(m,v,x,y,d,x,y,z,r,g,b); line(m,v,a,y,z,x,y,z,r,g,b);
  line(m,v,a,c,d,a,y,d,r,g,b); line(m,v,x,c,d,x,y,d,r,g,b); line(m,v,a,c,z,a,y,z,r,g,b); line(m,v,x,c,z,x,y,z,r,g,b);
 }
 private static void drawLook(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,LivingEntity e,Vec3d pos,float r,float g,float b){
  Vec3d a=e.getEyePos().subtract(pos),z=a.add(e.getRotationVec(1f).normalize().multiply(.72)); line(m,v,a.x,a.y,a.z,z.x,z.y,z.z,r,g,b);
 }
 private static void line(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,double x,double y,double z,double a,double b,double c,float r,float g,float blue){
  v.vertex(m,(float)x,(float)y,(float)z).color(r,g,blue,1f); v.vertex(m,(float)a,(float)b,(float)c).color(r,g,blue,1f);
 }
}    private HitboxRenderer() {}

    private static RenderLayer createLayer() {
        RenderPipeline pipeline = RenderPipeline.builder(
                dev.veyra.client.mixin.RenderPipelinesAccessor.getPositionColorSnippet())
                .withLocation(Identifier.of("veyra_client", "hitbox_wire"))
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withCull(false)
                .build();
        return dev.veyra.client.mixin.RenderLayerInvoker.invoke(
                "veyra_hitbox_wire", RenderSetup.builder(pipeline).translucent().build());
    }

    private static void drawWireBox(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Box q,float r,float g,float b,float a){
        double x0=q.minX,y0=q.minY,z0=q.minZ,x1=q.maxX,y1=q.maxY,z1=q.maxZ,t=EDGE;
        for(double y:new double[]{y0,y1})for(double z:new double[]{z0,z1})prism(v,m,x0,y-t,z-t,x1,y+t,z+t,r,g,b,a);
        for(double x:new double[]{x0,x1})for(double z:new double[]{z0,z1})prism(v,m,x-t,y0,z-t,x+t,y1,z+t,r,g,b,a);
        for(double x:new double[]{x0,x1})for(double y:new double[]{y0,y1})prism(v,m,x-t,y-t,z0,x+t,y+t,z1,r,g,b,a);
    }

    private static void drawLookDirection(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,LivingEntity entity,Vec3d cameraPos,float r,float g,float b){
        Vec3d start=entity.getEyePos().subtract(cameraPos);
        Vec3d end=start.add(entity.getRotationVec(1.0F).normalize().multiply(0.72D));
        double t=0.006D;
        prism(v,m,start.x-t,start.y-t,start.z-t,end.x+t,end.y+t,end.z+t,r,g,b,1.0F);
    }

    private static void prism(VertexConsumer v,net.minecraft.client.util.math.MatrixStack.Entry m,double x1,double y1,double z1,double x2,double y2,double z2,float r,float g,float b,float a){
        quad(v,m,(float)x1,(float)y1,(float)z1,(float)x2,(float)y1,(float)z1,(float)x2,(float)y2,(float)z1,(float)x1,(float)y2,(float)z1,r,g,b,a);
        quad(v,m,(float)x1,(float)y1,(float)z2,(float)x1,(float)y2,(float)z2,(float)x2,(float)y2,(float)z2,(float)x2,(float)y1,(float)z2,r,g,b,a);
        quad(v,m,(float)x1,(float)y1,(float)z1,(float)x1,(float)y1,(float)z2,(float)x2,(float)y1,(float)z2,(float)x2,(float)y1,(float)z1,r,g,b,a);
        quad(v,m,(float)x1,(float)y2,(float)z1,(float)x2,(float)y2,(float)z1,(float)x2,(float)y2,(float)z2,(float)x1,(float)y2,(float)z2,r,g,b,a);
        quad(v,m,(float)x1,(float)y1,(float)z1,(float)x1,(float)y2,(float)z1,(float)x1,(float)y2,(float)z2,(float)x1,(float)y1,(float)z2,r,g,b,a);
        quad(v,m,(float)x2,(float)y1,(float)z1,(float)x2,(float)y1,(float)z2,(float)x2,(float)y2,(float)z2,(float)x2,(float)y2,(float)z1,r,g,b,a);
    }

    private static void quad(VertexConsumer v,net.minecraft.client.util.math.MatrixStack.Entry m,float x1,float y1,float z1,float x2,float y2,float z2,float x3,float y3,float z3,float x4,float y4,float z4,float r,float g,float b,float a){
        v.vertex(m,x1,y1,z1).color(r,g,b,a);v.vertex(m,x2,y2,z2).color(r,g,b,a);v.vertex(m,x3,y3,z3).color(r,g,b,a);
        v.vertex(m,x1,y1,z1).color(r,g,b,a);v.vertex(m,x3,y3,z3).color(r,g,b,a);v.vertex(m,x4,y4,z4).color(r,g,b,a);
    }
}
