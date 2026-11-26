package com.efkrdnz.magical.magic.kinesis;

/** The blows of the Brawl stance. Sent by ordinal: add at the end. Pure; {@code BrawlTest} pins it. */
public enum Strike {
    /** A hand that is not striking. */
    NONE(0, 0, 0.0D, 0, false),
    PUNCH(3, 10, 1.0D, 1, false),
    /** Lifts what it hits, for a grab to take. */
    UPPERCUT(4, 14, 1.5D, 2, false),
    /** An open hand across: everything before the wielder, knocked back. */
    SWEEP(5, 14, 1.2D, 2, false),
    /** A punch that carries the wielder along. */
    LUNGE(3, 14, 1.4D, 2, false),
    /** Both hands, overhead and down: a shock on the ground. */
    SLAM(9, 24, 2.2D, 3, true),
    /** Both hands, down with a falling wielder; it lands when they do, however far that is. */
    PLUNGE(600, 600, 0.0D, 3, true),
    /** A plunge that has landed, harder by the fall ({@link Brawl#crash}). */
    CRASH(0, 16, 1.6D, 0, true);

    private static final Strike[] VALUES = values();

    private final int lands;
    private final int total;
    private final double power;
    private final int price;
    private final boolean both;

    Strike(int lands, int total, double power, int price, boolean both) {
        this.lands = lands;
        this.total = total;
        this.power = power;
        this.price = price;
        this.both = both;
    }

    /** Ticks from the press to the blow. */
    public int lands() {
        return lands;
    }

    /** Ticks the hand is at it, before tuning. */
    public int total() {
        return total;
    }

    public double power() {
        return power;
    }

    /** In punches. */
    public int price() {
        return price;
    }

    public boolean both() {
        return both;
    }

    /** {@code share} is what tuning makes of the clock; a blow is never over before it has landed. */
    public int total(double share) {
        return (int) Math.max(lands + 3L, Math.round(total * Math.max(0.2D, share)));
    }

    public static Strike byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
    }
}
