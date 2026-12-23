package dev.veyra.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Veyra camera-motion blur.
 *
 * The effect uses Minecraft's render-target / command-encoder path. It renders
 * into a separate GPU target and only copies the completed result back into the
 * main scene target. It deliberately does not read or write whichever raw OpenGL
 * framebuffer happens to be bound during world rendering.
 */
public final class MotionBlur {
    private static final int UNIFORM_BYTES = 16;
    private static RenderPipeline pipeline;
    private static RenderTargetDescriptor targetDescriptor;
    private static RenderTarget scratchTarget;
    private static GpuBuffer configBuffer;
    private static GpuSampler sampler;
    private static int targetWidth = -1, targetHeight = -1;
    private static boolean cameraValid, failed;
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
                .withVertexShader("core/screentriangle")
                .withFragmentShader(Identifier.of("veyra_client", "post/motion_blur"))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withSampler("DiffuseSampler")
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

        if (scratchTarget != null && targetDescriptor != null) {
            targetDescriptor.free(scratchTarget);
            scratchTarget = null;
        }

        targetDescriptor = new RenderTargetDescriptor(width, height, false, 0);
        scratchTarget = targetDescriptor.allocate();
        targetWidth = width;
        targetHeight = height;
        return scratchTarget != null;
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
            cameraValid = false;
            previousFrameNanos = 0L;
            return;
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

        RenderTarget mainTarget = client.getFramebuffer();
        int width = mainTarget.width;
        int height = mainTarget.height;
        if (width < 1 || height < 1 || mainTarget.getColorTexture() == null
                || mainTarget.getColorTextureView() == null) return;

        try {
            RenderSystem.assertOnRenderThread();
            if (!ensureScratchTarget(width, height)) return;

            float frameScale = 1.0f;
            if (previousFrameNanos != 0L) {
                float dt = Math.max(0.001f, Math.min(0.1f, (now - previousFrameNanos) / 1_000_000_000.0f));
                frameScale = (1.0f / 240.0f) / dt;
            }
            previousFrameNanos = now;

            float fov = client.options.getFov().getValue().floatValue();
            fov = Math.max(1.0f, fov);
            float aspect = (float) width / (float) height;
            float horizontalFov = Math.max(1.0f, fov * aspect);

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
            int samples = Veyra.motionBlurQuality ? 20 : 10;
            samples = Math.max(4, Math.min(samples, (int) Math.ceil(pixelMotion) + 4));
            uploadConfig(velocityX, velocityY, samples, 1.0f);

            RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "Veyra/Motion Blur",
                scratchTarget.getColorTextureView(),
                OptionalInt.empty()
            ).close();

            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Veyra/Motion Blur",
                    scratchTarget.getColorTextureView(),
                    OptionalInt.empty())) {
                pass.setPipeline(pipeline());
                pass.bindTexture("DiffuseSampler", mainTarget.getColorTextureView(), sampler());
                pass.setUniform("MotionBlurConfig", configBuffer());
                pass.draw(0, 3);
            }

            var source = scratchTarget.getColorTexture();
            var destination = mainTarget.getColorTexture();
            if (source == null || destination == null) return;
            if (source.getWidth(0) != width || source.getHeight(0) != height
                    || destination.getWidth(0) != width || destination.getHeight(0) != height) return;

            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                source, destination, 0, 0, 0, 0, 0, width, height
            );
        } catch (RuntimeException exception) {
            failed = true;
            cameraValid = false;
            System.err.println("[Veyra] Motion blur disabled after render-pass failure: " + exception);
        }
    }

    /** The world pass handles blur; this hook intentionally does nothing. */
    public static void render(DrawContext context) {}
}
