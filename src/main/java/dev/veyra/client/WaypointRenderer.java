package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

/**
 * Renders saved waypoints through walls using Minecraft's 1.21.11 ordered
 * world-render command queue. This is the same render path used by modern
 * 1.21.10+ waypoint implementations.
 */
public final class WaypointRenderer {
    private static final double MIN_RENDER_DISTANCE = 2.5D;
    private static final double MAX_RENDER_DISTANCE = 128.0D;
    private static final float BASE_LABEL_SCALE = 0.025F;
    private static final float MAX_LABEL_SCALE = 0.20F;
    private static final int BACKGROUND_COLOR = 0x8A202630;

    private WaypointRenderer() {}

    public static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(WaypointRenderer::render);
    }

    private static void render(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Veyra.enabled[35] || client.player == null || client.world == null) return;

        var matrices = context.matrices();
        OrderedRenderCommandQueue commandQueue = context.commandQueue();
        var cameraState = context.worldState().cameraRenderState;
        var camera = client.gameRenderer.getCamera();
        if (matrices == null || commandQueue == null || cameraState == null || camera == null) return;

        Vec3d cameraPos = camera.getCameraPos();
        Vec3d playerPos = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        Vec3d fallbackDirection = horizontalOrDefault(client.player.getRotationVec(1.0F));
        String currentDimension = client.world.getRegistryKey().getValue().toString();

        int rendered = 0;
        for (Veyra.Waypoint waypoint : Veyra.waypoints()) {
            if (!waypoint.dimension().equals(currentDimension)) continue;

            Vec3d waypointPos = new Vec3d(waypoint.x() + 0.5D, waypoint.y() + 1.35D, waypoint.z() + 0.5D);
            Vec3d labelPosition = new Vec3d(
                    waypointPos.x - cameraPos.x,
                    waypointPos.y - cameraPos.y,
                    waypointPos.z - cameraPos.z
            );
            Vec3d renderPosition = clampRenderPosition(labelPosition, fallbackDirection);
            double renderDistance = renderPosition.length();
            double actualDistance = playerPos.distanceTo(new Vec3d(waypoint.x(), waypoint.y(), waypoint.z()));

            MutableText label = Text.literal("◆ " + waypoint.name())
                    .formatted(Formatting.GOLD)
                    .append(Text.literal("  " + Math.round(actualDistance) + "m").formatted(Formatting.GRAY));

            matrices.push();
            matrices.translate(renderPosition.x, renderPosition.y, renderPosition.z);
            matrices.multiply(cameraState.orientation);

            float scale = labelScale(renderDistance);
            matrices.scale(scale, -scale, scale);

            float textX = -client.textRenderer.getWidth(label) / 2.0F;
            commandQueue.submitText(
                    matrices,
                    textX,
                    0.0F,
                    label.asOrderedText(),
                    false,
                    TextRenderer.TextLayerType.SEE_THROUGH,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    0xFFFFFFFF,
                    BACKGROUND_COLOR,
                    0
            );
            matrices.pop();

            if (++rendered >= 32) break;
        }
    }

    private static float labelScale(double distance) {
        double scaledDistance = Math.max(MIN_RENDER_DISTANCE, Math.min(MAX_RENDER_DISTANCE, distance));
        float scale = BASE_LABEL_SCALE * (float) (scaledDistance / 16.0D);
        return Math.max(BASE_LABEL_SCALE, Math.min(MAX_LABEL_SCALE, scale));
    }

    private static Vec3d clampRenderPosition(Vec3d position, Vec3d fallbackDirection) {
        double distance = position.length();
        if (distance <= 0.0001D) {
            return fallbackDirection.multiply(MIN_RENDER_DISTANCE);
        }
        if (distance < MIN_RENDER_DISTANCE) {
            Vec3d horizontal = new Vec3d(position.x, 0.0D, position.z);
            if (horizontal.lengthSquared() > 0.01D) {
                return position.multiply(MIN_RENDER_DISTANCE / distance);
            }
            return fallbackDirection.multiply(MIN_RENDER_DISTANCE)
                    .add(0.0D, Math.max(-0.75D, Math.min(0.75D, position.y)), 0.0D);
        }
        if (distance <= MAX_RENDER_DISTANCE) return position;
        return position.multiply(MAX_RENDER_DISTANCE / distance);
    }

    private static Vec3d horizontalOrDefault(Vec3d direction) {
        Vec3d horizontal = new Vec3d(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSquared() <= 0.0001D) {
            return new Vec3d(0.0D, 0.0D, 1.0D);
        }
        return horizontal.normalize();
    }
}
