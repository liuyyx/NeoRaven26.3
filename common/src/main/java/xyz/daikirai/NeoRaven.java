package xyz.daikirai;

import net.minecraft.network.protocol.Packet;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.daikirai.account.AccountManager;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.ChatCommands;
import xyz.daikirai.client.ClientConfig;
import xyz.daikirai.client.FirstRun;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Irc;
import xyz.daikirai.client.Keystrokes;
import xyz.daikirai.client.RenderDispatcher;
import xyz.daikirai.client.Sounds;
import xyz.daikirai.client.WindowTitle;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.EventBus;
import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.GuiOpenEvent;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.gui.ClickGui;
import xyz.daikirai.gui.onyx.OnyxClickGui;
import xyz.daikirai.gui.onyx.menu.AndroidScreens;
import xyz.daikirai.gui.onyx.menu.MenuStyle;
import xyz.daikirai.gui.onyx.menu.SettingsStyle;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.HudModule;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.music.MusicScreen;
import xyz.daikirai.script.ScriptDelegated;
import xyz.daikirai.script.ScriptEvents;
import xyz.daikirai.script.ScriptManager;
import xyz.daikirai.script.ScriptReflection;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.RotationManager;
import xyz.daikirai.util.Zoom;

public final class NeoRaven {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoRaven");
    private static final NeoRaven INSTANCE = new NeoRaven();

    public static final EventBus EVENT_BUS = new EventBus();
    public static Minecraft mc;

    private static boolean initialized;
    private static boolean postInitPending;
    private static boolean modulesReady;
    private static boolean firstTick = true;

    private NeoRaven() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        mc = Minecraft.getInstance();

        FirstRun.capture();
        EVENT_BUS.register(new FirstRun());
        ScriptReflection.init();
        ScriptEvents.bind(ScriptDelegated.class);
        AccountManager.instance().load();
        EVENT_BUS.register(INSTANCE);
        EVENT_BUS.register(new RenderDispatcher());
        EVENT_BUS.register(new Keystrokes());
        Keystrokes.instance = new Keystrokes();
        Keystrokes.load();
        postInitPending = true;
        LOGGER.info("NeoRaven loaded");
    }

    public static void onGameLoadFinished() {
        postInitPending = true;
    }

    /**
     * Builds the module list and loads the config on the first client tick.
     *
     * <p>Module constructors create Onyx HUDs and shaders, which needs a current GL context.
     * {@link #init()} runs from the Minecraft constructor and has none yet, so everything that
     * touches the renderer waits for the tick loop; the first tick is also after the loader has
     * finished and the window exists.</p>
     */
    private static void postInit() {
        if (!postInitPending || mc == null || mc.gameDirectory == null) {
            return;
        }
        postInitPending = false;
        if (modulesReady) {
            return;
        }
        modulesReady = true;
        ModuleManager.init();
        ClickGui.instance = new ClickGui();
        ClientConfig.load();
    }

    private boolean pollBind(Module module) {
        return module.pollBind();
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (mc.gui.screen() instanceof OnyxClickGui onyx && event.gui == null && onyx.deferClose()) {
            event.setCanceled(true);
            return;
        }
        if (mc.gui.screen() instanceof MusicScreen music && event.gui == null && music.deferClose()) {
            event.setCanceled(true);
            return;
        }
        event.gui = MenuStyle.wrap(event.gui);
        event.gui = SettingsStyle.wrap(event.gui);
        event.gui = AndroidScreens.wrap(event.gui);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        postInit();
        WindowTitle.tick();
        if (PacketQueue.active) {
            PacketQueue.tick();
        }
        if (mc.player == null || mc.level == null) {
            for (Module module : ModuleManager.modules) {
                module.releaseBind();
            }
            return;
        }
        if (firstTick) {
            firstTick = false;
            ScriptManager.reload();
            xyz.daikirai.client.Profiles.loadDefault();
            Zoom.find();
        }
        boolean profileHandled = false;
        for (Module module : ModuleManager.modules) {
            if (module.moduleCategory() == Category.profiles) {
                if (profileHandled || mc.gui.screen() != null || !pollBind(module)) {
                    continue;
                }
                profileHandled = true;
                continue;
            }
            pollBind(module);
            if (mc.gui.screen() instanceof ClickGui) {
                module.guiUpdate();
            }
            if (module.isEnabled()) {
                module.onUpdate();
            }
        }
        if (ModuleManager.hud.isEnabled()) {
            HudModule.sort();
        }
        Irc.tick();
        Sounds.flush();
        if (xyz.daikirai.client.KeystrokesGui.open) {
            xyz.daikirai.client.KeystrokesGui.open = false;
            mc.gui.setScreen(new xyz.daikirai.client.KeystrokesGui());
        }
        if (mc.player.isPassenger()) {
            if (RotationManager.rotating) {
                RotationManager.updateBody(RotationManager.serverYaw);
            }
            RotationManager.wasRotating = RotationManager.rotating;
            RotationManager.setLast(RotationManager.serverYaw, RotationManager.serverPitch, RotationManager.lastPitch);
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (event.type == 2 || !Chat.inWorld()) {
            return;
        }
        String text = Chat.strip(event.message.getString());
        if (text.isEmpty()) {
            return;
        }
        if (ChatCommands.pingSentAt > 0L) {
            ChatCommands.onChat(event, text);
        }
        for (String name : new String[]{"AntiBot", "AutoWho", "AutoRequeue", "Duels Stats", "NoFall", "Sky Wars", "Speed Builders"}) {
            Module module = ModuleManager.enabled(name);
            if (module != null) {
                module.onChat(event, text);
            }
        }
        if (text.charAt(0) == ' ') {
            boolean bedWars = ModuleManager.enabled("Bed Wars") != null;
            boolean bedEsp = ModuleManager.enabled("BedESP") != null
                    && xyz.daikirai.module.render.BedESPModule.optimizeForBedWars.isToggled();
            boolean autoWho = ModuleManager.enabled("AutoWho") != null
                    && xyz.daikirai.module.minigames.AutoWhoModule.runBedWarsInGame.isToggled();
            if (bedWars || bedEsp || autoWho) {
                xyz.daikirai.module.minigames.BedWarsModule.onGameStartChat(event, text, bedWars, bedEsp, autoWho);
            }
        }
        if (Hypixel.onChat(text)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onJoinQueue(EntityJoinWorldEvent event) {
        if (event.entity == mc.player) {
            PacketQueue.onJoinWorld();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.entity == mc.player) {
            Hypixel.joinedAt = System.currentTimeMillis();
            Hypixel.pendingLocraw = true;
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        xyz.daikirai.util.ClickUtils.onMouse(event);
    }
}
