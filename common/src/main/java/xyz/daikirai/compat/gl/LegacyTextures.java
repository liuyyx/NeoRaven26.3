package xyz.daikirai.compat.gl;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Maps the integer texture handles used by the old renderer to RenderPearl textures. */
public final class LegacyTextures {
    private static final Map<Integer, LegacyTexture> TEXTURES = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT = new AtomicInteger(1);

    private LegacyTextures() {
    }

    public static void bind(Identifier identifier) {
        if (identifier == null) return;
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
        if (texture instanceof LegacyTexture legacy) {
            LegacyGL.bindTexture(legacy.handle());
        }
    }

    public static net.minecraft.client.renderer.texture.DynamicTexture dynamic(java.awt.image.BufferedImage image) {
        String name = "neoraven-dynamic-" + NEXT.getAndIncrement();
        return new net.minecraft.client.renderer.texture.DynamicTexture(() -> name, toNativeImage(image));
    }

    /** Registers a BufferedImage as a texture that legacy integer-handle draw paths can resolve. */
    public static int image(java.awt.image.BufferedImage image) {
        int id = NEXT.getAndIncrement();
        LegacyTexture texture = new LegacyTexture(id, image.getWidth(), image.getHeight());
        TEXTURES.put(id, texture);
        com.mojang.blaze3d.platform.NativeImage nativeImage = toNativeImage(image);
        try {
            texture.upload(nativeImage);
        } finally {
            nativeImage.close();
        }
        return id;
    }

    private static com.mojang.blaze3d.platform.NativeImage toNativeImage(java.awt.image.BufferedImage image) {
        com.mojang.blaze3d.platform.NativeImage nativeImage =
                new com.mojang.blaze3d.platform.NativeImage(image.getWidth(), image.getHeight(), true);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                nativeImage.setPixel(x, y, image.getRGB(x, y));
            }
        }
        return nativeImage;
    }

    public static int create() {
        int id = NEXT.getAndIncrement();
        TEXTURES.put(id, new LegacyTexture(id, 1, 1));
        return id;
    }

    public static LegacyTexture get(int id) {
        return id == 0 ? null : TEXTURES.get(id);
    }
    public static void delete(int id) {
        LegacyTexture texture = TEXTURES.remove(id);
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(texture.identifier);
            texture.close();
        }
    }

    public static void upload(int id, int mipLevel, int width, int height, int format, ByteBuffer pixels) {
        LegacyTexture texture = TEXTURES.get(id);
        if (texture == null) {
            texture = new LegacyTexture(id, width, height);
            TEXTURES.put(id, texture);
        }
        texture.upload(mipLevel, width, height, format, pixels);
    }

    public static void uploadSub(int id, int mipLevel, int xOffset, int yOffset, int width, int height,
                                 int format, ByteBuffer pixels) {
        LegacyTexture texture = TEXTURES.get(id);
        if (texture != null) {
            texture.uploadSub(mipLevel, xOffset, yOffset, width, height, format, pixels);
        }
    }

    public static void uploadImage(int id, NativeImage image) {
        LegacyTexture texture = TEXTURES.get(id);
        if (texture == null) {
            texture = new LegacyTexture(id, image.getWidth(), image.getHeight());
            TEXTURES.put(id, texture);
        }
        texture.upload(image);
    }

    public static final class LegacyTexture extends AbstractTexture implements AutoCloseable {
        private final int handle;
        private final Identifier identifier;
        private int width;
        private int height;
        private boolean linear = true;
        private boolean repeat;
        private boolean closed;

        private LegacyTexture(int handle, int width, int height) {
            this.handle = handle;
            this.identifier = Identifier.fromNamespaceAndPath("neoraven", "legacy_texture/" + handle);
            create(width, height);
            Minecraft.getInstance().getTextureManager().register(identifier, this);
        }

        private void create(int width, int height) {
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
            this.texture = RenderSystem.getDevice().createTexture("neoraven-legacy-" + handle,
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    GpuFormat.RGBA8_UNORM, this.width, this.height, 1, 1);
            this.textureView = RenderSystem.getDevice().createTextureView(texture);
            this.sampler = createSampler();
        }

        private GpuSampler createSampler() {
            FilterMode filter = linear ? FilterMode.LINEAR : FilterMode.NEAREST;
            AddressMode address = repeat ? AddressMode.REPEAT : AddressMode.CLAMP_TO_EDGE;
            return RenderSystem.getDevice().createSampler(address, address, filter, filter, 1, OptionalDouble.empty());
        }

        public Identifier identifier() {
            return identifier;
        }

        void setFilter(boolean linear, boolean repeat) {
            if (this.linear == linear && this.repeat == repeat) {
                return;
            }
            this.linear = linear;
            this.repeat = repeat;
            GpuSampler previous = sampler;
            sampler = createSampler();
            if (previous != null) {
                previous.close();
            }
        }

        void upload(int mipLevel, int width, int height, int format, ByteBuffer pixels) {
            if (mipLevel > 0) {
                return;
            }
            if (width != this.width || height != this.height) {
                recreate(width, height);
            }
            if (pixels == null || !pixels.hasRemaining()) {
                return;
            }
            ByteBuffer source = pixels.slice();
            if (format != GL11.GL_RGBA && format != GL11.GL_RGBA8) {
                source = expandToRgba(source, width, height, format);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, source,
                    Math.max(0, mipLevel), 0, 0, 0, width, height);
        }

        void upload(NativeImage image) {
            if (image.getWidth() != width || image.getHeight() != height) {
                recreate(image.getWidth(), image.getHeight());
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
        }

        void uploadSub(int mipLevel, int xOffset, int yOffset, int width, int height, int format, ByteBuffer pixels) {
            if (mipLevel > 0 || pixels == null || !pixels.hasRemaining()) return;
            ByteBuffer source = pixels.slice();
            if (format != GL11.GL_RGBA && format != GL11.GL_RGBA8) {
                source = expandToRgba(source, width, height, format);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, source,
                    Math.max(0, mipLevel), 0, xOffset, yOffset, width, height);
        }

        private void recreate(int width, int height) {
            if (textureView != null) textureView.close();
            if (texture != null) texture.close();
            create(width, height);
        }

        private static ByteBuffer expandToRgba(ByteBuffer source, int width, int height, int format) {
            int count = width * height;
            ByteBuffer out = ByteBuffer.allocateDirect(count * 4);
            for (int i = 0; i < count; i++) {
                int alpha = 255;
                int red = 255, green = 255, blue = 255;
                if (format == GL11.GL_ALPHA && source.remaining() > 0) {
                    alpha = source.get() & 0xFF;
                } else if (format == GL11.GL_LUMINANCE_ALPHA && source.remaining() >= 2) {
                    red = green = blue = source.get() & 0xFF;
                    alpha = source.get() & 0xFF;
                } else if (source.remaining() >= 3) {
                    red = source.get() & 0xFF;
                    green = source.get() & 0xFF;
                    blue = source.get() & 0xFF;
                }
                out.put((byte) red).put((byte) green).put((byte) blue).put((byte) alpha);
            }
            out.flip();
            return out;
        }


        public int handle() {
            return handle;
        }

        public int width() { return width; }
        public int height() { return height; }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                releaseTextures();
            }
        }
    }
}
