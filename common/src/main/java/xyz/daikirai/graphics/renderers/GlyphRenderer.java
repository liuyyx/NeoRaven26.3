// Ported from Epsilon's Lumin text renderer design (GPL-3.0); see NOTICE.md.
package xyz.daikirai.graphics.renderers;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.util.ARGB;
import org.lwjgl.system.MemoryUtil;
import xyz.daikirai.graphics.LuminRenderPipelines;
import xyz.daikirai.graphics.LuminRenderSystem;
import xyz.daikirai.graphics.buffer.LuminRingBuffer;
import xyz.daikirai.gui.onyx.render.TtfFont;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/** Batches the existing Onyx TTF atlas into RenderPearl quads. */
public final class GlyphRenderer {
    private static final int STRIDE = 24;
    private static final long GLYPH_BYTES = STRIDE * 4L;

    private final Map<TtfFont, Batch> batches = new IdentityHashMap<TtfFont, Batch>();
    private boolean scissorEnabled;
    private int scissorX;
    private int scissorY;
    private int scissorW;
    private int scissorH;

    public void addGlyph(TtfFont font, TtfFont.Glyph glyph, float x, float baseline,
                         float factor, int color, boolean italic) {
        if (glyph == null || glyph.isEmpty() || color >>> 24 == 0) {
            return;
        }
        Batch batch = batches.get(font);
        if (batch == null) {
            batch = new Batch(font);
            batches.put(font, batch);
        }
        batch.buffer.ensureCapacity(batch.offset + GLYPH_BYTES);
        batch.buffer.tryMap();
        int argb = ARGB.toABGR(color);
        float x0 = x + glyph.bearingX * factor;
        float y0 = baseline + glyph.bearingY * factor;
        float x1 = x0 + glyph.width * factor;
        float y1 = y0 + glyph.height * factor;
        float topShear = italic ? (baseline - y0) * 0.2F : 0.0F;
        float bottomShear = italic ? (baseline - y1) * 0.2F : 0.0F;
        long base = MemoryUtil.memAddress(batch.buffer.getMappedBuffer());
        long p = base + batch.offset;
        vertex(p, x0 + topShear, y0, glyph.u0, glyph.v0, argb);
        vertex(p + STRIDE, x0 + bottomShear, y1, glyph.u0, glyph.v1, argb);
        vertex(p + STRIDE * 2L, x1 + bottomShear, y1, glyph.u1, glyph.v1, argb);
        vertex(p + STRIDE * 3L, x1 + topShear, y0, glyph.u1, glyph.v0, argb);
        batch.offset += GLYPH_BYTES;
        batch.vertices += 4;
    }

    private static void vertex(long p, float x, float y, float u, float v, int color) {
        MemoryUtil.memPutFloat(p, x);
        MemoryUtil.memPutFloat(p + 4, y);
        MemoryUtil.memPutFloat(p + 8, 0.0F);
        MemoryUtil.memPutFloat(p + 12, u);
        MemoryUtil.memPutFloat(p + 16, v);
        MemoryUtil.memPutInt(p + 20, color);
    }

    public void setScissor(int x, int y, int width, int height) {
        LuminRenderSystem.ScissorRect rect = ScissorUtils.clampFramebufferScissor(x, y, width, height);
        scissorEnabled = true;
        scissorX = rect.x();
        scissorY = rect.y();
        scissorW = rect.width();
        scissorH = rect.height();
    }

    public void clearScissor() {
        scissorEnabled = false;
    }

    public void draw() {
        if (batches.isEmpty()) {
            return;
        }
        for (Batch batch : batches.values()) {
            if (batch.vertices == 0) {
                continue;
            }
            if (batch.buffer.isMapped()) {
                batch.buffer.unmap();
            }
            TtfFont font = batch.font;
            GpuTextureView view = font.atlasView();
            GpuSampler sampler = font.atlasSampler();
            if (view == null) {
                continue;
            }
            GpuTextureView colorView = LuminRenderSystem.resolveColorView();
            GpuTextureView depthView = LuminRenderSystem.resolveDepthView();
            if (colorView == null) {
                continue;
            }
            int indexCount = batch.vertices / 4 * 6;
            GpuBuffer indexBuffer = LuminRenderSystem.getQuadIndexBuffer(indexCount);
            GpuBufferSlice uniforms = LuminRenderSystem.writeDefaultGuiTransform();
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "NeoRaven TTF", colorView, Optional.empty(),
                    depthView, OptionalDouble.empty())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(LuminRenderPipelines.TTF_FONT_ALPHA));
                if (scissorEnabled) {
                    ScissorUtils.enableScissor(pass, scissorX, scissorY, scissorW, scissorH);
                }
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", uniforms);
                pass.setIndexBuffer(indexBuffer, LuminRenderSystem.getQuadIndexType());
                pass.setVertexBuffer(0, batch.buffer.getGpuBuffer().slice());
                pass.setUniform("Sampler0", view, sampler);
                pass.drawIndexed(indexCount, 1, 0, 0, 0);
            }
        }
        clear();
    }

    public void clear() {
        for (Batch batch : batches.values()) {
            if (batch.buffer.isMapped()) {
                batch.buffer.unmap();
            }
            if (batch.vertices > 0) {
                batch.buffer.rotate();
            }
            batch.offset = 0L;
            batch.vertices = 0;
        }
        batches.clear();
    }

    private static final class Batch {
        final TtfFont font;
        final LuminRingBuffer buffer = new LuminRingBuffer(16 * 1024L, GpuBuffer.USAGE_VERTEX);
        long offset;
        int vertices;

        Batch(TtfFont font) {
            this.font = font;
        }
    }
}
