package xyz.daikirai.module.render;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import xyz.daikirai.compat.NeoRavenScreen;
import xyz.daikirai.compat.GuiScreenEvent;

import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.lwjgl.Keyboard;
import xyz.daikirai.compat.lwjgl.Mouse;
import xyz.daikirai.gui.onyx.NotificationCenterScreen;
import xyz.daikirai.gui.onyx.hud.NotificationHistory;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;

/** An action module, like Music Player: its binding opens a screen rather than a running HUD. */
public final class NotificationCenterModule extends Module {
    public static NotificationCenterModule instance;
    public static ButtonSetting swipeToOpen, openButton;
    public static SliderSetting guiScale;
    private static final Input INPUT = new Input();
    private static boolean installed;
    private boolean held;

    public NotificationCenterModule(int key) {
        super("Notification Center", Category.other, key);
        instance = this;
    }

    @Override public void link() {
        swipeToOpen = (ButtonSetting) ModuleManager.setting(this, "Swipe to open");
        openButton = (ButtonSetting) ModuleManager.setting(this, "Open");
        guiScale = (SliderSetting) ModuleManager.setting(this, "GUI Scale");
        if (!installed) {
            installed = true;
            xyz.daikirai.NeoRaven.EVENT_BUS.register(INPUT);
        }
    }

    public static float scale() { return guiScale == null ? 1.0F : (float) guiScale.getInput(); }

    public static boolean gestureContext(Object screen) {
        return screen instanceof ChatScreen || screen instanceof PauseScreen;
    }

    public static void open() {
        if (mc.level == null || mc.player == null) return;
        if (mc.gui.screen() instanceof NotificationCenterScreen) {
            ((NotificationCenterScreen) mc.gui.screen()).close();
        } else {
            mc.gui.setScreen(new NotificationCenterScreen(mc.gui.screen()));
        }
    }

    @Override public void onEnable() { disable(); open(); }
    @Override public void guiButtonToggled(ButtonSetting setting) {
        if (setting == openButton) open(); else super.guiButtonToggled(setting);
    }

    /** GUI bindings are consumed by Input before chat can insert the bound character. */
    @Override public boolean pollBind() {
        int key = getKeycode();
        boolean down = key != 0 && key != -1 && key >= -100 && key < Keyboard.KEYBOARD_SIZE
                && (key < 0 ? Mouse.isButtonDown(key + 100) : Keyboard.isKeyDown(key));
        boolean pressed = down && !held;
        held = down;
        if (pressed && mc.gui.screen() == null) open();
        return pressed;
    }

    @Override public void releaseBind() { super.releaseBind(); held = false; }

    public static boolean boundKey(int key) { return instance != null && key > 0 && key == instance.getKeycode(); }
    public static boolean boundMouse(int button) {
        return instance != null && button >= 0 && instance.getKeycode() == button - 100;
    }

    public static void consumeBind() { if (instance != null) instance.held = true; }

    private static final class Input {
        private NeoRavenScreen origin;
        private float startY;
        private Object world;

        @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.START) return;
            if (world != mc.level) {
                if (world != null) NotificationHistory.clear();
                world = mc.level;
            }
            if (origin != mc.gui.screen()) origin = null;
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void key(GuiScreenEvent.KeyboardInputEvent.Pre event) {
            if (event.gui instanceof NeoRavenScreen neo && keyInput(neo, Keyboard.getEventKey(), Keyboard.getEventKeyState(), Keyboard.isRepeatEvent()))
                event.setCanceled(true);
        }

        boolean keyInput(NeoRavenScreen screen, int key, boolean down, boolean repeat) {
            if (mc.level == null || screen != mc.gui.screen() || !gestureContext(screen)
                    || !down || repeat || !boundKey(key)) return false;
            consumeBind(); open(); return true;
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void mouse(GuiScreenEvent.MouseInputEvent.Pre event) {
            float y = event.gui.height - Mouse.getEventY() * event.gui.height / (float) mc.getWindow().getHeight() - 1.0F;
            if (event.gui instanceof NeoRavenScreen neo && mouseInput(neo, Mouse.getEventButton(), Mouse.getEventButtonState(), Mouse.isButtonDown(0), y))
                event.setCanceled(true);
        }

        boolean mouseInput(NeoRavenScreen screen, int button, boolean down, boolean leftDown, float y) {
            if (mc.level == null || screen != mc.gui.screen() || !gestureContext(screen)) {
                origin = null; return false;
            }
            if (down && boundMouse(button)) { consumeBind(); open(); return true; }
            if (swipeToOpen == null || !swipeToOpen.isToggled()) { origin = null; return false; }
            if (button == 0 && down && y >= -1 && y <= Math.max(8.0F, screen.height * 0.025F)) {
                origin = screen; startY = y; return true;
            } else if (origin == screen) {
                if (button == 0 && !down) { origin = null; return true; }
                if (leftDown && y - startY >= 8.0F) {
                    NeoRavenScreen parent = origin; origin = null;
                    mc.gui.setScreen(new NotificationCenterScreen(parent, startY, y));
                }
                return true;
            }
            return false;
        }
    }
}
