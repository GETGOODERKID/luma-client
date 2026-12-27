package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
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
}
