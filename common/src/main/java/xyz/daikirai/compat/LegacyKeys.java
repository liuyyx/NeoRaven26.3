package xyz.daikirai.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class LegacyKeys {
    private LegacyKeys() {
    }

    public static int keyCode(KeyMapping binding) {
        return binding == null ? -1 : binding.getDefaultKey().getValue();
    }

    public static boolean isDown(KeyMapping binding) {
        return binding != null && binding.isDown();
    }

    public static void setKeyBindState(int keyCode, boolean pressed) {
        KeyMapping.set(InputConstants.Type.KEYBOARD.getOrCreate(keyCode), pressed);
    }

    public static void onTick(int keyCode) {
        KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
    }

    public static void setKeyCode(KeyMapping binding, int keyCode) {
        if (binding != null) binding.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
    }

    public static void resetMapping() {
        KeyMapping.resetMapping();
    }

    public static String keyDescription(KeyMapping binding) {
        return binding == null ? "" : binding.getName();
    }
}
