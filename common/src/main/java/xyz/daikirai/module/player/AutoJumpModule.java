package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyKeys;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;

public class AutoJumpModule extends Module {
    public static ButtonSetting stopWhileSneaking;
    private boolean jumping;

    public AutoJumpModule(int key) {
        super("AutoJump", Category.player, key);
    }

    public void link() {
        stopWhileSneaking = (ButtonSetting) ModuleManager.setting(this, "Stop while sneaking");
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (!(!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || stopWhileSneaking.enabled && mc.player.isShiftKeyDown())) {
            if (xyz.daikirai.compat.LegacyWorld.getCollidingBoundingBoxes(mc.level, mc.player, xyz.daikirai.compat.AxisAlignedBB.from(mc.player.getBoundingBox())
                    .offset(mc.player.getDeltaMovement().x / 3.0, -1.0, mc.player.getDeltaMovement().z / 3.0)).isEmpty()) {
                this.jumping = true;
                this.setJump(true);
            } else if (this.jumping) {
                this.jumping = false;
                this.setJump(false);
            }
        } else if (this.jumping) {
            this.jumping = false;
            this.setJump(false);
        }
    }

    @Override
    public void onDisable() {
        this.jumping = false;
        this.setJump(false);
    }

    private void setJump(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyJump), down);
    }
}
