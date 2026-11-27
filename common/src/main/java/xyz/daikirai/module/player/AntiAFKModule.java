package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyInput;
import xyz.daikirai.compat.LegacyKeys;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.ReflectionHelper;

import java.lang.reflect.Method;

public class AntiAFKModule extends Module {
    public static AntiAFKModule instance;

    public enum Afk {
        None, Shuffle, Forward, Backward, Wander
    }

    public enum Spin {
        None, Random, Right, Left
    }

    public static SliderSetting afkMode, spinMode, minDelay, maxDelay;
    public static ButtonSetting jump, jumpOnlyWhenCollided, randomClicks, swapItem, randomizeDelta, randomizePitch;
    public static Afk afk = Afk.Shuffle;
    public static Spin spin = Spin.None;
    public static boolean flip;
    private int ticks;

    public AntiAFKModule(int key) {
        super("AntiAFK", Category.player, key);
        instance = this;
    }

    public void link() {
        afkMode = (SliderSetting) ModuleManager.setting(this, "AFK");
        jump = (ButtonSetting) ModuleManager.setting(this, "Jump");
        jumpOnlyWhenCollided = (ButtonSetting) ModuleManager.setting(this, "Jump only when collided");
        randomClicks = (ButtonSetting) ModuleManager.setting(this, "Random clicks");
        swapItem = (ButtonSetting) ModuleManager.setting(this, "Swap item");
        spinMode = (SliderSetting) ModuleManager.setting(this, "Spin");
        randomizeDelta = (ButtonSetting) ModuleManager.setting(this, "Randomize delta");
        randomizePitch = (ButtonSetting) ModuleManager.setting(this, "Randomize pitch");
        minDelay = (SliderSetting) ModuleManager.setting(this, "Minimum delay ticks");
        maxDelay = (SliderSetting) ModuleManager.setting(this, "Maximum delay ticks");
    }

    public static void pressKeys() {
        Minecraft mc = Minecraft.getInstance();
        switch (afk) {
            case Shuffle:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyRight), flip);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyLeft), !flip);
                break;
            case Forward:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUp), true);
                break;
            case Backward:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyDown), true);
                break;
            case Wander:
                if (flip) {
                    xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUp), MathUtils.RANDOM.nextBoolean());
                    xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyRight), MathUtils.RANDOM.nextBoolean());
                    break;
                }
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyDown), MathUtils.RANDOM.nextBoolean());
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyLeft), MathUtils.RANDOM.nextBoolean());
                break;
            default:
                break;
        }
    }

    private double yawDelta(boolean positive) {
        int n = positive ? 1 : -1;
        if (!randomizeDelta.enabled) {
            return 3 * n;
        }
        double d = (double) MathUtils.randomInt(100, 1000) / 100.0;
        if (d % 1.0 == 0.0) {
            d += (double) MathUtils.randomInt(1, 10) / 10.0 * (double) n;
        }
        return d * (double) n;
    }

    private double pitchDelta() {
        int n = MathUtils.RANDOM.nextBoolean() ? 1 : -1;
        if (!randomizeDelta.enabled) {
            return 2 * n;
        }
        double d = (double) MathUtils.randomInt(100, 500) / 100.0;
        if (d % 1.0 == 0.0) {
            d += (double) MathUtils.randomInt(1, 10) / 10.0 * (double) n;
        }
        return d * (double) n;
    }

    @Override
    public void onPostPlayerInput() {
        Minecraft mc = Minecraft.getInstance();
        if (jump.enabled && (!jumpOnlyWhenCollided.enabled || mc.player.horizontalCollision)) {
            xyz.daikirai.compat.LegacyInput.setJump(mc.player, true);
        }
    }

    private void releaseKeys(Afk a) {
        Minecraft mc = Minecraft.getInstance();
        switch (a) {
            case Shuffle:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyRight), false);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyLeft), false);
                break;
            case Forward:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUp), false);
                break;
            case Backward:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyDown), false);
                break;
            case Wander:
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUp), false);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyDown), false);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyRight), false);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyLeft), false);
                break;
            default:
                break;
        }
    }

    @Override
    public void onEnable() {
        this.ticks = this.nextDelay();
        flip = MathUtils.RANDOM.nextBoolean();
    }

    private int nextDelay() {
        if (minDelay.getInput() == maxDelay.getInput()) {
            return (int) minDelay.getInput();
        }
        return MathUtils.randomInt((int) minDelay.getInput(), (int) maxDelay.getInput());
    }

    @Override
    public String getInfo() {
        if (afk == Afk.None) {
            if (spin != Spin.None) {
                return spinMode.getDisplay(false);
            }
            if (jump.enabled) {
                return "Jump";
            }
            if (randomClicks.enabled) {
                return "Click";
            }
            if (swapItem.enabled) {
                return "Swap";
            }
        }
        return afkMode.getDisplay(false);
    }

    @Override
    public void onDisable() {
        this.releaseKeys(afk);
    }

    private void spinPitch() {
        Minecraft mc = Minecraft.getInstance();
        if (randomizePitch.enabled) {
            mc.player.setXRot(MathHelper.clamp_float((float) ((double) mc.player.getXRot() + this.pitchDelta()), -90.0f, 90.0f));
        }
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (Overlay.screenOpen()) {
            return;
        }
        --this.ticks;
        pressKeys();
        switch (spin) {
            case Random:
                mc.player.setYRot((float) ((double) mc.player.getYRot() + this.yawDelta(flip)));
                this.spinPitch();
                break;
            case Right:
                mc.player.setYRot((float) ((double) mc.player.getYRot() + this.yawDelta(true)));
                this.spinPitch();
                break;
            case Left:
                mc.player.setYRot((float) ((double) mc.player.getYRot() + this.yawDelta(false)));
                this.spinPitch();
                break;
            default:
                break;
        }
        if (this.ticks == 0) {
            if (swapItem.enabled) {
                mc.player.getInventory().setSelectedSlot(MathUtils.randomInt(0, 8));
            }
            if (randomClicks.enabled) {
                PlayerUtils.clickMouse();
            }
            this.ticks = this.nextDelay();
            if (flip) {
                flip = false;
            }
        }
    }

    @Override
    public void guiUpdate() {
        SliderSetting.order(minDelay, maxDelay);
        if ((double) afk.ordinal() != afkMode.getInput()) {
            if (this.isEnabled()) {
                this.releaseKeys(afk);
            }
            afk = Afk.values()[(int) afkMode.getInput()];
        }
        spin = Spin.values()[(int) spinMode.getInput()];
    }
}
