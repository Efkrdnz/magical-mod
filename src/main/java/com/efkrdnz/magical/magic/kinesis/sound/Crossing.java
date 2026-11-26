package com.efkrdnz.magical.magic.kinesis.sound;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The ring two shells make where they cut each other: where the two are one and the same sound. Pure; {@code CrossingTest} pins it. */
public record Crossing(Vec3 centre, Vec3 axis, double radius) {
    /** What stands on the ring is hurt by this many of them. */
    public static final float TIMES = 3.0F;
    /** How thick the ring is. */
    public static final double THICK = 0.7D;

    /** Null where they do not cut: apart, or one inside the other. */
    public static Crossing of(Vec3 a, double ra, Vec3 b, double rb) {
        Vec3 way = b.subtract(a);
        double apart = way.length();
        if (apart < 1.0E-3D || apart > ra + rb || apart < Math.abs(ra - rb)) {
            return null;
        }
        double along = (apart * apart + ra * ra - rb * rb) / (2.0D * apart);
        Vec3 axis = way.scale(1.0D / apart);
        return new Crossing(a.add(axis.scale(along)), axis, Math.sqrt(Math.max(0.0D, ra * ra - along * along)));
    }

    /** The ring passes this box as it grows from {@code before} to what it is. */
    public boolean meets(AABB box, double before) {
        Vec3 off = box.getCenter().subtract(centre);
        double along = off.dot(axis);
        double out = off.subtract(axis.scale(along)).length();
        double half = 0.5D * Math.min(box.getXsize(), Math.min(box.getYsize(), box.getZsize()));
        double tall = 0.5D * Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
        return Math.abs(along) <= THICK + half && out >= Math.min(before, radius) - THICK - tall && out <= Math.max(before, radius) + THICK + tall;
    }

    /** A place on the ring, {@code turn} of the way round. */
    public Vec3 on(double turn) {
        Vec3 side = Math.abs(axis.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 one = side.cross(axis).normalize();
        Vec3 other = axis.cross(one);
        double angle = Math.PI * 2.0D * turn;
        return centre.add(one.scale(Math.cos(angle) * radius)).add(other.scale(Math.sin(angle) * radius));
    }
}
