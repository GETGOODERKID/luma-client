package dev.veyra.client;

import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/**
 * Renders actual camera-facing diamond markers in the world.
 * The custom layer disables depth testing so markers remain visible through terrain.
 */
public final class WaypointRenderer {
    private static final RenderLayer MARKER_LAYER = createMarkerLayer();

    private WaypointRenderer() {}

    private static RenderLayer createMarkerLayer() {
        RenderPipeline pipeline = RenderPipeline.builder(
                    dev.veyra.client.mixin.RenderPipelinesAccessor.getPositionColorSnippet())
                .withLocation(Identifier.of("veyra_client", "waypoint_marker"))
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(false)
                .build();
        return dev.veyra.client.mixin.RenderLayerInvoker.invoke(
                "veyra_waypoint_marker",
                RenderSetup.builder(pipeline).translucent().build()
        );
    }

    public static void register() {
        // END_MAIN is the 1.21.11 drawing hook for world-space custom geometry and text.
        WorldRenderEvents.END_MAIN.register(WaypointRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        Veyra.load();
        if (!Veyra.enabled[35] || client.player == null || client.world == null) return;

        var camera = client.gameRenderer.getCamera();
        if (camera == null) return;

        Vec3d cameraPos = camera.getCameraPos();
        String dimension = client.world.getRegistryKey().getValue().toString();
        OrderedRenderCommandQueue queue = context.commandQueue();
        var matrices = context.matrices();
        if (queue == null || matrices == null) return;

        double maxDistance = (client.options.getViewDistance().getValue() + 2.0D) * 16.0D;
        int rendered = 0;

        for (Veyra.Waypoint waypoint : Veyra.waypoints()) {
            if (!dimension.equals(waypoint.dimension())) continue;

            // Center the marker over the saved block and lift it above the ground.
            double x = waypoint.x() + 0.5D;
            double y = waypoint.y() + 1.65D;
            double z = waypoint.z() + 0.5D;
            double dx = x - cameraPos.x;
            double dy = y - cameraPos.y;
            double dz = z - cameraPos.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > maxDistance) continue;

            // A slim beacon column rises from the exact saved block to the floating diamond.
            // Keep the beam world-vertical; only the diamond and label face the camera.
            matrices.push();
            matrices.translate(dx, waypoint.y() + 1.02D - cameraPos.y, dz);
            queue.submitCustom(matrices, MARKER_LAYER, (entry, vertexConsumer) ->
                    drawBeaconBeam(entry, vertexConsumer, 0.055F, 0.63F, ((Veyra.waypointColor() >>> 16) & 255) / 255.0F, ((Veyra.waypointColor() >>> 8) & 255) / 255.0F, (Veyra.waypointColor() & 255) / 255.0F));
            matrices.pop();

            // Diamond billboard: it always faces the camera and is not hidden by blocks.
            float markerScale = (float) Math.max(1.0D, distance / 96.0D);
            float halfWidth = 0.48F * markerScale;
            float halfHeight = 0.72F * markerScale;
            int markerColor = Veyra.waypointColor();
            float red = ((markerColor >>> 16) & 255) / 255.0F;
            float green = ((markerColor >>> 8) & 255) / 255.0F;
            float blue = (markerColor & 255) / 255.0F;

            matrices.push();
            matrices.translate(dx, dy, dz);
            matrices.multiply(camera.getRotation());
            queue.submitCustom(matrices, MARKER_LAYER, (entry, vertexConsumer) ->
                    drawDiamond(entry, vertexConsumer, halfWidth, halfHeight, red, green, blue, 0.92F));
            matrices.pop();

            // Name and distance are world-space text, not a HUD list.
            float textScale = (float) Math.max(1.0D, distance / 64.0D);
            String label = waypoint.name() + "  " + Math.round(distance) + "m";
            TextRenderer textRenderer = client.textRenderer;
            matrices.push();
            matrices.translate(dx, dy + 0.95D * textScale, dz);
            matrices.multiply(camera.getRotation());
            matrices.scale(0.04F * textScale, -0.04F * textScale, 0.04F * textScale);
            queue.submitText(
                    matrices,
                    -textRenderer.getWidth(label) / 2.0F,
                    0.0F,
                    Text.literal(label).asOrderedText(),
                    false,
                    TextRenderer.TextLayerType.SEE_THROUGH,
                    LightmapTextureManager.pack(15, 15),
                    markerColor,
                    0,
                    0
            );
            matrices.pop();

            if (++rendered >= 32) break;
        }
    }

    private static void drawBeaconBeam(net.minecraft.client.util.math.MatrixStack.Entry matrices,
                                       VertexConsumer consumer, float halfWidth, float height,
                                       float red, float green, float blue) {
        float alpha = 0.58F;
        // Two crossed translucent faces make the beam visible from every viewing angle.
        quad(consumer, matrices, -halfWidth, 0, 0, halfWidth, 0, 0,
                halfWidth, height, 0, -halfWidth, height, 0, red, green, blue, alpha);
        quad(consumer, matrices, 0, 0, -halfWidth, 0, 0, halfWidth,
                0, height, halfWidth, 0, height, -halfWidth, red, green, blue, alpha);
    }

    private static void quad(VertexConsumer consumer, net.minecraft.client.util.math.MatrixStack.Entry matrices,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float red, float green, float blue, float alpha) {
        consumer.vertex(matrices, x1, y1, z1).color(red, green, blue, alpha);
        consumer.vertex(matrices, x2, y2, z2).color(red, green, blue, alpha);
        consumer.vertex(matrices, x3, y3, z3).color(red, green, blue, alpha);
        consumer.vertex(matrices, x1, y1, z1).color(red, green, blue, alpha);
        consumer.vertex(matrices, x3, y3, z3).color(red, green, blue, alpha);
        consumer.vertex(matrices, x4, y4, z4).color(red, green, blue, alpha);
    }

    private static void drawDiamond(net.minecraft.client.util.math.MatrixStack.Entry matrices,
                                    VertexConsumer consumer,
                                    float width, float height,
                                    float red, float green, float blue, float alpha) {
        consumer.vertex(matrices, 0.0F, height, 0.0F).color(red, green, blue, alpha);
        consumer.vertex(matrices, width, 0.0F, 0.0F).color(red, green, blue, alpha);
        consumer.vertex(matrices, 0.0F, -height, 0.0F).color(red, green, blue, alpha);
        consumer.vertex(matrices, -width, 0.0F, 0.0F).color(red, green, blue, alpha);
    }
}
