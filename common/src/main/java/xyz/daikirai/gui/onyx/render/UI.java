package xyz.daikirai.gui.onyx.render;

import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.ScaledResolution;
import net.minecraft.resources.Identifier;
import xyz.daikirai.gui.onyx.material.Material;
import xyz.daikirai.gui.onyx.material.Scheme;
import xyz.daikirai.gui.onyx.material.Theme;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Immediate-mode GUI renderer, ported from Onyx's {@code render.Sampler0}.
 *
 * <p>Everything the ClickGUI draws goes through here: SDF rounded rectangles (through the shipped
 * {@code onyx_shape} shader, so anti-aliasing and stroke widths match the original exactly),
 * shadows, scissor stacks, the frosted-glass panel, Material icons and the Google Sans type
 * scale. Colors are multiplied by a stack-based alpha, which is how the original faded whole
 * groups in and out during page transitions.</p>
 */
public final class UI {

    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    /** Base tint coverage for the ClickGUI's glass panels. */
    public static final float DEFAULT_TINT_COVERAGE = 0.88F;

    private static UI CURRENT;
    private static final xyz.daikirai.graphics.renderers.RoundRectRenderer ROUND =
            xyz.daikirai.graphics.renderers.RoundRectRenderer.create();
    private static final xyz.daikirai.graphics.renderers.RoundRectOutlineRenderer OUTLINE =
            xyz.daikirai.graphics.renderers.RoundRectOutlineRenderer.create();
    private static final xyz.daikirai.graphics.renderers.ShadowRenderer SHADOW =
            xyz.daikirai.graphics.renderers.ShadowRenderer.create();
    private static final xyz.daikirai.graphics.renderers.TextureRenderer TEXTURE =
            xyz.daikirai.graphics.renderers.TextureRenderer.create();
    private static final xyz.daikirai.graphics.renderers.GlyphRenderer GLYPHS =
            new xyz.daikirai.graphics.renderers.GlyphRenderer();

    private final Deque<int[]> scissors = new ArrayDeque<int[]>();
    private final Deque<Float> savedAlphas = new ArrayDeque<Float>();
    private final Deque<Float> savedPixels = new ArrayDeque<Float>();
    private final Deque<float[]> savedMatrices = new ArrayDeque<float[]>();
    private final java.util.List<Op> ops = new java.util.ArrayList<Op>();

    /** Column-major 2D affine: x' = m0*x + m2*y + m4, y' = m1*x + m3*y + m5. */
    private float[] matrix = {1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F};

    private UI previous;
    private float alpha = 1.0F;
    private float pixel = 1.0F;
    /** Extra alpha for surface fills only (translucent ClickGUI); text and icons ignore it. */
    private float surfaceAlpha = 1.0F;
    private boolean hudReturnTransform;

    public UI() {
    }

    public static UI current() {
        return CURRENT;
    }

    /** Adds a glyph to the active UI; the TTF renderer applies the current matrix at flush time. */
    void addGlyph(TtfFont font, TtfFont.Glyph glyph, float x, float baseline,
                  float factor, int color, boolean italic) {
        Op op = new Op(OP_GLYPH);
        op.font = font;
        op.glyph = glyph;
        op.x = tx(x, baseline);
        op.y = ty(x, baseline);
        op.factor = factor * matrixScale();
        op.color = applyAlpha(color);
        op.italic = italic;
        op.scissor = currentScissor();
        if (op.color >>> 24 != 0) {
            ops.add(op);
        }
    }

    // ------------------------------------------------------------------ //
    // Frame / state handling
    // ------------------------------------------------------------------ //

    public void begin() {
        this.previous = CURRENT;
        CURRENT = this;
        ops.clear();
        this.alpha = 1.0F;
        this.surfaceAlpha = 1.0F;
        this.savedAlphas.clear();
        this.savedPixels.clear();
        this.savedMatrices.clear();
        this.scissors.clear();
        this.matrix = new float[]{1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F};
        this.pixel = 1.0F / Math.max(1, new ScaledResolution(Minecraft.getInstance()).getScaleFactor());
        this.hudReturnTransform = false;
        float returning = xyz.daikirai.gui.onyx.hud.HudReturn.elapsed();
        if (returning >= 0.0F) {
            float displacement = xyz.daikirai.gui.onyx.hud.HudReturn.displacement(returning);
            ScaledResolution resolution = new ScaledResolution(Minecraft.getInstance());
            float cx = resolution.getScaledWidth() / 2.0F;
            float cy = resolution.getScaledHeight() / 2.0F;
            push();
            hudReturnTransform = true;
            translate(cx, cy + 16.0F * displacement);
            float size = 1.0F - 0.10F * displacement;
            scale(size, 0.0F, 0.0F);
            translate(-cx, -cy);
            alpha = Math.min(1.0F, 0.25F + returning / 0.16F);
        }
    }

    public void end() {
        if (hudReturnTransform) {
            pop();
            hudReturnTransform = false;
        }
        while (!scissors.isEmpty()) {
            scissorPop();
        }
        flush();
        CURRENT = this.previous;
        this.previous = null;
        this.alpha = 1.0F;
        this.pixel = 1.0F;
    }

    public float alpha() {
        return alpha;
    }

    /** Multiplies the current alpha and remembers the previous value. */
    public void alphaPush(float factor) {
        savedAlphas.push(Float.valueOf(alpha));
        this.alpha = Material.clamp(alpha * factor, 0.0F, 1.0F);
    }

    /** Restores the alpha saved by the matching {@link #alphaPush(float)}. */
    public void alphaPop() {
        if (!savedAlphas.isEmpty()) {
            this.alpha = savedAlphas.pop().floatValue();
        }
    }

    public void push() {
        savedPixels.push(Float.valueOf(pixel));
        savedMatrices.push(matrix.clone());
    }

    public void pop() {
        if (!savedMatrices.isEmpty()) {
            this.matrix = savedMatrices.pop();
        }
        if (!savedPixels.isEmpty()) {
            this.pixel = savedPixels.pop().floatValue();
        }
    }

    public void translate(float x, float y) {
        float[] m = this.matrix;
        m[4] += m[0] * x + m[2] * y;
        m[5] += m[1] * x + m[3] * y;
    }

    /** Draws one perspective-projected album sheet in GUI coordinates. */
    public void albumQuad(Identifier texture, float x1, float y1, float x2, float y2,
                          float x3, float y3, float x4, float y4, float alpha) {
        if (texture == null || alpha <= 0.001F) return;
        Op op = new Op(OP_ALBUM);
        op.texture = texture;
        op.quad = new float[]{tx(x1, y1), ty(x1, y1), tx(x2, y2), ty(x2, y2),
                tx(x3, y3), ty(x3, y3), tx(x4, y4), ty(x4, y4)};
        op.color = applyAlpha((Math.round(Material.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24) | 0xFFFFFF);
        op.scissor = currentScissor();
        if (op.color >>> 24 != 0) {
            ops.add(op);
        }
    }

    /** Scales everything drawn afterwards around a point, keeping AA pixel size constant. */
    public void scale(float factor, float centerX, float centerY) {
        translate(centerX, centerY);
        this.matrix[0] *= factor;
        this.matrix[1] *= factor;
        this.matrix[2] *= factor;
        this.matrix[3] *= factor;
        translate(-centerX, -centerY);
        if (factor > 0.0F) {
            this.pixel /= factor;
        }
    }

    private float tx(float x, float y) {
        return matrix[0] * x + matrix[2] * y + matrix[4];
    }

    private float ty(float x, float y) {
        return matrix[1] * x + matrix[3] * y + matrix[5];
    }

    private float matrixScale() {
        float determinant = Math.abs(matrix[0] * matrix[3] - matrix[1] * matrix[2]);
        return determinant <= 1.0E-5F ? 1.0F : (float) Math.sqrt(determinant);
    }

    private int[] currentScissor() {
        int[] rect = scissors.peek();
        return rect == null ? null : rect.clone();
    }

    // ------------------------------------------------------------------ //
    // Scissor stack (logical coordinates, converted to framebuffer pixels)
    // ------------------------------------------------------------------ //

    public void scissorPush(float x, float y, float w, float h) {
        float x0 = tx(x, y);
        float y0 = ty(x, y);
        float x1 = tx(x + w, y + h);
        float y1 = ty(x + w, y + h);
        float minX = Math.min(x0, x1);
        float minY = Math.min(y0, y1);
        float maxX = Math.max(x0, x1);
        float maxY = Math.max(y0, y1);
        xyz.daikirai.graphics.LuminRenderSystem.ScissorRect scissor =
                xyz.daikirai.graphics.renderers.ScissorUtils.toFramebufferScissor(
                        minX, minY, maxX - minX, maxY - minY);
        int[] rect = {scissor.x(), scissor.y(), scissor.width(), scissor.height()};
        int[] parent = scissors.peek();
        if (parent != null) {
            rect = intersect(rect, parent);
        }
        scissors.push(rect);
    }

    public void scissorPop() {
        if (!scissors.isEmpty()) {
            scissors.pop();
        }
    }

    private static int[] intersect(int[] a, int[] b) {
        int x = Math.max(a[0], b[0]);
        int y = Math.max(a[1], b[1]);
        int right = Math.min(a[0] + a[2], b[0] + b[2]);
        int top = Math.min(a[1] + a[3], b[1] + b[3]);
        return new int[]{x, y, Math.max(0, right - x), Math.max(0, top - y)};
    }

    // ------------------------------------------------------------------ //
    // Shapes
    // ------------------------------------------------------------------ //

    public void rect(float x, float y, float w, float h, int color) {
        shape(x, y, w, h, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, color, color, color, color);
    }

    public void rounded(float x, float y, float w, float h, float radius, int color) {
        float r = Theme.radius(radius, w, h);
        shape(x, y, w, h, r, r, r, r, 0.0F, 0.0F, color, color, color, color);
    }

    public void roundedCorners(float x, float y, float w, float h,
                               float topLeft, float topRight, float bottomRight, float bottomLeft,
                               int color) {
        roundedCorners(x, y, w, h, topLeft, topRight, bottomRight, bottomLeft, color, false, false);
    }

    /** Fills the same bounds with no vertical feathering at joined row edges. */
    public void roundedCorners(float x, float y, float w, float h,
                               float topLeft, float topRight, float bottomRight, float bottomLeft,
                               int color, boolean joinTop, boolean joinBottom) {
        shape(x, y, w, h,
                Theme.radius(topLeft, w, h), Theme.radius(topRight, w, h),
                Theme.radius(bottomRight, w, h), Theme.radius(bottomLeft, w, h),
                0.0F, 0.0F, color, color, color, color, joinTop, joinBottom);
    }

    /** Stroked rounded rectangle (thickness inside the bounds), like Material's outline. */
    public void outline(float x, float y, float w, float h, float radius, float thickness, int color) {
        if (thickness <= 0.0F) {
            return;
        }
        float r = Theme.radius(radius, w, h);
        shape(x, y, w, h, r, r, r, r, -thickness, 0.75F, color, color, color, color);
    }

    /** Draws a texture quad with a tint (used by the island logo). */
    public void image(Identifier texture, float x, float y, float w, float h,
                      float u0, float v0, float u1, float v1, int color) {
        image(texture, x, y, w, h, u0, v0, u1, v1, color, true);
    }

    /** Keeps pixel-art skin faces crisp while preserving the shared world's texture filters. */
    public void imageNearest(Identifier texture, float x, float y, float w, float h,
                             float u0, float v0, float u1, float v1, int color) {
        image(texture, x, y, w, h, u0, v0, u1, v1, color, false);
    }

    private void image(Identifier texture, float x, float y, float w, float h,
                       float u0, float v0, float u1, float v1, int color, boolean smooth) {
        if (texture == null || w <= 0.0F || h <= 0.0F) {
            return;
        }
        int c = applyAlpha(color);
        if (c >>> 24 == 0) {
            return;
        }
        float scale = matrixScale();
        Op op = new Op(OP_TEXTURE);
        op.texture = texture;
        op.x = tx(x, y);
        op.y = ty(x, y);
        op.w = w * scale;
        op.h = h * scale;
        op.u0 = u0;
        op.v0 = v0;
        op.u1 = u1;
        op.v1 = v1;
        op.color = c;
        op.smooth = smooth;
        op.scissor = currentScissor();
        ops.add(op);
    }

    /** Draws a texture with rounded corners (album art, avatars). */
    public void imageRounded(Identifier texture, float x, float y, float w, float h,
                             float radius, int color) {
        if (texture == null || w <= 0.0F || h <= 0.0F) {
            return;
        }
        int c = applyAlpha(color);
        if (c >>> 24 == 0) {
            return;
        }
        float scale = matrixScale();
        Op op = new Op(OP_TEXTURE);
        op.texture = texture;
        op.x = tx(x, y);
        op.y = ty(x, y);
        op.w = w * scale;
        op.h = h * scale;
        op.rtl = Theme.radius(radius, w, h) * scale;
        op.color = c;
        op.u0 = 0.0F;
        op.v0 = 0.0F;
        op.u1 = 1.0F;
        op.v1 = 1.0F;
        op.smooth = true;
        op.scissor = currentScissor();
        ops.add(op);
    }

    /** Vertical two-colour gradient (used for the title-screen backdrop). */
    public void gradient(float x, float y, float w, float h, int top, int bottom) {
        shape(x, y, w, h, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, top, bottom, bottom, top);
    }

    /**
     * Four-corner gradient confined to a rounded rectangle (the colour picker's HSV plane and its
     * hue ramp). It goes through the same SDF pipeline as {@link #rounded}, so the edge keeps the
     * anti-aliasing every other surface in the GUI has; a raw {@code glBegin} quad would give the
     * plane a stair-stepped corner.
     */
    public void gradient4(float x, float y, float w, float h, float radius,
                          int topLeft, int bottomLeft, int bottomRight, int topRight) {
        float r = Theme.radius(radius, w, h);
        shape(x, y, w, h, r, r, r, r, 0.0F, 0.0F, topLeft, bottomLeft, bottomRight, topRight);
    }

    public void circle(float centerX, float centerY, float radius, int color) {
        rounded(centerX - radius, centerY - radius, radius * 2.0F, radius * 2.0F, radius, color);
    }

    /** Soft outer shadow, with a transparent interior for glass surfaces. */
    public void shadow(float x, float y, float w, float h, float radius, int elevation) {
        float spread = Theme.shadowForLevel(elevation);
        if (spread <= 0.0F || w <= 0.0F || h <= 0.0F) {
            return;
        }
        int color = applySurfaceAlpha(Material.scaleAlpha(Theme.scheme().shadow, 0.16F));
        if (color >>> 24 == 0) {
            return;
        }
        float scale = matrixScale();
        Op op = new Op(OP_SHADOW);
        op.x = tx(x, y);
        op.y = ty(x, y);
        op.w = w * scale;
        op.h = h * scale;
        op.rtl = Theme.radius(radius, w, h) * scale;
        op.soft = (2.0F + spread * 0.75F) * scale;
        op.color = color;
        op.scissor = currentScissor();
        ops.add(op);
    }

    /** Fills a rounded rectangle with the (already blurred) backdrop, tinted by {@code tint}. */
    public void frost(float x, float y, float w, float h, float radius, int tint) {
        frost(x, y, w, h, radius, tint, DEFAULT_TINT_COVERAGE);
    }

    /**
     * Fills a rounded rectangle with the (already blurred) backdrop.
     *
     * @param coverage base tint strength, with the glass shader adapting it to scene brightness
     */
    public void frost(float x, float y, float w, float h, float radius, int tint, float coverage) {
        frostCorners(x, y, w, h, radius, radius, radius, radius, tint, coverage);
    }

    /** Frosted fill with one radius per corner (top-left, top-right, bottom-right, bottom-left). */
    public void frostCorners(float x, float y, float w, float h,
                             float topLeft, float topRight, float bottomRight, float bottomLeft,
                             int tint, float coverage) {
        frostCorners(x, y, w, h, topLeft, topRight, bottomRight, bottomLeft, tint, coverage, false, false);
    }

    /** Frosted fill with no vertical feathering at joined row edges. */
    public void frostCorners(float x, float y, float w, float h,
                             float topLeft, float topRight, float bottomRight, float bottomLeft,
                             int tint, float coverage, boolean joinTop, boolean joinBottom) {
        float alpha = Material.clamp(coverage, 0.0F, 1.0F);
        float scale = matrixScale();
        Op blur = new Op(OP_BLUR);
        blur.x = tx(x, y);
        blur.y = ty(x, y);
        blur.w = w * scale;
        blur.h = h * scale;
        blur.rtl = Theme.radius(topLeft, w, h) * scale;
        blur.rtr = Theme.radius(topRight, w, h) * scale;
        blur.rbr = Theme.radius(bottomRight, w, h) * scale;
        blur.rbl = Theme.radius(bottomLeft, w, h) * scale;
        blur.soft = xyz.daikirai.graphics.shaders.BlurShader.available() ? Blur.samplingRadius() : 0.0F;
        if (blur.soft > 0.0F) {
            ops.add(blur);
        }
        roundedCorners(x, y, w, h, topLeft, topRight, bottomRight, bottomLeft,
                Material.scaleAlpha(tint, alpha), joinTop, joinBottom);
    }

    /** Draws the selected glass material from a screen-aligned backdrop. */
    public boolean glass(float x, float y, float w, float h, float radius, int texture,
                         float offset, int tint, float coverage) {
        return glass(x, y, w, h, radius, radius, radius, radius,
                tint, coverage, false, false, texture, offset);
    }

    private boolean glass(float x, float y, float w, float h,
                          float topLeft, float topRight, float bottomRight, float bottomLeft,
                          int tint, float coverage, boolean joinTop, boolean joinBottom,
                          int texture, float offset) {
        int color = applyAlpha(tint);
        if (w <= 0.0F || h <= 0.0F || Material.alpha(color) == 0) {
            return true;
        }
        roundedCorners(x, y, w, h, topLeft, topRight, bottomRight, bottomLeft,
                Material.scaleAlpha(tint, Material.clamp(coverage, 0.0F, 1.0F)), joinTop, joinBottom);
        return true;
    }

    private void shape(float x, float y, float w, float h,
                       float radiusTopLeft, float radiusTopRight, float radiusBottomRight,
                       float radiusBottomLeft, float softness, float expansion,
                       int colorTopLeft, int colorBottomLeft, int colorBottomRight, int colorTopRight) {
        shape(x, y, w, h, radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft,
                softness, expansion, colorTopLeft, colorBottomLeft, colorBottomRight, colorTopRight, false, false);
    }

    private void shape(float x, float y, float w, float h,
                       float radiusTopLeft, float radiusTopRight, float radiusBottomRight,
                       float radiusBottomLeft, float softness, float expansion,
                       int colorTopLeft, int colorBottomLeft, int colorBottomRight, int colorTopRight,
                       boolean joinTop, boolean joinBottom) {
        if (w <= 0.0F || h <= 0.0F) {
            return;
        }
        int c0 = applySurfaceAlpha(colorTopLeft);
        int c1 = applySurfaceAlpha(colorBottomLeft);
        int c2 = applySurfaceAlpha(colorBottomRight);
        int c3 = applySurfaceAlpha(colorTopRight);
        if ((c0 | c1 | c2 | c3) == 0) {
            return;
        }
        float scale = matrixScale();
        float left = x - expansion;
        float top = y - expansion - joinedEdgeExtension(joinTop);
        float right = x + w + expansion;
        float bottom = y + h + expansion + joinedEdgeExtension(joinBottom);
        Op op = new Op(softness < 0.0F ? OP_OUTLINE : OP_ROUND);
        op.x = tx(left, top);
        op.y = ty(left, top);
        op.w = (right - left) * scale;
        op.h = (bottom - top) * scale;
        float radiusScale = scale;
        op.rtl = radiusTopLeft * radiusScale;
        op.rtr = radiusTopRight * radiusScale;
        op.rbr = radiusBottomRight * radiusScale;
        op.rbl = radiusBottomLeft * radiusScale;
        op.outline = softness < 0.0F ? -softness * scale : 0.0F;
        op.c0 = c0;
        op.c1 = c1;
        op.c2 = c2;
        op.c3 = c3;
        op.scissor = currentScissor();
        ops.add(op);
    }

    /** Extends a row edge by two screen pixels so joined rounded rows have no seam. */
    private float joinedEdgeExtension(boolean joined) {
        return joined ? 2.0F * pixel : 0.0F;
    }

    // ------------------------------------------------------------------ //
    // Text and icons
    // ------------------------------------------------------------------ //

    /** Draws a string with the given alignment, vertically centred on {@code y}. */
    public void text(Typeface.Style style, String text, float x, float y, int color, int align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (text.indexOf('\u00a7') >= 0) {
            legacy(style, text, x, y, color, align, false);
            return;
        }
        float width = style.width(text);
        if (align == ALIGN_CENTER) {
            x -= width / 2.0F;
        } else if (align == ALIGN_RIGHT) {
            x -= width;
        }
        draw(style, text, x, y + style.ascent() / 2.0F - 7.0F * style.scale(), color);
    }

    /** Draws a string with its top at {@code y} (matches Onyx's leading-anchored text). */
    public void textTop(Typeface.Style style, String text, float x, float y, int color, int align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (text.indexOf('\u00a7') >= 0) {
            legacy(style, text, x, y, color, align, true);
            return;
        }
        float width = style.width(text);
        if (align == ALIGN_CENTER) {
            x -= width / 2.0F;
        } else if (align == ALIGN_RIGHT) {
            x -= width;
        }
        draw(style, text, x, y + style.ascent() - 7.0F * style.scale(), color);
    }

    /**
     * Draws a string that still carries Minecraft {@code §} formatting.
     *
     * <p>Settings hand their display value around with the codes baked in (a slider sitting at its
     * minimum says {@code §cDisabled}), and server strings keep theirs too. The typefaces have no
     * colour support, so the codes are split into runs: the visible glyphs are measured without
     * them and each run keeps its own colour. Without this the code characters themselves were
     * rasterised - the "§" fell through to the CJK fallback and showed up as a stray ideograph.</p>
     */
    private void legacy(Typeface.Style style, String text, float x, float y, int color, int align,
                        boolean top) {
        java.util.List<xyz.daikirai.gui.onyx.LegacyText.Run> runs =
                xyz.daikirai.gui.onyx.LegacyText.parse(text, color);
        if (runs.isEmpty()) {
            return;
        }
        float total = 0.0F;
        for (xyz.daikirai.gui.onyx.LegacyText.Run run : runs) {
            total += style.width(run.text);
        }
        float cursor = align == ALIGN_CENTER ? x - total / 2.0F
                : align == ALIGN_RIGHT ? x - total : x;
        float shift = top ? style.ascent() / 2.0F : 0.0F;
        for (xyz.daikirai.gui.onyx.LegacyText.Run run : runs) {
            float runWidth = style.width(run.text);
            if (top) {
                textTop(style, run.text, cursor, y, run.color, ALIGN_LEFT);
            } else {
                text(style, run.text, cursor, y, run.color, ALIGN_LEFT);
            }
            if (run.strikethrough) {
                rect(cursor, y - 0.5F + shift, runWidth, 1.0F, run.color);
            }
            if (run.underline) {
                rect(cursor, y + style.ascent() * 0.5F + 1.0F + shift, runWidth, 1.0F, run.color);
            }
            cursor += runWidth;
        }
    }

    /**
     * Draws a string on an explicit baseline. The type scale's own vertical maths assumes a
     * 14px line box, which is meaningless for the 42px wallpaper clock, so oversized text is
     * positioned by its baseline instead.
     */
    public void textBaseline(Typeface.Style style, String text, float x, float baseline, int color, int align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float width = style.width(text);
        if (align == ALIGN_CENTER) {
            x -= width / 2.0F;
        } else if (align == ALIGN_RIGHT) {
            x -= width;
        }
        draw(style, text, x, baseline, color);
    }

    private void draw(Typeface.Style style, String text, float x, float baseline, int color) {
        int c = applyAlpha(color);
        if (c >>> 24 == 0) {
            return;
        }
        push();
        translate(x, baseline);
        float scale = style.scale();
        scale(scale, 0.0F, 0.0F);
        style.draw(text, c);
        pop();
    }

    /** Draws a Material Icons glyph centred on {@code x}, baseline-relative to {@code y}. */
    public void icon(String codepoint, float x, float y, float size, int color) {
        TtfFont icons = Typeface.ICONS;
        float scale = size / 16.0F;
        float width = icons.width(codepoint) * scale;
        int c = applyAlpha(color);
        if (c >>> 24 == 0 || UI.current() == null) {
            return;
        }
        push();
        translate(x - width / 2.0F, y + scale);
        scale(scale, 0.0F, 0.0F);
        icons.draw(codepoint, c);
        pop();
    }

    public float width(Typeface.Style style, String text) {
        return style.width(text);
    }

    /** Shortens text with an ellipsis so it fits into {@code maxWidth}. */
    public String truncate(Typeface.Style style, String text, float maxWidth) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        if (text.indexOf('\u00a7') >= 0) {
            // Keep the colour codes intact and measure only the visible glyphs.
            return xyz.daikirai.gui.onyx.LegacyText.truncate(style, text, maxWidth);
        }
        // A hair of tolerance: layout code arrives here with budgets built from the same widths, so
        // floating point rounding used to ellipsise text that fits exactly (Chinese labels in the
        // island lost their last glyph this way).
        if (style.width(text) <= maxWidth + 0.05F) {
            return text;
        }
        String ellipsis = "...";
        maxWidth -= style.width(ellipsis);
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (style.width(text.substring(0, mid)) <= maxWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return text.substring(0, low) + ellipsis;
    }

    /** Wraps text into at most {@code maxLines} lines of {@code maxWidth}. */
    public java.util.List<String> wrap(Typeface.Style style, String text, float maxWidth, int maxLines) {
        java.util.List<String> lines = new java.util.ArrayList<String>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (style.width(candidate) > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
                if (lines.size() == maxLines) {
                    current.setLength(0);
                    break;
                }
            } else {
                current.setLength(0);
                current.append(candidate);
            }
        }
        if (lines.size() < maxLines && current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private int applyAlpha(int color) {
        return Material.withAlpha(color, Material.alpha(color) / 255.0F * alpha);
    }

    /**
     * Alpha for filled surfaces (rounded rects, circles, shadows). Kept apart from
     * {@link #applyAlpha(int)} so a translucent panel fades while its labels stay readable.
     *
     * @param value 1 for opaque surfaces, lower for the translucent "glass" look
     */
    public void surfaceAlpha(float value) {
        this.surfaceAlpha = Material.clamp(value, 0.0F, 1.0F);
    }

    private int applySurfaceAlpha(int color) {
        int c = applyAlpha(color);
        if (surfaceAlpha >= 0.999F) {
            return c;
        }
        return Material.withAlpha(c, Material.alpha(c) / 255.0F * surfaceAlpha);
    }

    /** Convenience for drawing the current scheme's shadow colour. */
    public Scheme scheme() {
        return Theme.scheme();
    }

    // ------------------------------------------------------------------ //
    // Deferred RenderPearl commands
    // ------------------------------------------------------------------ //

    private void flush() {
        int lastKind = 0;
        Identifier lastTexture = null;
        TtfFont lastFont = null;
        int[] lastScissor = null;
        for (Op op : ops) {
            if (op.kind == OP_BLUR) {
                if (lastKind != 0) flushGroup(lastKind);
                lastKind = 0;
                lastTexture = null;
                lastFont = null;
                lastScissor = null;
                xyz.daikirai.graphics.shaders.BlurShader.INSTANCE.render(
                        op.x, op.y, op.w, op.h, op.rtl, op.rtr, op.rbr, op.rbl, op.soft);
                continue;
            }
            boolean changed = lastKind != 0
                    && (op.kind != lastKind
                    || op.kind == OP_TEXTURE && !java.util.Objects.equals(op.texture, lastTexture)
                    || op.kind == OP_GLYPH && op.font != lastFont
                    || !sameScissor(op.scissor, lastScissor));
            if (changed) {
                flushGroup(lastKind);
            }
            lastKind = op.kind;
            lastTexture = op.texture;
            lastFont = op.font;
            lastScissor = op.scissor;
            addOp(op);
        }
        if (lastKind != 0) {
            flushGroup(lastKind);
        }
        ops.clear();
    }

    private static boolean sameScissor(int[] a, int[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) return false;
        }
        return true;
    }

    private static void addOp(Op op) {
        java.awt.Color c0 = new java.awt.Color(op.c0, true);
        switch (op.kind) {
            case OP_ROUND:
                setScissor(ROUND, op.scissor);
                ROUND.addRoundRectGradient(op.x, op.y, op.w, op.h, op.rtl, op.rtr, op.rbr, op.rbl,
                        c0, new java.awt.Color(op.c1, true), new java.awt.Color(op.c2, true),
                        new java.awt.Color(op.c3, true));
                break;
            case OP_OUTLINE:
                setScissor(OUTLINE, op.scissor);
                OUTLINE.addOutlineGradient(op.x, op.y, op.w, op.h, op.rtl, op.rtr, op.rbr, op.rbl,
                        op.outline, c0, new java.awt.Color(op.c1, true),
                        new java.awt.Color(op.c2, true), new java.awt.Color(op.c3, true));
                break;
            case OP_SHADOW:
                setScissor(SHADOW, op.scissor);
                SHADOW.addShadow(op.x, op.y, op.w, op.h, op.rtl, op.soft,
                        new java.awt.Color(op.color, true));
                break;
            case OP_TEXTURE:
                setScissor(TEXTURE, op.scissor);
                java.awt.Color textureColor = new java.awt.Color(op.color, true);
                if (op.rtl > 0.0F) {
                    TEXTURE.addRoundedTexture(op.texture, op.x, op.y, op.w, op.h, op.rtl,
                            op.u0, op.v0, op.u1, op.v1, textureColor, op.smooth);
                } else {
                    TEXTURE.addQuadTexture(op.texture, op.x, op.y, op.w, op.h,
                            op.u0, op.v0, op.u1, op.v1, textureColor, op.smooth);
                }
                break;
            case OP_ALBUM:
                setScissor(TEXTURE, op.scissor);
                TEXTURE.addArbitraryQuad(op.texture, op.quad[0], op.quad[1], op.quad[2], op.quad[3],
                        op.quad[4], op.quad[5], op.quad[6], op.quad[7], 1.0F, 0.0F, 0.0F, 1.0F,
                        new java.awt.Color(op.color, true), true);
                break;
            case OP_GLYPH:
                setScissor(GLYPHS, op.scissor);
                GLYPHS.addGlyph(op.font, op.glyph, op.x, op.y, op.factor, op.color, op.italic);
                break;
            default:
                break;
        }
    }

    private static void setScissor(Object renderer, int[] rect) {
        if (renderer instanceof xyz.daikirai.graphics.renderers.RoundRectRenderer r) {
            if (rect == null) r.clearScissor(); else r.setScissor(rect[0], rect[1], rect[2], rect[3]);
        } else if (renderer instanceof xyz.daikirai.graphics.renderers.RoundRectOutlineRenderer r) {
            if (rect == null) r.clearScissor(); else r.setScissor(rect[0], rect[1], rect[2], rect[3]);
        } else if (renderer instanceof xyz.daikirai.graphics.renderers.ShadowRenderer r) {
            if (rect == null) r.clearScissor(); else r.setScissor(rect[0], rect[1], rect[2], rect[3]);
        } else if (renderer instanceof xyz.daikirai.graphics.renderers.TextureRenderer r) {
            if (rect == null) r.clearScissor(); else r.setScissor(rect[0], rect[1], rect[2], rect[3]);
        } else if (renderer instanceof xyz.daikirai.graphics.renderers.GlyphRenderer r) {
            if (rect == null) r.clearScissor(); else r.setScissor(rect[0], rect[1], rect[2], rect[3]);
        }
    }

    private static void flushGroup(int kind) {
        switch (kind) {
            case OP_ROUND -> { ROUND.draw(); ROUND.clear(); }
            case OP_OUTLINE -> { OUTLINE.draw(); OUTLINE.clear(); }
            case OP_SHADOW -> { SHADOW.draw(); SHADOW.clear(); }
            case OP_TEXTURE, OP_ALBUM -> { TEXTURE.draw(); TEXTURE.clear(); }
            case OP_GLYPH -> GLYPHS.draw();
            default -> { }
        }
    }

    private static final int OP_ROUND = 1;
    private static final int OP_OUTLINE = 2;
    private static final int OP_SHADOW = 3;
    private static final int OP_TEXTURE = 4;
    private static final int OP_GLYPH = 5;
    private static final int OP_ALBUM = 6;
    private static final int OP_BLUR = 7;

    private static final class Op {
        final int kind;
        int[] scissor;
        float x, y, w, h;
        float rtl, rtr, rbr, rbl;
        float soft, outline;
        int c0, c1, c2, c3;
        int color;
        Identifier texture;
        boolean smooth;
        float u0, v0, u1, v1;
        float[] quad;
        TtfFont font;
        TtfFont.Glyph glyph;
        float factor;
        boolean italic;

        Op(int kind) {
            this.kind = kind;
        }
    }
}
