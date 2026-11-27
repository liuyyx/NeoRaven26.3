package xyz.daikirai.compat;

import com.mojang.blaze3d.platform.NativeImage;
import xyz.daikirai.compat.gl.LegacyTextures;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/** 1.8 TextureUtil facade backed by NativeImage uploads. */
public final class TextureUtil {
    private TextureUtil() {
    }

    public static int glGenTextures() {
        return LegacyTextures.create();
    }

    public static void deleteTexture(int id) {
        LegacyTextures.delete(id);
    }

    public static NativeImage readBufferedImage(InputStream stream) throws IOException {
        return NativeImage.read(stream);
    }

    public static int uploadTextureImageAllocate(int id, NativeImage image, boolean blur, boolean clamp) {
        LegacyTextures.uploadImage(id, image);
        return id;
    }

    public static int uploadTextureImageAllocate(int id, BufferedImage image, boolean blur, boolean clamp) {
        NativeImage nativeImage = toNative(image);
        try {
            return uploadTextureImageAllocate(id, nativeImage, blur, clamp);
        } finally {
            nativeImage.close();
        }
    }

    public static void allocateTexture(int id, int width, int height) {
        NativeImage image = new NativeImage(width, height, true);
        try {
            LegacyTextures.uploadImage(id, image);
        } finally {
            image.close();
        }
    }

    private static NativeImage toNative(BufferedImage image) {
        NativeImage nativeImage = new NativeImage(image.getWidth(), image.getHeight(), true);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                nativeImage.setPixel(x, y, image.getRGB(x, y));
            }
        }
        return nativeImage;
    }
}
