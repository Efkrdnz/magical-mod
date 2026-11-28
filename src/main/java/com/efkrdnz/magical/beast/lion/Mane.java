package com.efkrdnz.magical.beast.lion;

/**
 * The Ashmane Lion's mane: its fire and its gauge. Pure, pinned by ManeTest. A value from 0 to
 * {@link #MAX}, drawn as {@link #level} 0..3 (a collar a quarter). Burning a body feeds it, from the
 * Elder so does standing on burning ground, from the Ancient a fire spell; it grows back on its own,
 * slowly, while dry. A roar spends {@link #ROAR_COST}, the Sun Roar all of it, and getting wet halves
 * it once. A spent mane (level 0) cannot roar and resists nothing: that is the opening, and so is
 * the moment after a roar ({@link #ROAR_LOCK}).
 */
public final class Mane {
    public static final double MAX = 12.0;
    public static final double PER_LEVEL = 4.0;
    public static final double ROAR_COST = 4.0;
    public static final double BURN_GAIN = 1.0;
    public static final double GROUND_GAIN = 1.0;
    public static final double ANSWER_GAIN = 3.0;
    /** One point grows back every this many ticks while dry. */
    public static final int REGROW_TICKS = 60;
    /** After a roar it cannot roar again for this long. */
    public static final int ROAR_LOCK = 60;

    private double value;
    private long lastRoar = Long.MIN_VALUE / 2;
    private int regrowClock;
    private boolean wet;

    public Mane(double value) {
        this.value = clamp(value);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(MAX, v));
    }

    public double value() {
        return value;
    }

    public void set(double v) {
        value = clamp(v);
    }

    /** The collars shown: 0 (bare ruff) to 3 (full mane). */
    public static int level(double value) {
        return (int) Math.min(3, Math.floor(clamp(value) / PER_LEVEL));
    }

    public int level() {
        return level(value);
    }

    public boolean spent() {
        return level() == 0;
    }

    /** What the mane does to a hit of fire: half when bare, a quarter over when full. */
    public static double fireScale(double value) {
        return 0.5 + 0.75 * clamp(value) / MAX;
    }

    public void feed(double amount) {
        value = clamp(value + Math.max(0.0, amount));
    }

    /** Whether it can roar now: not spent, and not just after a roar. */
    public boolean canRoar(long now) {
        return value >= ROAR_COST && now - lastRoar >= ROAR_LOCK;
    }

    /** A roar: spends {@link #ROAR_COST}, or nothing and false if it cannot. */
    public boolean roar(long now) {
        if (!canRoar(now)) {
            return false;
        }
        value = clamp(value - ROAR_COST);
        lastRoar = now;
        return true;
    }

    /** Spends {@code amount} if it has it (the Blaze Rush); nothing and false if it does not. */
    public boolean spend(double amount) {
        if (value < amount) {
            return false;
        }
        value = clamp(value - amount);
        regrowClock = 0;
        return true;
    }

    /** The Sun Roar: spends everything, returns what it spent; the level it was at sets the gap. */
    public double spendAll(long now) {
        double out = value;
        value = 0.0;
        lastRoar = now;
        regrowClock = 0;
        return out;
    }

    /**
     * Wet or dry, each tick. Turning wet halves the mane once and returns true (it was doused); while
     * wet it does not grow back.
     */
    public boolean wet(boolean isWet) {
        boolean doused = isWet && !wet;
        wet = isWet;
        if (doused) {
            value = clamp(value * 0.5);
            regrowClock = 0;
        }
        return doused;
    }

    /** A splash of water: halves it now, whether or not the lion stays wet. */
    public void douse() {
        value = clamp(value * 0.5);
        regrowClock = 0;
    }

    /** A tick of time: a dry mane grows a point back every {@link #REGROW_TICKS}. */
    public void tick() {
        if (wet || value >= MAX) {
            regrowClock = 0;
            return;
        }
        if (++regrowClock >= REGROW_TICKS) {
            regrowClock = 0;
            value = clamp(value + 1.0);
        }
    }
}
