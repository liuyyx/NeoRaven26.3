package xyz.daikirai.render;

import net.minecraft.client.Minecraft;

import net.minecraft.world.entity.LivingEntity;

/** Captured values never follow the victim's later movement or animation. */
public final class HitAfterimageSnapshot {
    public final LivingEntity entity;
    public final double x, y, z;
    public final float bodyYaw, headYaw, pitch, limbSwing, limbAmount, age, swing;
    public final boolean sneaking, riding, child, localPlayer;
    public final long time;

    public HitAfterimageSnapshot(LivingEntity entity, long time) {
        this.entity = entity;
        localPlayer = entity == net.minecraft.client.Minecraft.getInstance().player;
        x = entity.getX(); y = entity.getY(); z = entity.getZ();
        bodyYaw = entity.yBodyRot; headYaw = entity.getYHeadRot();
        pitch = entity.getXRot(); limbSwing = xyz.daikirai.compat.LegacyPackets.limbSwing(entity, 1.0F);
        limbAmount = xyz.daikirai.compat.LegacyPackets.limbSwingAmount(entity, 1.0F); age = entity.tickCount;
        swing = entity.getSwingAnimation(1);
        sneaking = entity.isShiftKeyDown(); riding = entity.isPassenger(); child = entity.isBaby();
        this.time = time;
    }

    public float alpha(long now, long lifetime) {
        return Math.max(0, Math.min(1, 1 - (float) (now - time) / Math.max(1, lifetime)));
    }
}
