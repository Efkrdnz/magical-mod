package com.efkrdnz.magical.beast.owl;

/**
 * How cold one body is under one owl's gaze, 0 (warm) to 1 (frozen). Pure, pinned by ChillTest.
 * Watched and still, it climbs at the owl's rate up to its cap; moving thaws it fast; out of sight
 * and still it fades slowly. {@link #still} also counts how long the body has stood still, which is
 * what Dead Stillness asks.
 */
public final class Chill {
    /** Moving drains a full chill in a second. */
    public static final double THAW_RATE = 1.0 / 20.0;
    /** Out of the gaze and still, it fades over five seconds. */
    public static final double FADE_RATE = 1.0 / 100.0;
    /** A body that moved less than this, in blocks, since last tick stood still. */
    public static final double STILL = 0.012;

    private double value;
    private int stillTicks;

    public double value() {
        return value;
    }

    public void set(double v) {
        value = Math.max(0.0, Math.min(1.0, v));
    }

    public int stillTicks() {
        return stillTicks;
    }

    public boolean frozen() {
        return value >= 1.0;
    }

    /** Whether a step of this length is standing still. */
    public static boolean isStill(double moved) {
        return moved < STILL;
    }

    /**
     * One tick: how far the body moved, whether the gaze is on it, how fast this owl chills and how far
     * it may go. Returns the new value.
     */
    public double tick(double moved, boolean watched, double rate, double cap) {
        boolean still = isStill(moved);
        stillTicks = still ? stillTicks + 1 : 0;
        if (!still) {
            value = Math.max(0.0, value - THAW_RATE);
        } else if (watched) {
            if (value < cap) {
                value = Math.min(cap, value + rate);
            }
        } else {
            value = Math.max(0.0, value - FADE_RATE);
        }
        return value;
    }

    /** A hit of cold from outside the gaze (a quill, a screech): straight onto the gauge, up to the cap. */
    public void add(double amount, double cap) {
        if (value < cap) {
            value = Math.min(cap, value + Math.max(0.0, amount));
        }
    }
}
