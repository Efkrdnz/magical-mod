package com.efkrdnz.magical.magic.kinesis.steel;

/**
 * A hand that draws a sword out of a creature: down into it, the grip, a pull that will not give, and out. Pure;
 * {@code PinPoseTest} pins it.
 *
 * @param out    how far the grip is out of it, in blades: 0 at its skin, below 0 inside
 * @param closed how far the hand is shut on it
 */
public record PullPoint(double out, double closed) {
    /** The tick the hand is in, has the grip, and the sword is free, as {@code SteelPowers} has it. */
    public static final double IN = 3.0D;
    public static final double HAS = 6.0D;
    public static final double FREE = 15.0D;
    public static final double CLEAR = 18.0D;
    public static final double HOME = 24.0D;
    private static final double ABOVE = 0.9D;
    private static final double DEEP = -0.12D;
    /** As far as it comes before it gives. */
    private static final double STRAINED = 0.34D;
    private static final double WHOLLY = 1.15D;

    public static PullPoint of(double t) {
        if (t < IN) {
            double u = Math.max(0.0D, t / IN);
            return new PullPoint(ABOVE + (DEEP - ABOVE) * u * u, 0.0D);
        }
        if (t < HAS) {
            return new PullPoint(DEEP, (t - IN) / (HAS - IN));
        }
        if (t < FREE) {
            double u = (t - HAS) / (FREE - HAS);
            // In jerks, each a little further than the last.
            double jerks = u + 0.06D * Math.sin(u * Math.PI * 6.0D);
            return new PullPoint(DEEP + (STRAINED - DEEP) * jerks, 1.0D);
        }
        double u = Math.min(1.0D, (t - FREE) / (CLEAR - FREE));
        return new PullPoint(STRAINED + (WHOLLY - STRAINED) * u * (2.0D - u), 1.0D);
    }

    /** How hard it is pulled at. */
    public static double strain(double t) {
        return t < HAS || t >= FREE ? 0.0D : 0.3D + 0.7D * (t - HAS) / (FREE - HAS);
    }

    /** 0 until it is clear of it, 1 when it is over the shoulder. */
    public static double over(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, (t - CLEAR) / (HOME - CLEAR)));
        return u * u * (3.0D - 2.0D * u);
    }
}
