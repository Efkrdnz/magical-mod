package com.efkrdnz.magical.magic.apex;

/**
 * The Night's gauge, per body, 0 to 100: movement feeds it, time and heat drain it, and at 100 the
 * body is Frozen. A body that stands still instead takes Exposure. No Minecraft in here, so
 * {@code RimeGaugeTest} pins every number.
 */
public final class RimeGauge {
    public static final double MAX = 100.0D;
    /** Rime gained per block moved; a teleport counts by its distance. */
    public static final double PER_BLOCK = 7.0D;
    /** Lost per second, and per second near heat: within {@link #THAW_REACH} of the wall or by a fire. */
    public static final double DECAY_PER_SECOND = 4.0D;
    public static final double THAW_PER_SECOND = 10.0D;
    public static final double THAW_REACH = 6.0D;
    /** The slow is rime / 150: two thirds of a body's speed at the brink. */
    public static final double SLOW_DIVISOR = 150.0D;
    public static final int FROZEN_TICKS = 80;
    /** Vanilla starts its own freeze damage at 140 frozen ticks; the overlay is held one short of it. */
    public static final int VANILLA_FREEZE = 140;
    public static final double OVERLAY_PER_RIME = 1.39D;

    /** Standing still in the Night: a pulse every ten ticks, growing 15% a consecutive pulse, never past 8. */
    public static final int EXPOSURE_EVERY = 10;
    public static final double EXPOSURE_BASE = 4.0D;
    public static final double EXPOSURE_GROWTH = 1.15D;
    public static final double EXPOSURE_CAP = 8.0D;
    /** Moving less than this in a pulse is standing still. */
    public static final double STILL = 0.05D;

    private RimeGauge() {}

    /** One tick: the blocks moved feed it, time drains it (faster near heat), held in 0..100. */
    public static double step(double rime, double moved, boolean thawing) {
        double drain = (thawing ? THAW_PER_SECOND : DECAY_PER_SECOND) / 20.0D;
        return Math.max(0.0D, Math.min(MAX, rime + PER_BLOCK * Math.max(0.0D, moved) - drain));
    }

    public static boolean frozen(double rime) {
        return rime >= MAX;
    }

    /** The share of speed the rime takes away. */
    public static double slow(double rime) {
        return Math.max(0.0D, Math.min(MAX, rime)) / SLOW_DIVISOR;
    }

    /** Vanilla's frost overlay for a rime, never at the tick its own freeze damage would start. */
    public static int overlayTicks(double rime) {
        return (int) Math.min(VANILLA_FREEZE - 1, Math.floor(Math.max(0.0D, rime) * OVERLAY_PER_RIME));
    }

    /** The Exposure pulse after {@code before} consecutive pulses already taken. */
    public static double exposure(int before) {
        return Math.min(EXPOSURE_CAP, EXPOSURE_BASE * Math.pow(EXPOSURE_GROWTH, Math.max(0, before)));
    }
}
