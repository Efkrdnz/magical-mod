package com.efkrdnz.magical.magic.kinesis.rend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The front that runs out of a crack when it shatters: a cone from the crack along the punch. Pure;
 * {@code ShatterConeTest} pins it.
 *
 * @param size  what tuning makes of its reach, as a factor
 * @param speed what tuning makes of its speed, as a factor
 */
public record ShatterCone(Vec3 from, Vec3 way, double size, double speed) {
    /** Ticks the crack bulges before the front leaves it, and a counter can be taken. */
    public static final int WINDUP = 8;
    /** Ticks it stays for the ground it has not got through yet. */
    public static final int TAIL = 24;
    /** Blocks the front breaks at most. */
    public static final int CAP = 1500;
    public static final float HARDEST = 3.0F;
    private static final double LENGTH = 32.0D;
    private static final double NEAR = 2.0D;
    private static final double FAR = 12.0D;
    private static final double STEP = 2.0D;
    private static final float FAR_SHARE = 0.4F;
    private static final double NEAR_THROW = 2.4D;
    private static final double FAR_THROW = 1.1D;
    /** How much of the second layer of the ground goes with the first. */
    private static final double DEEPER = 0.6D;

    public static ShatterCone of(Vec3 from, Vec3 way, double size, double speed) {
        return new ShatterCone(from, way.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize(),
                Math.sqrt(clamp(size, 0.25D, 4.0D)), clamp(speed, 0.5D, 2.0D));
    }

    public double length() {
        return LENGTH * size;
    }

    /** Half its width this far along. */
    public double radius(double along) {
        return (NEAR + (FAR - NEAR) * clamp(along / length(), 0.0D, 1.0D)) * size;
    }

    /** How far the front has run, {@code age} ticks after the crack gave way. */
    public double reached(double age) {
        return clamp((age - WINDUP) * STEP * speed, 0.0D, length());
    }

    /** Ticks until the front is at its end. */
    public int runs() {
        return WINDUP + (int) Math.ceil(length() / (STEP * speed));
    }

    /** How far along a point is. */
    public double along(Vec3 at) {
        return at.subtract(from).dot(way);
    }

    /** Within the cone, anywhere along it. */
    public boolean holds(Vec3 at) {
        double along = along(at);
        return along >= 0.0D && along <= length() && off(at, along) <= radius(along);
    }

    /** The front meets this box between the two reaches. */
    public boolean meets(AABB box, double before, double now) {
        Vec3 centre = box.getCenter();
        double along = along(centre);
        double half = 0.5D * Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
        return along + half >= Math.max(0.0D, before) && along - half <= now && off(centre, along) <= radius(along) + half;
    }

    /** Share of the damage this far along. */
    public float share(double along) {
        return (float) (1.0D + (FAR_SHARE - 1.0D) * clamp(along / length(), 0.0D, 1.0D));
    }

    /** Blocks a tick a body is thrown, this far along. */
    public double thrown(double along) {
        return NEAR_THROW + (FAR_THROW - NEAR_THROW) * clamp(along / length(), 0.0D, 1.0D);
    }

    /** Everything the front can meet between the two reaches is in here. */
    public AABB bounds(double before, double now) {
        return new AABB(from.add(way.scale(before)), from.add(way.scale(now))).inflate(radius(now) + 1.0D);
    }

    /** Whether the cell behind an opened one goes too: ragged, and always the same for the same cell. */
    public static boolean goesDeeper(BlockPos pos) {
        long h = pos.asLong() * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return (h & 1023) / 1024.0D < DEEPER;
    }

    /** The middle of the face of a cell that stands open to this side. */
    public static Vec3 face(BlockPos pos, Direction open) {
        return Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(open.getUnitVec3i()).scale(0.55D));
    }

    private double off(Vec3 at, double along) {
        return at.subtract(from).subtract(way.scale(along)).length();
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }
}
