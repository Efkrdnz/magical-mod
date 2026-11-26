package com.efkrdnz.magical.magic.kinesis;

/**
 * What a wielder can do with a hand that is up: the two buttons, down and up, and the two ways of the
 * scroll. What a button means is the {@link KinesisHold} they have chosen.
 */
public enum KinesisGesture {
    LEFT, RIGHT, NEARER, FARTHER, LEFT_UP, RIGHT_UP;

    private static final KinesisGesture[] VALUES = values();

    /** Null for anything a client should not have sent. */
    public static KinesisGesture byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }
}
