package xyz.daikirai.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class LegacyScoreboard {
    private LegacyScoreboard() {
    }

    public static Objective sidebar(Scoreboard board) {
        return board == null ? null : board.getDisplayObjective(DisplaySlot.SIDEBAR);
    }

    public static Objective teamSidebar(Scoreboard board, int colorIndex) {
        if (board == null || colorIndex < 0 || colorIndex > 15) return null;
        return board.getDisplayObjective(DisplaySlot.BY_ID.apply(3 + colorIndex));
    }

    public static List<PlayerScoreEntry> sorted(Objective objective, Scoreboard board) {
        if (objective == null || board == null) return List.of();
        List<PlayerScoreEntry> entries = new ArrayList<>(board.listPlayerScores(objective));
        entries.sort(Comparator.comparingInt(PlayerScoreEntry::value));
        return entries;
    }

    public static String format(Scoreboard board, String owner) {
        PlayerTeam team = board == null ? null : board.getPlayersTeam(owner);
        return PlayerTeam.formatNameForTeam(team, Component.literal(owner)).getString();
    }

    public static String format(PlayerTeam team, String owner) {
        return PlayerTeam.formatNameForTeam(team, Component.literal(owner)).getString();
    }
}
