package com.efkrdnz.magical.magic.kinesis.puppet;

/** What a hand with strings on it does. Sent by ordinal: add at the end. */
public enum PuppetAct {
    NONE(0),
    /** One finger throws. */
    FLICK(12),
    /** All five do. */
    FAN(16),
    /** A fistful is drawn in. */
    REEL(9),
    /** And one let out. */
    PAY_OUT(9),
    /** Every finger opens. */
    LET_GO(12),
    /** Something at the end of one gave. */
    SNAP(9),
    /** The hand turns palm down over what it works, and keeps it there. */
    WORK(10),
    /** A blow of what it works: the fingers jerk. */
    TUG(8),
    /** It is let go of, and hangs. */
    SLACKEN(14),
    /** Snatched up and flung down. */
    JERK(12),
    /** A web is drawn out between the fingers of both, and shoved. */
    CRADLE(14),
    /** Both are plunged into the ground and lifted to the sky, which is where they stay. */
    RAISE(60);

    private static final PuppetAct[] VALUES = values();

    private final int ticks;

    PuppetAct(int ticks) {
        this.ticks = ticks;
    }

    public int ticks() {
        return ticks;
    }

    public static PuppetAct byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
    }
}
