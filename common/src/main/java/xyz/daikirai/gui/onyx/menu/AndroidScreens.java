package xyz.daikirai.gui.onyx.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/**
 * Routes the vanilla world / server selection screens to the Android rewrites.
 *
 * <p>Only while the title screen is in the Android style: picking "Minecraft" for the menu should
 * still give the untouched game screens. Only the exact vanilla classes are replaced - the
 * create-world and add-server flows are separate screens and stay vanilla.</p>
 *
 * <p>It also owns the "no world, no pause menu" rule: a pause menu requested while no world is
 * loaded cannot work (its quit button dereferences {@code theWorld}), so it is replaced by the
 * title screen instead of being shown and crashing on the first click.</p>
 */
public final class AndroidScreens {

    private AndroidScreens() {
    }

    public static Screen wrap(Screen requested) {
        if (requested == null) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (requested.getClass() == PauseScreen.class && mc.level == null) {
            return MenuStyle.current() == MenuStyle.ANDROID ? new AndroidMainMenu() : new TitleScreen();
        }
        // The mirror case: a title screen while a world is still loaded is a dead end. Nothing can
        // be joined from there and the pause menu is gone, so the only way out is restarting the
        // client. Send such a request to the pause menu instead.
        if (mc.level != null && requested instanceof TitleScreen) {
            return new PauseScreen(false);
        }
        if (MenuStyle.current() != MenuStyle.ANDROID) {
            return requested;
        }
        net.minecraft.client.gui.screens.Screen parent = parentFor(mc);
        if (requested.getClass() == SelectWorldScreen.class) {
            return new AndroidSelectWorldScreen(parent);
        }
        if (requested.getClass() == JoinMultiplayerScreen.class) {
            return new AndroidMultiplayerScreen(parent);
        }
        return requested;
    }

    /**
     * Whether {@code screen} only works while a world is loaded. The pause menu is the dangerous
     * one: shown without a world, its "Save and Quit" dereferences {@code mc.level} and crashes.
     */
    /** The "Menu background" picker, shared by both title screens. */
    public static NeoRavenScreen backgroundPicker(net.minecraft.client.gui.screens.Screen parent) {
        return new BackgroundScreen(parent);
    }

    public static boolean needsWorld(Screen screen) {
        return screen instanceof PauseScreen || screen instanceof DisconnectedScreen
                || screen.getClass() == JoinMultiplayerScreen.class || screen.getClass() == SelectWorldScreen.class;
    }

    /**
     * The screen a list should return to. Transient screens (the disconnect notice, the pause menu,
     * another list) are dropped: returning to them once the world is gone is what left the client
     * on a pause menu whose quit button then crashed.
     */
    private static net.minecraft.client.gui.screens.Screen parentFor(Minecraft mc) {
        Screen current = mc.gui.screen();
        if (!(current instanceof NeoRavenScreen legacy)) {
            return null;
        }
        if (needsWorld(current) || current instanceof AndroidListScreen) {
            return null;
        }
        if (mc.level == null && !(current instanceof TitleScreen)) {
            return null;
        }
        return current;
    }
}
