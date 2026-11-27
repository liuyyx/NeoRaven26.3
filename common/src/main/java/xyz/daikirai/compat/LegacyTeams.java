package xyz.daikirai.compat;

import net.minecraft.world.scores.PlayerTeam;

public final class LegacyTeams {
    private LegacyTeams() {
    }

    public static String colorPrefix(PlayerTeam team) {
        if (team == null) return "";
        String prefix = team.getPlayerPrefix().getString();
        if (!prefix.isEmpty()) return prefix;
        return team.getColor().map(color -> String.format("\u00a7%c", colorCode(color))).orElse("");
    }

    private static char colorCode(net.minecraft.world.scores.TeamColor color) {
        return switch (color) {
            case BLACK -> '0';
            case DARK_BLUE -> '1';
            case DARK_GREEN -> '2';
            case DARK_AQUA -> '3';
            case DARK_RED -> '4';
            case DARK_PURPLE -> '5';
            case GOLD -> '6';
            case GRAY -> '7';
            case DARK_GRAY -> '8';
            case BLUE -> '9';
            case GREEN -> 'a';
            case AQUA -> 'b';
            case RED -> 'c';
            case LIGHT_PURPLE -> 'd';
            case YELLOW -> 'e';
            case WHITE -> 'f';
        };
    }
}
