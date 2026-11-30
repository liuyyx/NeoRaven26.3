package xyz.daikirai.module.player;

import net.minecraft.core.BlockPos;

import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.world.level.block.Block;
import xyz.daikirai.compat.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.Potion;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.lang.reflect.Field;

public class FastMineModule extends Module {
    public static SliderSetting breakDelay, breakSpeed, visualMode;
    public static ButtonSetting disableInCreative, ignoreShears;

    public enum Visual {
        PRE, POST, INCREMENT
    }

    public static Visual visual = Visual.PRE;
    private float lastDamage;
    private Field curBlockDamage;
    private Field blockHitDelay;

    public FastMineModule(int key) {
        super("FastMine", Category.player, key);
        try {
            this.curBlockDamage = ReflectionHelper.findField(MultiPlayerGameMode.class,
                    "destroyProgress", "curBlockDamageMP", "field_78770_f");
            this.blockHitDelay = ReflectionHelper.findField(MultiPlayerGameMode.class,
                    "destroyDelay", "blockHitDelay", "field_78781_i");
        } catch (Exception ignored) {
        }
    }

    public void link() {
        breakDelay = (SliderSetting) ModuleManager.setting(this, "Break delay");
        breakSpeed = (SliderSetting) ModuleManager.setting(this, "Break speed");
        visualMode = (SliderSetting) ModuleManager.setting(this, "Visual mode");
        disableInCreative = (ButtonSetting) ModuleManager.setting(this, "Disable in creative");
        ignoreShears = (ButtonSetting) ModuleManager.setting(this, "Ignore shears");
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (disableInCreative.enabled && mc.player.getAbilities().instabuild) {
            return;
        }
        if (ignoreShears.enabled && mc.player.getMainHandItem() != null && mc.player.getMainHandItem().getItem() == Items.shears) {
            return;
        }
        double d = breakDelay.getInput();
        if (d < 5.0 && this.blockHitDelay != null) {
            try {
                if (d == 0.0) {
                    this.blockHitDelay.set(mc.gameMode, 0);
                } else {
                    int n = this.blockHitDelay.getInt(mc.gameMode);
                    if ((double) n > d) {
                        this.blockHitDelay.set(mc.gameMode, (int) d);
                    }
                }
            } catch (IllegalAccessException | IndexOutOfBoundsException ignored) {
            }
        }
        if (this.curBlockDamage == null) {
            return;
        }
        double speed = breakSpeed.getInput();
        if (speed > 1.0) {
            if (!mc.player.getAbilities().instabuild && Mouse.isButtonDown(0)) {
                try {
                    float f = this.curBlockDamage.getFloat(mc.gameMode);
                    switch (visual) {
                        case PRE: {
                            double d3 = 1.0 - 1.0 / speed;
                            if (!(f > 0.0f) || !((double) f < d3)) break;
                            this.curBlockDamage.set(mc.gameMode, (float) d3);
                            break;
                        }
                        case POST: {
                            double d4 = 1.0 / speed;
                            if (!(f < 1.0f) || !((double) f >= d4)) break;
                            this.curBlockDamage.set(mc.gameMode, 1.0f);
                            break;
                        }
                        case INCREMENT: {
                            float next = -1.0f;
                            if (f < 1.0f) {
                                if (f > this.lastDamage && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                                    float per = BlockUtils.breakSpeed(mc.level.getBlockState(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos()).getBlock(),
                                            mc.player.getInventory().getItem(mc.player.getInventory().getSelectedSlot()), false);
                                    next = (float) ((double) this.lastDamage + (double) per * (speed - 0.2152857 * (speed - 1.0)));
                                }
                                if (next != -1.0f && f > 0.0f) {
                                    this.curBlockDamage.set(mc.gameMode, next);
                                }
                            }
                            this.lastDamage = f;
                        }
                    }
                } catch (IllegalAccessException | IndexOutOfBoundsException ignored) {
                }
            } else if (visual == Visual.INCREMENT) {
                this.lastDamage = 0.0f;
            }
        }
    }

    @Override
    public void guiUpdate() {
        visual = Visual.values()[(int) visualMode.getInput()];
    }

    @Override
    public void onEnable() {
        this.lastDamage = 0.0f;
    }
}
