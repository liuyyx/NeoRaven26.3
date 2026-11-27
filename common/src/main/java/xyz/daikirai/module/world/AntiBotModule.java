package xyz.daikirai.module.world;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;

public class AntiBotModule extends Module {
    public static AntiBotModule instance;
    public static SliderSetting spawnDelay, respawnDelay, pitSpawn;
    public static ButtonSetting printWorldJoin;
    public static long respawnTime;

    public AntiBotModule(int key) {
        super("AntiBot", Category.world, key);
        instance = this;
    }

    public void link() {
        spawnDelay = (SliderSetting) ModuleManager.setting(this, "Delay (spawn)");
        respawnDelay = (SliderSetting) ModuleManager.setting(this, "Delay (respawn)");
        pitSpawn = (SliderSetting) ModuleManager.setting(this, "Pit spawn");
        printWorldJoin = (ButtonSetting) ModuleManager.setting(this, "Print world join");
    }

    private static boolean enabled() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onDisable() {
        BotCheck.recentlySpawned.clear();
        BotCheck.resetWatchdog();
        respawnTime = 0;
    }

    @Override
    public void onChat(ClientChatReceivedEvent e, String s) {
        if (respawnDelay.isNotDefault() && s.equals("You have respawned!")) {
            respawnTime = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity != Minecraft.getInstance().player && e.entity instanceof Player) {
            Player p = (Player) e.entity;
            if (spawnDelay.isNotDefault()) {
                BotCheck.recentlySpawned.put(p, System.currentTimeMillis());
            }
            if (printWorldJoin.enabled) {
                printJoin(p, false);
            }
        }
    }

    @Override
    public void onUpdate() {
        if (!BotCheck.recentlySpawned.isEmpty() && Minecraft.getInstance().player.tickCount % 2 == 0) {
            long now = System.currentTimeMillis();
            BotCheck.recentlySpawned.values().removeIf(t -> (double) t < (double) now - spawnDelay.getInput() * 1000.0);
        }
    }

    public static boolean ignored(Entity entity) {
        if (enabled()) {
            double d;
            if (pitSpawn.isNotDefault() && entity.getY() >= pitSpawn.getInput()) {
                return true;
            }
            if (respawnTime != 0L && (d = respawnDelay.getInput() * 1000.0) > 0.0 && (double) (System.currentTimeMillis() - respawnTime) < d) {
                return true;
            }
        }
        return false;
    }

    public static void printJoin(Player p, boolean watchdog) {
        Minecraft mc = Minecraft.getInstance();
        String s = "&7Entity &b" + xyz.daikirai.compat.LegacyPackets.id(p) + " &7joined: &r" + p.getDisplayName().getString() + (watchdog ? " &7(&cwatchdog&7)" : "");
        try {
            Component text = Component.literal(Chat.color(Chat.prefix() + s));
            String hover = "&ename: &r" + p.getName() + "\n&edisplay name: &r" + p.getDisplayName().getString()
                    + "\n&estripped: &r" + Chat.strip(p.getDisplayName().getString()) + "\n&euuid: &7" + p.getUUID()
                    + "\n&ex: &7" + p.getX() + "\n&ey: &7" + p.getY() + "\n&ez: &7" + p.getZ() + "\n&eyaw: &7" + p.getYRot()
                    + "\n&epitch: &7" + p.getXRot() + "\n&ehealth: &7" + p.getHealth() + "\n&ehurt time: &7" + p.hurtTime + "/" + p.hurtDuration
                    + "\n&einvisible: &7" + p.isInvisible() + "\n&eitem: &7" + (p.getMainHandItem() == null ? "null" : p.getMainHandItem().getDisplayName())
                    + (watchdog ? "" : "\n&ebot: &7" + BotCheck.isBot(p, false));
            Team team = p.getTeam();
            if (team != null) {
                hover = hover + "\n&eteam: &7" + team.getName();
            } else {
                hover = hover + "\n&eteam: &7null";
            }
            PlayerInfo info = Hypixel.info(p);
            if (info != null) {
                hover = hover + "\n&etablist: &7true";
                PlayerTeam t = info.getTeam();
                hover = hover + "\n&enetwork team: &7" + (t == null ? "null" : t.getName()) + "\n&eping: &7" + info.getLatency();
            } else {
                hover = hover + "\ntablist: false";
            }
            Style style = Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(Component.literal(Chat.color(hover))));
            text = text.copy().withStyle(style);
            mc.gui.hud.getChat().addClientSystemMessage(text);
        } catch (Exception ex) {
            Chat.moduleMessage(instance, s + " &7(&c" + ex.getClass().getSimpleName() + "&7)");
        }
    }
}
