package xyz.daikirai.compat;

import net.minecraft.network.chat.Component;

public final class StatCollector {
    private StatCollector() {
    }

    public static String translateToLocal(String key) {
        return Component.translatable(key).getString();
    }

    public static String translateToLocalFormatted(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
