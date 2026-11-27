package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyKeys;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;

public final class Zoom {
    private static KeyMapping zoomKey;

    private Zoom() {
    }

    public static void find() {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
            if (!xyz.daikirai.compat.LegacyKeys.keyDescription(k).equals("of.key.zoom")) continue;
            zoomKey = k;
        }
    }

    public static boolean isZooming() {
        return zoomKey != null && zoomKey.isDown();
    }
}
