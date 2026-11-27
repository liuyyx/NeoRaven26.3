package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyKeys;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Sounds;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.SubscribeEvent;

public class Jump45Module extends Module {
    public static Jump45Module instance;
    public static ButtonSetting flying, holdingBlocks, holdingBow, holdingThrowable, holdingRod, inLiquid, targeting;
    public static boolean rotating;
    private static float offset;

    public Jump45Module(int key) {
        super("45 Jump", Category.movement, key);
        instance = this;
    }

    public void link() {
        flying = (ButtonSetting) ModuleManager.setting(this, "Flying");
        holdingBlocks = (ButtonSetting) ModuleManager.setting(this, "Holding blocks");
        holdingBow = (ButtonSetting) ModuleManager.setting(this, "Holding bow");
        holdingThrowable = (ButtonSetting) ModuleManager.setting(this, "Holding throwable");
        holdingRod = (ButtonSetting) ModuleManager.setting(this, "Holding rod");
        inLiquid = (ButtonSetting) ModuleManager.setting(this, "In liquid");
        targeting = (ButtonSetting) ModuleManager.setting(this, "Targeting");
    }

    @Override
    public void onDisable() {
        rotating = false;
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (shouldRotate()) {
            if (!rotating) {
                rotating = true;
                offset = 45.0f + Sounds.random(-0.3f, 0.3f);
            }
            return new float[]{mc.player.getYRot() + offset, mc.player.getXRot()};
        }
        rotating = false;
        return null;
    }

    private static boolean shouldRotate() {
        Minecraft mc = Minecraft.getInstance();
        if (xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || !mc.player.isSprinting()) {
            return false;
        }
        if (!PacketUtils.noInteractionOrBreak()) {
            return false;
        }
        float strafe = 0.0f;
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyLeft)) strafe += 1.0f;
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyRight)) strafe -= 1.0f;
        if (strafe != 0.0f) {
            return false;
        }
        if (flying.enabled && mc.player.getAbilities().flying) {
            return false;
        }
        if (inLiquid.enabled && PlayerUtils.inLiquid()) {
            return false;
        }
        ItemStack stack = mc.player.getMainHandItem();
        Item item = stack == null ? null : stack.getItem();
        if (item != null) {
            if (holdingBlocks.enabled && ItemUtils.isScaffoldBlock(stack)) {
                return false;
            }
            if (holdingBow.enabled && item == Items.bow) {
                return false;
            }
            if (holdingThrowable.enabled && ItemUtils.isThrowable(stack)) {
                return false;
            }
            if (holdingRod.enabled && item == Items.fishing_rod) {
                return false;
            }
        }
        return !targeting.enabled || !PlayerUtils.targetMatches(2);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (rotating && e.buttonstate && (e.button == 0 || e.button == 1) && mc.gameRenderer != null) {
            float f = mc.player.getYHeadRot();
            mc.player.setYHeadRot(mc.player.getYRot());
            if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.MISS) {
                mc.player.setYHeadRot(f);
            }
        }
    }
}
