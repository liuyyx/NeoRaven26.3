package xyz.daikirai.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public enum SwapSlot {
    FastPlace,
    Scaffold;

    public int slot;

    public ItemStack getItemStack() {
        return Minecraft.getInstance().player.getInventory().getItem(this.slot);
    }
}
