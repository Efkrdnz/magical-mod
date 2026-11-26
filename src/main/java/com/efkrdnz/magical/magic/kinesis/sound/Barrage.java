package com.efkrdnz.magical.magic.kinesis.sound;

/**
 * Snaps by one hand and then the other: each in time is a step higher and a little stronger, and the eighth is the
 * accent. Pure and immutable; {@code BarrageTest} pins it.
 *
 * @param count how many have gone before this one
 * @param side  whose hand the last was
 */
public record Barrage(int count, int side, long at) {
    public static final Barrage NONE = new Barrage(0, 0, Long.MIN_VALUE / 2);
    /** Later than this is out of time. */
    public static final int IN_TIME = 10;
    private static final int LENGTH = 8;
    private static final float STEP = 0.08F;
    private static final float ACCENT = 2.5F;
    private static final double ACCENT_REACH = 1.6D;
    /** Semitones over the lowest: a major pentatonic, so any two of them sound well together. */
    private static final int[] SCALE = {0, 2, 4, 7, 9, 12, 14, 19};

    /** The next snap, by this hand. */
    public Barrage snap(int hand, long now) {
        boolean isNext = side != 0 && hand != side && now - at <= IN_TIME;
        return new Barrage(isNext ? (count + 1) % LENGTH : 0, hand, now);
    }

    public boolean isAccent() {
        return count == LENGTH - 1;
    }

    public float share() {
        return isAccent() ? ACCENT : 1.0F + STEP * count;
    }

    public double reach() {
        return isAccent() ? ACCENT_REACH : 1.0D;
    }

    /** What the sound of it is played at. */
    public float pitch() {
        return (float) Math.pow(2.0D, (SCALE[count] - 7) / 12.0D);
    }

    /** The same as a note of the riff, for how fine its figure is. */
    public int note() {
        return 5 + SCALE[count];
    }
}
