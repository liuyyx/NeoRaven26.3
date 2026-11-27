package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

/** Loader-neutral stand-in for Forge's global event bus. */
public final class MinecraftForge {
    public static final EventBus EVENT_BUS = new EventBus();

    private MinecraftForge() {
    }
}
