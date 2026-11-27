package xyz.daikirai.gui.onyx.menu;

import xyz.daikirai.compat.gl.LegacyTextures;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import xyz.daikirai.compat.TextureUtil;
import xyz.daikirai.compat.gl.LegacyTextures;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/** Uploads classpath cover PNGs through the legacy texture bridge. */
final class ProtocolCover {
    private static final String ROOT = "/assets/clickgui/textures/menu/";
    private static final String[] NAMES = {"cover-189", "cover-1206"};

    private ProtocolCover() {
    }

    static Identifier[][] register() {
        Identifier[][] locations = new Identifier[NAMES.length][2];
        for (int i = 0; i < NAMES.length; i++) {
            locations[i][0] = load("protocol/" + NAMES[i], ROOT + NAMES[i] + ".png");
            locations[i][1] = load("protocol/" + NAMES[i] + "-frost", ROOT + NAMES[i] + "-frost.png");
        }
        return locations;
    }

    private static Identifier load(String path, String resource) {
        int id = TextureUtil.glGenTextures();
        try (InputStream in = ProtocolCover.class.getResourceAsStream(resource)) {
            if (in == null) throw new FileNotFoundException(resource);
            NativeImage image = TextureUtil.readBufferedImage(in);
            try {
                TextureUtil.uploadTextureImageAllocate(id, image, false, false);
            } finally {
                image.close();
            }
        } catch (IOException error) {
            throw new IllegalStateException("Missing cover " + path, error);
        }
        LegacyTextures.LegacyTexture texture = LegacyTextures.get(id);
        return texture == null ? Identifier.fromNamespaceAndPath("clickgui", path) : texture.identifier();
    }
}
