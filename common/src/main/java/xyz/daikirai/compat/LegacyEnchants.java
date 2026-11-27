package xyz.daikirai.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** 1.8 enchantment numeric/level helpers over the 26.3 holder based API. */
public final class LegacyEnchants {
    private LegacyEnchants() {
    }

    public static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack == null) return 0;
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(key)) return entry.getIntValue();
        }
        return 0;
    }

    public static int efficiency(ItemStack stack) {
        return level(stack, Enchantments.EFFICIENCY);
    }

    public static int power(ItemStack stack) {
        return level(stack, Enchantments.POWER);
    }

    public static int punch(ItemStack stack) {
        return level(stack, Enchantments.PUNCH);
    }

    public static int flame(ItemStack stack) {
        return level(stack, Enchantments.FLAME);
    }

    public static int sharpness(ItemStack stack) {
        return level(stack, Enchantments.SHARPNESS);
    }

    public static int fireAspect(ItemStack stack) {
        return level(stack, Enchantments.FIRE_ASPECT);
    }

    public static int featherFalling(ItemStack stack) {
        return level(stack, Enchantments.FEATHER_FALLING);
    }

    public static int knockback(ItemStack stack) {
        return level(stack, Enchantments.KNOCKBACK);
    }

    public static int protection(ItemStack stack) {
        return level(stack, Enchantments.PROTECTION)
                + level(stack, Enchantments.FIRE_PROTECTION)
                + level(stack, Enchantments.BLAST_PROTECTION)
                + level(stack, Enchantments.PROJECTILE_PROTECTION);
    }

    public static boolean hasAny(ItemStack stack) {
        return stack != null && EnchantmentHelper.hasAnyEnchantments(stack);
    }
}
