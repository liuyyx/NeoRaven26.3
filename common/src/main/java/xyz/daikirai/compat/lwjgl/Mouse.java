package xyz.daikirai.compat.lwjgl;

import net.minecraft.client.Minecraft;

import xyz.daikirai.compat.CursorCompat;
import xyz.daikirai.compat.InputCompat;

/** Event-shaped compatibility facade for callers written against LWJGL 2. */
public final class Mouse {
    public static final int BUTTON_LEFT = 0, BUTTON_RIGHT = 1, BUTTON_MIDDLE = 2;
    public static final int BUTTON_0 = 0, BUTTON_1 = 1, BUTTON_2 = 2, BUTTON_3 = 3,
            BUTTON_4 = 4, BUTTON_5 = 5, BUTTON_6 = 6, BUTTON_7 = 7;

    private static volatile int eventButton = -1;
    private static volatile boolean eventButtonState;
    private static volatile int eventDWheel;
    private static volatile int eventX;
    private static volatile int eventY;
    private static volatile int eventDX;
    private static volatile int eventDY;
    private static volatile long eventNanoseconds;

    private Mouse() {
    }

    public static void setEventState(int button, boolean state, int wheel, int x, int y, int dx, int dy) {
        eventButton = button;
        eventButtonState = state;
        eventDWheel = wheel;
        eventX = x;
        eventY = y;
        eventDX = dx;
        eventDY = dy;
        eventNanoseconds = System.nanoTime();
    }

    public static void poll() {
    }

    public static boolean isButtonDown(int button) { return InputCompat.isButtonDown(button); }

    public static String getButtonName(int button) {
        return switch (button) {
            case BUTTON_LEFT -> "BUTTON0";
            case BUTTON_RIGHT -> "BUTTON1";
            case BUTTON_MIDDLE -> "BUTTON2";
            default -> button >= 0 && button < 8 ? "BUTTON" + button : "UNKNOWN";
        };
    }

    public static int getEventButton() { return eventButton; }
    public static boolean getEventButtonState() { return eventButtonState; }
    public static int getEventDWheel() { return eventDWheel; }
    public static int getEventX() { return eventX; }
    public static int getEventY() { return eventY; }
    public static int getEventDX() { return eventDX; }
    public static int getEventDY() { return eventDY; }
    public static long getEventNanoseconds() { return eventNanoseconds; }
    public static int getX() { return (int) Math.round(CursorCompat.x()); }
    public static int getY() { return (int) Math.round(CursorCompat.y()); }
    public static int getDX() { return eventDX; }
    public static int getDY() { return eventDY; }
    public static int getDWheel() { return eventDWheel; }
    public static int getButtonCount() { return 8; }
    public static boolean hasWheel() { return true; }
    public static void setGrabbed(boolean grabbed) {
        if (grabbed) CursorCompat.grab(); else CursorCompat.release();
    }
    public static boolean isGrabbed() { return CursorCompat.isGrabbed(); }
    public static boolean isInsideWindow() { return true; }

    public static boolean isCreated() { return net.minecraft.client.Minecraft.getInstance() != null; }
}
