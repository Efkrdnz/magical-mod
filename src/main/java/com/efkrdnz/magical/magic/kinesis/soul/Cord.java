package com.efkrdnz.magical.magic.kinesis.soul;

/**
 * What ties a soul to the body it was pulled out of: slack at first, then strained, then snapped. Pure;
 * {@code CordTest} pins it.
 */
public final class Cord {
    /** It costs nothing up to here. */
    public static final double SLACK = 16.0D;
    /** And this is all there is of it. */
    public static final double LENGTH = 32.0D;
    /** How often a strained cord hurts, in ticks. */
    public static final int BITES = 10;
    private static final double PER_BLOCK = 0.08D;

    private Cord() {}

    /** 0 slack, 1 about to snap. */
    public static double strain(double apart) {
        return Math.max(0.0D, Math.min(1.0D, (apart - SLACK) / (LENGTH - SLACK)));
    }

    public static boolean snaps(double apart) {
        return apart >= LENGTH;
    }

    /** What one bite of it does, of the damage of the skill. */
    public static double pain(double apart) {
        return apart <= SLACK ? 0.0D : (Math.min(apart, LENGTH) - SLACK) * PER_BLOCK;
    }

    /**
     * How far a part of the soul has been drawn back to its body: the lower, the farther, and more of it
     * the more the cord is strained.
     *
     * @param height 0 at its feet, 1 at its crown
     */
    public static double drawn(double height, double strain) {
        double low = 1.0D - Math.max(0.0D, Math.min(1.0D, height));
        double bend = 3.0D - 1.8D * Math.max(0.0D, Math.min(1.0D, strain));
        return Math.pow(low, bend) * (0.35D + 0.4D * strain);
    }
}
