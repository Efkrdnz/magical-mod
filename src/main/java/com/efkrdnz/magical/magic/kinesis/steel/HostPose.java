package com.efkrdnz.magical.magic.kinesis.steel;

import net.minecraft.world.phys.Vec3;

/**
 * Where each sword of the Host is and how it lies, off what they stand round, how many they are, which one it is and
 * the time, so that both sides ask and nothing of it is sent. Round a body they point in; round their wielder they
 * point out, low enough to be looked over. Pure; {@code HostPoseTest} pins it.
 *
 * @param at    the grip
 * @param blade the way the point is
 * @param edge  the way the edge is, square to it
 */
public record HostPose(Vec3 at, Vec3 blade, Vec3 edge) {
    /** One in turn cuts this often, the first so long after they set out. */
    public static final int TURN = 8;
    public static final int FIRST = 20;
    /** A cut is begun so long before it lands, and is over so long after. */
    public static final double BEFORE = 4.0D;
    public static final double AFTER = 5.0D;
    /** They are so long on the way from one place to another, the last of them a little later. */
    public static final double TRAVEL = 12.0D;
    private static final double LATER = 1.0D;
    /** From the wielder, and from the side of a body. */
    public static final double RANK = 2.4D;
    public static final double RING = 1.5D;
    /** With more than this many every other one stands farther out and higher. */
    private static final int ONE_RING = 7;
    private static final double SECOND = 0.75D;
    private static final double TURNS = 0.03D;
    private static final double LIES = -1.6D;
    private static final double STAYS = 0.6D;
    private static final double THROUGH = 2.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    /** What they stand round: their wielder, or a body. {@code half} is half its width. */
    public record Place(boolean isHome, Vec3 feet, double half, double height) {
        public Vec3 chest() {
            return feet.add(0.0D, height * 0.55D, 0.0D);
        }
    }

    // ---- when ----

    /** Which of them lands a cut on this tick since they set out; -1 for none. */
    public static int turn(long elapsed, int count) {
        return count <= 0 || elapsed < FIRST || (elapsed - FIRST) % TURN != 0 ? -1 : picked((elapsed - FIRST) / TURN, count);
    }

    /** They do not go round in a row: the next is about opposite. */
    static int picked(long k, int count) {
        int step = Math.max(1, count / 2);
        while (gcd(step, count) != 1) {
            step++;
        }
        return (int) Math.floorMod(k * step, (long) count);
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    /** Ticks since this one's nearest turn landed, below 0 for one about to; NaN when it is at none. */
    public static double turned(double elapsed, int index, int count) {
        long from = (long) Math.floor((elapsed - AFTER - FIRST) / TURN);
        for (long k = Math.max(0L, from); FIRST + k * TURN <= elapsed + BEFORE; k++) {
            double t = elapsed - FIRST - k * TURN;
            if (t <= AFTER && picked(k, count) == index) {
                return t;
            }
        }
        return Double.NaN;
    }

    public static boolean isAtIt(double t) {
        return t >= -BEFORE && t <= AFTER;
    }

    // ---- where ----

    private static boolean isOuter(int index, int count) {
        return count > ONE_RING && index % 2 == 1;
    }

    /** The way from the middle of what they stand round to this one. */
    public static Vec3 out(int index, int count, double time) {
        double angle = 2.0D * Math.PI * index / Math.max(1, count) + time * TURNS;
        return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
    }

    /** As it stands, stepping and feinting. */
    public static HostPose stand(Place place, int index, int count, double time) {
        Vec3 out = out(index, count, time);
        double phase = index * 2.39996D;
        double outer = isOuter(index, count) ? SECOND : 0.0D;
        double breath = Math.sin(time * 0.11D + phase);
        if (place.isHome()) {
            Vec3 at = place.feet().add(out.scale(RANK + outer + 0.08D * breath)).add(0.0D, 0.38D * place.height() + outer * 0.3D + 0.05D * breath, 0.0D);
            // Lying flat, so that from over it it is a sword and not a line.
            return of(at, out.add(0.0D, 0.16D + 0.05D * Math.sin(time * 0.07D + phase), 0.0D), UP.cross(out));
        }
        double feint = Math.pow(Math.max(0.0D, Math.sin(time * 0.06D + phase * 1.7D)), 14.0D);
        Vec3 at = place.feet().add(out.scale(place.half() + RING + outer + 0.2D * breath - 0.55D * feint))
                .add(0.0D, place.height() * 0.5D + outer * 0.7D + 0.12D * breath, 0.0D);
        Vec3 blade = switch (Math.floorMod(index, 3)) {
            // High, the middle guard, and low.
            case 0 -> out.scale(-0.45D + 0.4D * feint).add(0.0D, 0.9D - 0.9D * feint, 0.0D);
            case 1 -> out.scale(-1.0D).add(0.0D, 0.3D, 0.0D);
            default -> out.scale(-1.0D).add(0.0D, -0.35D + 0.4D * feint, 0.0D);
        };
        return of(at, blade, out.scale(-1.0D).add(0.0D, -0.6D, 0.0D));
    }

    /** On the way from one place to the next, so long after setting out. */
    public static HostPose between(Place from, Place to, double elapsed, int index, int count, double time) {
        HostPose there = stand(to, index, count, time);
        double u = smooth((elapsed - LATER * (index % 4)) / TRAVEL);
        if (from == null || u >= 1.0D) {
            return there;
        }
        HostPose here = stand(from, index, count, time);
        // Over, not through: they go in an arc.
        Vec3 at = here.at.lerp(there.at, u).add(0.0D, Math.sin(Math.PI * u) * Math.min(1.6D, 0.2D * here.at.distanceTo(there.at)), 0.0D);
        return of(at, turned(here.blade, there.blade, u), turned(here.edge, there.edge, u));
    }

    /** A cut, {@code t} ticks after it lands. */
    public static HostPose cut(HostPose stood, Place place, int index, int count, double time, double t) {
        if (!isAtIt(t)) {
            return stood;
        }
        Vec3 out = out(index, count, time);
        Vec3 side = UP.cross(out).scale(index % 2 == 0 ? 1.0D : -1.0D);
        Vec3 in = place.isHome() ? out : out.scale(-1.0D);
        double near = place.isHome() ? RANK + 0.6D : place.half() + 0.95D;
        Vec3 pivot = place.feet().add(out.scale(near)).add(0.0D, place.height() * (place.isHome() ? 0.5D : 0.62D), 0.0D);
        // Down, or from the side, as it happens to be.
        Vec3 from = switch (Math.floorMod(index, 3)) {
            case 0 -> UP.scale(0.95D).add(in.scale(-0.3D));
            case 1 -> side.scale(0.95D).add(0.0D, 0.35D, 0.0D).add(in.scale(-0.2D));
            default -> side.scale(0.7D).add(0.0D, 0.75D, 0.0D).add(in.scale(-0.2D));
        };
        Vec3 raised = from.normalize();
        Vec3 past = in.scale(0.35D).subtract(raised.scale(0.95D)).normalize();
        Vec3 back = pivot.add(in.scale(-0.55D)).add(raised.scale(0.3D));
        if (t < LIES) {
            double u = smooth((t + BEFORE) / (BEFORE + LIES));
            return of(stood.at.lerp(back, u), turned(stood.blade, raised, u), in);
        }
        if (t < 0.0D) {
            double u = 1.0D - t / LIES;
            return of(back.lerp(pivot, u * u), turned(raised, in, u * u), raised.scale(-1.0D));
        }
        if (t < THROUGH) {
            double u = t / THROUGH;
            return of(pivot, turned(in, past, u * (2.0D - u)), raised.scale(-1.0D));
        }
        double u = smooth((t - THROUGH - STAYS) / (AFTER - THROUGH - STAYS));
        return of(pivot.lerp(stood.at, u), turned(past, stood.blade, u), raised.scale(-1.0D).lerp(stood.edge, u));
    }

    /** One that goes to meet what comes from that way at the wielder, {@code t} ticks after, and is gone. */
    public static HostPose meet(Place home, Vec3 way, double t) {
        Vec3 flat = unit(new Vec3(way.x, 0.0D, way.z), new Vec3(0.0D, 0.0D, 1.0D));
        Vec3 side = UP.cross(flat);
        Vec3 at = home.chest().add(flat.scale(1.3D + 0.12D * Math.max(0.0D, t))).subtract(side.scale(0.5D)).add(0.0D, -0.25D, 0.0D);
        // Across the way of it, and knocked up by it.
        return of(at.add(0.0D, 0.05D * t * t, 0.0D), side.add(0.0D, 0.5D + 0.16D * t, 0.0D), flat);
    }

    private static HostPose of(Vec3 at, Vec3 blade, Vec3 edge) {
        Vec3 way = unit(blade, UP);
        Vec3 square = edge.subtract(way.scale(edge.dot(way)));
        return new HostPose(at, way, square.lengthSqr() < 1.0E-6D ? unit(way.cross(new Vec3(1.0D, 0.0D, 0.0D)), UP) : square.normalize());
    }

    private static Vec3 turned(Vec3 a, Vec3 b, double u) {
        Vec3 mixed = a.lerp(b, u);
        // Two that are opposite go by way of up.
        return mixed.lengthSqr() < 0.02D ? UP.add(mixed) : mixed;
    }

    private static Vec3 unit(Vec3 way, Vec3 otherwise) {
        return way.lengthSqr() < 1.0E-8D ? otherwise : way.normalize();
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
