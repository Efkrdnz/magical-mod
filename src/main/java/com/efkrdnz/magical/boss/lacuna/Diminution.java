package com.efkrdnz.magical.boss.lacuna;

import java.util.List;

/**
 * Shrinking a body so that, from inside, nothing feels shrunk: every attribute that measures the
 * world in blocks is scaled by one factor, so a jump has the same airtime and reaches the same
 * share of the body's height, a step is a step and a fall hurts as a fall of the same apparent
 * height would. Pure: the attributes are named by their vanilla ids, and {@code
 * DiminutionService} turns the names into modifiers. Design:
 * {@code docs/superpowers/specs/2026-11-30-lacuna-boss-design.md}.
 */
public final class Diminution {

    /** Vanilla's floor on the scale attribute. */
    public static final double SMALLEST = 0.0625;
    /** No shrinking at all. */
    public static final double WHOLE = 1.0;
    /** Inside the Lacuna's globe, a player is an eighth of their size. */
    public static final double GLOBE = 0.125;

    /**
     * One attribute and what it is multiplied by at a given factor.
     *
     * @param attribute the vanilla attribute id, without its namespace
     * @param multiplier what the attribute's total is multiplied by
     */
    public record Scaled(String attribute, double multiplier) {}

    private Diminution() {}

    /** A factor kept inside what vanilla can draw. */
    public static double clamp(double factor) {
        if (Double.isNaN(factor)) {
            return WHOLE;
        }
        return Math.max(SMALLEST, Math.min(WHOLE, factor));
    }

    /** Every attribute a body of this factor needs, and its multiplier. */
    public static List<Scaled> at(double factor) {
        double s = clamp(factor);
        return List.of(
                new Scaled("scale", s),
                new Scaled("movement_speed", s),
                new Scaled("jump_strength", s),
                new Scaled("gravity", s),
                new Scaled("step_height", s),
                new Scaled("block_interaction_range", s),
                new Scaled("entity_interaction_range", s),
                new Scaled("safe_fall_distance", s),
                new Scaled("fall_damage_multiplier", 1.0 / s));
    }

    /**
     * Vanilla's jump, tick by tick: rise by the velocity, then lose gravity and a fiftieth to drag.
     * Returns the height of the apex and the ticks until the body is back where it started.
     */
    public static Jump jump(double strength, double gravity) {
        double y = 0.0;
        double velocity = strength;
        double apex = 0.0;
        int ticks = 0;
        do {
            y += velocity;
            velocity = (velocity - gravity) * 0.98;
            apex = Math.max(apex, y);
            ticks++;
        } while (y > 0.0 && ticks < 10_000);
        return new Jump(apex, ticks);
    }

    /** The fall damage vanilla deals for a fall of this many blocks. */
    public static double fallDamage(double blocks, double safeDistance, double multiplier) {
        return Math.max(0.0, Math.ceil((blocks - safeDistance) * multiplier));
    }

    /** A jump's height and how long it is in the air. */
    public record Jump(double apex, int ticks) {}
}
