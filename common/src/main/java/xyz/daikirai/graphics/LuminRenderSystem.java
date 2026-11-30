// Ported from Epsilon by NekoyaHouse (GPL-3.0); see NOTICE.md.
package xyz.daikirai.graphics;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.DynamicGpuDataStorage;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** RenderPearl bridge for the original NeoRaven UI and world-space primitives. */
public final class LuminRenderSystem {
    public static final Projection guiOrthoProjection = new Projection();
    private static final ProjectionMatrixBuffer GUI_PROJECTION = new ProjectionMatrixBuffer("neoraven-gui");
    private static final List<LuminRenderTarget> TARGETS = new ArrayList<LuminRenderTarget>();

    /** The backend never changes after device creation; cache the check for the UI upload paths. */
    public static final boolean IS_VULKAN_BACKEND =
            "Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName());

    private static LuminRenderTarget activeTarget;
    private static long renderFrameId;

    private LuminRenderSystem() {
    }

    public static void beginRenderFrame() {
        renderFrameId++;
    }

    public static long getRenderFrameId() {
        return renderFrameId;
    }

    public static void setActiveTarget(LuminRenderTarget target) {
        activeTarget = target;
    }

    public static LuminRenderTarget getActiveTarget() {
        return activeTarget;
    }

    public static double getGuiScale() {
        return Minecraft.getInstance() == null ? 1.0 : Minecraft.getInstance().getWindow().getGuiScale();
    }

    public static float getScaledWidth() {
        return Minecraft.getInstance() == null ? 0.0F : Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static float getScaledHeight() {
        return Minecraft.getInstance() == null ? 0.0F : Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public static int getScaledWidthInt() {
        return (int) Math.ceil(getScaledWidth());
    }

    public static int getScaledHeightInt() {
        return (int) Math.ceil(getScaledHeight());
    }

    public static void applyOrthoProjection() {
        guiOrthoProjection.setupOrtho(-1000.0F, 1000.0F, getScaledWidth(), getScaledHeight(), true);
        RenderSystem.setProjectionMatrix(GUI_PROJECTION.getBuffer(guiOrthoProjection), ProjectionType.ORTHOGRAPHIC);
    }

    public static GpuTextureView resolveColorView() {
        if (activeTarget != null) {
            return activeTarget.colorView();
        }
        RenderTarget target = Minecraft.getInstance() == null ? null : Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return target == null ? null : target.getColorTextureView();
    }

    public static GpuTextureView resolveDepthView() {
        if (activeTarget != null) {
            return activeTarget.depthView();
        }
        RenderTarget target = Minecraft.getInstance() == null ? null : Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return target == null || !target.hasDepth() ? null : target.getDepthTextureView();
    }

    public static GpuBufferSlice writeTransform(Matrix4fc modelView, Vector4fc colorModulator,
                                                Vector3fc modelOffset, Matrix4fc textureMatrix) {
        return RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView),
                new Vector4f(colorModulator), new Vector3f(modelOffset), new Matrix4f(textureMatrix));
    }

    public static GpuBufferSlice writeDefaultGuiTransform() {
        return writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1, 1, 1, 1),
                new Vector3f(), TextureTransform.DEFAULT_TEXTURING.createMatrix());
    }

    public static QuadRenderingInfo prepareQuadRendering(int vertexCount) {
        return prepareQuadRendering(vertexCount, true);
    }

    public static QuadRenderingInfo prepareQuadRendering(int vertexCount, boolean applyProjection) {
        if (applyProjection) {
            applyOrthoProjection();
        }
        GpuTextureView colorView = resolveColorView();
        GpuTextureView depthView = resolveDepthView();
        if (colorView == null) {
            return null;
        }
        int indexCount = vertexCount / 4 * 6;
        GpuBuffer indexBuffer = getQuadIndexBuffer(indexCount);
        GpuBufferSlice uniforms = writeDefaultGuiTransform();
        return new QuadRenderingInfo(colorView, depthView, getQuadIndexType(), indexBuffer,
                indexCount, uniforms);
    }

    public static GpuBuffer getQuadIndexBuffer(int indexCount) {
        RenderSystem.AutoStorageIndexBuffer indices =
                RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        return indices.getBuffer(indexCount);
    }

    public static IndexType getQuadIndexType() {
        RenderSystem.AutoStorageIndexBuffer indices =
                RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        return indices.type();
    }

    private static final Map<String, DynamicGpuDataStorage<DynamicGpuDataStorage.DynamicGpuData>> UNIFORMS =
            new HashMap<String, DynamicGpuDataStorage<DynamicGpuDataStorage.DynamicGpuData>>();

    @SuppressWarnings("unchecked")
    public static <T extends DynamicGpuDataStorage.DynamicGpuData> GpuBufferSlice writeDynamicUniform(
            String key, String label, int uniformSize, int initialCapacity, T uniform) {
        DynamicGpuDataStorage<T> storage = (DynamicGpuDataStorage<T>) UNIFORMS.computeIfAbsent(key,
                ignored -> (DynamicGpuDataStorage<DynamicGpuDataStorage.DynamicGpuData>)
                        (DynamicGpuDataStorage<?>) new DynamicGpuDataStorageMapped<T>(label, uniformSize,
                                com.mojang.renderpearl.api.buffers.GpuBuffer.USAGE_UNIFORM, initialCapacity));
        return storage.writeData(uniform);
    }

    public static void endDynamicUniformFrame() {
        for (DynamicGpuDataStorage<DynamicGpuDataStorage.DynamicGpuData> storage : UNIFORMS.values()) {
            storage.endFrame();
        }
    }

    public static ScissorRect toFramebufferScissor(float x, float y, float width, float height) {
        int framebufferHeight = Minecraft.getInstance().getWindow().getHeight();
        double scale = getGuiScale();
        return clampScissor((int) Math.round(x * scale), (int) Math.round(framebufferHeight - (y + height) * scale),
                (int) Math.round(width * scale), (int) Math.round(height * scale));
    }

    public static ScissorRect toFramebufferScissor(float x, float y, float width, float height, float guiHeight) {
        int framebufferHeight = Minecraft.getInstance().getWindow().getHeight();
        double scale = getGuiScale();
        return clampScissor((int) Math.round(x * scale), (int) Math.round((guiHeight - y - height) * scale),
                (int) Math.round(width * scale), (int) Math.round(height * scale));
    }

    public static ScissorRect clampScissor(int x, int y, int width, int height) {
        int areaWidth = activeTarget == null ? Minecraft.getInstance().getWindow().getWidth() : activeTarget.width();
        int areaHeight = activeTarget == null ? Minecraft.getInstance().getWindow().getHeight() : activeTarget.height();
        int left = Math.max(0, Math.min(areaWidth, x));
        int top = Math.max(0, Math.min(areaHeight, y));
        int right = Math.max(0, Math.min(areaWidth, x + width));
        int bottom = Math.max(0, Math.min(areaHeight, y + height));
        return new ScissorRect(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
    }

    public static synchronized void destroyAll() {
        for (LuminRenderTarget target : List.copyOf(TARGETS)) {
            target.close();
        }
        TARGETS.clear();
        GUI_PROJECTION.close();
    }

    public record ScissorRect(int x, int y, int width, int height) {
    }

    public record QuadRenderingInfo(GpuTextureView colorView, GpuTextureView depthView,
                                    IndexType indexType, GpuBuffer indexBuffer, int indexCount,
                                    GpuBufferSlice dynamicUniforms) {
    }

    public static final class LuminRenderTarget implements AutoCloseable {
        private GpuTexture colorTexture;
        private GpuTextureView colorView;
        private GpuSampler sampler;
        private GpuTexture depthTexture;
        private GpuTextureView depthView;
        private Identifier identifier;
        private final String name;
        private final boolean useDepth;
        private int width;
        private int height;

        private LuminRenderTarget(String name, int width, int height, boolean useDepth) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.useDepth = useDepth;
            create();
        }

        public static LuminRenderTarget create(String name, int width, int height) {
            return register(new LuminRenderTarget(name, width, height, false));
        }

        public static LuminRenderTarget createWithDepth(String name, int width, int height) {
            return register(new LuminRenderTarget(name, width, height, true));
        }

        private static synchronized LuminRenderTarget register(LuminRenderTarget target) {
            TARGETS.add(target);
            return target;
        }

        private void create() {
            var device = RenderSystem.getDevice();
            colorTexture = device.createTexture("neoraven-rt-color-" + name,
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT
                            | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC,
                    GpuFormat.RGBA8_UNORM, width, height, 1, 1);
            colorView = device.createTextureView(colorTexture);
            if (useDepth) {
                depthTexture = device.createTexture("neoraven-rt-depth-" + name,
                        GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT
                                | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC,
                        GpuFormat.D32_FLOAT, width, height, 1, 1);
                depthView = device.createTextureView(depthTexture);
            }
            sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                    FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());
            identifier = Identifier.fromNamespaceAndPath("neoraven", "lumin_rt_" + name.toLowerCase(java.util.Locale.ROOT));
            Minecraft.getInstance().getTextureManager().register(identifier,
                    new LuminTexture(colorTexture, colorView, sampler, false, false));
        }

        public void resize(int newWidth, int newHeight) {
            if (newWidth == width && newHeight == height) {
                return;
            }
            destroy();
            width = newWidth;
            height = newHeight;
            create();
        }

        public void clear() {
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            if (useDepth) {
                encoder.clearColorAndDepthTextures(colorTexture, new Vector4f(0, 0, 0, 0), depthTexture, 1.0);
            } else {
                encoder.clearColorTexture(colorTexture, new Vector4f(0, 0, 0, 0));
            }
        }

        public Identifier getIdentifier() { return identifier; }
        public GpuTextureView colorView() { return colorView; }
        public GpuTextureView depthView() { return depthView; }
        public GpuTexture colorTexture() { return colorTexture; }
        public GpuSampler sampler() { return sampler; }
        public int width() { return width; }
        public int height() { return height; }

        private void destroy() {
            if (identifier != null) {
                Minecraft.getInstance().getTextureManager().release(identifier);
            }
            if (depthView != null) depthView.close();
            if (depthTexture != null) depthTexture.close();
            if (colorView != null) colorView.close();
            if (colorTexture != null) colorTexture.close();
            if (sampler != null) sampler.close();
        }

        @Override
        public void close() {
            destroy();
            synchronized (LuminRenderSystem.class) {
                TARGETS.remove(this);
            }
        }
    }
}
