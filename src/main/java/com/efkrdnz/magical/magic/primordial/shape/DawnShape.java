package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;

/**
 * Dawn, the first light, as a function of time alone: where the second sun stands, how hot it is,
 * and how far its burn has run out over the ground. The law, the renderer, the screen and the plan
 * of edits all read this. Times are ticks since the law began; offsets are blocks from the aim.
 *
 * <p>The plain sun rises out of the aim point and climbs to {@link #PEAK} over most of the law.
 * <b>Noon</b> stands overhead from the first tick, so shadows are short and only a roof helps.
 * <b>Long Dusk</b> runs a low arc from the east horizon to the west, so its shadows are long and the
 * walls it eats are eaten side-on. <b>Black Sun</b> follows the plain path but burns no ground: its
 * harm is in the shade, which the law decides, not the ground.
 *
 * <p>The burn runs out from the foot of the sun in rings ({@link #front}): every surface column is
 * planned as {@link #STAGES} steps of heat, the first due when the front reaches it and the rest
 * {@link #STAGE_GAP} apart, and the level side decides at each step whether the column is lit.
 */
public final class DawnShape {
    /** How high the plain sun climbs, and where Noon stands. */
    public static final double PEAK = 120.0D;
    public static final int STAGES = 6;
    public static final int STAGE_GAP = 35;
    /** Ticks the light takes to come up as the law begins, and to go out after it. */
    public static final int FADE_TICKS = 60;
    /**
     * Each step of a column falls due up to this many ticks after its ring and stage, drawn afresh for
     * every stage, so the front frays and the heat bands behind it blend instead of drawing rings.
     */
    public static final int JITTER = 24;
    /** Long Dusk runs its arc this far out, as a share of the radius. */
    private static final double DUSK_REACH = 0.85D;

    private enum Path { RISE, NOON, DUSK }

    private final double radius;
    private final int duration;
    private final Path path;
    private final boolean black;

    private DawnShape(double radius, int duration, Path path, boolean black) {
        this.radius = Math.max(8.0D, radius);
        this.duration = Math.max(100, duration);
        this.path = path;
        this.black = black;
    }

    public static DawnShape of(String perk, double radius, int duration) {
        Path path = "noon".equals(perk) ? Path.NOON : "long_dusk".equals(perk) ? Path.DUSK : Path.RISE;
        return new DawnShape(radius, duration, path, "black_sun".equals(perk));
    }

    public boolean black() { return black; }
    public boolean noon() { return path == Path.NOON; }
    public boolean dusk() { return path == Path.DUSK; }
    public double radius() { return radius; }
    public int length() { return duration; }

    /** The disc of the sun itself. */
    public double sunRadius() {
        return Math.max(4.0D, radius * 0.07D);
    }

    public double sunX(double t) {
        return path == Path.DUSK ? Math.cos(arc(t)) * radius * DUSK_REACH : 0.0D;
    }

    public double sunY(double t) {
        return switch (path) {
            case NOON -> PEAK;
            case DUSK -> 6.0D + Math.sin(arc(t)) * radius * DUSK_REACH * 0.14D;
            case RISE -> {
                double s = clamp(t / (duration * 0.8D));
                yield 3.0D + (PEAK - 3.0D) * (1.0D - (1.0D - s) * (1.0D - s));
            }
        };
    }

    public double sunZ(double t) {
        return path == Path.DUSK ? Math.sin(arc(t)) * radius * DUSK_REACH * 0.35D : 0.0D;
    }

    /** Long Dusk: east (0) to west (pi) across the whole law. */
    private double arc(double t) {
        return Math.PI * clamp(t / duration);
    }

    /** How strong the light is, 0..1: coming up as the law begins, going out after it. */
    public double intensity(double t) {
        double in = clamp(t / FADE_TICKS);
        double out = 1.0D - clamp((t - duration) / FADE_TICKS);
        return in * in * (3.0D - 2.0D * in) * out;
    }

    /** The tick the burn front reaches the edge. */
    private double reachTicks() {
        return duration * (path == Path.NOON ? 0.25D : path == Path.DUSK ? 0.3D : 0.6D);
    }

    /** How far out from the foot of the sun the ground has begun to burn. */
    public double front(double t) {
        double s = clamp(t / reachTicks());
        return radius * (1.0D - (1.0D - s) * (1.0D - s));
    }

    /** The tick the front reaches {@code distance}: the inverse of {@link #front}. */
    public int due(double distance) {
        double f = clamp(distance / radius);
        return (int) Math.ceil((1.0D - Math.sqrt(1.0D - f)) * reachTicks());
    }

    /** A column's fray for one stage: 0..{@link #JITTER}, the same for that column and stage every time. */
    public static int jitter(int x, int z, int stage) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ stage * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0x7FFFFFFF) % (JITTER + 1);
    }

    /**
     * Every surface column within the radius round {@code (cx, cz)}, {@link #STAGES} steps each, in the
     * order the front reaches them. Black Sun burns no ground. Geometric only: built off the server thread.
     */
    public PrimordialEdits plan(int cx, int cz, int cap) {
        if (black) {
            return PrimordialEdits.EMPTY;
        }
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(radius);
        double r2 = radius * radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * (double) dx + dz * (double) dz;
                if (d2 > r2) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int first = due(Math.sqrt(d2));
                long column = BlockPos.asLong(x, 0, z);
                for (int stage = 0; stage < STAGES; stage++) {
                    edits.add(column, first + stage * STAGE_GAP + jitter(x, z, stage), PrimordialCell.of(PrimordialCell.COLUMN, stage));
                }
            }
        }
        return edits.build();
    }

    private static double clamp(double v) {
        return v < 0.0D ? 0.0D : v > 1.0D ? 1.0D : v;
    }
}
