package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Mutable 1.8-style AABB. Calculations stay in the original module algorithms. */
public final class AxisAlignedBB {
    public double minX;
    public double minY;
    public double minZ;
    public double maxX;
    public double maxY;
    public double maxZ;

    public AxisAlignedBB(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    public AxisAlignedBB(BlockPos pos) {
        this(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    public AxisAlignedBB(BlockPos first, BlockPos second) {
        this(first.getX(), first.getY(), first.getZ(), second.getX(), second.getY(), second.getZ());
    }

    public AxisAlignedBB(Vec3 first, Vec3 second) {
        this(first.x, first.y, first.z, second.x, second.y, second.z);
    }

    public static AxisAlignedBB from(AABB box) {
        return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public AABB toAABB() {
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public AxisAlignedBB setBB(AxisAlignedBB other) {
        minX = other.minX;
        minY = other.minY;
        minZ = other.minZ;
        maxX = other.maxX;
        maxY = other.maxY;
        maxZ = other.maxZ;
        return this;
    }

    public AxisAlignedBB inflate(double x, double y, double z) {
        return expand(x, y, z);
    }

    public AxisAlignedBB inflate(double amount) {
        return expand(amount, amount, amount);
    }

    public AxisAlignedBB addCoord(double x, double y, double z) {
        if (x < 0) minX += x; else if (x > 0) maxX += x;
        if (y < 0) minY += y; else if (y > 0) maxY += y;
        if (z < 0) minZ += z; else if (z > 0) maxZ += z;
        return this;
    }

    public AxisAlignedBB expand(double x, double y, double z) {
        minX -= x; maxX += x;
        minY -= y; maxY += y;
        minZ -= z; maxZ += z;
        return this;
    }

    public AxisAlignedBB expand(double amount) {
        return expand(amount, amount, amount);
    }

    public AxisAlignedBB union(AxisAlignedBB other) {
        minX = Math.min(minX, other.minX);
        minY = Math.min(minY, other.minY);
        minZ = Math.min(minZ, other.minZ);
        maxX = Math.max(maxX, other.maxX);
        maxY = Math.max(maxY, other.maxY);
        maxZ = Math.max(maxZ, other.maxZ);
        return this;
    }

    public AxisAlignedBB offset(double x, double y, double z) {
        minX += x; maxX += x;
        minY += y; maxY += y;
        minZ += z; maxZ += z;
        return this;
    }

    public AxisAlignedBB contract(double x, double y, double z) {
        return expand(-x, -y, -z);
    }

    public AxisAlignedBB intersection(AxisAlignedBB other) {
        minX = Math.max(minX, other.minX);
        minY = Math.max(minY, other.minY);
        minZ = Math.max(minZ, other.minZ);
        maxX = Math.min(maxX, other.maxX);
        maxY = Math.min(maxY, other.maxY);
        maxZ = Math.min(maxZ, other.maxZ);
        return this;
    }

    public AxisAlignedBB copy() {
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public boolean intersectsWith(AxisAlignedBB other) {
        return intersects(other.minX, other.minY, other.minZ, other.maxX, other.maxY, other.maxZ);
    }

    public boolean intersects(AxisAlignedBB other) {
        return intersectsWith(other);
    }

    public boolean intersects(double x1, double y1, double z1, double x2, double y2, double z2) {
        return maxX > x1 && minX < x2 && maxY > y1 && minY < y2 && maxZ > z1 && minZ < z2;
    }

    public boolean intersects(Vec3 first, Vec3 second) {
        double x1 = Math.min(first.x, second.x), x2 = Math.max(first.x, second.x);
        double y1 = Math.min(first.y, second.y), y2 = Math.max(first.y, second.y);
        double z1 = Math.min(first.z, second.z), z2 = Math.max(first.z, second.z);
        return intersects(x1, y1, z1, x2, y2, z2);
    }

    public boolean isVecInside(Vec3 point) {
        return contains(point.x, point.y, point.z);
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public double getAverageEdgeLength() {
        return (getXSize() + getYSize() + getZSize()) / 3.0;
    }

    public double getXSize() { return maxX - minX; }
    public double getYSize() { return maxY - minY; }
    public double getZSize() { return maxZ - minZ; }

    public Vec3 getCenter() {
        return new Vec3(minX + getXSize() * 0.5, minY + getYSize() * 0.5, minZ + getZSize() * 0.5);
    }

    public double calculateXOffset(AxisAlignedBB other, double offset) {
        if (other.maxY > minY && other.minY < maxY && other.maxZ > minZ && other.minZ < maxZ) {
            if (offset > 0 && other.maxX <= minX) { double gap = minX - other.maxX; if (gap < offset) offset = gap; }
            else if (offset < 0 && other.minX >= maxX) { double gap = maxX - other.minX; if (gap > offset) offset = gap; }
        }
        return offset;
    }

    public double calculateYOffset(AxisAlignedBB other, double offset) {
        if (other.maxX > minX && other.minX < maxX && other.maxZ > minZ && other.minZ < maxZ) {
            if (offset > 0 && other.maxY <= minY) { double gap = minY - other.maxY; if (gap < offset) offset = gap; }
            else if (offset < 0 && other.minY >= maxY) { double gap = maxY - other.minY; if (gap > offset) offset = gap; }
        }
        return offset;
    }

    public double calculateZOffset(AxisAlignedBB other, double offset) {
        if (other.maxX > minX && other.minX < maxX && other.maxY > minY && other.minY < maxY) {
            if (offset > 0 && other.maxZ <= minZ) { double gap = minZ - other.maxZ; if (gap < offset) offset = gap; }
            else if (offset < 0 && other.minZ >= maxZ) { double gap = maxZ - other.minZ; if (gap > offset) offset = gap; }
        }
        return offset;
    }

    @Override
    public String toString() {
        return "box[" + minX + ", " + minY + ", " + minZ + " -> " + maxX + ", " + maxY + ", " + maxZ + "]";
    }
}
