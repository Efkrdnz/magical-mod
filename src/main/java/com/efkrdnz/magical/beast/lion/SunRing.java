package com.efkrdnz.magical.beast.lion;

/**
 * The Apex lion's Sun Roar: a ring of fire that closes on it with one gap, where the mane is
 * thinnest - the back of the neck, so the gap opens behind the lion. Pure, pinned by SunRingTest.
 * The gap is {@link #GAP_FULL} degrees wide with a full mane and {@link #GAP_PER_LEVEL} wider for
 * every level the mane was below full when it roared.
 */
public final class SunRing {
    private SunRing() {
    }

    public static final double START_RADIUS = 16.0;
    /** The ring stops this far from the lion's middle. */
    public static final double END_RADIUS = 1.5;
    public static final int CLOSE_TICKS = 80;
    /** How deep the burning band is; a body this far inside the front is crossed. */
    public static final double BAND = 1.2;
    public static final double GAP_FULL = 30.0;
    public static final double GAP_PER_LEVEL = 15.0;

    /** The ring's radius {@code ticks} after it rose, closing at an even pace. */
    public static double radius(double ticks) {
        double f = Math.max(0.0, Math.min(1.0, ticks / CLOSE_TICKS));
        return START_RADIUS + (END_RADIUS - START_RADIUS) * f;
    }

    /** The whole gap, in degrees, for the mane level it was cast at. */
    public static double gap(int maneLevel) {
        int below = Math.max(0, 3 - Math.max(0, Math.min(3, maneLevel)));
        return GAP_FULL + GAP_PER_LEVEL * below;
    }

    /**
     * Whether a point at {@code bearing} degrees (yaw, Minecraft's: 0 is +Z, clockwise from above) is
     * in the gap that opens toward {@code gapYaw}.
     */
    public static boolean inGap(double bearing, double gapYaw, int maneLevel) {
        double d = (bearing - gapYaw) % 360.0;
        if (d > 180.0) {
            d -= 360.0;
        } else if (d < -180.0) {
            d += 360.0;
        }
        return Math.abs(d) <= gap(maneLevel) * 0.5;
    }

    /** The yaw of the bearing from the centre to a point, in Minecraft's convention. */
    public static double bearing(double dx, double dz) {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** The gap opens behind a lion facing {@code lionYaw}. */
    public static double gapYaw(double lionYaw) {
        return lionYaw + 180.0;
    }
}
