package com.efkrdnz.magical.magic.kinesis.rend;

/**
 * Pushing what is held through an opening behind it, as both powers of the Rend Hold do it: a breath
 * back while it opens, a shove, and it is on the other side. The server moves what is held by this and a
 * client the hands. Pure; {@code RendPushTest} pins it.
 */
public final class RendPush {
    /** The tick the hands start to shove. */
    public static final int SHOVE = 6;
    /** The tick it has been shoved right through. */
    public static final int THROUGH = 11;
    /** And the one the hands are done. */
    public static final int DONE = 15;
    /** How long a client takes to see a body where the server has moved it: the hands are drawn, and the body taken, this much later. */
    public static final int LAG = 3;
    /** The tick it is taken. */
    public static final int SENT = THROUGH + LAG;
    public static final int OVER = DONE + LAG;
    /** Ticks it may be kept waiting before the opening: what is behind it is not there yet. */
    public static final int PATIENCE = 60;
    /** How far back, in blocks, the breath is. */
    public static final double BACK = 0.4D;
    private static final double SMALLEST = 1.3D;
    private static final double LARGEST = 9.0D;

    private RendPush() {}

    /** How far along the gaze what is held has been moved, {@code far} being right through. */
    public static double along(double t, double far) {
        if (t <= SHOVE) {
            return -BACK * smooth(t / SHOVE);
        }
        double u = Math.min(1.0D, (t - SHOVE) / (THROUGH - SHOVE));
        return -BACK + (far + BACK) * u * u;
    }

    /** How far on past the opening the hands follow through, 0 to 1 and back. */
    public static double follow(double t) {
        return t <= THROUGH ? 0.0D : Math.sin(Math.PI * Math.min(1.0D, (t - THROUGH) / (DONE - THROUGH)));
    }

    /** How wide an opening has to be for something this far across. */
    public static double width(double across) {
        return Math.max(SMALLEST, Math.min(LARGEST, across * 1.35D + 0.4D));
    }

    public static double height(double across) {
        return Math.max(SMALLEST * 1.5D, Math.min(LARGEST * 1.2D, across * 1.6D + 0.9D));
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
