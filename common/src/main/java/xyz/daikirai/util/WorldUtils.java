package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyWorld;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;

public final class WorldUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

    private WorldUtils() {
    }

    public static BlockState getState(BlockPos pos) {
        return mc.level.getBlockState(pos);
    }

    public static Block getBlock(BlockPos pos) {
        return getState(pos).getBlock();
    }

    public static boolean clearLine(Vec3 from, Vec3 to) {
        MovingObjectPosition hit = rayTrace(from, to);
        return hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK;
    }

    public static MovingObjectPosition rayTrace(Vec3 from, Vec3 to) {
        MovingObjectPosition hit;
        int x = MathHelper.floor_double(from.x);
        int y = MathHelper.floor_double(from.y);
        int z = MathHelper.floor_double(from.z);
        scratch.set(x, y, z);
        BlockState state = mc.level.getBlockState(scratch);
        Block block = state.getBlock();
        if (!state.getCollisionShape(mc.level, scratch).isEmpty() && (hit = xyz.daikirai.compat.LegacyHit.intercept(state.getCollisionShape(mc.level, scratch).bounds(), from, to)) != null) {
            return hit;
        }
        int ex = MathHelper.floor_double(to.x);
        int ey = MathHelper.floor_double(to.y);
        int ez = MathHelper.floor_double(to.z);
        double d = from.x;
        double d2 = from.y;
        double d3 = from.z;
        double d4 = to.x - d;
        double d5 = to.y - d2;
        double d6 = to.z - d3;
        int n7 = 200;
        while (n7-- >= 0) {
            MovingObjectPosition hit2;
            Direction facing;
            if (x == ex && y == ey && z == ez) {
                return null;
            }
            boolean bx = true;
            boolean by = true;
            boolean bz = true;
            double d7 = 999.0;
            double d8 = 999.0;
            double d9 = 999.0;
            if (ex > x) {
                d7 = x + 1;
            } else if (ex < x) {
                d7 = x;
            } else {
                bx = false;
            }
            if (ey > y) {
                d8 = y + 1;
            } else if (ey < y) {
                d8 = y;
            } else {
                by = false;
            }
            if (ez > z) {
                d9 = z + 1;
            } else if (ez < z) {
                d9 = z;
            } else {
                bz = false;
            }
            double d10 = 999.0;
            double d11 = 999.0;
            double d12 = 999.0;
            if (bx) {
                d10 = (d7 - d) / d4;
            }
            if (by) {
                d11 = (d8 - d2) / d5;
            }
            if (bz) {
                d12 = (d9 - d3) / d6;
            }
            if (d10 == -0.0) {
                d10 = -1.0E-4;
            }
            if (d11 == -0.0) {
                d11 = -1.0E-4;
            }
            if (d12 == -0.0) {
                d12 = -1.0E-4;
            }
            if (d10 < d11 && d10 < d12) {
                facing = ex > x ? Direction.WEST : Direction.EAST;
                d = d7;
                d2 += d5 * d10;
                d3 += d6 * d10;
            } else if (d11 < d12) {
                facing = ey > y ? Direction.DOWN : Direction.UP;
                d += d4 * d11;
                d2 = d8;
                d3 += d6 * d11;
            } else {
                facing = ez > z ? Direction.NORTH : Direction.SOUTH;
                d += d4 * d12;
                d2 += d5 * d12;
                d3 = d9;
            }
            x = MathHelper.floor_double(d) - (facing == Direction.EAST ? 1 : 0);
            y = MathHelper.floor_double(d2) - (facing == Direction.UP ? 1 : 0);
            z = MathHelper.floor_double(d3) - (facing == Direction.SOUTH ? 1 : 0);
            scratch.set(x, y, z);
            BlockState state2 = mc.level.getBlockState(scratch);
            Block block2 = state2.getBlock();
            if (state2.getCollisionShape(mc.level, scratch).isEmpty() || (hit2 = xyz.daikirai.compat.LegacyHit.intercept(state2.getCollisionShape(mc.level, scratch).bounds(), new Vec3(d, d2, d3), to)) == null) continue;
            return hit2;
        }
        return null;
    }

    public static MovingObjectPosition rayTraceBlocks(double range, float yaw, float pitch) {
        Vec3 eyes = new Vec3(mc.player.getX(), mc.player.getY() + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), mc.player.getZ());
        float f3 = MathHelper.cos((yaw *= -((float) Math.PI / 180)) - (float) Math.PI);
        float f4 = MathHelper.sin(yaw - (float) Math.PI);
        float f5 = -MathHelper.cos(pitch *= -((float) Math.PI / 180));
        float f6 = MathHelper.sin(pitch);
        Vec3 dir = new Vec3(f4 * f5, f6, f3 * f5);
        Vec3 end = eyes.add(dir.x * range, dir.y * range, dir.z * range);
        return xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, eyes, end, false, false, false);
    }

    public static int dropSide(Entity entity, int previous) {
        double dx = entity.getX() - mc.player.getX();
        double dz = entity.getZ() - mc.player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.001) {
            return -1;
        }
        double px = -(dz /= len);
        double pz = dx /= len;
        double y = entity.getY();
        int minusSide = 0;
        int plusSide = 0;
        int behind = 0;
        for (int n4 : new int[]{1, 2, 3, 4, 6, 8}) {
            int weight = n4 < 6 ? 2 : 1;
            double bx = entity.getX() + dx * (double) n4;
            double bz = entity.getZ() + dz * (double) n4;
            for (int i = -1; i <= 1; ++i) {
                double x = bx + px * (double) i;
                double z = bz + pz * (double) i;
                if (xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, new Vec3(x, y, z), new Vec3(x, y - 6.0, z), false, false, false) != null) continue;
                behind += weight;
            }
            double mx = entity.getX() - px * (double) n4;
            double mz = entity.getZ() - pz * (double) n4;
            for (int i = -1; i <= 1; ++i) {
                double x = mx + dx * (double) i;
                double z = mz + dz * (double) i;
                if (xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, new Vec3(x, y, z), new Vec3(x, y - 6.0, z), false, false, false) != null) continue;
                minusSide += weight;
            }
            double qx = entity.getX() + px * (double) n4;
            double qz = entity.getZ() + pz * (double) n4;
            for (int i = -1; i <= 1; ++i) {
                double x = qx + dx * (double) i;
                double z = qz + dz * (double) i;
                if (xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, new Vec3(x, y, z), new Vec3(x, y - 6.0, z), false, false, false) != null) continue;
                plusSide += weight;
            }
        }
        if (minusSide == 0 && plusSide == 0) {
            return -1;
        }
        if (behind >= minusSide && behind >= plusSide) {
            return -1;
        }
        if (minusSide == plusSide && previous != -1) {
            return previous;
        }
        return minusSide > plusSide ? 0 : 1;
    }

    public static double distanceSq(double x, double y, double z, Vec3 p) {
        double d4 = x - p.x;
        double d5 = y - p.y;
        double d6 = z - p.z;
        return d4 * d4 + d5 * d5 + d6 * d6;
    }

    public static double behind(double x, double z, double dirX, double dirZ, Vec3 p) {
        double d5 = p.x - x;
        double d6 = p.z - z;
        return -(d5 * dirX + d6 * dirZ);
    }
}
