package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;

/**
 * Before, the world before names, as a function of time alone: the server's rules, the dome the
 * client draws, the screen and the plan of edits all read this. Times are ticks since the law began
 * (the omen over); distances are blocks from the centre. Pure.
 *
 * <p>A pale dome of {@link #radius} stands for the law's {@link #length}. Inside it a front runs from
 * the centre to the rim in {@link #FRONT_TICKS}, fast at first and settling, and every block it
 * crosses turns to First Clay; a body inside is unnamed while the law holds. When the law ends the
 * same front runs back, rim inward, in {@link #RETURN_TICKS}: borrowed ground comes back behind it,
 * and under Unmade the clay crumbles to air.
 *
 * <p>Perks: Silence changes no block and doubles the radius (the unnaming and the screen only),
 * First Clay lets the caster raise clay along their gaze, Unmade halves the radius and crumbles the
 * clay as the law ends.
 */
public final class BeforeShape {
    public enum Mode { NAMED, SILENCE, CLAY, UNMADE }

    public static final int FRONT_TICKS = 80;
    public static final int RETURN_TICKS = 80;
    /** How long the dome takes to stand at full strength once the omen is over. */
    public static final int RISE_TICKS = 30;
    /** How far under the ground a column turns, below its highest solid block. */
    public static final int DEPTH = 3;
    /** How far under the centre the dome reaches: the hemisphere is cut there, not at the centre. */
    public static final int BELOW = 8;
    /** How many blocks of a column turn each tick, top first, once the front reaches it. */
    public static final int LAYERS_PER_TICK = 4;
    /** First Clay: a pillar is begun this often while the caster sneaks and looks. */
    public static final int PILLAR_EVERY = 6;
    public static final int PILLAR_HEIGHT = 7;
    public static final double PILLAR_REACH = 48.0D;
    /** The custom cell arg every planned cell carries: turn what stands there. */
    public static final int TRANSMUTE = 0;

    private final Mode mode;
    private final double radius;
    private final int length;

    private BeforeShape(Mode mode, double radius, int length) {
        this.mode = mode;
        this.radius = Math.max(4.0D, radius);
        this.length = Math.max(FRONT_TICKS + 20, length);
    }

    /** {@code radius} is the cast's radius ({@code PrimordialRules.radius}), which already carries the perk's scale. */
    public static BeforeShape of(String perk, double radius, int duration) {
        Mode mode = switch (perk) {
            case "silence" -> Mode.SILENCE;
            case "first_clay" -> Mode.CLAY;
            case "unmade" -> Mode.UNMADE;
            default -> Mode.NAMED;
        };
        return new BeforeShape(mode, radius, duration);
    }

    public Mode mode() { return mode; }
    public double radius() { return radius; }
    public int length() { return length; }
    public int aftermath() { return RETURN_TICKS + 40; }
    /** Whether any block changes: Silence changes none. */
    public boolean changes() { return mode != Mode.SILENCE; }
    public boolean clay() { return mode == Mode.CLAY; }
    public boolean unmade() { return mode == Mode.UNMADE; }

    /** How far the transmutation has run at {@code t}: nothing before the law, the whole dome {@link #FRONT_TICKS} in. */
    public double front(double t) {
        if (t <= 0.0D) {
            return 0.0D;
        }
        double s = Math.min(1.0D, t / FRONT_TICKS);
        double inv = 1.0D - s;
        return radius * (1.0D - inv * inv);
    }

    /** The tick the front reaches {@code d}: the inverse of {@link #front}. */
    public int due(double d) {
        double f = clamp(d / radius);
        double s = 1.0D - Math.sqrt(1.0D - f);
        return (int) Math.ceil(s * FRONT_TICKS);
    }

    /** 0 while the law holds, rising to 1 as the return front reaches the centre. */
    public double returned(double t) {
        return clamp((t - length) / RETURN_TICKS);
    }

    /**
     * How far out the clay still holds at {@code t}: the whole dome while the law holds, then the front
     * run backwards, rim inward - slow off the rim and quickening, the mirror of {@link #front}.
     */
    public double held(double t) {
        double s = returned(t);
        return radius * (1.0D - s * s);
    }

    /** Whether a cell at {@code d} is still changed at {@code t}: the front has passed it and the return has not. */
    public boolean changed(double d, double t) {
        return changes() && d <= front(t) && d <= held(t);
    }

    /** How strongly the dome stands: gathering through the omen, full once risen, fading with the return. */
    public double dome(double t, int omen) {
        if (t < 0.0D) {
            return 0.35D * clamp(1.0D + t / Math.max(1, omen));
        }
        if (t < length) {
            return Math.min(1.0D, 0.35D + 0.65D * t / RISE_TICKS);
        }
        return 1.0D - returned(t);
    }

    /** Whether the law holds at {@code t}: the span a body inside is unnamed. */
    public boolean holds(double t) {
        return t >= 0.0D && t < length;
    }

    /** Whether a point, relative to the centre, is under the dome. */
    public boolean inside(double x, double y, double z) {
        return y >= -BELOW && x * x + y * y + z * z <= radius * radius;
    }

    /** How high over the centre the dome stands at a flat distance {@code d}: 0 at the rim. */
    public double domeHeight(double d) {
        return d >= radius ? 0.0D : Math.sqrt(radius * radius - d * d);
    }

    /** The surface a plan is built on: the top of everything, and the top of the ground under trees. */
    public interface Heights {
        /** The first air over the highest block of any kind, leaves and fluids included. */
        int top(int x, int z);

        /** The first air over the ground proper, under whatever stands on it: trees and buildings turn whole. */
        int ground(int x, int z);
    }

    /**
     * Every cell the front turns, centred on {@code (cx, cy, cz)}: each column under the dome from its
     * highest block (or the dome, if the column rises through it) down to {@link #DEPTH} under its
     * ground, top first, as the front reaches it. Geometric only, so it is built off the server thread.
     * Silence plans nothing. No more than {@code cap} cells are kept.
     */
    public PrimordialEdits plan(Heights heights, int cx, int cy, int cz, int cap) {
        if (!changes()) {
            return PrimordialEdits.EMPTY;
        }
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int payload = PrimordialCell.of(PrimordialCell.CUSTOM, TRANSMUTE);
        int r = (int) Math.ceil(radius);
        double r2 = radius * radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * (double) dx + dz * (double) dz;
                if (d2 > r2) {
                    continue;
                }
                double d = Math.sqrt(d2);
                int x = cx + dx;
                int z = cz + dz;
                int roof = cy + (int) Math.floor(domeHeight(d));
                int high = Math.min(heights.top(x, z) - 1, roof);
                int low = Math.min(high, heights.ground(x, z) - 1) - DEPTH;
                int due = due(d);
                for (int y = high; y >= low; y--) {
                    edits.add(BlockPos.asLong(x, y, z), due + (high - y) / LAYERS_PER_TICK, payload);
                }
            }
        }
        return edits.build();
    }

    private static double clamp(double v) {
        return v < 0.0D ? 0.0D : v > 1.0D ? 1.0D : v;
    }
}
