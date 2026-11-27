package xyz.daikirai.compat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

import java.util.IdentityHashMap;
import java.util.Map;

/** Maps the 1.8 movementInput fields to the 26.3 ClientInput record. */
public final class LegacyInput {
    private static final Map<LocalPlayer, Override> OVERRIDES = new IdentityHashMap<>();

    private LegacyInput() {
    }

    private static Override override(LocalPlayer player) {
        return OVERRIDES.computeIfAbsent(player, key -> new Override());
    }

    private static Input keys(LocalPlayer player) {
        return player == null || player.input == null ? Input.EMPTY : player.input.keyPresses;
    }

    public static float forward(LocalPlayer player) {
        Override o = OVERRIDES.get(player);
        if (o != null && o.forwardSet) return o.forward;
        if (player == null || player.input == null) return 0.0F;
        Vec2 vector = player.input.getMoveVector();
        return vector == null ? 0.0F : vector.y;
    }

    public static float strafe(LocalPlayer player) {
        Override o = OVERRIDES.get(player);
        if (o != null && o.strafeSet) return o.strafe;
        if (player == null || player.input == null) return 0.0F;
        Vec2 vector = player.input.getMoveVector();
        return vector == null ? 0.0F : vector.x;
    }

    public static boolean jump(LocalPlayer player) {
        Override o = OVERRIDES.get(player);
        return o != null && o.jumpSet ? o.jump : keys(player).jump();
    }

    public static boolean sneak(LocalPlayer player) {
        Override o = OVERRIDES.get(player);
        return o != null && o.sneakSet ? o.sneak : keys(player).shift();
    }

    public static void setForward(LocalPlayer player, float value) {
        Override o = override(player);
        o.forward = value;
        o.forwardSet = true;
    }

    public static void setStrafe(LocalPlayer player, float value) {
        Override o = override(player);
        o.strafe = value;
        o.strafeSet = true;
    }

    public static void setJump(LocalPlayer player, boolean value) {
        Override o = override(player);
        o.jump = value;
        o.jumpSet = true;
    }

    public static void setSneak(LocalPlayer player, boolean value) {
        Override o = override(player);
        o.sneak = value;
        o.sneakSet = true;
    }

    public static void reset(LocalPlayer player) {
        OVERRIDES.remove(player);
    }

    public static boolean isInput(LocalPlayer player, Object input) {
        return player != null && player.input == input;
    }

    private static final class Override {
        float forward;
        float strafe;
        boolean jump;
        boolean sneak;
        boolean forwardSet;
        boolean strafeSet;
        boolean jumpSet;
        boolean sneakSet;
    }
}
