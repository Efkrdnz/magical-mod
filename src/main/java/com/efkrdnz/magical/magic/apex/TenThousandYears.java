package com.efkrdnz.magical.magic.apex;

/**
 * Ten Thousand Years as arithmetic: waves of age leaving the centre one after another and running
 * out to the rim slower than a sprint, each taking one step of age off the ground it crosses and a
 * slice of life off the bodies it catches. Pure; the entity, the renderer and the codex readout read
 * the same numbers.
 *
 * <p>The ground ages densely at the heart and thinly at the rim ({@link #density}), which is both
 * the look (a ruin at the middle, a scatter of dust at the edge) and the budget: four waves over a
 * radius-100 disc stay under the edit cap.
 */
public final class TenThousandYears {
    /** The ticks before the first wave leaves the centre. */
    public static final int GATHER = 40;
    public static final int WAVES = 4;
    /** Ticks between launches at tempo 1, and how far a front runs a tick (4 m/s: under a sprint). */
    public static final int WAVE_GAP = 100;
    public static final double WAVE_SPEED = 0.2D;
    /** The fastest any tempo makes a front: 5.2 m/s, still under a sprint, so a wave can always be outrun. */
    public static final double SPEED_CAP = 0.26D;
    /** The ticks after the last wave reaches the rim. */
    public static final int SETTLE = 40;

    public static final double RADIUS_BASE = 100.0D;
    public static final double RANGE = 64.0D;
    /** The terrain one cast may write at R 100; columns read and steps taken a tick. */
    public static final int EDIT_CAP = 20000;
    public static final int COLUMN_VISITS = 480;
    public static final int STEP_CAP = 2400;
    public static final int COUNTER_FROM = 28;
    public static final int COUNTER_UNTIL = GATHER;

    /** The density of aging: CORE inside HEART of the radius, then a cubic fall to RIM. */
    public static final double CORE = 0.95D;
    public static final double HEART = 0.12D;
    public static final double FALL = 3.0D;
    public static final double RIM = 0.04D;

    /** A wave's slice of max health, and how many a body can lose. */
    public static final double SLICE = 0.15D;
    public static final int MAX_SLICES = 4;
    /** A wave's hit as a share of the damage stat, and what is left of it at the rim. */
    public static final double WAVE_SHARE = 0.04D;
    public static final double HIT_RIM = 0.4D;
    /** A front catches a body within this many blocks past it, so a cached victim list cannot skip one. */
    public static final double CATCH = 2.0D;
    /** The height band a wave reaches below and above the centre. */
    public static final int BAND_BELOW = 32;
    public static final int BAND_ABOVE = 48;

    /** For game tests only: a radius above zero replaces the tuned one. */
    public static double testRadius;
    /** For game tests only: a density above zero replaces the curve, without the noise. */
    public static double testDensity;

    private TenThousandYears() {}

    /** One cast's clock: launch gap, front speed, a wave's travel, when the last wave lands, the end. */
    public record Times(double tempo, double radius, int gap, double speed, int travel, int agesEnd, int total) {
        public int launch(int k) {
            return GATHER + k * gap;
        }

        /** How far wave k has run at a tick: -1 before it leaves, never past the rim. */
        public double front(int k, double tick) {
            double since = tick - launch(k);
            return since < 0.0D ? -1.0D : Math.min(radius, since * speed);
        }

        public CatastropheTimeline timeline() {
            return new CatastropheTimeline(
                    new CatastropheTimeline.Length("gathering", GATHER),
                    new CatastropheTimeline.Length("ages", agesEnd - GATHER),
                    new CatastropheTimeline.Length("settling", total - agesEnd));
        }
    }

    public static Times times(double tempo, double radius) {
        double t = Math.max(0.01D, tempo);
        int gap = Math.max(1, (int) Math.round(WAVE_GAP / t));
        double speed = Math.min(SPEED_CAP, WAVE_SPEED * t);
        int travel = Math.max(1, (int) Math.ceil(radius / speed - 1.0E-9D));
        int agesEnd = GATHER + (WAVES - 1) * gap + travel;
        return new Times(t, radius, gap, speed, travel, agesEnd, agesEnd + SETTLE);
    }

    /** The share of columns a wave ages at a fraction s of the radius. */
    public static double density(double s) {
        if (s <= HEART) {
            return CORE;
        }
        double fall = Math.max(0.0D, (1.0D - s) / (1.0D - HEART));
        return Math.max(RIM, CORE * Math.pow(fall, FALL));
    }

    /** Whether wave {@code wave} ages the column at (dx, dz): the curve broken into tongues and islands. */
    public static boolean ages(int dx, int dz, int wave, double radius, long seed) {
        double roll = ApexNoise.roll(dx, wave, dz, seed);
        if (testDensity > 0.0D) {
            return roll < testDensity;
        }
        double s = radius <= 0.0D ? 0.0D : Math.sqrt((double) dx * dx + (double) dz * dz) / radius;
        return roll < ApexNoise.patchy(density(s), dx, dz, seed);
    }

    /** Whether a front has just passed a body at that horizontal distance. */
    public static boolean caught(double front, double distance) {
        return front >= distance && front - distance <= CATCH;
    }

    /** A wave's hit on a body at a fraction s of the radius. */
    public static double waveHit(double damage, double s) {
        double edge = Math.max(0.0D, Math.min(1.0D, s));
        return damage * WAVE_SHARE * (HIT_RIM + (1.0D - HIT_RIM) * (1.0D - edge));
    }

    public static double castRadius(double sizeFactor) {
        return testRadius > 0.0D ? testRadius : ApexScale.radius(RADIUS_BASE, sizeFactor);
    }

    /**
     * The cast's edit cap, scaled with the disc's area. Under {@link #testDensity} every column may age
     * on every wave, far denser than the curve the cap is sized for, so the cap is lifted to what that
     * density can spend - or a shrunk test disc runs out after its first wave.
     */
    public static int editCap(double radius) {
        int scaled = ApexScale.editCap(EDIT_CAP, radius, RADIUS_BASE);
        if (testDensity > 0.0D) {
            double disc = Math.PI * (radius + 1.0D) * (radius + 1.0D);
            return Math.max(scaled, (int) Math.ceil(disc * WAVES * testDensity));
        }
        return scaled;
    }
}
