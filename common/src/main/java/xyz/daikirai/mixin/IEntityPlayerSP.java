package xyz.daikirai.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface IEntityPlayerSP {
    @Accessor("wasSprinting")
    boolean getServerSprintState();

    @Accessor("wasSprinting")
    void setServerSprintState(boolean b);

    @Accessor("crouching")
    boolean getServerSneakState();

    @Accessor("crouching")
    void setServerSneakState(boolean b);

    @Accessor("xLast")
    double getLastReportedPosX();

    @Accessor("xLast")
    void setLastReportedPosX(double d);

    @Accessor("yLast")
    double getLastReportedPosY();

    @Accessor("yLast")
    void setLastReportedPosY(double d);

    @Accessor("zLast")
    double getLastReportedPosZ();

    @Accessor("zLast")
    void setLastReportedPosZ(double d);

    @Accessor("yRotLast")
    float getLastReportedYaw();

    @Accessor("yRotLast")
    void setLastReportedYaw(float f);

    @Accessor("xRotLast")
    float getLastReportedPitch();

    @Accessor("xRotLast")
    void setLastReportedPitch(float f);

    @Accessor("positionReminder")
    int getPositionUpdateTicks();

    @Accessor("positionReminder")
    void setPositionUpdateTicks(int i);

    @Accessor("sprintTriggerTime")
    void setSprintToggleTimer(int i);
}
