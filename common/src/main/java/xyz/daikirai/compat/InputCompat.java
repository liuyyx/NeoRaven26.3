package xyz.daikirai.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMouse;

public final class InputCompat {
    private InputCompat() {
    }

    public static boolean isKeyDown(int lwjglKey) {
        if (Minecraft.getInstance() == null) {
            return false;
        }
        int sdlKey = KeyCodes.toSdl(lwjglKey);
        return sdlKey >= 0 && InputConstants.isKeyDown(sdlKey);
    }

    public static boolean isButtonDown(int lwjglButton) {
        int button = MouseButtons.toSdl(lwjglButton);
        return Minecraft.getInstance() != null && button > 0
                && (SDLMouse.SDL_GetMouseState(null, null) & (1 << (button - 1))) != 0;
    }
}
