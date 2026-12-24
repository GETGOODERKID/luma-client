package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

/**
 * Submits waypoint labels through the native 1.21.11 label command path.
 * The HUD tracker in Veyra remains available as a fallback if another renderer
 * changes or replaces the world-render pipeline.
 */
public final class WaypointRenderer {
    private static final double MAX_DISTANCE_SQUARED = 256.0D * 256.0D;

    private WaypointRenderer() {}

    public static void register() {
        // Run after entities so labels cannot be covered by the entity pass.
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(WaypointRenderer::render);
    }

    private static void render(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Veyra.enabled[35] || client.player == null || client.world == null) return;

        OrderedRenderCommandQueue queue = context.commandQueue();
        var matrices = context.matrices();
        CameraRenderState cameraState = context.worldState().cameraRenderState;
        var camera = client.gameRenderer.getCamera();
        if (queue == null || matrices == null || cameraState == null || camera == null) return;

        Vec3d cameraPos = camera.getCameraPos();
        String dimension = client.world.getRegistryKey().getValue().toString();
        int rendered = 0;

        for (Veyra.Waypoint waypoint : Veyra.waypoints()) {
            if (!dimension.equals(waypoint.dimension())) continue;

            Vec3d worldPos = new Vec3d(waypoint.x() + 0.5D, waypoint.y() + 1.25D, waypoint.z() + 0.5D);
            Vec3d relative = worldPos.subtract(cameraPos);
            double distanceSquared = relative.lengthSquared();
            if (distanceSquared < 4.0D || distanceSquared > MAX_DISTANCE_SQUARED) continue;

            Text label = Text.literal("◆ " + waypoint.name())
                    .formatted(Formatting.GOLD)
                    .append(Text.literal("  " + Math.round(Math.sqrt(distanceSquared)) + "m")
                            .formatted(Formatting.GRAY));

            matrices.push();
            matrices.translate(relative.x, relative.y, relative.z);
            queue.submitLabel(
                    matrices,
                    null,
                    0,
                    label,
                    false,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    distanceSquared,
                    cameraState
            );
            matrices.pop();

            if (++rendered >= 32) break;
        }
    }
}
