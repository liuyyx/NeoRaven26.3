package xyz.daikirai.gui.onyx.render;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4fc;
import xyz.daikirai.graphics.LuminRenderPipelines;

import java.util.IdentityHashMap;
import java.util.Map;

/** A BakedGlyph backed by the Onyx TTF atlas, so vanilla Font text can use the ported face. */
public final class TtfBakedGlyph implements BakedGlyph {
    private static final float BOLD_OFFSET = 0.45F;
    private static final float SHADOW_OFFSET = 0.45F;
    private static final Map<TtfFont, RenderType> RENDER_TYPES = new IdentityHashMap<TtfFont, RenderType>();

    private final TtfFont font;
    private final TtfFont.Glyph glyph;
    private final GlyphInfo info;

    private TtfBakedGlyph(TtfFont font, TtfFont.Glyph glyph) {
        this.font = font;
        this.glyph = glyph;
        this.info = new Info(glyph.advance);
    }

    public static BakedGlyph create(TtfFont font, int codepoint) {
        if (font == null || codepoint < Character.MIN_VALUE || codepoint > Character.MAX_VALUE) {
            return null;
        }
        if (font.atlasIdentifier() == null) {
            return null;
        }
        TtfFont.Glyph glyph = font.glyph((char) codepoint);
        return glyph == null || glyph.isEmpty() ? null : new TtfBakedGlyph(font, glyph);
    }

    @Override
    public GlyphInfo info() {
        return info;
    }

    @Override
    public TextRenderable.Styled createGlyph(float x, float y, int color, int shadowColor,
                                             Style style, float boldOffset, float shadowOffset) {
        return new GlyphInstance(x, y, color, shadowColor, style, boldOffset, shadowOffset);
    }

    private RenderType renderType() {
        return RENDER_TYPES.computeIfAbsent(font, f -> RenderType.create("neoraven_ttf",
                RenderSetup.builder(LuminRenderPipelines.TTF_FONT_ALPHA)
                        .withTexture("Sampler0", f.atlasIdentifier(), f::atlasSampler)
                        .createRenderSetup()));
    }

    private void vertex(Matrix4fc pose, VertexConsumer buffer, float x, float y, float z,
                        float u, float v, int color) {
        buffer.addVertex(pose, x, y, z).setUv(u, v).setColor(color);
    }

    private void renderGlyph(Matrix4fc pose, VertexConsumer buffer, GlyphInstance instance,
                             float offsetX, float offsetY, float z, int color) {
        float x0 = instance.x + glyph.bearingX + offsetX;
        float x1 = x0 + glyph.width;
        float y0 = instance.y + glyph.bearingY + offsetY;
        float y1 = y0 + glyph.height;
        float topShear = instance.style.isItalic() ? (instance.y - y0) * 0.2F : 0.0F;
        float bottomShear = instance.style.isItalic() ? (instance.y - y1) * 0.2F : 0.0F;
        vertex(pose, buffer, x0 + topShear, y0, z, glyph.u0, glyph.v0, color);
        vertex(pose, buffer, x0 + bottomShear, y1, z, glyph.u0, glyph.v1, color);
        vertex(pose, buffer, x1 + bottomShear, y1, z, glyph.u1, glyph.v1, color);
        vertex(pose, buffer, x1 + topShear, y0, z, glyph.u1, glyph.v0, color);
    }

    private final class GlyphInstance implements TextRenderable.Styled {
        final float x;
        final float y;
        final int color;
        final int shadowColor;
        final Style style;
        final float boldOffset;
        final float shadowOffset;

        GlyphInstance(float x, float y, int color, int shadowColor, Style style,
                      float boldOffset, float shadowOffset) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.shadowColor = shadowColor;
            this.style = style;
            this.boldOffset = boldOffset;
            this.shadowOffset = shadowOffset;
        }

        @Override
        public void render(Matrix4fc pose, VertexConsumer buffer, int packedLightCoords, boolean flat) {
            float depth = 0.0F;
            if (shadowColor != 0) {
                renderGlyph(pose, buffer, this, shadowOffset, shadowOffset, 0.0F, shadowColor);
                depth = flat ? 0.0F : Font.SHADOW_DEPTH;
            }
            renderGlyph(pose, buffer, this, 0.0F, 0.0F, depth, color);
            if (style.isBold()) {
                renderGlyph(pose, buffer, this, boldOffset, 0.0F,
                        depth + (flat ? 0.0F : 0.001F), color);
            }
        }

        @Override
        public RenderType renderType(Font.DisplayMode displayMode) {
            return TtfBakedGlyph.this.renderType();
        }

        @Override
        public GpuTextureView textureView() {
            return font.atlasView();
        }

        @Override
        public RenderPipeline guiPipeline() {
            return LuminRenderPipelines.TTF_FONT_ALPHA;
        }

        @Override
        public Style style() {
            return style;
        }

        @Override
        public float activeLeft() {
            return left();
        }

        @Override
        public float activeTop() {
            return top();
        }

        @Override
        public float activeRight() {
            return x + info.getAdvance(style.isBold());
        }

        @Override
        public float activeBottom() {
            return bottom();
        }

        @Override
        public float left() {
            return x + glyph.bearingX;
        }

        @Override
        public float top() {
            return y + glyph.bearingY;
        }

        @Override
        public float right() {
            return left() + glyph.width + (style.isBold() ? boldOffset : 0.0F);
        }

        @Override
        public float bottom() {
            return top() + glyph.height;
        }
    }

    private record Info(float advance) implements GlyphInfo {
        @Override
        public float getAdvance() {
            return advance;
        }

        @Override
        public float getBoldOffset() {
            return BOLD_OFFSET;
        }

        @Override
        public float getShadowOffset() {
            return SHADOW_OFFSET;
        }
    }
}
