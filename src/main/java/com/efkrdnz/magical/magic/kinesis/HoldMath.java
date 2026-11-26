package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.phys.Vec3;

/** The arithmetic of the Hold powers. Pure; {@code HoldMathTest} pins it. */
public final class HoldMath {
    /** Ticks a whirl takes to reach its full speed. */
    public static final int WHIRL_SPIN_UP = 50;
    private static final double WHIRL_START = 0.12D;
    private static final double WHIRL_GAIN = 0.28D;
    /** A body with no mana of its own has this share of its health in it, once a minute. */
    private static final double SHADOW_SHARE = 0.5D;
    private static final int SHADOW_MIN = 2;
    private static final int SHADOW_MAX = 40;
    public static final int SHADOW_REFILL_TICKS = 1200;

    private HoldMath() {}

    /** Radians a tick, after so many ticks of whirling. */
    public static double whirlSpeed(int age, int rung) {
        double t = Math.min(1.0D, Math.max(0, age) / (double) WHIRL_SPIN_UP);
        return WHIRL_START + WHIRL_GAIN * KinesisLadder.force(rung) * t * (2.0D - t);
    }

    /** How far from the wielder a thing of this size is swung. */
    public static double whirlRadius(int rung, double size) {
        return 2.2D + 0.4D * Math.max(0, Math.min(KinesisLadder.RUNGS - 1, rung)) + size * 0.5D;
    }

    public static Vec3 whirlPoint(Vec3 centre, double angle, double radius) {
        return centre.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
    }

    /** What one of {@code bodies} gives a second, of a power that takes {@code rate} from one alone. */
    public static double drinkPerBody(double rate, int rung, int bodies) {
        return rate * KinesisLadder.force(rung) / Math.sqrt(Math.max(1, bodies));
    }

    /** The mana in a body that has none of its own. */
    public static int shadowMana(double maxHealth) {
        return (int) Math.max(SHADOW_MIN, Math.min(SHADOW_MAX, Math.round(maxHealth * SHADOW_SHARE)));
    }

    /** The share of a knock a thing of volume {@code own} pays for meeting {@code other}: the lighter pays more. */
    public static double knockShare(double own, double other) {
        double ratio = Math.sqrt(Math.max(0.01D, other) / Math.max(0.01D, own));
        return Math.max(0.5D, Math.min(2.0D, ratio));
    }

    /** The speed (blocks a second) two held things are driven together at. */
    public static double knockSpeed(int rung) {
        return HandMath.throwCap(rung) * 0.6D;
    }
}
