package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.util.List;

/** Thin, depth-tested wireframe hitboxes. No filled faces or volumetric edge prisms. */
public final class HitboxRenderer {
    private static final RenderLayer LAYER=createLayer();
    private static final double MAX_DISTANCE=48.0D;
    private static final double LINE_WIDTH=0.0025D;
    private HitboxRenderer(){}

    private static RenderLayer createLayer(){
        var pipeline=com.mojang.blaze3d.pipeline.RenderPipeline.builder(dev.veyra.client.mixin.RenderPipelinesAccessor.getPositionColorSnippet())
                .withLocation(Identifier.of("veyra_client","hitbox_wire"))
                .withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withCull(false).build();
        return dev.veyra.client.mixin.RenderLayerInvoker.invoke("veyra_hitbox_wire",RenderSetup.builder(pipeline).translucent().build());
    }

    public static void register(){WorldRenderEvents.END_MAIN.register(HitboxRenderer::render);}

    private static void render(WorldRenderContext context){
        Veyra.load();
        if(!Veyra.enabled[37])return;
        MinecraftClient client=MinecraftClient.getInstance();
        if(client.player==null||client.world==null)return;
        var camera=client.gameRenderer.getCamera();
        if(camera==null)return;
        Vec3d cameraPos=camera.getCameraPos();
        Box search=new Box(cameraPos.x-MAX_DISTANCE,cameraPos.y-MAX_DISTANCE,cameraPos.z-MAX_DISTANCE,
                cameraPos.x+MAX_DISTANCE,cameraPos.y+MAX_DISTANCE,cameraPos.z+MAX_DISTANCE);
        List<Entity> entities=client.world.getEntitiesByClass(Entity.class,search,Entity::isAlive);
        var queue=context.commandQueue();
        var matrices=context.matrices();
        if(queue==null||matrices==null)return;
        int color=Veyra.hitboxColor();
        float r=((color>>>16)&255)/255.0F,g=((color>>>8)&255)/255.0F,b=(color&255)/255.0F;
        for(Entity entity:entities){
            if(entity==client.player&&client.options.getPerspective().isFirstPerson())continue;
            if(entity.squaredDistanceTo(cameraPos)>MAX_DISTANCE*MAX_DISTANCE)continue;
            Box bounds=entity.getBoundingBox().offset(-cameraPos.x,-cameraPos.y,-cameraPos.z);
            matrices.push();
            queue.submitCustom(matrices,LAYER,(entry,consumer)->{
                drawWireBox(entry,consumer,bounds,r,g,b);
                if(Veyra.hitboxEyeLine&&entity instanceof LivingEntity living)
                    drawLookDirection(entry,consumer,living,cameraPos,r,g,b);
            });
            matrices.pop();
        }
    }

    private static void drawWireBox(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Box q,float r,float g,float b){
        Vec3d a=new Vec3d(q.minX,q.minY,q.minZ), c=new Vec3d(q.maxX,q.minY,q.maxZ);
        Vec3d[] p={
            new Vec3d(a.x,a.y,a.z),new Vec3d(c.x,a.y,a.z),
            new Vec3d(c.x,a.y,c.z),new Vec3d(a.x,a.y,c.z),
            new Vec3d(a.x,c.y,a.z),new Vec3d(c.x,c.y,a.z),
            new Vec3d(c.x,c.y,c.z),new Vec3d(a.x,c.y,c.z)
        };
        int[][] edges={{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        for(int[] edge:edges)drawSegment(m,v,p[edge[0]],p[edge[1]],r,g,b);
    }

    private static void drawLookDirection(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,LivingEntity e,Vec3d cameraPos,float r,float g,float b){
        Vec3d start=e.getEyePos().subtract(cameraPos);
        Vec3d end=start.add(e.getRotationVec(1.0F).normalize().multiply(0.72D));
        drawSegment(m,v,start,end,r,g,b);
    }

    /** A single flat strip per edge prevents the thick, box-like artifacts of cuboid prisms. */
    private static void drawSegment(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Vec3d a,Vec3d b,float r,float g,float bl){
        Vec3d direction=b.subtract(a);
        if(direction.lengthSquared()<1.0E-8D)return;
        Vec3d side=direction.crossProduct(new Vec3d(0.0D,1.0D,0.0D));
        if(side.lengthSquared()<1.0E-8D)side=direction.crossProduct(new Vec3d(1.0D,0.0D,0.0D));
        side=side.normalize().multiply(LINE_WIDTH);
        Vec3d a1=a.add(side),a2=a.subtract(side),b1=b.add(side),b2=b.subtract(side);
        triangle(v,m,a1,b1,b2,r,g,bl);
        triangle(v,m,a1,b2,a2,r,g,bl);
    }

    private static void triangle(VertexConsumer v,net.minecraft.client.util.math.MatrixStack.Entry m,Vec3d a,Vec3d b,Vec3d c,float r,float g,float bl){
        v.vertex(m,(float)a.x,(float)a.y,(float)a.z).color(r,g,bl,1.0F);
        v.vertex(m,(float)b.x,(float)b.y,(float)b.z).color(r,g,bl,1.0F);
        v.vertex(m,(float)c.x,(float)c.y,(float)c.z).color(r,g,bl,1.0F);
    }
}
