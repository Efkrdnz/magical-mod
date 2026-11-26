package com.efkrdnz.magical.magic.kinesis.rend;

/** The domain of a wielder drawn in by the hands of Space, a block a notch. Pure; {@code SqueezeTest} pins it. */
public final class Squeeze {
    /** No smaller than the smallest there is. */
    public static final float SMALLEST = 5.0F;
    /** Its laws are never more than this many times as strong. */
    public static final float DENSEST = 2.0F;
    /** What a notch costs. */
    public static final int MANA = 2;
    /** How far outside its wielder the wall of a domain that does not follow them stops. */
    private static final double ROOM = 1.0D;

    private Squeeze() {}

    /**
     * Where the next notch leaves the wall.
     *
     * @param raised as large as it was raised, which it may go back to
     * @param stands how far from its middle its wielder stands; 0 for one that follows them
     */
    public static float next(float radius, float raised, int step, double stands) {
        double least = Math.min(radius, Math.max(SMALLEST, stands > 0.0D ? Math.ceil(stands + ROOM) : 0.0D));
        return (float) Math.max(least, Math.min(raised, radius + step));
    }

    /** How many times as hard what its laws pull and hurt does so. */
    public static float density(float radius, float raised) {
        return radius <= 0.0F ? 1.0F : Math.max(1.0F, Math.min(DENSEST, raised / radius));
    }
}
