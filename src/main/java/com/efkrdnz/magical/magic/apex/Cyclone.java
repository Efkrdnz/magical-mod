package com.efkrdnz.magical.magic.apex;

/**
 * The Cyclone's numbers, with no level in them, so the entity, the client that draws it and the
 * codex readout all read the same storm.
 *
 * <p>Tuning: Speed moves the forming time and the drawn rotation, Power (the damage points) moves the
 * damage and the gameplay radii and never the drawn funnel, Efficiency the mana. Feeding moves potency
 * and colour, never the size.
 *
 * <p>Geometry is relative to the foot: {@code h} is height above it, the funnel widens from
 * {@link #FOOT_R} to {@link #CROWN_R} up to the top of the world, and is drawn as stacked sections of
 * {@link #SEGMENT} blocks, each turning on its own, lower ones faster.
 */
public final class Cyclone {
    public static final int BASE_CHARGE = 140;
    public static final int LIFE = 400;
    public static final int DISPEL_TICKS = 10;
    public static final int DISPEL_COOLDOWN = 200;
    /** Ticks after the cast before a missing hold counts: the hold packet may land after the cast. */
    public static final int GRACE = 5;
    /** The foot follows the crosshair for this share of the charge, then locks. */
    public static final double FOLLOW_SHARE = 0.3D;
    /** The counter is offered in this last share of the charge, the touchdown. */
    public static final double COUNTER_SHARE = 0.15D;

    public static final double FOOT_R = 8.0D;
    public static final double CROWN_R = 32.0D;
    public static final double CURVE = 1.3D;
    public static final int SEGMENT = 6;
    public static final int TOP_MARGIN = 8;
    public static final int BELOW_FOOT = 8;
    public static final double SHEAR_R = 24.0D;
    public static final double PULL_R = 32.0D;
    /** The maw reaches this far past the funnel's own radius at a height. */
    public static final double MAW_MARGIN = 4.0D;
    public static final int MAW_RIM_DEPTH = 3;
    public static final int SHEAR_WEAR_DEPTH = 4;
    public static final double SHEAR_EDGE_EXPOSURE = 0.25D;
    public static final double DRIFT = 0.15D;
    public static final double STEER_RANGE = 96.0D;
    public static final double AIM_RANGE = 96.0D;
    /** Base angular speed of a section, radians a tick, at tempo 1. */
    public static final double W0 = 0.12D;
    public static final double SWAY = 3.0D;

    /** Bodies are lifted to this band above the foot and flung from it. */
    public static final double THROW_LOW = 32.0D;
    public static final double THROW_HIGH = 48.0D;
    public static final double FLING = 1.6D;

    public static final int TEARS_PER_TICK = 64;
    public static final int ORBIT_LAUNCHES_PER_TICK = 4;
    public static final int ORBIT_BUFFER = 128;
    public static final int LANDINGS_PER_TICK = 6;
    public static final int TORN_CAP = 16000;
    public static final int PLACED_CAP = 2000;
    /** Columns of the shear disc read in one tick. */
    public static final int COLUMNS_PER_TICK = 48;

    /** Shares of the damage stat each hit carries. */
    public static final double EYE_SHARE = 0.06D;
    public static final double SHEAR_SHARE = 0.025D;
    public static final double FLING_SHARE = 0.15D;
    public static final double ORBIT_SHARE = 0.03D;
    public static final double LANDING_SHARE = 0.05D;
    public static final int PULSE = 10;

    /** Lightning every this many ticks, by stacks 0..3. */
    private static final int[] LIGHTNING = {60, 40, 25, 15};

    public static final double DEBRIS_GRAVITY = 0.08D;
    public static final double LAND_MIN = 24.0D;
    public static final double LAND_MAX = 96.0D;

    private static final double GOLDEN = 2.399963229728653D;

    public static final CatastropheTimeline TIMELINE = new CatastropheTimeline(
            new CatastropheTimeline.Length("forming", BASE_CHARGE),
            new CatastropheTimeline.Length("formed", LIFE));

    private Cyclone() {}

    public static int chargeTicks(int speedPoints) {
        return (int) Math.round(BASE_CHARGE / ApexScale.tempo(speedPoints));
    }

    /** Radians a tick a section turns at; Speed only. */
    public static double spin(int speedPoints) {
        return W0 * ApexScale.tempo(speedPoints);
    }

    /** How far the gameplay radii reach against base, from the Power (damage) factor; never the drawn funnel. */
    public static double zoneScale(double powerFactor) {
        return ApexScale.radius(1.0D, powerFactor);
    }

    public static int top(int maxY) {
        return maxY - TOP_MARGIN;
    }

    /** The drawn funnel's radius {@code h} above the foot of a storm {@code height} tall. */
    public static double radiusAt(double h, double height) {
        double f = height <= 0.0D ? 0.0D : Math.max(0.0D, Math.min(1.0D, h / height));
        return FOOT_R + (CROWN_R - FOOT_R) * Math.pow(f, CURVE);
    }

    public static int segments(double height) {
        return Math.max(1, (int) Math.ceil(height / SEGMENT));
    }

    /** Section {@code i} of {@code n}: its own phase, turning faster near the foot. */
    public static double segmentAngle(int i, int n, double t, double spin) {
        double up = n <= 1 ? 0.0D : (double) i / n;
        return i * GOLDEN + spin * (1.4D - 0.8D * up) * t;
    }

    /** The section's sideways offset {x, z}, nothing at the foot and up to {@link #SWAY} at the crown. */
    public static double[] sway(int i, int n, double t) {
        double up = n <= 1 ? 0.0D : (double) i / n;
        double amp = SWAY * Math.pow(up, 1.5D);
        double a = t * 0.03D + i * 0.35D;
        return new double[] {amp * Math.cos(a), amp * Math.sin(a)};
    }

    public static int lightningEvery(int stacks) {
        return LIGHTNING[Math.max(0, Math.min(LIGHTNING.length - 1, stacks))];
    }

    /** True for a body high enough up the funnel to be thrown out of it. */
    public static boolean inThrowBand(double dy) {
        return dy >= THROW_LOW;
    }

    /**
     * The velocity a body at {@code dx, dy, dz} from the foot is drawn toward: in and round, and up
     * while it is in the eye below the throw band. Zero outside the pull. Lift is capped at the band.
     */
    public static double[] pull(double dx, double dy, double dz, double zoneScale) {
        double reach = PULL_R * zoneScale;
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > reach || r < 1.0E-3D || dy < -BELOW_FOOT) {
            return new double[] {0.0D, 0.0D, 0.0D};
        }
        double w = 1.0D - r / reach;
        double in = 0.15D + 0.35D * w;
        double round = 0.25D + 0.55D * w;
        double ux = dx / r;
        double uz = dz / r;
        double vy;
        if (r <= FOOT_R * zoneScale + MAW_MARGIN) {
            vy = dy < THROW_LOW ? 0.35D + 0.25D * w : dy > THROW_HIGH ? -0.1D : 0.05D;
        } else {
            vy = dy < THROW_LOW ? 0.08D * w : 0.0D;
        }
        return new double[] {-ux * in - uz * round, vy, -uz * in + ux * round};
    }

    /** Thrown out of the funnel: outward at {@link #FLING}, and up a little. */
    public static double[] fling(double dx, double dz) {
        double r = Math.sqrt(dx * dx + dz * dz);
        double ux = r < 1.0E-3D ? 1.0D : dx / r;
        double uz = r < 1.0E-3D ? 0.0D : dz / r;
        return new double[] {ux * FLING, 0.6D, uz * FLING};
    }

    // ------------------------------------------------------------------ debris

    /** A torn block in the storm: its state, the tick it was torn, a seed, and where on the wall it began. */
    public record Debris(int stateId, int birth, int seed, float r0, float h0) {}

    /** Where a piece lands, against the foot: the tick, and the point {x, z}. */
    public record Landing(int tick, double x, double z) {}

    private static double frac(int seed, int salt) {
        int h = seed * 0x9E3779B1 + salt * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    public static int climbTicks(Debris d) {
        return 40 + (int) (frac(d.seed(), 1) * 61.0D);
    }

    private static double climbRate(Debris d) {
        return 0.15D + 0.15D * frac(d.seed(), 2);
    }

    private static double orbitRadius(Debris d) {
        return d.r0() + 2.0D + 4.0D * frac(d.seed(), 3);
    }

    private static double startAngle(Debris d) {
        return frac(d.seed(), 4) * Math.PI * 2.0D;
    }

    private static double landDistance(Debris d) {
        return LAND_MIN + (LAND_MAX - LAND_MIN) * frac(d.seed(), 5);
    }

    private static double releaseHeight(Debris d) {
        return d.h0() + climbRate(d) * climbTicks(d);
    }

    private static double releaseAngle(Debris d, double spin) {
        return startAngle(d) + spin * 1.4D * climbTicks(d);
    }

    private static double launchUp(Debris d) {
        return 0.3D + 0.4D * frac(d.seed(), 6);
    }

    /** Ticks from release to the ground at the foot's height. */
    private static double fallTicks(Debris d) {
        double h = Math.max(0.0D, releaseHeight(d));
        double vy = launchUp(d);
        return (vy + Math.sqrt(vy * vy + 2.0D * DEBRIS_GRAVITY * h)) / DEBRIS_GRAVITY;
    }

    private static double outSpeed(Debris d) {
        double out = (Math.max(landDistance(d), orbitRadius(d) + 4.0D) - orbitRadius(d)) / Math.max(1.0D, fallTicks(d));
        return Math.max(0.05D, out);
    }

    /** The piece's position {x, y, z} against the foot at tick {@code t}: a helix up the wall, then an arc out. */
    public static double[] debrisPos(Debris d, double t, double spin) {
        double age = Math.max(0.0D, t - d.birth());
        int climb = climbTicks(d);
        double r = orbitRadius(d);
        if (age <= climb) {
            double a = startAngle(d) + spin * 1.4D * age;
            return new double[] {Math.cos(a) * r, d.h0() + climbRate(d) * age, Math.sin(a) * r};
        }
        double s = age - climb;
        double a = releaseAngle(d, spin);
        double out = r + outSpeed(d) * s;
        double y = releaseHeight(d) + launchUp(d) * s - 0.5D * DEBRIS_GRAVITY * s * s;
        return new double[] {Math.cos(a) * out, y, Math.sin(a) * out};
    }

    public static Landing landing(Debris d, double spin) {
        double fall = fallTicks(d);
        double a = releaseAngle(d, spin);
        double out = orbitRadius(d) + outSpeed(d) * fall;
        return new Landing(d.birth() + climbTicks(d) + (int) Math.ceil(fall), Math.cos(a) * out, Math.sin(a) * out);
    }
}
