package com.efkrdnz.magical.magic.kinesis.steel;

import net.minecraft.world.phys.Vec3;

/**
 * Where a sword that is not its wielder's own is: between two palms as it is caught, or in the fan behind the back.
 * Pure; {@code GuestPoseTest} pins it.
 *
 * @param at    the grip
 * @param blade the way the point is
 * @param edge  the way the edge is
 */
public record GuestPose(Vec3 at, Vec3 blade, Vec3 edge, double length) {
    /** Ticks it is between the palms, and until it has gone behind the back. */
    public static final int HELD = 8;
    public static final int TAKEN = 18;
    private static final double LONG = 2.3D;
    private static final double FAN = 1.35D;
    private static final double SPREAD = Math.toRadians(26.0D);
    /** Where the palms meet, in front of the eyes, and the hand of the one it came from. */
    public static final Vec3 PALMS = new Vec3(0.0D, 0.04D, 1.5D);
    private static final Vec3 FROM = new Vec3(0.0D, 1.15D, 2.6D);

    /** In the frame of the wielder's eye: x their right, y up, z the way they look. */
    public static GuestPose caught(double t) {
        Vec3 blade = PALMS.subtract(FROM).normalize();
        Vec3 edge = new Vec3(0.0D, blade.z, -blade.y);
        // It comes down with the palms closing on it, and shakes between them.
        double falls = Math.max(0.0D, 1.0D - t / 3.0D);
        double shake = t >= 3.0D && t < HELD ? 0.02D * Math.sin(t * 4.1D) * (HELD - t) / HELD : 0.0D;
        if (t < HELD) {
            return new GuestPose(FROM.add(0.0D, shake + 0.55D * falls, 0.2D * falls), blade.add(0.0D, 0.5D * falls, 0.0D).normalize(), edge, LONG);
        }
        double u = smooth((t - HELD) / (TAKEN - HELD));
        Vec3 at = FROM.lerp(new Vec3(0.5D, 0.9D, 1.2D), Math.min(1.0D, u * 2.0D)).lerp(new Vec3(0.35D, 0.1D, -0.9D), Math.max(0.0D, u * 2.0D - 1.0D));
        Vec3 up = new Vec3(0.12D, 1.0D, 0.1D);
        Vec3 way = blade.lerp(up, Math.min(1.0D, u * 2.5D));
        return new GuestPose(at, way.normalize(), new Vec3(0.0D, 0.0D, 1.0D), LONG + (FAN - LONG) * u);
    }

    /** Behind the back, from the feet: x to the wielder's right, y up, z ahead. */
    public static GuestPose fan(int index, int count, double height, double time) {
        double angle = (index - (count - 1) * 0.5D) * SPREAD + (count == 1 ? SPREAD * 0.8D : 0.0D);
        double breath = 0.02D * Math.sin(time * 0.08D + index * 1.3D);
        Vec3 blade = new Vec3(Math.sin(angle), Math.cos(angle), -0.22D).normalize();
        return new GuestPose(new Vec3(0.3D * Math.sin(angle), height * 0.5D + breath, -0.42D - 0.04D * index), blade, new Vec3(Math.cos(angle), -Math.sin(angle), 0.0D), FAN);
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
