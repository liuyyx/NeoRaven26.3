package xyz.daikirai.util;

import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.render.NametagsModule;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Map;

public final class Strings {
    private static final Minecraft mc = Minecraft.getInstance();
    public static final char SECTION = '§';
    public static final char HEART = '❤';
    public static final String RED = "§c", GOLD = "§6", YELLOW = "§e", GREEN = "§a", DARK_GREEN = "§2";

    private Strings() {
    }

    public static float health(LivingEntity e) {
        return e.getHealth() + e.getAbsorptionAmount();
    }

    public static double round(double d, int n) {
        if (n == 0) {
            return Math.round(d);
        }
        double d2 = Math.pow(10.0, n);
        return (double) Math.round(d * d2) / d2;
    }

    public static void heart(StringBuilder sb) {
        sb.append(SECTION);
        sb.append('c');
        sb.append(HEART);
    }

    public static StringBuilder reset(StringBuilder sb) {
        sb.append(SECTION).append('r').append(' ');
        return sb;
    }

    public static String health(double d, double d2) {
        String prefix = d < 0.3 ? RED : (d < 0.5 ? GOLD : (d < 0.7 ? YELLOW : GREEN));
        if (SettingsModule.healthAsHearts.isToggled()) {
            d2 /= 2.0;
        }
        String s = SliderSetting.formatNumber(round(d2, 1));
        StringBuilder sb = new StringBuilder(16);
        sb.append(prefix);
        sb.append(s);
        if (SettingsModule.heartSymbol.isToggled()) {
            heart(sb);
        }
        return sb.toString();
    }

    public static String health(Player p) {
        float f = health((LivingEntity) p);
        return health(Math.min(f / p.getMaxHealth(), 1.0f), f);
    }

    public static String healthDifference(float f, boolean heart) {
        String prefix = f >= 8.0f ? DARK_GREEN : (f > 2.0f ? GREEN : (f > -2.0f ? YELLOW : (f > -6.0f ? GOLD : RED)));
        if (SettingsModule.healthAsHearts.isToggled()) {
            f /= 2.0f;
        }
        String s = SliderSetting.formatNumber(round(f, 1));
        StringBuilder sb = new StringBuilder(16);
        sb.append(prefix);
        if (f >= 0.0f) {
            sb.append('+');
        }
        sb.append(s);
        if (heart && SettingsModule.heartSymbol.isToggled()) {
            heart(sb);
        }
        return sb.toString();
    }

    public static int healthColor(double d) {
        return d < 0.3 ? -55770 : (d < 0.5 ? -12250 : (d < 0.7 ? -218 : -14221530));
    }

    public static char distanceColor(double d) {
        if (d <= 10.0) return 'c';
        if (d <= 25.0) return '6';
        if (d <= 50.0) return 'e';
        if (d <= 100.0) return 'a';
        return '2';
    }

    public static double attackDamage(ItemStack stack) {
        return ItemUtils.attackDamage(stack);
    }

    public static double hitsToKill(Player p, ItemStack stack) {
        double d = 1.0;
        if (stack != null && (xyz.daikirai.compat.LegacyItems.isSword(stack.getItem()) || xyz.daikirai.compat.LegacyItems.isAxe(stack.getItem()))) {
            d += attackDamage(stack);
        }
        double d2 = 0.0;
        double d3 = 0.0;
        for (int i = 0; i < 4; ++i) {
            ItemStack armor = xyz.daikirai.compat.LegacyInventory.armor(p, i);
            if (armor == null || !(xyz.daikirai.compat.LegacyItems.isArmor(armor.getItem()))) continue;
            d2 += (double) (xyz.daikirai.compat.LegacyItems.armorPoints(armor)) * 0.04;
            int n = xyz.daikirai.compat.LegacyEnchants.protection(armor);
            if (n == 0) continue;
            d3 += Math.floor(0.75 * (double) (6 + n * n) / 3.0);
        }
        d3 = 0.04 * Math.min(Math.ceil(Math.min(d3, 25.0) * 0.75), 20.0);
        double d5 = d2 + d3 * (1.0 - d2);
        double d6 = d * (1.0 - d5);
        return round((double) health((LivingEntity) p) / d6, 1);
    }

    public static String hitsToKillString(Player p, ItemStack stack) {
        int n = (int) Math.ceil(hitsToKill(p, stack));
        return SECTION + (n <= 1 ? "c" : (n <= 3 ? "6" : (n <= 5 ? "e" : "a"))) + n;
    }

}
