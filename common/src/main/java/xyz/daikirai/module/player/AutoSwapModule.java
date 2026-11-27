package xyz.daikirai.module.player;

import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.SwapSlot;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public class AutoSwapModule extends Module {
    public static SliderSetting switchAt;
    public static ButtonSetting onlySameType, spoofItem, swapToGreater;
    public static boolean swapped;

    public AutoSwapModule(int key) {
        super("AutoSwap", Category.player, key);
    }

    public void link() {
        switchAt = (SliderSetting) ModuleManager.setting(this, "Switch at");
        onlySameType = (ButtonSetting) ModuleManager.setting(this, "Only same type");
        spoofItem = (ButtonSetting) ModuleManager.setting(this, "Spoof item");
        swapToGreater = (ButtonSetting) ModuleManager.setting(this, "Swap to greater stack");
    }

    public static void swap(SwapSlot origin) {
        Minecraft mc = Minecraft.getInstance();
        swapped = false;
        if (Overlay.screenOpen()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        boolean isBlock = ItemUtils.isScaffoldBlock(held);
        if (!swapToGreater.enabled && isBlock && (double) held.getCount() > switchAt.getInput()) {
            return;
        }
        PlayerUtils.clearEmptyStacks();
        int best = -1;
        int slot = -1;
        for (int i = 9 - 1; i >= 0; --i) {
            if (i == mc.player.getInventory().getSelectedSlot()) continue;
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s == null || !(s.getItem() instanceof BlockItem)) continue;
            if (best >= s.getCount()) continue;
            if (isBlock) {
                if (held.getCount() >= s.getCount()) continue;
                if (onlySameType.enabled && held.getItem() != s.getItem()) continue;
            }
            if (!ItemUtils.isScaffoldBlock(s)) continue;
            best = s.getCount();
            slot = i;
        }
        if (slot != -1 && mc.player.getInventory().getSelectedSlot() != slot) {
            PlayerUtils.setSlot(slot, false);
            swapped = true;
        }
    }

    public static void restore(SwapSlot origin, boolean swapBack) {
        swapped = false;
        if (origin.slot == -1) {
            return;
        }
        int n = origin.slot;
        origin.slot = -1;
        if (!swapBack || Overlay.screenOpen()) {
            return;
        }
        Minecraft.getInstance().player.getInventory().setSelectedSlot(n);
    }

    public static int countBlocks() {
        int n = 0;
        for (int i = 0; i < 9; ++i) {
            ItemStack s = Minecraft.getInstance().player.getInventory().getItem(i);
            if (!ItemUtils.isScaffoldBlock(s)) continue;
            n += s.getCount();
        }
        return n;
    }

    public static void remember(SwapSlot origin) {
        origin.slot = Minecraft.getInstance().player.getInventory().getSelectedSlot();
        if (AutoToolModule.previousSlot != -1) {
            origin.slot = AutoToolModule.previousSlot;
        }
    }
}
