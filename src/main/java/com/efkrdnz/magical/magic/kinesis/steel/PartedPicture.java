package com.efkrdnz.magical.magic.kinesis.steel;

/**
 * How a picture that a {@link LongCut} went through is parted, in screen heights: how far its halves have slid past each
 * other and how far they are drawn apart. Pure; {@code LongCutTest} pins it.
 *
 * @param bright how much of the seam is steel
 * @param seen   how near the eye is to the plane
 */
public record PartedPicture(double slide, double gap, double bright, double seen) {
    /** Nearer than this the whole picture is parted, and farther than that none of it. */
    private static final double NEAR = 2.5D;
    private static final double FAR = 9.0D;
    private static final double SLIDES = 0.03D;
    private static final double SLIDES_MORE = 0.06D;
    private static final double OPENS = 0.005D;
    private static final double OPENS_MORE = 0.02D;
    private static final double OPENING = 2.0D;
    private static final double SHUTS = 9.0D;
    /** After it has shut it jars for so long. */
    private static final double JARS = 5.0D;
    private static final double STILLER = 0.25D;

    public static PartedPicture of(LongCut cut, double t, double across, boolean isStill) {
        double out = Math.max(0.0D, Math.min(1.0D, (Math.abs(across) - NEAR) / (FAR - NEAR)));
        double seen = 1.0D - out * out * (3.0D - 2.0D * out);
        double after = t - cut.lands();
        double open = open(after, t - cut.hangs(), isStill);
        if (seen <= 0.0D || open == 0.0D) {
            return new PartedPicture(0.0D, 0.0D, 0.0D, 0.0D);
        }
        double c = Math.sqrt(cut.charge());
        double slide = (SLIDES + SLIDES_MORE * c) * open * (isStill ? STILLER : 1.0D);
        double gap = (OPENS + OPENS_MORE * c) * Math.max(0.0D, open);
        double bright = after < 0.0D ? 1.0D : Math.max(0.0D, 1.0D - after / 3.0D);
        return new PartedPicture(slide, gap, bright, seen);
    }

    /** 1 when it is wide open, below 0 as it jars. */
    private static double open(double after, double fallen, boolean isStill) {
        if (after < 0.0D) {
            // The blade is in it.
            return fallen <= 0.0D ? 0.0D : 0.22D * fallen / LongCut.FALL;
        }
        if (after < OPENING) {
            double u = after / OPENING;
            return 0.22D + (1.12D - 0.22D) * u * (2.0D - u);
        }
        if (after < SHUTS) {
            double settled = 1.0D + 0.12D * Math.exp(-(after - OPENING) * 0.9D);
            return isStill ? settled : settled + 0.02D * Math.sin(after * 4.7D) + 0.012D * Math.sin(after * 11.3D);
        }
        if (after < LongCut.PARTED) {
            double u = (after - SHUTS) / (LongCut.PARTED - SHUTS);
            return 1.0D - u * u * u;
        }
        if (isStill || after >= LongCut.PARTED + JARS) {
            return 0.0D;
        }
        double u = (after - LongCut.PARTED) / JARS;
        return -0.2D * Math.sin(u * Math.PI * 2.0D) * (1.0D - u) * (1.0D - u);
    }
}
