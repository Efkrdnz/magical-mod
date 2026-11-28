package com.efkrdnz.magical.beast.lion;

/**
 * The geometry of the Ashmane Lion's two beams, shared by the server (where a ray's tip is and what
 * it touches) and the client (how the beam bends as it is drawn). Pure, pinned by SolarBeamsTest.
 *
 * <p><b>The Sun Lance</b> is one straight beam out of the mouth: it charges with the aim on the
 * quarry, the aim freezes {@link AshmaneRules#LANCE_LOCK} ticks before it fires, and while it burns
 * it drags toward the quarry at no more than the rank's sweep rate - so a quarry that moves sideways
 * outruns it, and one that stands still is burned through.
 *
 * <p><b>Corona Rays</b> are several thin beams whose tips hunt round the quarry on zig-zag paths -
 * an orbit that shrinks, swung in and out and back and forth by triangle waves - while the beams
 * themselves writhe in zig-zags that straighten as they charge. For the last
 * {@link AshmaneRules#RAYS_LOCK} ticks the point they hunt round is fixed and every tip runs in to
 * it; when they meet, it blows up. Standing still is death; leaving the point once it is fixed is
 * the answer.
 */
public final class SolarBeams {
    private SolarBeams() {
    }

    /** How far in a ray's tip swings out and in over its orbit, as a share of the radius. */
    public static final double RADIAL_ZIG = 0.25;
    /** How far a ray's tip swings back and forth round its orbit, in radians. */
    public static final double ANGULAR_ZIG = 0.6;
    /** Ticks for one zig and back. */
    public static final double ZIG_PERIOD = 9.0;
    /** Radians a tick a ray's tip runs round its orbit (every other ray the other way). */
    public static final double SPIN = 0.07;
    /** The orbit is this share of its first radius when the point is fixed. */
    public static final double ORBIT_LEFT = 0.35;
    /** The widest a ray bends off its chord, in blocks, while it has not charged at all. */
    public static final double RAY_BEND = 0.9;
    /** A fully charged ray is this share of its widest bend: nearly straight, ready. */
    public static final double RAY_BEND_CHARGED = 0.15;
    /** A lance's heat shimmer, in blocks. */
    public static final double LANCE_BEND = 0.06;
    /** How fast a ray's zig-zag crawls along it, in bends a tick. */
    public static final double CRAWL = 0.09;

    /** A triangle wave of period 1 in [-1, 1]: 1 at whole numbers, -1 half way between. Sharp corners: a zig-zag. */
    public static double tri(double x) {
        double f = x - Math.floor(x);
        return 4.0 * Math.abs(f - 0.5) - 1.0;
    }

    /** Eases 0..1 in and out. */
    public static double ease(double u) {
        double c = Math.max(0.0, Math.min(1.0, u));
        return c * c * (3.0 - 2.0 * c);
    }

    /**
     * Where ray {@code i} of {@code count} has its tip, as an (x, z) offset from the point it hunts
     * round, {@code t} ticks after it was loosed. It hunts for {@code hunt - lock} ticks on a
     * shrinking zig-zag orbit of first radius {@code orbit}, then runs in over {@code lock} ticks and
     * is on the point at {@code hunt} and after.
     */
    public static double[] tipOffset(int i, int count, double t, int hunt, int lock, double orbit) {
        int free = Math.max(1, hunt - lock);
        if (t >= hunt) {
            return new double[]{0.0, 0.0};
        }
        if (t > free) {
            double[] at = huntOffset(i, count, free, free, orbit);
            double keep = 1.0 - ease((t - free) / Math.max(1, lock));
            return new double[]{at[0] * keep, at[1] * keep};
        }
        return huntOffset(i, count, t, free, orbit);
    }

    private static double[] huntOffset(int i, int count, double t, int free, double orbit) {
        int n = Math.max(1, count);
        double h = Math.max(0.0, Math.min(1.0, t / free));
        double phase = (double) i / n;
        double radius = orbit * (1.0 - (1.0 - ORBIT_LEFT) * h) * (1.0 + RADIAL_ZIG * tri(t / ZIG_PERIOD + phase * 0.73));
        double spin = (i % 2 == 0 ? 1.0 : -1.0) * SPIN * t;
        double angle = 2.0 * Math.PI * phase + spin + ANGULAR_ZIG * tri(t / (ZIG_PERIOD * 1.3) + phase);
        return new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius};
    }

    /** The bend a ray has at {@code charge} (0 just loosed .. 1 ready to blow). */
    public static double rayBend(double charge) {
        double c = Math.max(0.0, Math.min(1.0, charge));
        return RAY_BEND * (1.0 - (1.0 - RAY_BEND_CHARGED) * c);
    }

    /**
     * How far bend point {@code k} of a beam cut into {@code segments} sits off its chord, along the
     * chord's two sides: (side, up). The ends never move; the middle the most; neighbours lean
     * opposite ways - a zig-zag - and the pattern crawls along the beam with time.
     */
    public static double[] bend(int k, int segments, long seed, double t, double amplitude) {
        if (k <= 0 || k >= segments || segments < 2) {
            return new double[]{0.0, 0.0};
        }
        double envelope = Math.sin(Math.PI * k / segments);
        double jitter = 0.65 + 0.35 * Math.abs(hash(seed, k));
        // Always alternating, so it is a zig-zag at every instant; how deep each jag is crawls along it.
        double sign = (k % 2 == 0) ? -1.0 : 1.0;
        double depth = 0.55 + 0.45 * tri(k * 0.31 - t * CRAWL + hash(seed, 0));
        double side = sign * depth * envelope * jitter * amplitude;
        double up = Math.sin(2.0 * Math.PI * (k / (double) segments * 1.5 - t * 0.04) + hash(seed, 1) * Math.PI)
                * envelope * amplitude * 0.35;
        return new double[]{side, up};
    }

    /** How many bends a beam of {@code length} blocks is drawn and judged in. */
    public static int segments(double length) {
        return Math.max(2, Math.min(24, (int) Math.ceil(length / 1.1)));
    }

    /** A hash of (seed, i) in [-1, 1]. */
    public static double hash(long seed, int i) {
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return ((h >>> 11) / (double) (1L << 53)) * 2.0 - 1.0;
    }

    /**
     * Turns unit vector {@code from} toward unit vector {@code to} by at most {@code maxRadians}, as
     * (x, y, z). Used for the lance's drag: it follows its quarry, but no faster than this.
     */
    public static double[] turn(double[] from, double[] to, double maxRadians) {
        double dot = from[0] * to[0] + from[1] * to[1] + from[2] * to[2];
        dot = Math.max(-1.0, Math.min(1.0, dot));
        double angle = Math.acos(dot);
        if (angle <= maxRadians || angle < 1.0E-9) {
            return to.clone();
        }
        double px = to[0] - from[0] * dot;
        double py = to[1] - from[1] * dot;
        double pz = to[2] - from[2] * dot;
        double pl = Math.sqrt(px * px + py * py + pz * pz);
        if (pl < 1.0E-9) {
            // Straight behind: any way round will do; turn about the vertical.
            px = -from[2];
            py = 0.0;
            pz = from[0];
            pl = Math.sqrt(px * px + pz * pz);
            if (pl < 1.0E-9) {
                return from.clone();
            }
        }
        double c = Math.cos(maxRadians);
        double s = Math.sin(maxRadians);
        return new double[]{from[0] * c + px / pl * s, from[1] * c + py / pl * s, from[2] * c + pz / pl * s};
    }
}
