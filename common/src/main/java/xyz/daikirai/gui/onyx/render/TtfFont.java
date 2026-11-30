package xyz.daikirai.gui.onyx.render;

import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.TextureUtil;
import xyz.daikirai.compat.gl.LegacyTextures;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * TrueType font renderer with a mip-mapped alpha atlas, ported from Onyx's {@code render.font.Ayg}.
 *
 * <p>Glyphs are rasterised at up to 192px through java.awt, packed into an atlas with the same
 * 8px margin the original used and simply downscaled by a matrix for smaller sizes. Keeping the
 * rasteriser, margin and scale identical is what makes the Material type metrics line up with
 * the reference client.</p>
 */
public final class TtfFont {

    private static final int PADDING = 8;
    private static final int MIP_LEVELS = 4;
    private static final Glyph EMPTY = new Glyph(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    private static final Glyph NO_ATLAS = new Glyph(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

    private final Map<Character, Glyph> glyphs = new HashMap<Character, Glyph>();
    private final Map<Character, Float> advances = new HashMap<Character, Float>();
    private final FontRenderContext renderContext = new FontRenderContext(null, true, true);
    private final Font font;
    private final float size;
    private final float scale;
    private final int atlasSize;

    private float ascent;
    private float descent;
    private int texture = -1;
    private int penX;
    private int penY;
    private int rowHeight;
    private boolean full;

    private TtfFont(Font font, float size) {
        this(font, size, 4.0F, 0);
    }

    /**
     * @param size       nominal pixel size the glyph metrics are expressed in
     * @param supersample raster pixels per requested pixel (4 is Onyx's default)
     * @param atlasForce when positive, the atlas is exactly this many pixels; when zero the
     *                   original heuristic picks 512/1024/2048 from the raster size. A CJK face
     *                   needs the explicit 4096: at 48px cells that is ~4000 characters before
     *                   the packer starts dropping glyphs.
     */
    private TtfFont(Font font, float size, float supersample, int atlasForce) {
        this.size = size;
        float raster = Math.min(size * supersample, 192.0F);
        LineMetrics metrics = font.deriveFont(100.0F).getLineMetrics("Ayg", renderContext);
        float nominal = metrics.getAscent() + metrics.getDescent();
        float ratio = nominal <= 0.0F ? 1.0F : 100.0F / nominal;
        this.font = font.deriveFont(raster * ratio);
        this.scale = size / raster;

        int pad = (int) raster + 16;
        int heuristic = Math.max(512, Integer.highestOneBit(pad * 12 - 1) * 2);
        this.atlasSize = atlasForce > 0 ? atlasForce : Math.min(2048, heuristic);

        float capHeight = -pixelBounds('H').y * this.scale;
        float descender = (pixelBounds('p').y + pixelBounds('p').height) * this.scale;
        this.ascent = capHeight > 0.0F ? capHeight : size * 0.72F;
        this.descent = descender > 0.0F ? descender : size * 0.21F;
    }

    /** Loads a TTF from the classpath, falling back to a plain dialog font when missing. */
    public static TtfFont load(String resource, float size) {
        try {
            InputStream in = TtfFont.class.getResourceAsStream(resource);
            if (in == null) {
                throw new IOException("Missing font " + resource);
            }
            try {
                return new TtfFont(Font.createFont(Font.TRUETYPE_FONT, in), size);
            } finally {
                in.close();
            }
        } catch (Exception e) {
            System.err.println("[onyx] failed to load font '" + resource + "': " + e);
            return new TtfFont(new Font("SansSerif", Font.PLAIN, 1), size);
        }
    }

    /**
     * Loads a bundled TTF with an explicit raster ratio and atlas size.
     *
     * <p>Returns {@code null} instead of a dialog-font stand-in, so a caller that prefers the
     * bundled face can fall back to a file on disk.</p>
     */
    public static TtfFont load(String resource, float size, float supersample, int atlasForce) {
        try {
            InputStream in = TtfFont.class.getResourceAsStream(resource);
            if (in == null) {
                return null;
            }
            try {
                return new TtfFont(Font.createFont(Font.TRUETYPE_FONT, in), size, supersample, atlasForce);
            } finally {
                in.close();
            }
        } catch (Exception e) {
            System.err.println("[onyx] failed to load bundled font '" + resource + "': " + e);
            return null;
        }
    }

    /** Loads a TTF from disk; returns {@code null} when the file cannot be read. */
    public static TtfFont loadFile(java.io.File file, float size) {
        return loadFile(file, size, 4.0F, 0);
    }

    /** Loads a TTF from disk with an explicit raster ratio and (when positive) atlas size. */
    public static TtfFont loadFile(java.io.File file, float size, float supersample, int atlasForce) {
        try (InputStream in = new java.io.FileInputStream(file)) {
            return new TtfFont(Font.createFont(Font.TRUETYPE_FONT, in), size, supersample, atlasForce);
        } catch (Exception e) {
            System.err.println("[onyx] failed to load system font " + file + ": " + e);
            return null;
        }
    }

    public float size() {
        return size;
    }

    /** Distance from the top of a line to the baseline, in the requested pixel size. */
    public float ascent() {
        return ascent;
    }

    /** Distance from the baseline to the bottom of a line, in the requested pixel size. */
    public float descent() {
        return descent;
    }

    public float lineHeight() {
        return ascent + descent;
    }

    /** Width of a string at this font's pixel size. */
    public float width(String text) {
        float width = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            width += advance(text.charAt(i));
        }
        return width;
    }

    public boolean has(char c) {
        return font.canDisplay(c);
    }

    /** Measures without allocating or uploading a glyph atlas. */
    public float advance(char c) {
        Float advance = advances.get(Character.valueOf(c));
        if (advance == null) {
            advance = Float.valueOf(font.canDisplay(c)
                    ? font.createGlyphVector(renderContext, new char[]{c}).getGlyphMetrics(0).getAdvanceX() * scale
                    : 0.0F);
            advances.put(Character.valueOf(c), advance);
        }
        return advance.floatValue();
    }

    /** Binds the RenderPearl atlas for legacy world-space glyph quads. */
    public void bind() {
        ensureTexture();
        LegacyGL.bindTexture(texture);
    }

    public Glyph glyph(char c) {
        Glyph glyph = glyphs.get(Character.valueOf(c));
        if (glyph == null) {
            glyph = createGlyph(c);
            glyphs.put(Character.valueOf(c), glyph);
        }
        return glyph;
    }

    private Rectangle pixelBounds(char c) {
        return font.createGlyphVector(renderContext, new char[]{c}).getPixelBounds(renderContext, 0.0F, 0.0F);
    }

    private Glyph createGlyph(char c) {
        if (!font.canDisplay(c)) {
            return EMPTY;
        }
        GlyphVector vector = font.createGlyphVector(renderContext, new char[]{c});
        float advance = advance(c);
        Rectangle bounds = vector.getPixelBounds(renderContext, 0.0F, 0.0F);

        if (bounds.width <= 0 || bounds.height <= 0) {
            return new Glyph(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, advance);
        }

        int width = bounds.width + PADDING * 2;
        int height = bounds.height + PADDING * 2;
        if (width > atlasSize || height > atlasSize) {
            return NO_ATLAS;
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        graphics.setColor(Color.WHITE);
        graphics.setFont(font);
        graphics.drawGlyphVector(vector, PADDING - bounds.x, PADDING - bounds.y);
        graphics.dispose();

        int[] slot = allocate(width, height);
        if (slot == null) {
            return NO_ATLAS;
        }
        upload(image, slot[0], slot[1], width, height);

        return new Glyph(
                (float) slot[0] / atlasSize,
                (float) slot[1] / atlasSize,
                (float) (slot[0] + width) / atlasSize,
                (float) (slot[1] + height) / atlasSize,
                (bounds.x - PADDING) * scale,
                (bounds.y - PADDING) * scale,
                width * scale,
                height * scale,
                advance);
    }

    private static int align(int value) {
        return value + 8 - 1 & -8;
    }

    private int[] allocate(int width, int height) {
        if (full) {
            return null;
        }
        int w = align(width);
        int h = align(height);
        if (penX + w > atlasSize) {
            penX = 0;
            penY += rowHeight;
            rowHeight = 0;
        }
        if (penY + h > atlasSize) {
            full = true;
            System.err.println("[onyx] glyph atlas full at " + atlasSize + "px");
            return null;
        }
        int[] slot = {penX, penY};
        penX += w;
        rowHeight = Math.max(rowHeight, h);
        return slot;
    }

    private void ensureTexture() {
        if (texture != -1) {
            return;
        }
        texture = TextureUtil.glGenTextures();
        // RenderPearl owns the atlas now; allocate the full RGBA level and upload glyphs as
        // sub-images. Mip levels are intentionally not used: the GUI draws at <= 2x the atlas
        // scale, where linear minification is already stable and Vulkan stays on one level.
        ByteBuffer empty = BufferUtils.createByteBuffer(atlasSize * atlasSize * 4);
        LegacyTextures.upload(texture, 0, atlasSize, atlasSize, GL11.GL_RGBA, empty);
    }

    private void upload(BufferedImage image, int x, int y, int width, int height) {
        ensureTexture();
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        ByteBuffer rgba = BufferUtils.createByteBuffer(width * height * 4);
        for (int pixel : pixels) {
            rgba.put((byte) 0xFF);
            rgba.put((byte) 0xFF);
            rgba.put((byte) 0xFF);
            rgba.put((byte) (pixel >>> 24));
        }
        rgba.flip();
        LegacyTextures.uploadSub(texture, 0, x, y, width, height, GL11.GL_RGBA, rgba);
    }

    /** The RenderPearl atlas view/sampler used by the glyph renderer. */
    public net.minecraft.resources.Identifier atlasIdentifier() {
        ensureTexture();
        LegacyTextures.LegacyTexture atlas = LegacyTextures.get(texture);
        return atlas == null ? null : atlas.identifier();
    }

    public GpuTextureView atlasView() {
        ensureTexture();
        LegacyTextures.LegacyTexture atlas = LegacyTextures.get(texture);
        return atlas == null ? null : atlas.getTextureView();
    }

    public GpuSampler atlasSampler() {
        ensureTexture();
        LegacyTextures.LegacyTexture atlas = LegacyTextures.get(texture);
        return atlas == null ? null : atlas.getSampler();
    }

    /** Draws a string at the current UI origin (baseline at seven font pixels). */
    public void draw(String text, int color) {
        if (text == null || text.isEmpty() || color >>> 24 == 0) {
            return;
        }
        UI ui = UI.current();
        if (ui == null) {
            return;
        }
        float caret = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            Glyph glyph = glyph(text.charAt(i));
            if (!glyph.isEmpty()) {
                ui.addGlyph(this, glyph, caret, 7.0F, 1.0F, color, false);
            }
            caret += glyph.advance;
        }
    }

    /** Adds one glyph against an explicit baseline, with Onyx's italic shear. */
    public void drawGlyph(char c, float x, float baseline, float factor, int color, boolean italic) {
        UI ui = UI.current();
        if (ui == null) {
            return;
        }
        Glyph glyph = glyph(c);
        if (!glyph.isEmpty()) {
            ui.addGlyph(this, glyph, x, baseline, factor, color, italic);
        }
    }

    /** Digit draw for the island's numeric animation; uses the alpha atlas without blur. */
    public void drawBlurredDigit(char digit, int color, float sigma) {
        draw(String.valueOf(digit), color);
    }

    /** A single atlas entry. */
    public static final class Glyph {
        public final float u0;
        public final float v0;
        public final float u1;
        public final float v1;
        public final float bearingX;
        public final float bearingY;
        public final float width;
        public final float height;
        public final float advance;

        Glyph(float u0, float v0, float u1, float v1, float bearingX, float bearingY,
              float width, float height, float advance) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            this.bearingX = bearingX;
            this.bearingY = bearingY;
            this.width = width;
            this.height = height;
            this.advance = advance;
        }

        public boolean isEmpty() {
            return width <= 0.0F || height <= 0.0F;
        }
    }
}
