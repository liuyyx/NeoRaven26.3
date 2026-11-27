package xyz.daikirai.compat;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class LegacyInventory {
    private LegacyInventory() {
    }

    public static String containerName(Object container) {
        if (container instanceof net.minecraft.world.Nameable nameable) {
            return nameable.getName().getString();
        }
        return "";
    }

    /** 1.8 armorInventory order: boots, leggings, chestplate, helmet. */
    public static ItemStack armor(Object source, int index) {
        EquipmentSlot slot = switch (index) {
            case 0 -> EquipmentSlot.FEET;
            case 1 -> EquipmentSlot.LEGS;
            case 2 -> EquipmentSlot.CHEST;
            default -> EquipmentSlot.HEAD;
        };
        if (source instanceof net.minecraft.world.entity.player.Player player) {
            return player.getItemBySlot(slot);
        }
        return ItemStack.EMPTY;
    }
}
