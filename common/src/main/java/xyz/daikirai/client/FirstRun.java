package xyz.daikirai.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.gui.onyx.menu.AndroidMainMenu;
import xyz.daikirai.gui.onyx.menu.MainMenu;
import xyz.daikirai.gui.onyx.menu.WelcomeScreen;

import java.io.File;

/**
 * First launch detection for the welcome screen.
 *
 * <p>The rule is the client's own config folder: if {@code <game dir>/keystrokes} does not exist yet,
 * this is a fresh install. That has to be sampled <b>before</b> {@link ClientConfig#load()} runs,
 * because loading the config creates the folder on a fresh install — once it exists the answer is
 * "no welcome". {@link #capture()} runs at the top of the client's {@code init} for exactly that
 * reason.</p>
 *
 * <p>The client tick waits for the vanilla, Onyx, or Android title screen before showing the
 * welcome screen, and leaves all other screens untouched.</p>
 */
public final class FirstRun {

    /** Directory that only exists after the client has run once (see {@link ClientConfig#DIR}). */
    private static final File CONFIG_DIR = new File(ClientConfig.DIR);

    private static boolean firstLaunch;
    private static boolean pending;

    /** Must be called before anything touches {@link ClientConfig#load()}. */
    public static void capture() {
        firstLaunch = !CONFIG_DIR.isDirectory();
        pending = firstLaunch;
        System.out.println("[onyx] first launch: " + firstLaunch + " (" + CONFIG_DIR + ")");
    }

    public static boolean isFirstLaunch() {
        return firstLaunch;
    }

    /** True while the welcome screen still has to be shown this session. */
    public static boolean pending() {
        return pending;
    }

    /** "Get started" was pressed: never show it again this session. */
    public static void dismissed() {
        pending = false;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pending) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui.screen();
        if (!(screen instanceof TitleScreen || screen instanceof MainMenu || screen instanceof AndroidMainMenu)) {
            return;
        }
        mc.gui.setScreen(new WelcomeScreen());
    }
}
