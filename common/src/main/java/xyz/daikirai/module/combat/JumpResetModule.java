package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyPotions;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationManager;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import xyz.daikirai.compat.Potion;
import xyz.daikirai.compat.MathHelper;

public class JumpResetModule extends Module {
    public static JumpResetModule instance;
    public static SliderSetting chance;
    public static ButtonSetting minimizeVertical, onlyWhileTargeting;
    public static boolean pending;
    private static boolean explosion;
    private static double kbX, kbZ;
    private static int kbY;

    public JumpResetModule(int key) {
        super("Jump Reset", Category.combat, key);
        instance = this;
    }

    public void link() {
        chance = (SliderSetting) ModuleManager.setting(this, "Chance");
        minimizeVertical = (ButtonSetting) ModuleManager.setting(this, "Minimize vertical");
        onlyWhileTargeting = (ButtonSetting) ModuleManager.setting(this, "Only while targeting");
    }

    public static boolean on() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public boolean onReceivePacket(net.minecraft.network.protocol.Packet packet, net.minecraft.network.PacketListener handler) {
        if (!(packet instanceof ClientboundExplodePacket)) {
            return true;
        }
        ClientboundExplodePacket p = (ClientboundExplodePacket) packet;
        if (Minecraft.getInstance().player.distanceToSqr(p.center().x, p.center().y, p.center().z) > 36.0) {
            return true;
        }
        explosion = true;
        return true;
    }

    @Override
    public void onDisable() {
        explosion = false;
        pending = false;
    }

    @Override
    public void onKnockback(ClientboundSetEntityMotionPacket p, long now) {
        if (explosion) {
            return;
        }
        if (minimizeVertical.enabled && (long) p.movement().y < 3000L) {
            return;
        }
        kbX = (double) p.movement().x / 8000.0;
        kbY = (int) p.movement().y;
        kbZ = (double) p.movement().z / 8000.0;
        pending = true;
    }

    @Override
    public void onUpdateEntityActionState() {
        Minecraft mc = Minecraft.getInstance();
        if (pending) {
            pending = false;
            if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || !mc.player.isSprinting()) {
                return;
            }
            if (PlayerUtils.inLiquid() || mc.player.isPassenger() || xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.jump)) {
                return;
            }
            if (onlyWhileTargeting.enabled && !PlayerUtils.targetMatches(1)) {
                return;
            }
            if (chance.getInput() != 100.0 && !(Math.random() < chance.getInput() / 100.0)) {
                return;
            }
            if (!helps()) {
                return;
            }
            mc.player.setJumping(true);
        }
    }

    private static boolean helps() {
        if (kbX == 0.0 && kbZ == 0.0) {
            return false;
        }
        double kb = Math.sqrt(kbX * kbX + kbZ * kbZ);
        float yaw = MathHelper.wrapAngleTo180_float(RotationManager.movementYaw());
        double after = withJump(kbX, kbZ, yaw);
        double less = (kb - after) / kb;
        return less >= 0.03;
    }

    @Override
    public void onUpdate() {
        explosion = false;
    }

    private static double withJump(double x, double z, float yaw) {
        double r = Math.toRadians(yaw);
        double nx = x + -Math.sin(r) * 0.2;
        double nz = z + Math.cos(r) * 0.2;
        return Math.sqrt(nx * nx + nz * nz);
    }
}
