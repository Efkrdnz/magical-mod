package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;

/**
 * Doom, the first ending, as a function of time alone: the server's rules, the renderer, the screen
 * effects and the plan of edits all read this, so the star the client draws is the star that lands
 * and the sphere it draws is the sphere the ground loses. Times are ticks since the law began (the
 * omen over); distances are blocks from the impact point. Pure.
 *
 * <p>A star falls from {@link #ALTITUDE} on an ease-in curve - slow, then terrible - and touches the
 * ground at {@link #impact}. From that tick a sphere of nothing grows to {@link #eraseRadius} in
 * {@link #ERASE_TICKS}, fast at first and settling, and under its heart a shaft runs down to the
 * world floor. The wound it leaves wears the void for {@link #WOUND_TICKS} and fades. Starfall drops
 * {@link #STARFALL_COUNT} small stars on a ring, {@link #STAGGER} ticks apart.
 */
public final class DoomShape {
    public static final double ALTITUDE = 160.0D;
    public static final int ERASE_TICKS = 50;
    public static final int WOUND_TICKS = 400;
    public static final int STAGGER = 30;
    public static final int STARFALL_COUNT = 7;
    /** A Seed star stops following its mark this long before it lands, so it can be outrun at the last. */
    public static final int LOCK_LEAD = 60;
    /** How fast the shaft runs down from the bottom of the sphere, blocks a tick. */
    public static final double SHAFT_SPEED = 6.0D;
    /** The fall's ease-in: height left is {@code 1 - p^FALL_POWER} of the altitude. */
    private static final double FALL_POWER = 2.6D;

    private final double field;
    private final int descent;
    private final boolean starfall;
    private final boolean seed;
    private final double angle;

    private DoomShape(double field, int descent, boolean starfall, boolean seed, double angle) {
        this.field = Math.max(2.0D, field);
        this.descent = Math.max(20, descent);
        this.starfall = starfall;
        this.seed = seed;
        this.angle = angle;
    }

    /** {@code radius} is the cast's radius ({@code PrimordialRules.radius}), the field a Starfall spreads over. */
    public static DoomShape of(String perk, double radius, int duration, double angle) {
        return new DoomShape(radius, duration, "starfall".equals(perk), "seed".equals(perk), angle);
    }

    public boolean seed() { return seed; }
    public boolean starfall() { return starfall; }
    public int stars() { return starfall ? STARFALL_COUNT : 1; }

    /** How far each star's sphere reaches. */
    public double eraseRadius() {
        return starfall ? Math.max(4.0D, field / 10.0D) : field;
    }

    /** How far each star's shadow reaches, a little past what it takes. */
    public double shadowRadius() {
        return eraseRadius() * 1.15D;
    }

    /** The black body itself. */
    public double starRadius() {
        return Math.max(1.6D, eraseRadius() * 0.24D);
    }

    public double shaftRadius() {
        return Math.max(1.5D, eraseRadius() * 0.18D);
    }

    /** The tick star {@code i} touches the ground. */
    public int impact(int i) {
        return descent + i * STAGGER;
    }

    /** The tick a Seed star stops following. */
    public int lockTick() {
        return Math.max(0, impact(0) - LOCK_LEAD);
    }

    /** The law's length: the last star landed and its sphere grown. */
    public int length() {
        return impact(stars() - 1) + ERASE_TICKS;
    }

    /** Star {@code i}'s offset from the cast's centre, x then z. */
    public double offsetX(int i) {
        return starfall ? Math.cos(ringAngle(i)) * field * 0.65D : 0.0D;
    }

    public double offsetZ(int i) {
        return starfall ? Math.sin(ringAngle(i)) * field * 0.65D : 0.0D;
    }

    private double ringAngle(int i) {
        return angle + i * Math.PI * 2.0D / STARFALL_COUNT;
    }

    /** 0 when star {@code i} appears, 1 as it lands. */
    public double fall(int i, double t) {
        return clamp(t / impact(i));
    }

    /** How far above its impact point star {@code i} hangs. */
    public double height(int i, double t) {
        return ALTITUDE * (1.0D - Math.pow(fall(i, t), FALL_POWER));
    }

    /** How dark star {@code i}'s shadow is: nothing at first, total as it lands, gone as the wound opens. */
    public double shadow(int i, double t) {
        double p = fall(i, t);
        double gather = p * p * (3.0D - 2.0D * p);
        return t >= impact(i) ? Math.max(0.0D, 1.0D - (t - impact(i)) / 8.0D) : gather;
    }

    /** The radius erased by star {@code i} at time {@code t}: nothing before it lands. */
    public double front(int i, double t) {
        double s = (t - impact(i)) / ERASE_TICKS;
        if (s <= 0.0D) {
            return 0.0D;
        }
        s = Math.min(1.0D, s);
        double inv = 1.0D - s;
        return eraseRadius() * (1.0D - inv * inv * inv);
    }

    /** The tick star {@code i}'s front reaches {@code distance}: the inverse of {@link #front}. */
    public int due(int i, double distance) {
        double f = clamp(distance / eraseRadius());
        double s = 1.0D - Math.cbrt(1.0D - f);
        return impact(i) + (int) Math.ceil(s * ERASE_TICKS);
    }

    /** How bright the wound's lining still is: full as the sphere completes, gone {@link #WOUND_TICKS} later. */
    public double wound(int i, double t) {
        double since = t - impact(i) - ERASE_TICKS * 0.6D;
        if (since < 0.0D) {
            return 0.0D;
        }
        return Math.max(0.0D, 1.0D - since / WOUND_TICKS);
    }

    /**
     * Every cell the stars erase, centred on {@code (cx, cy, cz)}, the shaft running down to {@code floorY}.
     * Geometric only, so it is built off the server thread. No more than {@code cap} cells are kept.
     */
    public PrimordialEdits plan(int cx, int cy, int cz, int floorY, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int erase = PrimordialCell.erase();
        int r = (int) Math.ceil(eraseRadius());
        double r2 = eraseRadius() * eraseRadius();
        int shaft = (int) Math.ceil(shaftRadius());
        double shaft2 = shaftRadius() * shaftRadius();
        for (int i = 0; i < stars(); i++) {
            int sx = cx + (int) Math.round(offsetX(i));
            int sz = cz + (int) Math.round(offsetZ(i));
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        double d2 = dx * dx + dy * dy + dz * dz;
                        if (d2 <= r2) {
                            edits.add(BlockPos.asLong(sx + dx, cy + dy, sz + dz), due(i, Math.sqrt(d2)), erase);
                        }
                    }
                }
            }
            int start = impact(i) + ERASE_TICKS;
            for (int y = cy - r - 1; y > floorY; y--) {
                int at = start + (int) ((cy - r - y) / SHAFT_SPEED);
                for (int dx = -shaft; dx <= shaft; dx++) {
                    for (int dz = -shaft; dz <= shaft; dz++) {
                        if (dx * dx + dz * dz <= shaft2) {
                            edits.add(BlockPos.asLong(sx + dx, y, sz + dz), at, erase);
                        }
                    }
                }
            }
        }
        return edits.build();
    }

    private static double clamp(double v) {
        return v < 0.0D ? 0.0D : v > 1.0D ? 1.0D : v;
    }
}
