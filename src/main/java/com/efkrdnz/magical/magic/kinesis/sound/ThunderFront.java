package com.efkrdnz.magical.magic.kinesis.sound;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The front that leaves a clap: from a wall before the wielder to a hundred blocks of thunder. Pure;
 * {@code ThunderFrontTest} pins it.
 */
public record ThunderFront(Vec3 from, Vec3 way, double charge, double length, double far, double step) {
    public static final double LONGEST = 128.0D;
    /** Over this it draws itself up first, and can be countered. */
    public static final double WARNS = 0.25D;
    /** Over this it takes what is frail. */
    public static final double STRIPS = 1.0D / 3.0D;
    /** And over this it digs. */
    public static final double DIGS = 2.0D / 3.0D;
    public static final int WINDUP = 8;
    /** Ticks it stays for the ground it has not got through yet. */
    public static final int TAIL = 40;
    public static final int CAP = 2600;
    private static final double SHORT = 16.0D;
    private static final double LONG = 100.0D;
    private static final double NARROW = 5.0D;
    private static final double WIDE = 26.0D;
    private static final double NEAR = 1.4D;
    private static final double FURROW = 0.34D;
    private static final double GOLDEN = 2.399963229728653D;
    private static final float FAR_SHARE = 0.45F;

    public static ThunderFront of(Vec3 from, Vec3 way, double charge, Cup cup, double size, double speed) {
        double c = clamp(charge, 0.0D, 1.0D);
        double grown = Math.sqrt(clamp(size, 0.25D, 4.0D));
        double length = Math.min(LONGEST, (SHORT + (LONG - SHORT) * c) * cup.range() * grown);
        return new ThunderFront(from, way.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize(), c, length,
                Math.max(NEAR, (NARROW + (WIDE - NARROW) * c) * cup.spread() * grown), (3.0D + 2.0D * c) * clamp(speed, 0.5D, 2.0D));
    }

    /** The damage of a clap with this much in it, for what Clap and Feedback do by themselves. */
    public static float damage(float clap, float thunder, double charge) {
        return (float) (clap + (Math.max(clap, thunder) - clap) * clamp(charge, 0.0D, 1.0D));
    }

    public int windup() {
        return charge > WARNS ? WINDUP : 0;
    }

    /** Half its width this far along. */
    public double radius(double along) {
        return NEAR + (far - NEAR) * clamp(along / length, 0.0D, 1.0D);
    }

    public double reached(double age) {
        return clamp((age - windup()) * step, 0.0D, length);
    }

    /** Ticks until it is at its end. */
    public int runs() {
        return windup() + (int) Math.ceil(length / step);
    }

    public double along(Vec3 at) {
        return at.subtract(from).dot(way);
    }

    public boolean holds(Vec3 at) {
        double along = along(at);
        return along >= 0.0D && along <= length && off(at, along) <= radius(along);
    }

    /** It passes this box between the two reaches. */
    public boolean meets(AABB box, double before, double now) {
        Vec3 centre = box.getCenter();
        double along = along(centre);
        double half = 0.5D * Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
        return along + half >= Math.max(0.0D, before) && along - half <= now && off(centre, along) <= radius(along) + half;
    }

    public float share(double along) {
        return (float) (1.0D + (FAR_SHARE - 1.0D) * clamp(along / length, 0.0D, 1.0D));
    }

    /** Blocks a tick a body is thrown, this far along. */
    public double thrown(double along) {
        double near = 1.4D + 2.2D * charge;
        return near + (0.6D + charge - near) * clamp(along / length, 0.0D, 1.0D);
    }

    public AABB bounds(double before, double now) {
        return new AABB(from.add(way.scale(before)), from.add(way.scale(now))).inflate(radius(now) + 1.0D);
    }

    /** How many lines it breaks the world along. */
    public int rays() {
        return charge <= STRIPS ? 0 : (int) (240.0D + 1000.0D * charge);
    }

    /** A place on one of them, this far along: spread evenly over the whole width. */
    public Vec3 ray(int i, double along) {
        double out = Math.sqrt((i + 0.5D) / Math.max(1, rays())) * radius(along);
        double angle = i * GOLDEN;
        return from.add(way.scale(along)).add(right().scale(Math.cos(angle) * out)).add(up().scale(Math.sin(angle) * out));
    }

    /** Whether what that line strikes is dug out: the middle of it, seen from above. */
    public boolean digs(int i) {
        return charge > DIGS && Math.abs(Math.cos(i * GOLDEN)) * Math.sqrt((i + 0.5D) / Math.max(1, rays())) < FURROW;
    }

    public Vec3 right() {
        Vec3 right = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    public Vec3 up() {
        return right().cross(way);
    }

    private double off(Vec3 at, double along) {
        return at.subtract(from).subtract(way.scale(along)).length();
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }
}
