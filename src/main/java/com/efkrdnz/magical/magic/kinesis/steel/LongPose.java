package com.efkrdnz.magical.magic.kinesis.steel;

import net.minecraft.world.phys.Vec3;

/**
 * Two hands on one grip, in the wielder's own frame as {@link BladePose}'s is: raised at the right shoulder, where what
 * grows out of them is not before the eyes. Pure; {@code LongPoseTest} pins it.
 */
public record LongPose(Vec3 grip, Vec3 blade, Vec3 edge) {
    private static final double LIFTS = 10.0D;
    private static final Vec3 LOW = new Vec3(0.35D, -0.75D, 1.35D);
    private static final Vec3 HIGH = new Vec3(0.8D, -0.5D, 1.6D);
    private static final Vec3 FORWARD = new Vec3(0.1D, 0.35D, 0.93D);
    private static final Vec3 UPRIGHT = new Vec3(0.34D, 0.9D, 0.27D);

    /** {@code t} ticks into it, {@code charge} of the way. */
    public static LongPose grown(double t, double charge) {
        double u = smooth(t / LIFTS);
        // It is heavier the longer it is.
        double shake = 0.004D + 0.02D * charge;
        double sway = shake * Math.sin(t * 2.3D) + shake * 0.6D * Math.sin(t * 5.1D + 1.0D);
        Vec3 blade = FORWARD.lerp(UPRIGHT, u).add(sway * 0.5D, 0.0D, sway).normalize();
        Vec3 grip = LOW.lerp(HIGH, u).add(0.0D, sway * 0.8D - 0.04D * charge, 0.0D);
        Vec3 ahead = new Vec3(-0.25D, 0.0D, 1.0D);
        return new LongPose(grip, blade, ahead.subtract(blade.scale(ahead.dot(blade))).normalize());
    }

    /** How big a hand on it is. */
    public static double hand(double charge) {
        return 0.46D + 0.36D * charge;
    }

    /** Where the second hand is: under the first. */
    public Vec3 second(double hand) {
        return grip.subtract(blade.scale(0.62D * hand));
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
