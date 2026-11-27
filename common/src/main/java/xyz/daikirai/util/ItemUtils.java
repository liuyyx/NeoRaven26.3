package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyRegistry;

import xyz.daikirai.module.SettingsModule;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.LegacyEnchants;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Inventory;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.damagesource.DamageSource;

import java.util.Map;

public final class ItemUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    private ItemUtils() {
    }

    public static boolean is(ItemStack itemStack, Item item) {
        return itemStack != null && itemStack.getItem() == item;
    }

    public static float digSpeed(ItemStack itemStack, Block block) {
        int n;
        float f = itemStack.getDestroySpeed(block.defaultBlockState());
        if (f > 1.0f && (n = LegacyEnchants.efficiency(itemStack)) > 0) {
            f += (float) (n * n + 1);
        }
        return f;
    }

    public static boolean sameItem(ItemStack a, ItemStack b) {
        Item item = a == null ? null : a.getItem();
        Item item2 = b == null ? null : b.getItem();
        return item == item2;
    }

    public static boolean isTool(ItemStack itemStack) {
        if (itemStack == null) {
            return false;
        }
        Item item = itemStack.getItem();
        if (xyz.daikirai.compat.LegacyItems.isPickaxe(item)) {
            return true;
        }
        if (xyz.daikirai.compat.LegacyItems.isAxe(item) || xyz.daikirai.compat.LegacyItems.isShovel(item) || xyz.daikirai.compat.LegacyItems.isHoe(item)) {
            return true;
        }
        return xyz.daikirai.compat.LegacyItems.isShears(item);
    }

    public static double bowEnchantLevels(ItemStack itemStack) {
        return LegacyEnchants.power(itemStack) + LegacyEnchants.punch(itemStack) + LegacyEnchants.flame(itemStack);
    }

    public static boolean isConsumable(ItemStack itemStack) {
        if (itemStack == null) {
            return false;
        }
        Item item = itemStack.getItem();
        return xyz.daikirai.compat.LegacyItems.isFood(item) || xyz.daikirai.compat.LegacyItems.isPotion(item) && !xyz.daikirai.compat.LegacyItems.isSplashPotion(itemStack);
    }

    public static boolean isThrowable(ItemStack itemStack) {
        if (itemStack == null) {
            return false;
        }
        Item item = itemStack.getItem();
        return item == Items.fire_charge || item == Items.ender_pearl || item == Items.ender_eye || item == Items.snowball || item == Items.egg || item == Items.experience_bottle || item == Items.nether_star || item == Items.potionitem && xyz.daikirai.compat.LegacyItems.isSplashPotion(itemStack);
    }

    public static boolean isWeapon(ItemStack itemStack) {
        if (itemStack != null) {
            Item item = itemStack.getItem();
            if (xyz.daikirai.compat.LegacyItems.isSword(item)) {
                return true;
            }
            if (SettingsModule.weaponAxe.isToggled() && xyz.daikirai.compat.LegacyItems.isAxe(item)) {
                return true;
            }
            if (SettingsModule.weaponHoe.isToggled() && xyz.daikirai.compat.LegacyItems.isHoe(item)) {
                return true;
            }
            if (SettingsModule.weaponShovel.isToggled() && xyz.daikirai.compat.LegacyItems.isShovel(item)) {
                return true;
            }
            if (SettingsModule.weaponRod.isToggled() && item == Items.fishing_rod) {
                return true;
            }
            if (SettingsModule.weaponStick.isToggled() && item == Items.stick) {
                return true;
            }
            if (SettingsModule.weaponEnchanted.isToggled() && LegacyEnchants.hasAny(itemStack)) {
                return true;
            }
        } else {
            return SettingsModule.weaponFist.isToggled();
        }
        return false;
    }

    public static double attackDamage(ItemStack itemStack) {
        if (itemStack == null) return 0.0;
        double[] damage = {0.0};
        itemStack.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.value() == net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE.value()) {
                damage[0] += modifier.amount();
            }
        });
        return damage[0] + (double) LegacyEnchants.sharpness(itemStack) * 1.25
                + (double) (LegacyEnchants.fireAspect(itemStack) > 0 ? LegacyEnchants.fireAspect(itemStack) * 4 - 1 : 0);
    }

    public static boolean isBlock(ItemStack itemStack, Block block) {
        if (itemStack == null) {
            return false;
        }
        Item item = itemStack.getItem();
        return item instanceof BlockItem && ((BlockItem) item).getBlock() == block;
    }

    public static boolean isSword(ItemStack itemStack) {
        return itemStack != null && xyz.daikirai.compat.LegacyItems.isSword(itemStack.getItem());
    }

    public static String name(ItemStack itemStack) {
        return name(itemStack == null ? null : itemStack.getItem());
    }

    public static String name(Item item) {
        return item == null ? "null" : xyz.daikirai.compat.LegacyRegistry.name(item).replaceFirst("minecraft:", "");
    }

    public static double armorValue(ItemStack itemStack) {
        if (itemStack == null) return 0.0;
        int armor = xyz.daikirai.compat.LegacyItems.armorPoints(itemStack);
        int protection = Math.min(25, LegacyEnchants.protection(itemStack));
        double bonus = (double) (3 * protection + (protection & 1)) / 4.0;
        return (double) armor + bonus;
    }

    public static int bestToolSlot(Block block) {
        float f = 1.0f;
        int n = -1;
        for (int i = 0; i < 9; ++i) {
            float f2;
            ItemStack itemStack = mc.player.getInventory().getItem(i);
            if (itemStack == null || !((f2 = digSpeed(itemStack, block)) > f)) continue;
            f = f2;
            n = i;
        }
        return n;
    }

    public static boolean hasDurability(ItemStack itemStack, double fraction) {
        return itemStack != null && (!itemStack.isDamageableItem() || itemStack.getMaxDamage() <= 0 || (double) (itemStack.getMaxDamage() - itemStack.getDamageValue()) / (double) itemStack.getMaxDamage() >= fraction);
    }

    public static boolean isPlaceable(Item item) {
        return item instanceof BlockItem || item == Items.fire_charge || item == Items.spawn_egg || item == Items.bed || item == Items.repeater || item == Items.comparator || item == Items.skull || item == Items.item_frame;
    }

    public static boolean isBlock(ItemStack itemStack) {
        return itemStack != null && itemStack.getItem() instanceof BlockItem;
    }

    public static boolean isScaffoldBlock(ItemStack itemStack) {
        if (BlockUtils.isBlockItem(itemStack)) {
            Block block = ((BlockItem) itemStack.getItem()).getBlock();
            return BlockUtils.isPlaceable(block) && block != Blocks.pumpkin;
        }
        return false;
    }
}
