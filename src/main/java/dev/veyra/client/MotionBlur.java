package dev.veyra.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Veyra camera-motion blur.
 *
 * The effect uses Minecraft 1.21.11's GPU command encoder and render-pass API.
 * It renders into a separate framebuffer and only copies the completed result
 * back to the scene target. It never reads or writes whichever raw OpenGL
 * framebuffer happens to be bound during world rendering.
 */
public final class MotionBlur {
    private static final int UNIFORM_BYTES = 16;
    private static RenderPipeline pipeline;
    private static SimpleFramebuffer scratchTarget;
    private static GpuBuffer configBuffer;
    private static GpuSampler sampler;
    private static int targetWidth = -1, targetHeight = -1;
    private static boolean cameraValid, failed;
    private static Object lastWorld;
    private static float previousYaw, previousPitch;
    private static long previousFrameNanos;

    private MotionBlur() {}

    private static float wrapDegrees(float value) {
        value %= 360.0f;
        if (value >= 180.0f) value -= 360.0f;
        if (value < -180.0f) value += 360.0f;
        return value;
    }

    private static RenderPipeline pipeline() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder()
                .withLocation(Identifier.of("veyra_client", "motion_blur"))
                .withVertexShader("core/screenquad")
                .withFragmentShader(Identifier.of("veyra_client", "post/motion_blur"))
                .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withColorWrite(true, true)
                .withSampler("DiffuseSampler")
                .withUniform("MotionBlurConfig", UniformType.UNIFORM_BUFFER)
                .build();
        }
        return pipeline;
    }

    private static GpuSampler sampler() {
        if (sampler == null) {
            sampler = RenderSystem.getDevice().createSampler(
                AddressMode.CLAMP_TO_EDGE,
                AddressMode.CLAMP_TO_EDGE,
                FilterMode.LINEAR,
                FilterMode.LINEAR,
                1,
                OptionalDouble.empty()
            );
        }
        return sampler;
    }

    private static GpuBuffer configBuffer() {
        if (configBuffer == null) {
            configBuffer = RenderSystem.getDevice().createBuffer(
                () -> "Veyra Motion Blur Config",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE,
                UNIFORM_BYTES
            );
        }
        return configBuffer;
    }

    private static boolean ensureScratchTarget(int width, int height) {
        if (scratchTarget != null && width == targetWidth && height == targetHeight) return true;

        if (scratchTarget != null) {
            scratchTarget.delete();
            scratchTarget = null;
        }

        scratchTarget = new SimpleFramebuffer("Veyra Motion Blur", width, height, false);
        targetWidth = width;
        targetHeight = height;
        cameraValid = false;
        previousFrameNanos = 0L;
        return scratchTarget.getColorAttachment() != null
            && scratchTarget.getColorAttachmentView() != null;
    }

    private static void uploadConfig(float velocityX, float velocityY, float samples, float jitter) {
        try (var mapped = RenderSystem.getDevice().createCommandEncoder()
                .mapBuffer(configBuffer(), false, true)) {
            mapped.data().putFloat(velocityX).putFloat(velocityY).putFloat(samples).putFloat(jitter);
        }
    }

    /** Called at the end of world rendering, before the first-person hand and HUD. */
    public static void captureWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Veyra.enabled[36] || client.player == null || client.world == null) {
            // A transient render-target/resource failure should not permanently
            // disable the module. Toggling it off resets the one-shot failure guard.
            failed = false;
            cameraValid = false;
            previousFrameNanos = 0L;
            lastWorld = client.world;
            return;
        }
        if (failed) return;
        if (lastWorld != client.world) {
            lastWorld = client.world;
            cameraValid = false;
            previousFrameNanos = 0L;
        }

        Camera camera = client.gameRenderer.getCamera();
        if (camera == null || !camera.isReady() || camera.isThirdPerson()) {
            cameraValid = false;
            previousFrameNanos = 0L;
            return;
        }

        float yaw = camera.getYaw();
        float pitch = camera.getPitch();
        long now = System.nanoTime();

        if (!cameraValid) {
            previousYaw = yaw;
            previousPitch = pitch;
            previousFrameNanos = now;
            cameraValid = true;
            return;
        }

        float deltaYaw = wrapDegrees(yaw - previousYaw);
        float deltaPitch = pitch - previousPitch;
        previousYaw = yaw;
        previousPitch = pitch;

        float strength = Math.max(0.0f, Math.min(1.0f, Veyra.motionBlurStrength / 0.85f));
        if (strength <= 0.001f || (Math.abs(deltaYaw) < 0.015f && Math.abs(deltaPitch) < 0.015f)) {
            previousFrameNanos = now;
            return;
        }

        Framebuffer mainTarget = client.getFramebuffer();
        int width = mainTarget.textureWidth;
        int height = mainTarget.textureHeight;
        if (width < 1 || height < 1 || mainTarget.getColorAttachment() == null
                || mainTarget.getColorAttachmentView() == null) return;

        try {
            RenderSystem.assertOnRenderThread();
            if (!ensureScratchTarget(width, height)) return;

            float frameScale = 1.0f;
            if (previousFrameNanos != 0L) {
                float dt = Math.max(0.001f, Math.min(0.1f, (now - previousFrameNanos) / 1_000_000_000.0f));
                frameScale = (1.0f / 240.0f) / dt;
            }
            previousFrameNanos = now;

            float fov = Math.max(1.0f, client.options.getFov().getValue().floatValue());
            float aspect = (float) width / (float) height;
            float horizontalFov = (float) Math.toDegrees(
                2.0 * Math.atan(Math.tan(Math.toRadians(fov * 0.5)) * aspect)
            );
            horizontalFov = Math.max(1.0f, horizontalFov);

            float velocityX = -(deltaYaw / horizontalFov) * frameScale;
            float velocityY = (deltaPitch / fov) * frameScale;
            float maxLength = 0.08f * strength;
            float magnitude = (float) Math.sqrt(velocityX * velocityX + velocityY * velocityY);
            if (magnitude > maxLength && magnitude > 0.000001f) {
                float scale = maxLength / magnitude;
                velocityX *= scale;
                velocityY *= scale;
            }

            float pixelMotion = (float) Math.sqrt(
                velocityX * velocityX * width * width + velocityY * velocityY * height * height
            );
            int maxSamples = 4 + Math.round(Math.max(0, Math.min(100, Veyra.motionBlurPerformance)) * 0.20f);
            // Keep low-motion frames cheap while allowing the selected quality budget to scale to 24 taps.
            int sampleCount = Math.max(4, Math.min(maxSamples, (int) Math.ceil(pixelMotion) + 4));
            uploadConfig(velocityX, velocityY, sampleCount, 1.0f);

            GpuTexture source = mainTarget.getColorAttachment();
            GpuTexture destination = scratchTarget.getColorAttachment();
            if (source == null || destination == null || source == destination) return;

            // Keep an untouched copy in the scratch target first. If pipeline setup or
            // drawing fails, the main framebuffer is never overwritten with bad output.
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToTexture(source, destination, 0, 0, 0, 0, 0, width, height);

            try (RenderPass pass = encoder.createRenderPass(
                    () -> "Veyra/Motion Blur",
                    scratchTarget.getColorAttachmentView(),
                    OptionalInt.empty())) {
                pass.setPipeline(pipeline());
                pass.bindTexture("DiffuseSampler", mainTarget.getColorAttachmentView(), sampler());
                pass.setUniform("MotionBlurConfig", configBuffer());
                pass.draw(0, 3);
            }

            // Submit the completed pass result back only after the render pass closes.
            encoder.copyTextureToTexture(destination, source, 0, 0, 0, 0, 0, width, height);
        } catch (RuntimeException exception) {
            failed = true;
            cameraValid = false;
            System.err.println("[Veyra] Motion blur disabled after render-pass failure: " + exception);
        }
    }

    /** The world pass handles blur; this hook intentionally does nothing. */
    public static void render(DrawContext context) {}
}
