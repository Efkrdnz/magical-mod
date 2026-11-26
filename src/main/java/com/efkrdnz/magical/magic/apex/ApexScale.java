package com.efkrdnz.magical.magic.apex;

/**
 * How tuning reaches a catastrophe: Size moves the radius, Speed the tempo, and the edit caps follow
 * the area the radius covers. Pure, so the codex readout and the entity read the same numbers.
 *
 * <p>The radius goes as the square root of the size factor because the factor is what the generic
 * stat line says ({@code 1 + 0.18} a point) and a catastrophe's cost is its area: a square root keeps
 * the area, and the terrain it writes, linear in the points.
 */
public final class ApexScale {
    public static final double RADIUS_FLOOR = 0.6D;
    public static final double RADIUS_CEILING = 1.5D;
    public static final double TEMPO_PER_POINT = 0.17D;
    public static final double TEMPO_FLOOR = 0.6D;
    public static final double TEMPO_CEILING = 1.6D;
    /** No catastrophe writes more than this, however wide it is tuned. */
    public static final int EDIT_CEILING = 20000;

    private ApexScale() {}

    /** The size factor of a resolved size against the skill's base size. */
    public static double sizeFactor(double size, double baseSize) {
        return baseSize <= 0.0D ? 1.0D : size / baseSize;
    }

    public static double radius(double base, double sizeFactor) {
        return base * clamp(Math.sqrt(Math.max(0.0D, sizeFactor)), RADIUS_FLOOR, RADIUS_CEILING);
    }

    public static double tempo(int speedPoints) {
        return clamp(1.0D + TEMPO_PER_POINT * speedPoints, TEMPO_FLOOR, TEMPO_CEILING);
    }

    /** A cap written for {@code baseRadius}, scaled by the area {@code radius} covers. */
    public static int editCap(int baseCap, double radius, double baseRadius) {
        double ratio = radius / baseRadius;
        return (int) Math.min(EDIT_CEILING, Math.round(baseCap * ratio * ratio));
    }

    static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
