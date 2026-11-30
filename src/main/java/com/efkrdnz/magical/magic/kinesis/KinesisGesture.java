package com.efkrdnz.magical.magic.kinesis;

/**
 * What a wielder can do with a hand that is up: the two buttons, down and up, and the two ways of the
 * scroll. What a button means is the {@link KinesisHold} they have chosen.
 */
public enum KinesisGesture {
    LEFT, RIGHT, NEARER, FARTHER, LEFT_UP, RIGHT_UP,
    /** Sneak and scroll with the hands out: the next or the last mode of their stance. */
    MODE_NEXT, MODE_PREV,
    /** The middle button with the hands out: Rend's chop, in its Crack mode. */
    CHOP;

    private static final KinesisGesture[] VALUES = values();

    /** Null for anything a client should not have sent. */
    public static KinesisGesture byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }
}
