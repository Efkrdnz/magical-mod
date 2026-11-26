package com.efkrdnz.magical.tower.floor.firmament;

import static com.efkrdnz.magical.tower.floor.firmament.Noise.smooth;

/**
 * How torn the world is. Breakage is 0 on the intact plateau around the arrival and rises to 1 out
 * in the shard fields, kilometres away, along a warped ring so no bearing is the same. The Great
 * Rift is the deepest wound: an open chasm about 2.2 km long, pointing back at the arrival, where
 * the land falls clean away to the sea. On the sea in its middle lies the Heart, a dark dome with a
 * lid of light, like an eye that is closed.
 */
public final class Tear {
    public static final double RIFT_BEARING = Math.toRadians(38.0);
    public static final double RIFT_DISTANCE = 4600.0;
    /** The rift's half length (along the bearing) and half width. */
    public static final double RIFT_LONG = 1100.0;
    public static final double RIFT_SHORT = 420.0;
    /** Breakage begins here and is full by {@link #TORN_RADIUS}. */
    public static final double INTACT_RADIUS = 300.0;
    public static final double TORN_RADIUS = 3000.0;
    /** Within this radius of the arrival nothing cracks. */
    public static final double CALM_RADIUS = 220.0;

    private static final double HEART_LONG = 300.0;
    private static final double HEART_SHORT = 120.0;
    private static final double HEART_HEIGHT = 105.0;
    private static final long SALT_RING = 11;
    private static final long SALT_RIFT = 12;
    private static final long SALT_HEART = 13;
    private static final long SALT_CALM = 14;

    public final double riftX;
    public final double riftZ;
    private final double ux;
    private final double uz;
    private final Noise noise;

    public Tear(Noise noise) {
        this.noise = noise;
        this.ux = Math.cos(RIFT_BEARING);
        this.uz = Math.sin(RIFT_BEARING);
        this.riftX = ux * RIFT_DISTANCE;
        this.riftZ = uz * RIFT_DISTANCE;
    }

    /** 0 (intact) to 1 (shattered). */
    public double breakage(double x, double z) {
        double r = Math.sqrt(x * x + z * z);
        if (r < CALM_RADIUS) {
            return 0.0;
        }
        double warped = r + 380.0 * noise.fbm(x / 1100.0, z / 1100.0, 2, SALT_RING);
        double radial = smooth(INTACT_RADIUS, TORN_RADIUS, warped);
        // Out past the torn radius the world is not all one ruin: broad reaches settle back to
        // drifting continents, and between them lie the shattered fields.
        double settle = smooth(-0.15, 0.55, noise.fbm(x / 2600.0, z / 2600.0, 2, SALT_CALM));
        radial *= 1.0 - 0.45 * settle * smooth(0.6, 1.0, radial);
        double rift = 1.0 - smooth(1.0, 2.4, riftDistance(x, z));
        return Math.max(radial, rift);
    }

    /** The rift's own distance: under 1 inside its open chasm, 1 on its lip, growing outward. */
    public double riftDistance(double x, double z) {
        double u = along(x, z);
        double v = across(x, z);
        double d = Math.sqrt(u * u / (RIFT_LONG * RIFT_LONG) + v * v / (RIFT_SHORT * RIFT_SHORT));
        return d + 0.14 * noise.fbm(x / 240.0, z / 240.0, 3, SALT_RIFT);
    }

    /** How far a point lies along the rift's long axis from its middle. */
    public double along(double x, double z) {
        return (x - riftX) * ux + (z - riftZ) * uz;
    }

    /** How far a point lies across the rift's long axis from its middle. */
    public double across(double x, double z) {
        return -(x - riftX) * uz + (z - riftZ) * ux;
    }

    /** The rift's long axis as a unit vector, pointing away from the arrival. */
    public double axisX() {
        return ux;
    }

    public double axisZ() {
        return uz;
    }

    /** Writes the Heart into its column, if the column crosses it. */
    public boolean heart(int x, int z, Column out) {
        double u = along(x, z);
        double v = across(x, z);
        double q = u * u / (HEART_LONG * HEART_LONG) + v * v / (HEART_SHORT * HEART_SHORT);
        if (q >= 1.0) {
            return false;
        }
        double bumps = 5.0 * noise.fbm(x / 26.0, z / 26.0, 2, SALT_HEART);
        int top = (int) Math.round(Firmament.SEA_BOTTOM + HEART_HEIGHT * Math.sqrt(1.0 - q) + bumps * (1.0 - q));
        double slitHalf = 2.0 + 5.0 * (1.0 - Math.abs(u) / HEART_LONG);
        boolean slit = Math.abs(v) < slitHalf && q < 0.82;
        boolean vein = noise.ridged(u / 38.0, v / 38.0, SALT_HEART + 1) > 0.94;
        for (int y = Firmament.SEA_BOTTOM; y <= top; y++) {
            int depth = top - y;
            Mat mat;
            if (slit && depth < 4) {
                mat = Mat.RIFT_LIGHT;
            } else if (depth < 2) {
                mat = vein ? Mat.VEINED_DEEPSLATE : Mat.BLACKSTONE;
            } else {
                mat = Mat.DEEPSLATE;
            }
            out.set(y, mat);
        }
        return true;
    }
}
