package xyz.daikirai.compat;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** LWJGL2 Keyboard constants persisted by NeoRaven to 26.3 SDL scancodes. */
public final class KeyCodes {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoRaven/KeyCodes");
    private static final int UNKNOWN = -1;
    private static final int[] LWJGL2_TO_SDL = new int[256];
    private static final int[] SDL_TO_LWJGL2 = new int[512];
    private static final String[] LEGACY_NAMES = new String[LWJGL2_TO_SDL.length];
    private static final Set<Integer> UNKNOWN_KEYS = ConcurrentHashMap.newKeySet();

    static {
        Arrays.fill(LWJGL2_TO_SDL, UNKNOWN);
        // Canonical LWJGL 2.9.4 names are script API values, not localized key labels.
        names(0, "NONE ESCAPE 1 2 3 4 5 6 7 8 9 0 MINUS EQUALS BACK TAB "
                + "Q W E R T Y U I O P LBRACKET RBRACKET RETURN LCONTROL "
                + "A S D F G H J K L SEMICOLON APOSTROPHE GRAVE LSHIFT BACKSLASH "
                + "Z X C V B N M COMMA PERIOD SLASH RSHIFT MULTIPLY LMENU SPACE CAPITAL "
                + "F1 F2 F3 F4 F5 F6 F7 F8 F9 F10 NUMLOCK SCROLL NUMPAD7 NUMPAD8 NUMPAD9 "
                + "SUBTRACT NUMPAD4 NUMPAD5 NUMPAD6 ADD NUMPAD1 NUMPAD2 NUMPAD3 NUMPAD0 DECIMAL");
        names(87, "F11 F12");
        names(100, "F13 F14 F15 F16 F17 F18");
        names(112, "KANA F19");
        names(121, "CONVERT");
        names(123, "NOCONVERT");
        names(125, "YEN");
        names(141, "NUMPADEQUALS");
        names(144, "CIRCUMFLEX AT COLON UNDERLINE KANJI STOP AX UNLABELED");
        names(156, "NUMPADENTER RCONTROL");
        names(167, "SECTION");
        names(179, "NUMPADCOMMA");
        names(181, "DIVIDE");
        names(183, "SYSRQ RMENU");
        names(196, "FUNCTION PAUSE");
        names(199, "HOME UP PRIOR");
        names(203, "LEFT");
        names(205, "RIGHT");
        names(207, "END DOWN NEXT INSERT DELETE");
        names(218, "CLEAR LMETA RMETA APPS POWER SLEEP");
        int[] letters = {
                InputConstants.KEY_A, InputConstants.KEY_B, InputConstants.KEY_C, InputConstants.KEY_D,
                InputConstants.KEY_E, InputConstants.KEY_F, InputConstants.KEY_G, InputConstants.KEY_H,
                InputConstants.KEY_I, InputConstants.KEY_J, InputConstants.KEY_K, InputConstants.KEY_L,
                InputConstants.KEY_M, InputConstants.KEY_N, InputConstants.KEY_O, InputConstants.KEY_P,
                InputConstants.KEY_Q, InputConstants.KEY_R, InputConstants.KEY_S, InputConstants.KEY_T,
                InputConstants.KEY_U, InputConstants.KEY_V, InputConstants.KEY_W, InputConstants.KEY_X,
                InputConstants.KEY_Y, InputConstants.KEY_Z
        };
        int[] lwjglLetters = {30, 48, 46, 32, 18, 33, 34, 35, 23, 36, 37, 38, 50, 49, 24, 25, 16, 19, 31, 20, 22, 47, 17, 45, 21, 44};
        for (int i = 0; i < letters.length; i++) {
            LWJGL2_TO_SDL[lwjglLetters[i]] = letters[i];
        }
        int[] digits = {
                InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3, InputConstants.KEY_4,
                InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7, InputConstants.KEY_8,
                InputConstants.KEY_9, InputConstants.KEY_0
        };
        for (int i = 0; i < digits.length; i++) {
            LWJGL2_TO_SDL[i + 2] = digits[i];
        }
        int[] functionKeys = {
                InputConstants.KEY_F1, InputConstants.KEY_F2, InputConstants.KEY_F3, InputConstants.KEY_F4,
                InputConstants.KEY_F5, InputConstants.KEY_F6, InputConstants.KEY_F7, InputConstants.KEY_F8,
                InputConstants.KEY_F9, InputConstants.KEY_F10
        };
        for (int i = 0; i < functionKeys.length; i++) {
            LWJGL2_TO_SDL[59 + i] = functionKeys[i];
        }
        map(87, InputConstants.KEY_F11);
        map(88, InputConstants.KEY_F12);
        map(100, InputConstants.KEY_F13);
        map(101, InputConstants.KEY_F14);
        map(102, InputConstants.KEY_F15);
        map(103, InputConstants.KEY_F16);
        map(104, InputConstants.KEY_F17);
        map(105, InputConstants.KEY_F18);
        map(113, InputConstants.KEY_F19);
        map(1, InputConstants.KEY_ESCAPE);
        map(12, InputConstants.KEY_MINUS);
        map(13, InputConstants.KEY_EQUALS);
        map(14, InputConstants.KEY_BACKSPACE);
        map(15, InputConstants.KEY_TAB);
        map(26, InputConstants.KEY_LBRACKET);
        map(27, InputConstants.KEY_RBRACKET);
        map(28, InputConstants.KEY_RETURN);
        map(29, InputConstants.KEY_LCONTROL);
        map(39, InputConstants.KEY_SEMICOLON);
        map(40, InputConstants.KEY_APOSTROPHE);
        map(41, InputConstants.KEY_GRAVE);
        map(42, InputConstants.KEY_LSHIFT);
        map(43, InputConstants.KEY_BACKSLASH);
        map(51, InputConstants.KEY_COMMA);
        map(52, InputConstants.KEY_PERIOD);
        map(53, InputConstants.KEY_SLASH);
        map(54, InputConstants.KEY_RSHIFT);
        map(55, InputConstants.KEY_MULTIPLY);
        map(56, InputConstants.KEY_LALT);
        map(57, InputConstants.KEY_SPACE);
        map(58, InputConstants.KEY_CAPSLOCK);
        map(69, InputConstants.KEY_NUMLOCK);
        map(70, InputConstants.KEY_SCROLLLOCK);
        map(71, InputConstants.KEY_NUMPAD7);
        map(72, InputConstants.KEY_NUMPAD8);
        map(73, InputConstants.KEY_NUMPAD9);
        map(74, SDLScancode.SDL_SCANCODE_KP_MINUS);
        map(75, InputConstants.KEY_NUMPAD4);
        map(76, InputConstants.KEY_NUMPAD5);
        map(77, InputConstants.KEY_NUMPAD6);
        map(78, InputConstants.KEY_ADD);
        map(79, InputConstants.KEY_NUMPAD1);
        map(80, InputConstants.KEY_NUMPAD2);
        map(81, InputConstants.KEY_NUMPAD3);
        map(82, InputConstants.KEY_NUMPAD0);
        map(83, SDLScancode.SDL_SCANCODE_KP_PERIOD);
        map(112, SDLScancode.SDL_SCANCODE_INTERNATIONAL2); // Katakana/Hiragana
        map(121, SDLScancode.SDL_SCANCODE_INTERNATIONAL4); // Henkan
        map(123, SDLScancode.SDL_SCANCODE_INTERNATIONAL5); // Muhenkan
        map(125, SDLScancode.SDL_SCANCODE_INTERNATIONAL3); // Yen
        map(141, InputConstants.KEY_NUMPADEQUALS);
        map(156, InputConstants.KEY_NUMPADENTER);
        map(157, InputConstants.KEY_RCONTROL);
        map(179, InputConstants.KEY_NUMPADCOMMA);
        map(181, SDLScancode.SDL_SCANCODE_KP_DIVIDE);
        map(183, InputConstants.KEY_PRINTSCREEN);
        map(184, InputConstants.KEY_RALT);
        map(197, InputConstants.KEY_PAUSE);
        map(199, InputConstants.KEY_HOME);
        map(200, InputConstants.KEY_UP);
        map(201, InputConstants.KEY_PAGEUP);
        map(203, InputConstants.KEY_LEFT);
        map(205, InputConstants.KEY_RIGHT);
        map(207, InputConstants.KEY_END);
        map(208, InputConstants.KEY_DOWN);
        map(209, InputConstants.KEY_PAGEDOWN);
        map(210, InputConstants.KEY_INSERT);
        map(211, InputConstants.KEY_DELETE);
        map(218, SDLScancode.SDL_SCANCODE_CLEAR);
        map(219, InputConstants.KEY_LGUI);
        map(220, InputConstants.KEY_RGUI);
        map(221, SDLScancode.SDL_SCANCODE_APPLICATION);
        map(222, SDLScancode.SDL_SCANCODE_POWER);
        map(223, SDLScancode.SDL_SCANCODE_SLEEP);
        for (int key = 1; key < LWJGL2_TO_SDL.length; key++) {
            int sdlKey = LWJGL2_TO_SDL[key];
            if (sdlKey != UNKNOWN) {
                SDL_TO_LWJGL2[sdlKey] = key;
            }
        }
    }

    private KeyCodes() {
    }

    private static void map(int lwjglKey, int sdlKey) {
        LWJGL2_TO_SDL[lwjglKey] = sdlKey;
    }

    public static int toSdl(int lwjglKey) {
        if (lwjglKey == 0) {
            return UNKNOWN;
        }
        if (lwjglKey > 0 && lwjglKey < LWJGL2_TO_SDL.length) {
            int mapped = LWJGL2_TO_SDL[lwjglKey];
            if (mapped != UNKNOWN) {
                return mapped;
            }
        }
        warnUnknown(lwjglKey);
        return UNKNOWN;
    }

    /** Returns 0 (unbound) when a modern key has no legacy representation. */
    public static int toLwjgl2(int sdlKey) {
        return sdlKey > 0 && sdlKey < SDL_TO_LWJGL2.length ? SDL_TO_LWJGL2[sdlKey] : 0;
    }

    public static String legacyName(int lwjglKey) {
        return lwjglKey >= 0 && lwjglKey < LEGACY_NAMES.length ? LEGACY_NAMES[lwjglKey] : null;
    }

    private static void names(int first, String group) {
        String[] names = group.split(" ");
        System.arraycopy(names, 0, LEGACY_NAMES, first, names.length);
    }

    public static String displayName(int lwjglKey) {
        if (lwjglKey == 0) {
            return "None";
        }
        int sdlKey = toSdl(lwjglKey);
        return sdlKey == UNKNOWN ? "Unknown(" + lwjglKey + ")"
                : InputConstants.Type.KEYBOARD.getOrCreate(sdlKey).getDisplayName().getString();
    }

    private static void warnUnknown(int lwjglKey) {
        if (UNKNOWN_KEYS.add(lwjglKey)) {
            LOGGER.warn("Unknown LWJGL2 key code {}; keeping it as an unbound legacy value", lwjglKey);
        }
    }
}
