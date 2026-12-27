package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.vehicle.VehicleEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.util.List;

/** Crisp, depth-tested wireframe hitboxes with no look-direction beam. */
public final class HitboxRenderer {
    private static final RenderLayer LAYER=RenderLayers.lines();
    private static final double MAX_DISTANCE=40.0D;
    private static final double SEARCH_DISTANCE=48.0D;
    private static List<Entity> cachedEntities=List.of();
    private static long lastScanTick=Long.MIN_VALUE;
    private static net.minecraft.world.World cachedWorld;
    private HitboxRenderer(){}

    public static void register(){WorldRenderEvents.END_MAIN.register(HitboxRenderer::render);}

    private static void render(WorldRenderContext context){
        Veyra.load();
        if(!Veyra.enabled[37])return;
        MinecraftClient client=MinecraftClient.getInstance();
        if(client.player==null||client.world==null)return;
        var camera=client.gameRenderer.getCamera();
        if(camera==null)return;
        Vec3d cameraPos=camera.getCameraPos();
        long worldTick=client.world.getTime();
        if(cachedWorld!=client.world || worldTick-lastScanTick>=4 || worldTick<lastScanTick){
            Box search=new Box(cameraPos.x-SEARCH_DISTANCE,cameraPos.y-SEARCH_DISTANCE,cameraPos.z-SEARCH_DISTANCE,
                    cameraPos.x+SEARCH_DISTANCE,cameraPos.y+SEARCH_DISTANCE,cameraPos.z+SEARCH_DISTANCE);
            cachedEntities=client.world.getEntitiesByClass(Entity.class,search,Entity::isAlive);
            cachedWorld=client.world;
            lastScanTick=worldTick;
        }
        var queue=context.commandQueue();
        var matrices=context.matrices();
        if(queue==null||matrices==null)return;
        int color=Veyra.hitboxColor();
        float r=((color>>>16)&255)/255.0F,g=((color>>>8)&255)/255.0F,b=(color&255)/255.0F;
        for(Entity entity:cachedEntities){
            if(!entity.isAlive() || !isCategoryEnabled(entity))continue;
            if(entity==client.player&&client.options.getPerspective().isFirstPerson())continue;
            if(entity.squaredDistanceTo(cameraPos)>MAX_DISTANCE*MAX_DISTANCE)continue;
            Box bounds=entity.getBoundingBox().offset(-cameraPos.x,-cameraPos.y,-cameraPos.z);
            matrices.push();
            queue.submitCustom(matrices,LAYER,(entry,consumer)->{
                drawWireBox(entry,consumer,bounds,r,g,b);
                if(Veyra.hitboxEyeLine && entity instanceof LivingEntity living) drawLookDirection(entry,consumer,living,cameraPos,r,g,b);
            });
            matrices.pop();
        }
    }

    private static boolean isCategoryEnabled(Entity entity){
        if(entity instanceof PlayerEntity)return Veyra.hitboxTypes[0];
        if(entity instanceof HostileEntity)return Veyra.hitboxTypes[1];
        if(entity instanceof AnimalEntity)return Veyra.hitboxTypes[2];
        if(entity instanceof ItemEntity)return Veyra.hitboxTypes[3];
        if(entity instanceof ProjectileEntity)return Veyra.hitboxTypes[4];
        if(entity instanceof VehicleEntity)return Veyra.hitboxTypes[5];
        if(entity instanceof ArmorStandEntity)return Veyra.hitboxTypes[6];
        // Villagers, golems, fish, bats, and other non-hostile living entities
        // belong to the passive category instead of silently falling into "Other".
        if(entity instanceof LivingEntity)return Veyra.hitboxTypes[2];
        return Veyra.hitboxTypes[7];
    }

    private static void drawLookDirection(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,LivingEntity entity,Vec3d cameraPos,float r,float g,float b){
        Vec3d start=entity.getEyePos().subtract(cameraPos);
        Vec3d end=start.add(entity.getRotationVec(1.0F).normalize().multiply(1.35D));
        drawSegment(m,v,start,end,r,g,b);
    }

    /** Submit twelve true line primitives: no filled side strips or double-sided rectangles. */
    private static void drawWireBox(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Box q,float r,float g,float b){
        Vec3d[] p={
            new Vec3d(q.minX,q.minY,q.minZ),new Vec3d(q.maxX,q.minY,q.minZ),
            new Vec3d(q.maxX,q.minY,q.maxZ),new Vec3d(q.minX,q.minY,q.maxZ),
            new Vec3d(q.minX,q.maxY,q.minZ),new Vec3d(q.maxX,q.maxY,q.minZ),
            new Vec3d(q.maxX,q.maxY,q.maxZ),new Vec3d(q.minX,q.maxY,q.maxZ)
        };
        int[][] edges={{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        for(int[] edge:edges)drawSegment(m,v,p[edge[0]],p[edge[1]],r,g,b);
    }

    private static void drawSegment(net.minecraft.client.util.math.MatrixStack.Entry m,VertexConsumer v,Vec3d a,Vec3d b,float r,float g,float bl){
        Vec3d normal=b.subtract(a).normalize();
        v.vertex(m,(float)a.x,(float)a.y,(float)a.z).color(r,g,bl,1.0F)
                .normal(m,(float)normal.x,(float)normal.y,(float)normal.z);
        v.vertex(m,(float)b.x,(float)b.y,(float)b.z).color(r,g,bl,1.0F)
                .normal(m,(float)normal.x,(float)normal.y,(float)normal.z);
    }
}
