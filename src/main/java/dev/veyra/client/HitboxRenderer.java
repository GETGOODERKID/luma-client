package dev.veyra.client;

import com.mojang.blaze3d.platform.DepthTestFunction;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Lightweight Veyra-owned entity hitbox renderer; it does not toggle Minecraft's F3+B debug mode. */
public final class HitboxRenderer {
    private static final RenderLayer LAYER = createLayer();
    private static final double MAX_DISTANCE = 48.0D;
    private static final float EDGE = 0.009F;

    private HitboxRenderer() {}

    private static RenderLayer createLayer() {
        var pipeline = RenderPipelinesAccessorBridge.positionColorPipeline();
        return RenderLayerInvokerBridge.layer(
                "veyra_hitbox_wire",
                RenderSetup.builder(pipeline).translucent().build()
        );
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(HitboxRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        Veyra.load();
        if (!Veyra.enabled[37]) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        var camera = client.gameRenderer.getCamera();
        if (camera == null) return;
        Vec3d cameraPos = camera.getCameraPos();
        Box search = new Box(
                cameraPos.x - MAX_DISTANCE, cameraPos.y - MAX_DISTANCE, cameraPos.z - MAX_DISTANCE,
                cameraPos.x + MAX_DISTANCE, cameraPos.y + MAX_DISTANCE, cameraPos.z + MAX_DISTANCE
        );
        List<Entity> entities = client.world.getEntitiesByClass(Entity.class, search, Entity::isAlive);
        var queue = context.commandQueue();
        var matrices = context.matrices();
        if (queue == null || matrices == null) return;

        Entity targeted = client.crosshairTarget instanceof EntityHitResult hit ? hit.getEntity() : null;
        for (Entity entity : entities) {
            if (entity == client.player && client.options.getPerspective().isFirstPerson()) continue;
            if (entity.squaredDistanceTo(cameraPos) > MAX_DISTANCE * MAX_DISTANCE) continue;

            Box bounds = entity.getBoundingBox().offset(-cameraPos.x, -cameraPos.y, -cameraPos.z);
            int color = colorFor(entity, entity == targeted);
            float red = ((color >>> 16) & 255) / 255.0F;
            float green = ((color >>> 8) & 255) / 255.0F;
            float blue = (color & 255) / 255.0F;

            matrices.push();
            queue.submitCustom(matrices, LAYER, (entry, consumer) -> {
                drawWireBox(entry, consumer, bounds, red, green, blue, 0.96F);
                if (Veyra.hitboxEyeLine && entity instanceof LivingEntity living) {
                    drawLookDirection(entry, consumer, living, cameraPos);
                }
            });
            matrices.pop();
        }
    }

    private static int colorFor(Entity entity, boolean targeted) {
        if (targeted) return 0xFFFFC857;
        if (entity instanceof PlayerEntity) return 0xFF55DFFF;
        if (entity instanceof HostileEntity) return 0xFFFF626D;
        if (entity instanceof PassiveEntity) return 0xFF63E6A1;
        if (entity instanceof ItemEntity) return 0xFFB68CFF;
        return 0xFFE5EAF2;
    }

    private static void drawWireBox(net.minecraft.client.util.math.MatrixStack.Entry matrices,
                                    VertexConsumer consumer, Box box,
                                    float red, float green, float blue, float alpha) {
        double x1=box.minX, y1=box.minY, z1=box.minZ;
        double x2=box.maxX, y2=box.maxY, z2=box.maxZ;
        double t=EDGE;

        for (double y : new double[]{y1,y2})
            for (double z : new double[]{z1,z2})
                prism(consumer,matrices,x1,y-t,z-t,x2,y+t,z+t,red,green,blue,alpha);
        for (double x : new double[]{x1,x2})
            for (double z : new double[]{z1,z2})
                prism(consumer,matrices,x-t,y1,z-t,x+t,y2,z+t,red,green,blue,alpha);
        for (double x : new double[]{x1,x2})
            for (double y : new double[]{y1,y2})
                prism(consumer,matrices,x-t,y-t,z1,x+t,y+t,z2,red,green,blue,alpha);
    }

    private static void drawLookDirection(net.minecraft.client.util.math.MatrixStack.Entry matrices,
                                          VertexConsumer consumer, LivingEntity entity, Vec3d cameraPos) {
        Vec3d start=entity.getEyePos().subtract(cameraPos);
        Vec3d direction=entity.getRotationVec(1.0F).normalize().multiply(0.72D);
        Vec3d end=start.add(direction);
        Vec3d side=direction.crossProduct(new Vec3d(0,1,0));
        if(side.lengthSquared()<1.0E-5D)side=new Vec3d(1,0,0);
        side=side.normalize().multiply(0.012D);
        Vec3d a=start.add(side), b=start.subtract(side), c=end.subtract(side), d=end.add(side);
        quad(consumer,matrices,
                (float)a.x,(float)a.y,(float)a.z,
                (float)b.x,(float)b.y,(float)b.z,
                (float)c.x,(float)c.y,(float)c.z,
                (float)d.x,(float)d.y,(float)d.z,
                1.0F,0.79F,0.34F,0.96F);
    }

    private static void prism(VertexConsumer consumer, net.minecraft.client.util.math.MatrixStack.Entry m,
                              double x1,double y1,double z1,double x2,double y2,double z2,
                              float r,float g,float b,float a) {
        quad(consumer,m,(float)x1,(float)y1,(float)z1,(float)x2,(float)y1,(float)z1,
                (float)x2,(float)y2,(float)z1,(float)x1,(float)y2,(float)z1,r,g,b,a);
        quad(consumer,m,(float)x1,(float)y1,(float)z2,(float)x1,(float)y2,(float)z2,
                (float)x2,(float)y2,(float)z2,(float)x2,(float)y1,(float)z2,r,g,b,a);
        quad(consumer,m,(float)x1,(float)y1,(float)z1,(float)x1,(float)y1,(float)z2,
                (float)x2,(float)y1,(float)z2,(float)x2,(float)y1,(float)z1,r,g,b,a);
        quad(consumer,m,(float)x1,(float)y2,(float)z1,(float)x2,(float)y2,(float)z1,
                (float)x2,(float)y2,(float)z2,(float)x1,(float)y2,(float)z2,r,g,b,a);
        quad(consumer,m,(float)x1,(float)y1,(float)z1,(float)x1,(float)y2,(float)z1,
                (float)x1,(float)y2,(float)z2,(float)x1,(float)y1,(float)z2,r,g,b,a);
        quad(consumer,m,(float)x2,(float)y1,(float)z1,(float)x2,(float)y1,(float)z2,
                (float)x2,(float)y2,(float)z2,(float)x2,(float)y2,(float)z1,r,g,b,a);
    }

    private static void quad(VertexConsumer consumer, net.minecraft.client.util.math.MatrixStack.Entry matrices,
                             float x1,float y1,float z1,float x2,float y2,float z2,
                             float x3,float y3,float z3,float x4,float y4,float z4,
                             float red,float green,float blue,float alpha) {
        consumer.vertex(matrices,x1,y1,z1).color(red,green,blue,alpha);
        consumer.vertex(matrices,x2,y2,z2).color(red,green,blue,alpha);
        consumer.vertex(matrices,x3,y3,z3).color(red,green,blue,alpha);
        consumer.vertex(matrices,x1,y1,z1).color(red,green,blue,alpha);
        consumer.vertex(matrices,x3,y3,z3).color(red,green,blue,alpha);
        consumer.vertex(matrices,x4,y4,z4).color(red,green,blue,alpha);
    }

    /** Local bridges keep this renderer independent from the mixin accessor implementation. */
    private static final class RenderPipelinesAccessorBridge {
        static com.mojang.blaze3d.pipeline.RenderPipeline positionColorPipeline() {
            return dev.veyra.client.mixin.RenderPipelinesAccessor.getPositionColorSnippet();
        }
    }
    private static final class RenderLayerInvokerBridge {
        static RenderLayer layer(String name, RenderSetup setup) {
            return dev.veyra.client.mixin.RenderLayerInvoker.invoke(name,setup);
        }
    }
}
