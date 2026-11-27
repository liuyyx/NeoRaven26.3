package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyInput;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class DolphinModule extends Module {
    public static DolphinModule instance;
    public static SliderSetting horizontalSpeed, verticalSpeed;
    public static ButtonSetting buoyant, disableWhileUsing, disableVerticalWhileMoving, forwardOnly;

    public DolphinModule(int key) {
        super("Dolphin", Category.movement, key);
        instance = this;
    }

    public void link() {
        horizontalSpeed = (SliderSetting) ModuleManager.setting(this, "Horizontal speed");
        verticalSpeed = (SliderSetting) ModuleManager.setting(this, "Vertical speed");
        buoyant = (ButtonSetting) ModuleManager.setting(this, "Buoyant");
        disableWhileUsing = (ButtonSetting) ModuleManager.setting(this, "Disable while using");
        disableVerticalWhileMoving = (ButtonSetting) ModuleManager.setting(this, "Disable vertical while moving");
        forwardOnly = (ButtonSetting) ModuleManager.setting(this, "Forward only");
    }

    @Override
    public void onPostPlayerInput() {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.player.isInWater() || mc.player.getAbilities().flying) {
            return;
        }
        if (disableWhileUsing.enabled && mc.player.isUsingItem()) {
            return;
        }
        if (forwardOnly.enabled && !mc.options.keyUp.isDown()) {
            return;
        }
        if (buoyant.enabled) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
        }
        if (PlayerUtils.isMoving()) {
            double d = 0.078 * horizontalSpeed.getInput();
            MoveUtils.strafe(d);
            if (disableVerticalWhileMoving.enabled) {
                return;
            }
        }
        if (mc.options.keyJump.isDown()) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.02 + 0.04 * verticalSpeed.getInput(), mc.player.getDeltaMovement().z));
        } else if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) && mc.options.keyShift.isDown()) {
            xyz.daikirai.compat.LegacyInput.setSneak(mc.player, false);
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, -0.1 - 0.03 * verticalSpeed.getInput(), mc.player.getDeltaMovement().z));
        } else if (buoyant.enabled) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
        }
    }
}
