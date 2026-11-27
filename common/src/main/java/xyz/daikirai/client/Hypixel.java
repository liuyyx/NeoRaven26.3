package xyz.daikirai.client;

import xyz.daikirai.compat.LegacyTeams;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.network.chat.Component;
import xyz.daikirai.compat.ReflectionHelper;

import java.util.ArrayList;
import java.util.List;

public final class Hypixel {
    private static final Minecraft mc = Minecraft.getInstance();

    public enum State {
        NOT_HYPIXEL, UNKNOWN, LIMBO, LOBBY, REPLAY, BRIDGE_PRACTICE, PIT, MURDER_MYSTERY_GAME, BEDWARS_PREGAME,
        BEDWARS_GAME_BED, BEDWARS_GAME_NO_BED, SKYWARS_QUEUE, SKYWARS_GAME_SOLO, SKYWARS_GAME_TEAM, DUELS_QUEUE, DUELS_GAME
    }

    public static State state = State.UNKNOWN;
    public static String lastMode;
    public static boolean pendingLocraw;
    public static boolean awaitingLocraw;
    public static long joinedAt;
    private static final String HOST = "hypixel.net";
    private static final String LOBBY_MARK = "  " + Chat.SECTION + "8L";
    private static final char BED_MARK = '✓';

    private Hypixel() {
    }

    /**
     * Team filter used by every target-based module (KillAura, AimAssist, AutoBlock, Backtrack,
     * Lag Range, AntiCheat).
     *
     * <p>While the Teams module is enabled the configured rule decides - scoreboard colour, dyed
     * armour colour, name tag or {@code isOnSameTeam} - so servers that hide the tab-list colours can
     * still be covered. With the module off this is the built-in Hypixel Bed Wars rule the client
     * always used.</p>
     */
    public static boolean sameTeam(net.minecraft.world.entity.LivingEntity e) {
        xyz.daikirai.module.minigames.TeamsModule teams =
                xyz.daikirai.module.minigames.TeamsModule.instance;
        if (teams != null && teams.isEnabled()) {
            return xyz.daikirai.module.minigames.TeamsModule.isTeammate(e);
        }
        return hypixelTeam(e);
    }

    /** The built-in Hypixel rule: team-coloured mobs first, then the scoreboard team colour. */
    public static boolean hypixelTeam(net.minecraft.world.entity.LivingEntity e) {
        if (!onHypixel()) {
            return false;
        }
        if (state == State.PIT) {
            return false;
        }
        if (e instanceof net.minecraft.world.entity.monster.Silverfish) {
            String own;
            if (e.getName().getString().length() > 5 && (own = mc.player.getDisplayName().getString()).length() > 5
                    && e.getName().getString().substring(0, 5).equals(own.substring(0, 5))) {
                return true;
            }
        } else if (e instanceof net.minecraft.world.entity.animal.golem.IronGolem) {
            Entity tag = mc.level.getEntity(e.getId() + 1);
            String own;
            if (tag != null && tag.getName().getString().length() > 2 && (own = mc.player.getDisplayName().getString()).length() > 2
                    && tag.getName().getString().substring(0, 2).equals(own.substring(0, 2))) {
                return true;
            }
        } else if (!(e instanceof net.minecraft.world.entity.player.Player)) {
            return !(e instanceof net.minecraft.world.entity.animal.equine.Horse) && (state == State.BEDWARS_GAME_BED || state == State.BEDWARS_GAME_NO_BED);
        }
        net.minecraft.world.scores.PlayerTeam team = (net.minecraft.world.scores.PlayerTeam) e.getTeam();
        if (team == null) {
            return false;
        }
        net.minecraft.world.scores.PlayerTeam own = ownTeam();
        if (own == null) {
            return false;
        }
        return xyz.daikirai.compat.LegacyTeams.colorPrefix(team).equals(xyz.daikirai.compat.LegacyTeams.colorPrefix(own));
    }

    public static net.minecraft.world.scores.PlayerTeam ownTeam() {
        String nick = xyz.daikirai.gui.Console.nick;
        if (!nick.isEmpty() && mc.getConnection() != null) {
            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                if (!xyz.daikirai.compat.LegacyProfile.name(info.getProfile()).equalsIgnoreCase(nick)) continue;
                return info.getTeam();
            }
        }
        return (net.minecraft.world.scores.PlayerTeam) mc.player.getTeam();
    }

    public static double positionHash(double d, double d2, double d3) {
        d2 = d2 < 1.0 ? 1.0 : Math.floor(d2);
        return 0.0174 * (double) Double.hashCode(d) + 0.023 * (double) Double.hashCode(d2) + 0.039 * (double) Double.hashCode(d3);
    }

    public static boolean onHypixel() {
        return state != State.NOT_HYPIXEL;
    }

    public static boolean duels(int n) {
        switch (n) {
            case 0: return state == State.DUELS_QUEUE || state == State.DUELS_GAME;
            case 1: return state == State.DUELS_QUEUE;
            case 2: return state == State.DUELS_GAME;
        }
        return false;
    }

    public static boolean skywars(int n) {
        switch (n) {
            case 0: return state == State.SKYWARS_QUEUE || state == State.SKYWARS_GAME_SOLO || state == State.SKYWARS_GAME_TEAM;
            case 1: return state == State.SKYWARS_QUEUE;
            case 2: return state == State.SKYWARS_GAME_SOLO || state == State.SKYWARS_GAME_TEAM;
            case 3: return state == State.SKYWARS_GAME_SOLO;
            case 4: return state == State.SKYWARS_GAME_TEAM;
        }
        return false;
    }

    public static boolean bedwars(int n) {
        switch (n) {
            case 0: return state == State.BEDWARS_PREGAME || state == State.BEDWARS_GAME_BED || state == State.BEDWARS_GAME_NO_BED;
            case 1: return state == State.BEDWARS_PREGAME;
            case 2: return state == State.BEDWARS_GAME_BED || state == State.BEDWARS_GAME_NO_BED;
        }
        return false;
    }

    public static int buildBattle() {
        List<String> list;
        if (onHypixel() && (list = sidebar()) != null && list.size() > 6 && Chat.strip(list.get(0)).contains("BUILD BATTLE")) {
            boolean startsIn = false;
            boolean timeLeft = false;
            boolean theme = false;
            boolean judging = false;
            for (String s : list) {
                if (s.contains("Mode:") && s.contains("Speed Bu")) {
                    return 1;
                }
                if (s.contains("Starts In:")) {
                    startsIn = true;
                    continue;
                }
                if (s.contains("Time Left:")) {
                    timeLeft = true;
                    continue;
                }
                if (s.contains("Judging:")) {
                    judging = true;
                    continue;
                }
                if (s.contains("Theme:")) {
                    theme = true;
                    continue;
                }
                if (!s.contains("Perfect Builds:")) continue;
                if (theme) {
                    if (startsIn) {
                        boolean items = false;
                        for (int i = 0; i < 9; ++i) {
                            if (net.minecraft.client.Minecraft.getInstance().player.getInventory().getItem(i) == null) continue;
                            items = true;
                            break;
                        }
                        return items ? 4 : 3;
                    }
                    if (timeLeft) {
                        return 4;
                    }
                    if (!judging) continue;
                    return 5;
                }
                return 2;
            }
        }
        return 0;
    }

    public static boolean isFakeEntity(Entity e) {
        return xyz.daikirai.compat.LegacyPackets.id(e) == -170 || e == xyz.daikirai.module.player.FreecamModule.camera || e == xyz.daikirai.module.player.FreecamModule.body;
    }

    public static PlayerInfo info(Player p) {
        return p == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
    }

    public static String tabHeader() {
        try {
            Object o = ReflectionHelper.getPrivateValue(PlayerTabOverlay.class, mc.gui.hud.getTabList(), "header", "field_175256_i");
            if (o != null) {
                return ((Component) o).getString();
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static boolean isHypixelServer() {
        if (mc.isLocalServer() || mc.getCurrentServer() == null) {
            return false;
        }
        if (mc.getCurrentServer().ip.toLowerCase().endsWith(HOST)) {
            return true;
        }
        return tabHeader().toLowerCase().contains(HOST);
    }

    public static List<String> sidebar() {
        if (mc.level == null) return null;
        Scoreboard sb = mc.level.getScoreboard();
        Objective obj = xyz.daikirai.compat.LegacyScoreboard.sidebar(sb);
        if (obj == null) return null;
        ArrayList<net.minecraft.world.scores.PlayerScoreEntry> scores =
                new ArrayList<>(xyz.daikirai.compat.LegacyScoreboard.sorted(obj, sb));
        ArrayList<String> out = new ArrayList<String>(10);
        out.add(obj.getDisplayName().getString());
        int n = 0;
        for (int i = scores.size() - 1; i >= 0 && n < 15; --i) {
            net.minecraft.world.scores.PlayerScoreEntry score = scores.get(i);
            String name;
            if (score == null || (name = score.owner()) == null || name.startsWith("#")) continue;
            out.add(xyz.daikirai.compat.LegacyScoreboard.format(sb, name));
            ++n;
        }
        return out;
    }

    public static List<String> sidebarLines() {
        ArrayList<String> out = new ArrayList<String>();
        if (mc.level == null) return out;
        Scoreboard sb = mc.level.getScoreboard();
        Objective obj = xyz.daikirai.compat.LegacyScoreboard.sidebar(sb);
        if (obj == null) return out;
        List<net.minecraft.world.scores.PlayerScoreEntry> scores = xyz.daikirai.compat.LegacyScoreboard.sorted(obj, sb);
        int start = Math.max(0, scores.size() - 15);
        for (int i = start; i < scores.size(); i++) {
            String owner = scores.get(i).owner();
            if (owner == null || owner.startsWith("#")) continue;
            out.add(xyz.daikirai.compat.LegacyScoreboard.format(sb, owner));
        }
        return out;
    }

    public static State detect() {
        if (!isHypixelServer()) return State.NOT_HYPIXEL;
        List<String> lines = sidebar();
        if (lines == null) {
            if (xyz.daikirai.compat.LegacyWorld.dimensionId(mc.level) == 1) return State.LIMBO;
            return State.UNKNOWN;
        }
        boolean bedwars = false, skywars = false, skyPlayers = false, duels = false, murder = false;
        for (int i = 0; i < lines.size(); ++i) {
            String line = lines.get(i);
            if (i == 0) {
                String t = Chat.strip(line);
                if (t.equals("REPLAY")) return State.REPLAY;
                if (t.equals("BED WARS PRACTICE")) return State.BRIDGE_PRACTICE;
                if (t.equals("THE HYPIXEL PIT")) return State.PIT;
                if (t.equals("BED WARS")) bedwars = true;
                else if (t.equals("SKYWARS")) skywars = true;
                else if (t.equals("DUELS")) duels = true;
                else if (t.equals("MURDER MYSTERY")) murder = true;
                continue;
            }
            if (i == 1 && line.contains(LOBBY_MARK)) return State.LOBBY;
            if (bedwars) {
                if (i >= 5) {
                    if (i == 8 && line.startsWith("Mode")) return State.BEDWARS_PREGAME;
                    if (line.endsWith(" YOU")) {
                        return line.indexOf(BED_MARK) != -1 ? State.BEDWARS_GAME_BED : State.BEDWARS_GAME_NO_BED;
                    }
                }
            } else if (skywars) {
                if (i == 3) {
                    if (line.startsWith("Player")) return State.SKYWARS_QUEUE;
                } else if (i == 6) {
                    if (line.startsWith("Player")) skyPlayers = true;
                } else if (i == 7 && skyPlayers) {
                    return !line.startsWith("Team") ? State.SKYWARS_GAME_SOLO : State.SKYWARS_GAME_TEAM;
                }
            } else if (murder) {
                if (i == 3 && line.startsWith("Role")) return State.MURDER_MYSTERY_GAME;
            } else if (duels) {
                if (i == 3) {
                    if (line.startsWith("Time")) return State.DUELS_GAME;
                } else if (i == 6) {
                    if (line.startsWith("Waiting.")) return State.DUELS_QUEUE;
                    if (line.startsWith("Starting ")) return State.DUELS_QUEUE;
                }
            }
        }
        return State.UNKNOWN;
    }

    public static void tick() {
        state = detect();
        if (pendingLocraw && Math.abs(System.currentTimeMillis() - joinedAt) > 500L) {
            pendingLocraw = false;
            if (onHypixel()) {
                mc.player.connection.sendChat("/locraw");
                awaitingLocraw = true;
            }
        }
        if (mc.player.tickCount % 60 == 0 && mc.getConnection() != null && onHypixel()) {
            Irc.trackFps();
            PlayerInfo info = info(mc.player);
            String name;
            xyz.daikirai.gui.Console.nick = info == null ? "" : ((name = xyz.daikirai.compat.LegacyPlayer.profile(info).name()).equals(mc.player.getPlainTextName()) ? "" : name);
        }
    }

    public static boolean onChat(String s) {
        if (awaitingLocraw && s.charAt(0) == '{') {
            String key = "\"mode\":\"";
            int i = s.indexOf(key);
            int j;
            if (i != -1 && (j = s.indexOf('"', i += key.length())) != -1) {
                String mode = s.substring(i, j).toLowerCase();
                if (!mode.equals("base") && !mode.equals("bedwars_practice")) {
                    lastMode = mode;
                }
            }
            if (xyz.daikirai.script.ScriptManager.events != null) {
                xyz.daikirai.script.ScriptEvents.locraw(s);
            }
            awaitingLocraw = false;
            return true;
        }
        return false;
    }
}
