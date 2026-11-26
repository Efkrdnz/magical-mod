package com.efkrdnz.magical.magic.kinesis.steel;

import net.minecraft.world.phys.Vec3;

/**
 * Where the swords of a Pincushion are: from the wielder to all round what is held, still for a moment, in, and out
 * again. Pure; {@code PinPoseTest} pins it.
 *
 * @param blade the way its point is
 */
public record PinPose(Vec3 at, Vec3 blade, Vec3 edge) {
    public static final int COMES = 14;
    public static final int HANGS = 10;
    public static final int GOES_IN = 3;
    /** The tick they are in. */
    public static final int IN = COMES + HANGS + GOES_IN;
    /** How long they stay, in a body and in somebody who plays. */
    public static final int STAYS = 60;
    public static final int STAYS_PLAYER = 20;
    public static final int COMES_OUT = 4;
    /** Ticks after they have come out that they are still seen. */
    public static final int GONE = 10;
    private static final double GOLDEN = Math.PI * (3.0D - Math.sqrt(5.0D));
    private static final double BACK = 0.9D;
    private static final double AWAY = 2.6D;

    /** Out of the middle of it, the way this one comes from. */
    public static Vec3 way(int index, int count) {
        double y = count <= 1 ? 0.35D : 0.92D - 1.6D * index / (count - 1.0D);
        double flat = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
        double turn = index * GOLDEN + 0.6D;
        return new Vec3(Math.cos(turn) * flat, y, Math.sin(turn) * flat);
    }

    /**
     * @param from   where it sets out
     * @param middle of what is held
     * @param half   from that to its outside
     * @param length of the sword
     * @param out    the tick they come out
     */
    public static PinPose of(int index, int count, Vec3 from, Vec3 middle, double half, double length, double t, int out) {
        Vec3 way = way(index, count);
        Vec3 ready = middle.add(way.scale(half + length + BACK));
        Vec3 blade = way.scale(-1.0D);
        Vec3 edge = new Vec3(-way.z, 0.0D, way.x);
        edge = edge.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : edge.normalize();
        if (t < COMES) {
            double late = 3.0D * index / Math.max(1, count);
            double u = smooth((t - late) / (COMES - late));
            Vec3 over = new Vec3(0.0D, 1.2D * Math.sin(Math.PI * u), 0.0D);
            Vec3 held = new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 turned = held.lerp(blade, u);
            return new PinPose(from.lerp(ready, u).add(over), turned.lengthSqr() < 1.0E-3D ? blade : turned.normalize(), edge);
        }
        if (t < COMES + HANGS) {
            // Drawn back a little, as an arm is before a thrust.
            double u = (t - COMES) / HANGS;
            return new PinPose(ready.add(way.scale(0.5D * u * u)).add(0.0D, 0.03D * Math.sin(t * 1.7D + index), 0.0D), blade, edge);
        }
        Vec3 in = middle.add(way.scale(Math.max(0.15D, half * 0.35D) + length * 0.45D));
        if (t < IN) {
            double u = (t - COMES - HANGS) / GOES_IN;
            return new PinPose(ready.add(way.scale(0.5D)).lerp(in, u * u), blade, edge);
        }
        if (t < out) {
            double quiver = 0.05D * Math.exp(-(t - IN) * 0.35D) * Math.sin((t - IN) * 4.0D + index);
            return new PinPose(in, blade.add(edge.scale(quiver)).normalize(), edge);
        }
        double u = Math.min(1.0D, (t - out) / COMES_OUT);
        double past = Math.max(0.0D, t - out - COMES_OUT);
        return new PinPose(in.lerp(middle.add(way.scale(half + length + AWAY)), 1.0D - (1.0D - u) * (1.0D - u)).add(way.scale(0.25D * past)), blade, edge);
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
