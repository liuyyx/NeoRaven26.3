package xyz.daikirai.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** GUI items queued from offscreen legacy drawing and replayed after the panel blit. */
public final class ItemGuiQueue {
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private ItemGuiQueue() {
    }

    public static void item(ItemStack stack, int x, int y, boolean decorations) {
        if (stack != null && !stack.isEmpty()) ENTRIES.add(new Entry(stack.copy(), x, y, decorations));
    }

    public static void flush(GuiGraphicsExtractor graphics) {
        if (ENTRIES.isEmpty()) return;
        for (Entry entry : ENTRIES) {
            graphics.item(entry.stack, entry.x, entry.y);
            if (entry.decorations) {
                graphics.itemDecorations(net.minecraft.client.Minecraft.getInstance().font, entry.stack, entry.x, entry.y);
            }
        }
        ENTRIES.clear();
    }

    public static void clear() {
        ENTRIES.clear();
    }

    private record Entry(ItemStack stack, int x, int y, boolean decorations) {
    }
}
