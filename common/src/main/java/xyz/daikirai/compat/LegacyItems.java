package xyz.daikirai.compat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.List;

/** Item class predicates replacing the removed 1.8 item subclasses. */
public final class LegacyItems {
    private LegacyItems() {
    }

    private static boolean tag(Item item, TagKey<Item> tag) {
        return item != null && item.builtInRegistryHolder().is(tag);
    }

    public static boolean isSword(Item item) { return tag(item, ItemTags.SWORDS); }
    public static boolean isAxe(Item item) { return tag(item, ItemTags.AXES); }
    public static boolean isPickaxe(Item item) { return tag(item, ItemTags.PICKAXES); }
    public static boolean isShovel(Item item) { return tag(item, ItemTags.SHOVELS); }
    public static boolean isHoe(Item item) { return tag(item, ItemTags.HOES); }
    public static boolean isShears(Item item) { return item instanceof ShearsItem; }
    public static boolean isBow(Item item) { return item instanceof BowItem; }
    public static boolean isFishingRod(Item item) { return item instanceof FishingRodItem; }
    public static boolean isPotion(Item item) { return item instanceof PotionItem; }
    public static boolean isFood(Item item) { return item != null && item.components().has(DataComponents.FOOD); }
    public static boolean isTool(Item item) {
        return isPickaxe(item) || isAxe(item) || isShovel(item) || isHoe(item) || isShears(item);
    }
    public static boolean isRecord(Item item) {
        return item != null && item.components().has(DataComponents.JUKEBOX_PLAYABLE);
    }
    public static boolean isDoor(Item item) {
        return item instanceof net.minecraft.world.item.BlockItem block
                && block.getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
    }
    public static boolean isBucket(Item item) {
        return item instanceof net.minecraft.world.item.BucketItem;
    }
    public static boolean isArmor(Item item) {
        return tag(item, ItemTags.HEAD_ARMOR) || tag(item, ItemTags.CHEST_ARMOR)
                || tag(item, ItemTags.LEG_ARMOR) || tag(item, ItemTags.FOOT_ARMOR);
    }
    public static boolean isEgg(Item item) { return item == Items.egg; }
    public static boolean isSnowball(Item item) { return item == Items.snowball; }
    public static boolean isEnderPearl(Item item) { return item == Items.ender_pearl; }
    public static boolean isFireball(Item item) { return item == Items.fire_charge; }
    public static boolean isSplashPotion(ItemStack stack) {
        return stack != null && stack.getItem() == net.minecraft.world.item.Items.SPLASH_POTION;
    }

    public static int armorPoints(ItemStack stack) {
        if (stack == null) return 0;
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return 0;
        int points = 0;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute() == Attributes.ARMOR) {
                points += (int) Math.round(entry.modifier().amount());
            }
        }
        return points;
    }

    /** 0 helmet, 1 chest, 2 legs, 3 boots; -1 when not armor. */
    public static int armorType(Item item) {
        if (tag(item, ItemTags.HEAD_ARMOR)) return 0;
        if (tag(item, ItemTags.CHEST_ARMOR)) return 1;
        if (tag(item, ItemTags.LEG_ARMOR)) return 2;
        if (tag(item, ItemTags.FOOT_ARMOR)) return 3;
        return -1;
    }

    public static int armorColor(ItemStack stack) {
        return stack == null ? -1 : net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1);
    }

    public static String armorMaterial(Item item) {
        if (item == null) return "iron";
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        for (String suffix : new String[]{"_helmet", "_chestplate", "_leggings", "_boots"}) {
            if (path.endsWith(suffix)) return path.substring(0, path.length() - suffix.length());
        }
        return path;
    }

    public static List<MobEffectInstance> potionEffects(ItemStack stack) {
        if (stack == null) return List.of();
        var contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return List.of();
        List<MobEffectInstance> effects = new ArrayList<>();
        contents.getAllEffects().forEach(effects::add);
        return effects;
    }
}
