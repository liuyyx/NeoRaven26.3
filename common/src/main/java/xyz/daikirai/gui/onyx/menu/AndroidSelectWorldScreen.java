package xyz.daikirai.gui.onyx.menu;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelSummary;
import xyz.daikirai.compat.NeoRavenScreen;
import xyz.daikirai.gui.onyx.material.Material;
import xyz.daikirai.gui.onyx.render.Typeface;
import xyz.daikirai.gui.onyx.render.UI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Android-style singleplayer screen: the saved worlds as a Material list of cards. */
public final class AndroidSelectWorldScreen extends AndroidListScreen {

    private final List<LevelSummary> worlds = new ArrayList<>();
    private String loadError;

    public AndroidSelectWorldScreen(net.minecraft.client.gui.screens.Screen parent) {
        super(parent);
    }

    @Override
    protected void onShown() {
        reload();
    }

    private void reload() {
        worlds.clear();
        try {
            var source = mc.getLevelSource();
            var candidates = source.findLevelCandidates();
            worlds.addAll(source.loadLevelSummaries(candidates).join());
            worlds.sort(Comparator.naturalOrder());
            loadError = null;
        } catch (Exception error) {
            loadError = error.getMessage() == null ? "Could not read the world list" : error.getMessage();
        }
        selected = -1;
        scrollTarget = 0.0F;
    }

    @Override
    protected String title() {
        return "Singleplayer";
    }

    @Override
    protected String caption() {
        return loadError != null ? loadError : worlds.size() + (worlds.size() == 1 ? " world" : " worlds");
    }

    @Override
    protected int rowCount() {
        return worlds.size();
    }

    @Override
    protected String emptyText() {
        return "No worlds yet - create one to start";
    }

    @Override
    protected float rowHeight() {
        return 68.0F;
    }

    @Override
    protected void drawRow(int index, float x, float y, float width, float height) {
        LevelSummary world = worlds.get(index);
        boolean active = index == selected;
        float cy = y + height / 2.0F;
        ui.circle(x + 24.0F, cy, 19.0F,
                active ? Material.withAlpha(AndroidWallpaper.onPrimaryContainer(), 0.14F)
                        : AndroidWallpaper.surfaceHigh());
        ui.icon("\ue80b", x + 24.0F, cy, 19.0F,
                active ? AndroidWallpaper.onPrimaryContainer() : AndroidWallpaper.onSurfaceVariant());
        ui.text(Typeface.BODY_MEDIUM, world.getLevelName(), x + 56.0F, y + 24.0F,
                active ? AndroidWallpaper.onPrimaryContainer() : AndroidWallpaper.ink(), UI.ALIGN_LEFT);
        ui.text(Typeface.CAPTION, meta(world), x + 56.0F, y + 42.0F,
                active ? Material.withAlpha(AndroidWallpaper.onPrimaryContainer(), 0.7F)
                        : AndroidWallpaper.faintInk(), UI.ALIGN_LEFT);
        ui.icon("\ue5cc", x + width - 6.0F, cy, 16.0F,
                active ? Material.withAlpha(AndroidWallpaper.onPrimaryContainer(), 0.6F)
                        : AndroidWallpaper.outlineVariant());
    }

    private String meta(LevelSummary world) {
        StringBuilder text = new StringBuilder(world.getLevelId());
        DateFormat format = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault());
        text.append("  \u00b7  ").append(format.format(new Date(world.getLastPlayed())));
        GameType mode = world.getGameMode();
        if (mode != null) {
            String name = mode.getName();
            text.append("  \u00b7  ").append(Character.toUpperCase(name.charAt(0))).append(name.substring(1));
        }
        if (world.isHardcore()) text.append("  \u00b7  Hardcore");
        if (world.hasCommands()) text.append("  \u00b7  Cheats");
        return ui.truncate(Typeface.CAPTION, text.toString(), cardWidth() - 130.0F);
    }

    @Override
    protected void activate(int index) {
        play(index);
    }

    private void play(int index) {
        if (index < 0 || index >= worlds.size() || busy) return;
        LevelSummary world = worlds.get(index);
        busy = true;
        mc.gui.setScreen(null);
        mc.createWorldOpenFlows().openWorld(world.getLevelId(), () -> mc.gui.setScreen(this));
    }

    @Override
    protected void buildActions(List<Action> actions) {
        actions.add(new Action("Create New Level", FILLED,
                () -> CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(this))));
        actions.add(new Action("Delete", DANGER, this::askDelete, selected >= 0));
        actions.add(new Action("Play", TONAL, () -> play(selected), selected >= 0));
    }

    private void askDelete() {
        if (selected < 0 || selected >= worlds.size()) return;
        LevelSummary world = worlds.get(selected);
        confirm("Delete world?", "\"" + world.getLevelName() + "\" and its folder will be deleted permanently.",
                "Delete", () -> delete(world));
    }

    private void delete(LevelSummary world) {
        Path path = mc.getLevelSource().getLevelPath(world.getLevelId());
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder()).forEach(entry -> {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
        int keep = selected;
        reload();
        if (keep < worlds.size()) selected = Math.max(0, keep);
    }
}
