package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyPlayer;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.BotCheck;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.lwjgl.Mouse;

public class GhostHandModule extends Module {
    public static GhostHandModule instance;
    public static ButtonSetting allowMining, allowPlacing, disableWithWeapon, disableOnBots, onlyTools, onlySneaking;

    public GhostHandModule(int key) {
        super("GhostHand", Category.player, key);
        instance = this;
    }

    public void link() {
        allowMining = (ButtonSetting) ModuleManager.setting(this, "Allow mining");
        allowPlacing = (ButtonSetting) ModuleManager.setting(this, "Allow placing");
        disableWithWeapon = (ButtonSetting) ModuleManager.setting(this, "Disable with weapon");
        disableOnBots = (ButtonSetting) ModuleManager.setting(this, "Disable on bots");
        onlyTools = (ButtonSetting) ModuleManager.setting(this, "Only while holding tools");
        onlySneaking = (ButtonSetting) ModuleManager.setting(this, "Only while sneaking");
    }

    @Override
    public boolean overrideMouseOver() {
        Minecraft mc = Minecraft.getInstance();
        if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY) {
            return false;
        }
        if (!allowMining.enabled && Mouse.isButtonDown(0)) return false;
        if (!allowPlacing.enabled && Mouse.isButtonDown(1)) return false;
        if (disableWithWeapon.enabled && PlayerUtils.holdingWeapon()) return false;
        if (onlyTools.enabled && !PlayerUtils.holdingTool()) return false;
        if (onlySneaking.enabled && !mc.player.isShiftKeyDown()) return false;
        if (disableOnBots.enabled && BotCheck.isBot(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit, false)) return false;
        MovingObjectPosition hit = xyz.daikirai.compat.LegacyPlayer.reach(PlayerUtils.rayTraceBlocks(mc.player));
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return false;
        }
        mc.hitResult = hit == null ? null : hit.toHitResult();
        return true;
    }
}
