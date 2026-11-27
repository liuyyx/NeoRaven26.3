package xyz.daikirai.module.minigames;

import xyz.daikirai.compat.LegacyTeams;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class AutoWhoModule extends Module {
    public static AutoWhoModule instance;
    private static final Logger LOG = LogManager.getLogger();
    private static final String COMMAND = "/who";
    public static ButtonSetting artificial, hideMessage, runBedWarsInGame;
    private static boolean joined;
    private static boolean requested;
    public static long bedWarsAt;

    public AutoWhoModule(int key) {
        super("AutoWho", Category.minigames, key);
        instance = this;
    }

    public void link() {
        artificial = (ButtonSetting) ModuleManager.setting(this, "Artificial");
        hideMessage = (ButtonSetting) ModuleManager.setting(this, "Hide message");
        runBedWarsInGame = (ButtonSetting) ModuleManager.setting(this, "Run BedWars in game");
    }

    public static void request() {
        requested = true;
    }

    @Override
    public void onPreUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (joined && System.currentTimeMillis() - Hypixel.joinedAt > 500L) {
            joined = false;
            if (runBedWarsInGame.enabled && Hypixel.state == Hypixel.State.BEDWARS_PREGAME) {
                return;
            }
            ItemStack s = mc.player.getInventory().getItem(8);
            if (s != null && s.getItem() == Items.bed) {
                run();
            }
        } else if (requested && System.currentTimeMillis() - bedWarsAt > 500L) {
            requested = false;
            run();
        }
    }

    @Override
    public void onDisable() {
        requested = false;
        joined = false;
    }

    @Override
    public void onChat(ClientChatReceivedEvent e, String s) {
        if (hideMessage.enabled && s.startsWith("ONLINE: ")) {
            e.setCanceled(true);
            LOG.info("[CHAT] " + s);
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == Minecraft.getInstance().player) {
            joined = true;
        }
    }

    private static List<PlayerInfo> players() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return new ArrayList<PlayerInfo>();
        }
        ArrayList<PlayerInfo> list = new ArrayList<PlayerInfo>(mc.getConnection().getOnlinePlayers());
        HashSet<PlayerInfo> set = new HashSet<PlayerInfo>(list);
        list.clear();
        list.addAll(set);
        list.remove(mc.getConnection().getPlayerInfo(mc.player.getUUID()));
        return list;
    }

    public static void run() {
        Minecraft mc = Minecraft.getInstance();
        if (!artificial.enabled) {
            PlayerUtils.sendChatMessage(COMMAND);
            return;
        }
        StringBuilder sb = new StringBuilder(hideMessage.enabled ? "ONLINE: " : "&b&lONLINE: &r");
        for (PlayerInfo info : players()) {
            PlayerTeam team = info.getTeam();
            if (team != null && team.getName().isEmpty() && xyz.daikirai.compat.LegacyTeams.colorPrefix(team).startsWith("§c")) continue;
            if (hideMessage.enabled) {
                sb.append(xyz.daikirai.compat.LegacyProfile.name(info.getProfile())).append(", ");
                continue;
            }
            sb.append(xyz.daikirai.compat.LegacyProfile.name(info.getProfile())).append("§7, ");
        }
        if (hideMessage.enabled) {
            sb.append(mc.player.getName());
            LOG.info("[CHAT] " + sb);
            return;
        }
        sb.append(mc.player.getDisplayName().getString());
        Chat.raw(sb.toString());
    }
}
