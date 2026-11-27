package xyz.daikirai.module.player.antivoid;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.module.player.AntiVoidModule;

/**
 * Rise {@code BlinkAntiVoid}.
 *
 * <p>Remembers the last position/motion/rotation that had ground within 50 blocks, and snaps the
 * player back to it (client side, motion zeroed except for the predicted Y) as soon as the tracked
 * server fall distance passes 4 blocks.
 */
public final class AntiVoidBlink extends AntiVoidMode {
    private final double[] position = new double[3];
    private final double[] motion = new double[3];
    private final float[] rotation = new float[2];
    private boolean hasSample;

    public AntiVoidBlink(AntiVoidModule module) {
        super(module, -1.0, 0.0, 0.0, 1.0);
    }

    @Override
    public void onPostMotion() {
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.player.tickCount <= 60) {
            return;
        }
        if (!this.hasSample || groundWithin(50.0)) {
            sample();
            return;
        }
        if (AntiVoidModule.serverFall > 4.0F) {
            mc.player.setPos(this.position[0], this.position[1], this.position[2]);
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, (this.motion[1] - 0.08) * 0.98F, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
            mc.player.setYRot(this.rotation[0]);
            mc.player.setXRot(this.rotation[1]);
            AntiVoidModule.serverFall = 0.0F;
        }
    }

    @Override
    public void onDisable() {
        this.hasSample = false;
    }

    private void sample() {
        this.position[0] = mc.player.getX();
        this.position[1] = mc.player.getY();
        this.position[2] = mc.player.getZ();
        this.motion[0] = mc.player.getDeltaMovement().x;
        this.motion[1] = mc.player.getDeltaMovement().y;
        this.motion[2] = mc.player.getDeltaMovement().z;
        this.rotation[0] = mc.player.getYRot();
        this.rotation[1] = mc.player.getXRot();
        this.hasSample = true;
    }
}
