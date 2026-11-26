package com.efkrdnz.magical.magic.kinesis.sound;

import com.efkrdnz.magical.magic.sound.Family;

/** What a hand of Sound does to make one. Sent by ordinal: add at the end. Pure. */
public enum SoundGesture {
    /** At its post, or on its way there. */
    NONE(0, 8),
    SNAP(2, 7),
    /** An open palm against the air. */
    SLAP(2, 7),
    /** Knuckles on it. */
    KNOCK(2, 7),
    /** A fingernail. */
    FLICK(2, 7),
    /** A string between two fingers. */
    PLUCK(2, 7),
    /** Both, drawn apart. */
    DRAW(6, 600),
    /** Both, a sound between them. */
    RING(0, 600),
    /** Both, together. */
    CLAP(2, 16);

    private static final SoundGesture[] VALUES = values();

    private final int lands;
    private final int total;

    SoundGesture(int lands, int total) {
        this.lands = lands;
        this.total = total;
    }

    /** Ticks until the sound leaves it. */
    public int lands() {
        return lands;
    }

    public int total() {
        return total;
    }

    /** Both hands at once. */
    public boolean both() {
        return this == DRAW || this == RING || this == CLAP;
    }

    /** How a hand plays a note of this family. */
    public static SoundGesture of(Family family) {
        return switch (family) {
            case KEYS -> SNAP;
            case DRUMS -> SLAP;
            case LOW -> KNOCK;
            case BELLS -> FLICK;
            case STRINGS -> PLUCK;
        };
    }

    public static SoundGesture byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
    }
}
