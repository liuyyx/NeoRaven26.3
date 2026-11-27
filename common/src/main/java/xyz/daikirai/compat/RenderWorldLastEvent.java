package xyz.daikirai.compat;

import com.mojang.blaze3d.vertex.PoseStack;

public final class RenderWorldLastEvent extends Event {
    public final float partialTicks;
    public final PoseStack poseStack;

    public RenderWorldLastEvent(float partialTicks, PoseStack poseStack) {
        this.partialTicks = partialTicks;
        this.poseStack = poseStack;
    }
}
