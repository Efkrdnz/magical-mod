package com.efkrdnz.magical.magic.kinesis.puppet;

import java.util.Optional;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A string that is tight, and what it does to a body that crosses it. Pure; {@code WireTest} pins it. */
public final class Wire {
    /** Blocks a tick. */
    public static final double CUTS_FROM = 0.2D;
    public static final double LEAST = 6.0D;
    private static final double BY_SPEED = 30.0D;
    private static final double MOST = 24.0D;
    public static final int AGAIN = 10;
    /** Faster than this through one another in a tick is no crossing: something was set down somewhere else. */
    private static final double SET_DOWN = 8.0D;
    private static final int STEPS = 12;

    /**
     * Where one was met.
     *
     * @param point  in the world, where the body is now
     * @param normal of the plane it goes through the body in
     * @param way    the wire's, against the body
     * @param speed  across the wire, a tick
     */
    public record Crossing(Vec3 point, Vec3 normal, Vec3 way, double speed) {}

    private Wire() {}

    public static double damage(double speed) {
        return Math.min(MOST, LEAST + BY_SPEED * speed);
    }

    /**
     * Whether a wire that was from {@code a0} to {@code b0} and is from {@code a1} to {@code b1} has gone through a body
     * which has meanwhile moved by {@code moved} and now has this box; null if not, or not fast enough.
     */
    public static Crossing cross(Vec3 a0, Vec3 b0, Vec3 a1, Vec3 b1, AABB box, Vec3 moved) {
        // All of it as the body sees it.
        Vec3 a = a0.add(moved);
        Vec3 b = b0.add(moved);
        for (int i = 0; i <= STEPS; i++) {
            double u = i / (double) STEPS;
            Vec3 from = a.lerp(a1, u);
            Vec3 to = b.lerp(b1, u);
            Vec3 met = met(box, from, to);
            Vec3 line = to.subtract(from);
            if (met == null || line.lengthSqr() < 1.0E-8D) {
                continue;
            }
            Vec3 along = line.normalize();
            double share = met.subtract(from).dot(line) / line.lengthSqr();
            Vec3 motion = a1.subtract(a).lerp(b1.subtract(b), share);
            Vec3 across = motion.subtract(along.scale(motion.dot(along)));
            double speed = across.length();
            if (speed <= CUTS_FROM || speed > SET_DOWN) {
                return null;
            }
            Vec3 way = across.scale(1.0D / speed);
            return new Crossing(met, along.cross(way).normalize(), way, speed);
        }
        return null;
    }

    /** The middle of what there is of it in the box. */
    private static Vec3 met(AABB box, Vec3 from, Vec3 to) {
        Optional<Vec3> in = box.contains(from) ? Optional.of(from) : box.clip(from, to);
        if (in.isEmpty()) {
            return null;
        }
        Vec3 out = box.contains(to) ? to : box.clip(to, from).orElse(in.get());
        return in.get().lerp(out, 0.5D);
    }

    /** How near to one another two lines come, the first from {@code a} to {@code b} and the second from {@code c} to {@code d}. */
    public static double between(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        Vec3 u = b.subtract(a);
        Vec3 v = d.subtract(c);
        Vec3 w = a.subtract(c);
        double uu = u.dot(u);
        double uv = u.dot(v);
        double vv = v.dot(v);
        double uw = u.dot(w);
        double vw = v.dot(w);
        double den = uu * vv - uv * uv;
        double s = den < 1.0E-9D ? 0.0D : clamp((uv * vw - vv * uw) / den);
        double t = vv < 1.0E-9D ? 0.0D : clamp((uv * s + vw) / vv);
        s = uu < 1.0E-9D ? 0.0D : clamp((uv * t - uw) / uu);
        return a.add(u.scale(s)).distanceTo(c.add(v.scale(t)));
    }

    /** How near to a point it runs. */
    public static double off(Vec3 a, Vec3 b, Vec3 point) {
        return between(a, b, point, point);
    }

    private static double clamp(double t) {
        return Math.max(0.0D, Math.min(1.0D, t));
    }
}
