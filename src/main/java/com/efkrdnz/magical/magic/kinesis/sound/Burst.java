package com.efkrdnz.magical.magic.kinesis.sound;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A shell of sound that runs out from a place. Pure; {@code BurstTest} pins it. */
public record Burst(Vec3 at, double reach, double speed) {
    public static final double SPEED = 0.9D;
    /** Ticks it hangs where it ended, and can still be crossed. */
    private static final int RINGS = 8;
    private static final float FAR_SHARE = 0.55F;

    public double radius(double age) {
        return Math.max(0.0D, Math.min(reach, age * speed));
    }

    public int ticks() {
        return (int) Math.ceil(reach / speed);
    }

    public int life() {
        return ticks() + RINGS;
    }

    /** The shell passes this box between the two radii. */
    public boolean meets(AABB box, double before, double now) {
        return nearest(box) <= now && (before <= 0.0D || farthest(box) >= before);
    }

    /** Share of the damage at this box. */
    public float share(AABB box) {
        return (float) (1.0D + (FAR_SHARE - 1.0D) * Math.min(1.0D, nearest(box) / Math.max(0.1D, reach)));
    }

    private double nearest(AABB box) {
        return Math.sqrt(box.distanceToSqr(at));
    }

    private double farthest(AABB box) {
        double x = Math.max(Math.abs(box.minX - at.x), Math.abs(box.maxX - at.x));
        double y = Math.max(Math.abs(box.minY - at.y), Math.abs(box.maxY - at.y));
        double z = Math.max(Math.abs(box.minZ - at.z), Math.abs(box.maxZ - at.z));
        return Math.sqrt(x * x + y * y + z * z);
    }
}
