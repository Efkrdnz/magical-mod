package com.efkrdnz.magical.magic.kinesis.sound;

/**
 * The one note a kind of thing shatters at, and how near a hum is to it: two notes that are not the same beat against
 * each other, slower the nearer they are. Pure; {@code ResonanceTest} pins it.
 */
public final class Resonance {
    public static final int NOTES = 25;
    /** Where a hum begins. */
    public static final int START = 12;
    /** How much of it has to be gained for a thing to give. */
    public static final int GIVES = 20;
    private static final int NEAREST = 3;

    private Resonance() {}

    /** Always the same for the same kind, and never where the hum begins nor right beside it. */
    public static int noteOf(String kind) {
        int h = kind.hashCode() * 0x9E3779B9;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        int low = START - NEAREST + 1;
        int at = Math.floorMod(h, low + NOTES - START - NEAREST);
        return at < low ? at : at + 2 * NEAREST - 1;
    }

    /** What a tick at this note is worth: held on it, it gains; off it, it loses what it had. */
    public static int gain(int note, int wanted) {
        int off = Math.abs(note - wanted);
        return off == 0 ? 1 : off == 1 ? 0 : -2;
    }

    /** Ticks between two beats: long apart is near; on the note there are none, and it only swells. */
    public static int beat(int note, int wanted) {
        int off = Math.abs(note - wanted);
        return off == 0 ? 0 : Math.max(2, 14 - off);
    }

    public static int step(int note, int by) {
        return Math.max(0, Math.min(NOTES - 1, note + by));
    }
}
