package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyInput;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.mixin.IMinecraft;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.Timer;

public final class MoveUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    private MoveUtils() {
    }

    public static float moveYaw(float yaw, float forward, float strafe) {
        float f4 = 1.0f;
        if (forward < 0.0f) {
            yaw += 180.0f;
            f4 = -0.5f;
        } else if (forward > 0.0f) {
            f4 = 0.5f;
        }
        if (strafe > 0.0f) {
            yaw -= 90.0f * f4;
        } else if (strafe < 0.0f) {
            yaw += 90.0f * f4;
        }
        return yaw;
    }

    public static float moveYaw(float yaw) {
        return moveYaw(yaw, xyz.daikirai.compat.LegacyInput.forward(mc.player), xyz.daikirai.compat.LegacyInput.strafe(mc.player));
    }

    public static void setSpeed(double speed, float yaw) {
        if (speed == 0.0) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            return;
        }
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(-Math.sin(yaw *= (float) Math.PI / 180) * speed, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, Math.cos(yaw) * speed));
    }

    public static void setSpeed(double speed) {
        float yaw = mc.player.getYRot();
        if (xyz.daikirai.compat.LegacyInput.forward(mc.player) < 0.0f) {
            yaw += 180.0f;
        }
        setSpeed(speed, yaw);
    }

    public static void strafe(double speed) {
        setSpeed(speed, moveYaw(RotationManager.movementYaw()));
    }

    public static double speed() {
        if (mc.player == null) {
            return 0.0;
        }
        return Math.sqrt(mc.player.getDeltaMovement().x * mc.player.getDeltaMovement().x + mc.player.getDeltaMovement().z * mc.player.getDeltaMovement().z);
    }

    public static Timer timer() {
        return Timer.INSTANCE;
    }

    public static void setTimer(float speed) {
        Timer timer = timer();
        if (timer != null) {
            timer.timerSpeed = speed;
        }
    }

    public static void resetTimer() {
        setTimer(1.0f);
    }
}
