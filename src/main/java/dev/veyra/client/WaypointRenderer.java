package dev.veyra.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;

/** Renders saved waypoints as world-space labels instead of HUD text. */
public final class WaypointRenderer {
    private WaypointRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(WaypointRenderer::render);
    }

    private static void render(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {
        MinecraftClient client=MinecraftClient.getInstance();
        if(!Veyra.enabled[35] || client.player==null || client.world==null
                || context.matrices()==null || context.consumers()==null) return;

        var camera=client.gameRenderer.getCamera();
        var cameraPos=camera.getCameraPos();
        String dimension=client.world.getRegistryKey().getValue().toString();
        var matrices=context.matrices();
        var consumers=context.consumers();
        int rendered=0;

        for(Veyra.Waypoint waypoint:Veyra.waypoints()) {
            if(!waypoint.dimension().equals(dimension)) continue;
            double dx=waypoint.x()+0.5-cameraPos.x;
            double dy=waypoint.y()+2.2-cameraPos.y;
            double dz=waypoint.z()+0.5-cameraPos.z;
            double distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
            if(distance>256.0) continue;

            String label="◆ "+waypoint.name()+"  ·  "+Math.round(distance)+"m";
            int width=client.textRenderer.getWidth(label);
            matrices.push();
            matrices.translate(dx,dy,dz);
            matrices.multiply(camera.getRotation());
            matrices.scale(-0.025f,-0.025f,0.025f);
            client.textRenderer.draw(label,-width/2f,0,0xFFFFD77A,true,
                    matrices.peek().getPositionMatrix(),consumers,
                    TextRenderer.TextLayerType.SEE_THROUGH,0xA0101218,0xF000F0);
            matrices.pop();
            if(++rendered>=16) break;
        }
    }
}
