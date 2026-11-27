package xyz.daikirai.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;

public final class LegacyProfile {
    private LegacyProfile() {
    }

    public static String name(GameProfile profile) {
        return profile == null ? "" : profile.name();
    }

    public static java.util.UUID id(GameProfile profile) {
        return profile == null ? new java.util.UUID(0L, 0L) : profile.id();
    }

    public static PropertyMap properties(GameProfile profile) {
        return profile == null ? PropertyMap.EMPTY : profile.properties();
    }
}
