package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

public final class Timer {
    public static final Timer INSTANCE = new Timer();

    public float renderPartialTicks;
    public float elapsedTicks;
    public float timerSpeed = 1.0F;

    private Timer() {
    }

    public void update() {
        renderPartialTicks = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }
}
