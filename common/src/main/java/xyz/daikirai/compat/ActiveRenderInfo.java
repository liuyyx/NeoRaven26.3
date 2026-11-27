package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ActiveRenderInfo {
    private ActiveRenderInfo() {
    }

    public static double getRotationX() {
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera();
        return Math.cos(Math.toRadians(camera.yRot())) * Math.cos(Math.toRadians(camera.xRot()));
    }

    public static double getRotationY() {
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera();
        return Math.sin(Math.toRadians(camera.xRot()));
    }

    public static double getRotationZ() {
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera();
        return Math.sin(Math.toRadians(camera.yRot())) * Math.cos(Math.toRadians(camera.xRot()));
    }

    public static double getRotationXY() {
        return Math.sqrt(getRotationX() * getRotationX() + getRotationY() * getRotationY());
    }

    public static double getRotationYZ() {
        return Math.sqrt(getRotationY() * getRotationY() + getRotationZ() * getRotationZ());
    }

    public static double getRotationXZ() {
        return Math.sqrt(getRotationX() * getRotationX() + getRotationZ() * getRotationZ());
    }

    public static BlockState getBlockAtEntityViewpoint(Level level, Entity entity, float partialTicks) {
        if (level == null || entity == null) return null;
        return level.getBlockState(BlockPos.containing(entity.getEyePosition(partialTicks)));
    }
}
