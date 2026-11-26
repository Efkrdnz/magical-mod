package com.efkrdnz.magical.magic.kinesis.rend;

import net.minecraft.world.phys.Vec3;

/**
 * Two faces in the air that are one place: whether something crossed one, and where and how fast it
 * comes out of the other. Pure; {@code GateMathTest} pins it.
 */
public final class GateMath {
    /** How far past the far face a thing is set down, so it does not cross back. */
    public static final double CLEAR = 0.05D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private GateMath() {}

    /**
     * @param normal unit; the way through
     * @param right  unit, level
     * @param up     unit
     */
    public record Face(Vec3 at, Vec3 normal, Vec3 right, Vec3 up) {
        public static Face of(Vec3 at, Vec3 through) {
            Vec3 normal = through.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : through.normalize();
            Vec3 right = normal.cross(UP);
            right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
            return new Face(at, normal, right, right.cross(normal));
        }
    }

    /** Where on the way from one point to the other the face is crossed inside {@code radius}; null for not. */
    public static Vec3 crossing(Face face, double radius, Vec3 from, Vec3 to) {
        return crossing(face, radius, radius, from, to);
    }

    /** The same for an opening so wide and so high, each measured from its middle. */
    public static Vec3 crossing(Face face, double wide, double high, Vec3 from, Vec3 to) {
        double before = from.subtract(face.at).dot(face.normal);
        double after = to.subtract(face.at).dot(face.normal);
        // Standing on the plane is not yet across: the tick that leaves it is.
        if (before == after || before > 0.0D == after > 0.0D) {
            return null;
        }
        Vec3 at = from.lerp(to, before / (before - after));
        return inside(face, wide, high, at) ? at : null;
    }

    private static boolean inside(Face face, double wide, double high, Vec3 at) {
        Vec3 off = at.subtract(face.at);
        double x = off.dot(face.right) / wide;
        double y = off.dot(face.up) / high;
        return x * x + y * y <= 1.0D;
    }

    /** Whether a box so big round that point is part of it on the one side of the opening and part on the other. */
    public static boolean halfway(Face face, double wide, double high, double thick, net.minecraft.world.phys.AABB box) {
        Vec3 middle = box.getCenter();
        double reach = thick + 0.5D * (Math.abs(face.normal.x) * box.getXsize() + Math.abs(face.normal.y) * box.getYsize()
                + Math.abs(face.normal.z) * box.getZsize());
        double off = middle.subtract(face.at).dot(face.normal);
        return Math.abs(off) <= reach && inside(face, wide + box.getXsize() * 0.5D, high + box.getYsize() * 0.5D, middle.subtract(face.normal.scale(off)));
    }

    /** A direction or a velocity, turned from the one face to the other. */
    public static Vec3 turn(Face from, Face to, Vec3 way) {
        return to.normal.scale(way.dot(from.normal)).add(to.right.scale(way.dot(from.right))).add(to.up.scale(way.dot(from.up)));
    }

    /** Where something that crossed the one face there, going that way, stands behind the other. */
    public static Vec3 out(Face from, Face to, Vec3 crossed, Vec3 way) {
        Vec3 across = turn(from, to, crossed.subtract(from.at));
        return to.at.add(across).add(to.normal.scale(Math.signum(way.dot(from.normal)) * CLEAR));
    }
}
