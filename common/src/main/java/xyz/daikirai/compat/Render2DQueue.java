package xyz.daikirai.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Text taken during ticks/screen updates and replayed in the GUI extraction phase. */
public final class Render2DQueue {
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private Render2DQueue() {
    }

    public static void text(net.minecraft.client.gui.Font font, String text, int x, int y, int color, boolean shadow) {
        if (text != null && !text.isEmpty()) {
            ENTRIES.add(new StringEntry(font, text, x, y, color, shadow));
        }
    }

    public static void rect(int x1, int y1, int x2, int y2, int color) {
        ENTRIES.add(new RectEntry(x1, y1, x2, y2, color));
    }

    public static void text(net.minecraft.client.gui.Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        ENTRIES.add(new SequenceEntry(font, text, x, y, color, shadow));
    }

    public static void formatted(net.minecraft.client.gui.Font font, FormattedText text, int x, int y, int color, boolean shadow) {
        text(font, text.getString(), x, y, color, shadow);
    }

    public static void flush(GuiGraphicsExtractor graphics) {
        if (ENTRIES.isEmpty()) return;
        for (Entry entry : ENTRIES) {
            entry.render(graphics);
        }
        ENTRIES.clear();
    }

    public static void clear() {
        ENTRIES.clear();
    }

    private interface Entry {
        void render(GuiGraphicsExtractor graphics);
    }

    private record RectEntry(int x1, int y1, int x2, int y2, int color) implements Entry {
        @Override
        public void render(GuiGraphicsExtractor graphics) {
            graphics.fill(x1, y1, x2, y2, color);
        }
    }

    private record StringEntry(net.minecraft.client.gui.Font font, String text, int x, int y, int color,
                               boolean shadow) implements Entry {
        @Override
        public void render(GuiGraphicsExtractor graphics) {
            graphics.text(font, text, x, y, color, shadow);
        }
    }

    private record SequenceEntry(net.minecraft.client.gui.Font font, FormattedCharSequence text, int x, int y,
                                  int color, boolean shadow) implements Entry {
        @Override
        public void render(GuiGraphicsExtractor graphics) {
            graphics.text(font, text, x, y, color, shadow);
        }
    }
}
