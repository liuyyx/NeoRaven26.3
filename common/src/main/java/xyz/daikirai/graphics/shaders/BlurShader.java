// Ported from Epsilon by NekoyaHouse (GPL-3.0); see NOTICE.md.
package xyz.daikirai.graphics.shaders;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicGpuDataStorage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import xyz.daikirai.graphics.LuminBindGroupLayouts;
import xyz.daikirai.graphics.LuminRenderSystem;

import java.nio.ByteBuffer;
import java.util.Optional;

/** RenderPearl full-screen blur pass used by the Onyx glass material. */
public final class BlurShader {
    public static final BlurShader INSTANCE = new BlurShader();

    private static final int MAX_SEGMENTS = 64;
    private static final Identifier BLUR_PATH = id("blur");
    private static final int UNIFORMS_SIZE = blurUniformsSize();

    private RenderPipeline pipeline;
    private TextureTarget input;
    /** The world-only snapshot used by every glass surface in the current GUI frame. */
    private TextureTarget scene;
    private boolean sceneCaptured;
    /** Set by the previous frame's glass pass, so idle frames skip the full-screen copy. */
    private boolean sceneRequested;

    private BlurShader() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("neoraven", path);
    }

    public static boolean available() {
        try {
            return RenderSystem.getDevice() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Copies the main target once, before any GUI is recorded. Using the live main target from
     * inside a glass surface would bake the HUD or the ClickGUI itself into the blur.
     */
    public void captureScene() {
        if (!sceneRequested) {
            return;
        }
        sceneRequested = false;
        sceneCaptured = false;
        try {
            if (!available()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            if (main == null || main.getColorTexture() == null || main.width <= 0 || main.height <= 0) {
                return;
            }
            if (scene == null) {
                scene = new TextureTarget("NeoRaven Blur Scene", main.width, main.height,
                        GpuFormat.RGBA8_UNORM, null);
            } else if (scene.width != main.width || scene.height != main.height) {
                scene.resize(main.width, main.height);
            }
            if (scene.getColorTexture() == null) {
                return;
            }
            com.mojang.renderpearl.api.commands.CommandEncoder encoder =
                    RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToTexture(
                    main.getColorTexture(), scene.getColorTexture(), 0, 0, 0, 0, 0,
                    main.width, main.height);
            // This encoder has no render pass to close, so the copy would otherwise stay
            // unsubmitted. The glass pass samples this texture in the same GUI frame.
            encoder.submit();
            sceneCaptured = true;
        } catch (Throwable ignored) {
            sceneCaptured = false;
        }
    }

    /** Remembers that the next GUI frame needs a fresh world-only snapshot. */
    public static void requestScene() {
        INSTANCE.sceneRequested = true;
    }

    private void ensureProgram() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(id("pipeline/blur"))
                    .withVertexShader(BLUR_PATH)
                    .withFragmentShader(BLUR_PATH)
                    .withBindGroupLayout(LuminBindGroupLayouts.BLUR)
                    .withBindGroupLayout(LuminBindGroupLayouts.INPUT_SAMPLER)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .build();
        }
    }

    public boolean render(float x, float y, float width, float height, float radius, float blurStrength) {
        return render(x, y, width, height, radius, radius, radius, radius, blurStrength);
    }

    public boolean render(float x, float y, float width, float height,
                          float rTL, float rTR, float rBR, float rBL, float blurStrength) {
        return render(null, x, y, width, height, rTL, rTR, rBR, rBL, blurStrength);
    }

    private boolean render(LuminRenderSystem.LuminRenderTarget source,
                           float x, float y, float width, float height,
                           float rTL, float rTR, float rBR, float rBL, float blurStrength) {
        if (!available() || width <= 0.0F || height <= 0.0F) {
            return false;
        }
        ensureProgram();
        Minecraft mc = Minecraft.getInstance();
        RenderTarget mainTarget = mc.gameRenderer.mainRenderTarget();
        LuminRenderSystem.LuminRenderTarget activeTarget = LuminRenderSystem.getActiveTarget();
        boolean useScene = source == null && sceneCaptured && scene != null
                && scene.getColorTexture() != null;
        GpuTexture sourceTexture = source != null ? source.colorTexture()
                : useScene ? scene.getColorTexture() : mainTarget.getColorTexture();
        int sourceWidth = source != null ? source.width()
                : useScene ? scene.width : mainTarget.width;
        int sourceHeight = source != null ? source.height()
                : useScene ? scene.height : mainTarget.height;
        GpuTexture targetTexture = activeTarget == null ? mainTarget.getColorTexture() : activeTarget.colorTexture();
        GpuTextureView targetView = activeTarget == null ? mainTarget.getColorTextureView() : activeTarget.colorView();
        int targetHeight = activeTarget == null ? mainTarget.height : activeTarget.height();
        if (sourceWidth <= 0 || sourceHeight <= 0 || targetTexture == null || targetView == null) {
            return false;
        }
        if (input == null) {
            input = new TextureTarget("NeoRaven Blur Input", sourceWidth, sourceHeight, GpuFormat.RGBA8_UNORM, null);
        } else if (input.width != sourceWidth || input.height != sourceHeight) {
            input.resize(sourceWidth, sourceHeight);
        }
        if (input.getColorTexture() == null || input.getColorTextureView() == null) {
            return false;
        }

        float scale = (float) LuminRenderSystem.getGuiScale();
        float pxX = x * scale;
        float pxY = targetHeight - (y + height) * scale;
        float pxW = width * scale;
        float pxH = height * scale;
        float rTLPx = Math.max(0.0F, rTL * scale);
        float rTRPx = Math.max(0.0F, rTR * scale);
        float rBRPx = Math.max(0.0F, rBR * scale);
        float rBLPx = Math.max(0.0F, rBL * scale);
        float quality = Math.max(0.0F, blurStrength);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(sourceTexture, input.getColorTexture(), 0, 0, 0, 0, 0,
                sourceWidth, sourceHeight);
        requestScene();
        GpuBufferSlice uniforms = LuminRenderSystem.writeDynamicUniform(
                "blur_uniforms", "NeoRaven Blur UBO", UNIFORMS_SIZE, 16,
                new BlurUniforms(sourceWidth, sourceHeight, quality, pxW, pxH, pxX, pxY,
                        rTLPx, rTRPx, rBRPx, rBLPx));
        try (RenderPass pass = encoder.createRenderPass(() -> "NeoRaven Blur", targetView, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("BlurUniforms", uniforms);
            pass.setUniform("InputSampler", input.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
        return true;
    }

    private static int blurUniformsSize() {
        return new Std140SizeCalculator().putVec3().putVec4().putVec4().putVec4().get();
    }

    private record BlurUniforms(float width, float height, float quality,
                                float rectWidth, float rectHeight, float rectX, float rectY,
                                float radiusTopLeft, float radiusTopRight,
                                float radiusBottomRight, float radiusBottomLeft)
            implements DynamicGpuDataStorage.DynamicGpuData {
        @Override
        public void write(ByteBuffer buffer) {
            Std140Builder.intoBuffer(buffer)
                    .putVec3(width, height, quality)
                    .putVec4(rectWidth, rectHeight, rectX, rectY)
                    .putVec4(radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft)
                    .putVec4(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }
}
