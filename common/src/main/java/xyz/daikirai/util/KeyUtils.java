package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyKeys;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import xyz.daikirai.compat.InputCompat;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.MinecraftForge;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;

public final class KeyUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean simulatingMouse;

    private KeyUtils() {
    }

    public static boolean isDown(KeyMapping keyBinding) {
        return keyBinding.isDown();
    }

    public static boolean isDown(int code) {
        return code != 0 && (code < 0 ? InputCompat.isButtonDown(code + 100) : InputCompat.isKeyDown(code));
    }

    public static void press(KeyMapping keyBinding) {
        xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(keyBinding), true);
        xyz.daikirai.compat.LegacyKeys.onTick(xyz.daikirai.compat.LegacyKeys.keyCode(keyBinding));
    }

    public static void release(KeyMapping keyBinding) {
        xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(keyBinding), false);
    }

    public static void click(KeyMapping keyBinding) {
        press(keyBinding);
        release(keyBinding);
    }

    public static int heldHotbarKey() {
        for (int i = 0; i < 9; ++i) {
            if (!isDown(mc.options.keyHotbarSlots[i])) {
                continue;
            }
            return i;
        }
        return -1;
    }

    private static Field eventButton, eventButtonState, mouseButtons;

    public static boolean simulateMouse(int button, boolean state) {
        boolean notCancelled = true;
        try {
            if (eventButton == null) {
                eventButton = ReflectionHelper.findField(MouseEvent.class, "button");
                eventButtonState = ReflectionHelper.findField(MouseEvent.class, "buttonstate");
                mouseButtons = ReflectionHelper.findField(Mouse.class, "buttons");
            }
            MouseEvent mouseEvent = new MouseEvent();
            eventButton.set(mouseEvent, button);
            eventButtonState.set(mouseEvent, state);
            simulatingMouse = true;
            MinecraftForge.EVENT_BUS.post(mouseEvent);
            notCancelled = !mouseEvent.isCanceled();
            simulatingMouse = false;
            if (notCancelled) {
                ByteBuffer byteBuffer = (ByteBuffer) mouseButtons.get(null);
                if (button >= 0 && button < byteBuffer.limit()) {
                    byteBuffer.put(button, (byte) (state ? 1 : 0));
                }
            }
        } catch (IllegalAccessException illegalAccessException) {
        }
        return notCancelled;
    }
}
