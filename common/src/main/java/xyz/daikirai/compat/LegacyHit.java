package xyz.daikirai.compat;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class LegacyHit {
    private LegacyHit() {
    }

    public static MovingObjectPosition intercept(AABB box, Vec3 from, Vec3 to) {
        if (box == null) return null;
        Optional<Vec3> clip = box.clip(from, to);
        return clip.map(MovingObjectPosition::new).orElse(null);
    }

    public static MovingObjectPosition intercept(AxisAlignedBB box, Vec3 from, Vec3 to) {
        return box == null ? null : intercept(box.toAABB(), from, to);
    }

    public static AABB addCoord(AABB box, double x, double y, double z) {
        return box == null ? null : box.expandTowards(x, y, z);
    }

    public static AxisAlignedBB addCoord(AxisAlignedBB box, double x, double y, double z) {
        return box == null ? null : box.addCoord(x, y, z);
    }
}
