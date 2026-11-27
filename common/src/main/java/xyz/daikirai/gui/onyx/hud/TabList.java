package xyz.daikirai.gui.onyx.hud;

import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.network.chat.Component;
import xyz.daikirai.gui.onyx.material.Material;
import xyz.daikirai.gui.onyx.material.Scheme;
import xyz.daikirai.gui.onyx.material.Theme;
import xyz.daikirai.gui.onyx.render.Typeface;
import xyz.daikirai.gui.onyx.render.UI;
import xyz.daikirai.module.render.WatermarkModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Content only: Island owns the single frosted surface and its expanding geometry. */
public final class TabList {
    private static final float ROW = 24.0F;
    private static final float SERVER_SCALE = 0.85F;
    private static final Comparator<PlayerInfo> ORDER = new Comparator<PlayerInfo>() {
        @Override
        public int compare(PlayerInfo a, PlayerInfo b) {
            int spectator = Boolean.compare(isSpectator(a), isSpectator(b));
            if (spectator != 0) return spectator;
            PlayerTeam at = a.getTeam();
            PlayerTeam bt = b.getTeam();
            int team = (at == null ? "" : at.getName())
                    .compareTo(bt == null ? "" : bt.getName());
            return team != 0 ? team : xyz.daikirai.compat.LegacyProfile.name(a.getProfile()).compareTo(xyz.daikirai.compat.LegacyProfile.name(b.getProfile()));
        }
    };

    private final List<PlayerInfo> players = new ArrayList<PlayerInfo>();
    private List<String> header = Collections.emptyList();
    private List<String> footer = Collections.emptyList();
    private Objective objective;
    private float width = 200.0F;
    private float height = 60.0F;
    private float columnWidth;
    private float rowsY;
    private int rows;
    private long lastLayout;
    private float lastAvailableHeight;
    private boolean lastServerText;

    public void layout(float availableHeight) {
        long now = System.nanoTime();
        boolean serverText = WatermarkModule.tablistShowsServerText();
        if (now - lastLayout < 100000000L && availableHeight == lastAvailableHeight
                && serverText == lastServerText) return;
        lastLayout = now;
        lastAvailableHeight = availableHeight;
        lastServerText = serverText;
        Minecraft mc = Minecraft.getInstance();
        players.clear();
        if (mc.getConnection() != null) {
            players.addAll(mc.getConnection().getOnlinePlayers());
        }
        Collections.sort(players, ORDER);
        // Match vanilla's 80-entry limit and spectator/team/name ordering.
        if (players.size() > 80) players.subList(80, players.size()).clear();
        objective = mc.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.LIST);
        float nameWidth = 70.0F;
        for (PlayerInfo player : players) {
            nameWidth = Math.max(nameWidth, Typeface.LABEL_TIGHT.width(name(player)));
        }
        columnWidth = Math.min(250.0F, Math.max(186.0F, nameWidth + 84.0F
                + (objective == null ? 0.0F : 42.0F)));
        int preferredRows = Math.max(8, Math.min(20, (int) ((availableHeight - 100.0F) / ROW)));
        int columns = Math.max(1, Math.min(4, (players.size() + preferredRows - 1) / preferredRows));
        rows = Math.max(1, (players.size() + columns - 1) / columns);
        width = 20.0F + columns * columnWidth + (columns - 1) * 6.0F;
        PlayerTabOverlay overlay = mc.gui.hud.getTabList();
        TabListData data = overlay instanceof TabListData ? (TabListData) overlay : null;
        header = wrap(data == null ? null : data.onyx$header());
        footer = wrap(data == null ? null : data.onyx$footer());
        rowsY = 36.0F + (header.isEmpty() ? 0.0F : header.size() * 10.0F + 9.0F);
        height = rowsY + rows * ROW + 10.0F + (footer.isEmpty() ? 0.0F : footer.size() * 10.0F + 12.0F);
    }

    private List<String> wrap(Component component) {
        if (!WatermarkModule.tablistShowsServerText() || component == null || component.getString().isEmpty()) {
            return Collections.emptyList();
        }
        return xyz.daikirai.compat.LegacyText.listFormattedStringToWidth(Minecraft.getInstance().font, 
                component.getString(), Math.max(1, (int) ((width - 28.0F) / SERVER_SCALE)));
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public void draw(UI ui, Scheme scheme, float progress) {
        ui.icon("\ue7ef", 18.0F, 18.0F, 15.0F, scheme.primary);
        ui.text(Typeface.LABEL, "Players", 32.0F, 18.0F,
                Theme.hudText(scheme.primary, scheme.onSurface), UI.ALIGN_LEFT);
        String count = String.valueOf(players.size());
        float countWidth = Math.max(24.0F, Typeface.CAPTION.width(count) + 14.0F);
        ui.rounded(width - countWidth - 12.0F, 9.0F, countWidth, 18.0F, 9.0F, scheme.primaryContainer);
        ui.text(Typeface.CAPTION, count, width - 12.0F - countWidth / 2.0F, 18.0F,
                scheme.onPrimaryContainer, UI.ALIGN_CENTER);

        drawServerText(ui, header, 39.0F, scheme.primary);
        if (!header.isEmpty()) {
            ui.rect(14.0F, rowsY - 5.0F, width - 28.0F, 0.5F,
                    Material.withAlpha(scheme.outlineVariant, 0.45F));
        }
        if (players.isEmpty()) {
            ui.text(Typeface.CAPTION, "No players", width / 2.0F, rowsY + ROW / 2.0F,
                    scheme.primary, UI.ALIGN_CENTER);
        }
        for (int i = 0; i < players.size(); i++) {
            int row = i % rows;
            int column = i / rows;
            float entry = Material.clamp((progress - row * 0.012F) / 0.65F, 0.0F, 1.0F);
            ui.alphaPush(entry);
            drawPlayer(ui, scheme, players.get(i), 10.0F + column * (columnWidth + 6.0F),
                    rowsY + row * ROW + (1.0F - entry) * 5.0F);
            ui.alphaPop();
        }
        if (!footer.isEmpty()) {
            float separator = rowsY + rows * ROW + 5.0F;
            ui.rect(14.0F, separator, width - 28.0F, 0.5F,
                    Material.withAlpha(scheme.outlineVariant, 0.45F));
            drawServerText(ui, footer, separator + 11.0F, scheme.primary);
        }
    }

    private void drawPlayer(UI ui, Scheme scheme, PlayerInfo player, float x, float y) {
        Minecraft mc = Minecraft.getInstance();
        boolean self = mc.player.getUUID().equals(player.getProfile().id());
        int surface = self ? Material.mix(scheme.surfaceContainerHigh, scheme.primaryContainer, 0.65F)
                : Material.mix(scheme.surfaceContainerHigh, scheme.onSurface, 0.045F);
        ui.rounded(x, y, columnWidth, ROW - 2.0F, 6.0F, Material.withAlpha(surface, self ? 0.88F : 0.38F));
        ui.imageNearest(player.getSkin().body().texturePath(), x + 4.0F, y + 3.0F, 16.0F, 16.0F,
                0.125F, 0.125F, 0.25F, 0.25F, 0xFFFFFFFF);
        ui.imageNearest(player.getSkin().body().texturePath(), x + 4.0F, y + 3.0F, 16.0F, 16.0F,
                0.625F, 0.125F, 0.75F, 0.25F, 0xFFFFFFFF);
        if (self) ui.circle(x + 19.0F, y + 18.0F, 2.0F, scheme.primary);
        float right = x + columnWidth - 7.0F;
        if (WatermarkModule.tablistShowsPing()) {
            int ping = player.getLatency();
            String latency = ping < 0 ? "--" : Math.min(ping, 9999) + "ms";
            int color = ping < 0 ? Material.withAlpha(scheme.primary, 0.72F)
                    : ping < 100 ? scheme.primary : ping < 200 ? scheme.tertiary : scheme.error;
            ui.text(Typeface.MICRO, latency, right, y + 11.0F, color, UI.ALIGN_RIGHT);
            right -= 43.0F;
        }
        if (objective != null && !isSpectator(player)) {
            Scoreboard board = mc.level.getScoreboard();
            String key = xyz.daikirai.compat.LegacyPlayer.profile(player).name();
            if (board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(key), objective) != null) {
                int points = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(key), objective).value();
                boolean hearts = objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;
                String value = hearts ? String.format(java.util.Locale.ROOT, "%.1f", points / 2.0F)
                        : String.valueOf(points);
                value = ui.truncate(Typeface.MICRO, value, 26.0F);
                ui.text(Typeface.MICRO, value, right, y + 11.0F, Material.withAlpha(scheme.primary, 0.78F), UI.ALIGN_RIGHT);
                if (hearts) ui.icon("\ue87d", right - Typeface.MICRO.width(value) - 6.0F,
                        y + 11.0F, 8.0F, scheme.error);
            }
            right -= 40.0F;
        }
        String label = ui.truncate(Typeface.LABEL_TIGHT, name(player), Math.max(8.0F, right - x - 29.0F));
        ui.text(Typeface.LABEL_TIGHT, label, x + 27.0F, y + 11.0F,
                isSpectator(player) ? Material.withAlpha(scheme.primary, 0.72F) : scheme.primary, UI.ALIGN_LEFT);
    }

    private void drawServerText(UI ui, List<String> lines, float y, int color) {
        Minecraft mc = Minecraft.getInstance();
        for (String line : lines) {
            ui.push();
            ui.translate((width - xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, line) * SERVER_SCALE) / 2.0F, y - 4.0F);
            ui.scale(SERVER_SCALE, 0.0F, 0.0F);
            // Shape/divider draws disable texturing; Font expects it to be enabled.
            LegacyGL.enableTexture2D();
            // Keep the server's font formatting, obfuscated text and resource-pack glyphs.
            int alpha = Math.round(ui.alpha() * 255.0F);
            if (alpha > 3) xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, line, 0.0F, 0.0F,
                    (color & 0xFFFFFF) | alpha << 24, false);
            ui.pop();
            y += 10.0F;
        }
        LegacyGL.disableAlpha();
        LegacyGL.disableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.tryBlendFuncSeparate(770, 771, 1, 771);
        LegacyGL.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static String name(PlayerInfo player) {
        return player.getProfile().name();
    }

    private static boolean isSpectator(PlayerInfo player) {
        return player.getGameMode() == net.minecraft.world.level.GameType.SPECTATOR;
    }
}
