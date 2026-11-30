package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Each attribute's signature: the shape its golem lays blasts out in. Every golem's blasts already
 * differ by attribute ({@link com.efkrdnz.magical.magic.blast.BlastSignature}); this is where they
 * differ by <b>geometry and timing</b>, so a Fire golem walks fire to its target, a Water golem
 * rings itself with surf, a Dark golem opens one hole under its target and an Eldritch golem drags
 * its target in before the deep goes off. Pure, one row an attribute, held complete by
 * {@code GolemCoreTest}.
 *
 * <p>The same shapes are what a titan combines ({@code GolemEntity}'s confluence): the shape of one
 * of its attributes laid with the blasts of another.
 *
 * @param shape   where the strikes fall ({@link #pattern})
 * @param count   how many strikes
 * @param gap     ticks between strikes (for a nova, the windup before its one strike)
 * @param spread  blocks: the reach of a rain or a scatter round the target, a ring's radius round the golem
 * @param share   how heavy each strike is, against the golem's bolt
 */
public record GolemSignature(Shape shape, int count, int gap, float spread, float share) {

    public enum Shape {
        /** Strikes march from the golem to its target. */
        LINE,
        /** Strikes fall round the target, one after another. */
        RAIN,
        /** Two rings of strikes round the golem, the inner first. */
        RING,
        /** One heavy strike on the target after a windup. */
        NOVA,
        /** Strikes at seeded points round the target, at seeded times. */
        SCATTER,
        /** The target is dragged toward the golem through the windup, and the strike lands at the golem's feet. */
        MAW
    }

    /** One blast of a pattern: where, how long after the pattern begins, how heavy against its signature's share. */
    public record Strike(double x, double y, double z, int delay, float weight) {}

    private static final Map<MagicAttribute, GolemSignature> TABLE = new EnumMap<>(MagicAttribute.class);

    static {
        put(MagicAttribute.ARCANE, Shape.RAIN, 5, 4, 3.0F, 0.5F);
        put(MagicAttribute.FIRE, Shape.LINE, 6, 3, 0.0F, 0.5F);
        put(MagicAttribute.WATER, Shape.RING, 8, 6, 4.0F, 0.45F);
        put(MagicAttribute.SPATIAL, Shape.NOVA, 1, 12, 0.0F, 1.4F);
        put(MagicAttribute.SOUL, Shape.SCATTER, 4, 5, 3.5F, 0.55F);
        put(MagicAttribute.DIVINE, Shape.RAIN, 4, 5, 2.5F, 0.6F);
        put(MagicAttribute.DARK, Shape.NOVA, 1, 14, 0.0F, 1.5F);
        put(MagicAttribute.BLOOD, Shape.RING, 6, 5, 3.5F, 0.5F);
        put(MagicAttribute.CHAOS, Shape.SCATTER, 5, 3, 4.0F, 0.45F);
        put(MagicAttribute.PRIMORDIAL, Shape.LINE, 7, 3, 0.0F, 0.55F);
        put(MagicAttribute.ELDRITCH, Shape.MAW, 1, 18, 0.0F, 1.3F);
        put(MagicAttribute.SWORD, Shape.RAIN, 7, 2, 2.5F, 0.35F);
        // Squall: a quick ring of gusts bursting out of it, every one a Tempest that throws.
        put(MagicAttribute.WIND, Shape.RING, 10, 2, 5.0F, 0.4F);
    }

    private static void put(MagicAttribute attribute, Shape shape, int count, int gap, float spread, float share) {
        TABLE.put(attribute, new GolemSignature(shape, count, gap, spread, share));
    }

    public static GolemSignature of(MagicAttribute attribute) {
        GolemSignature signature = TABLE.get(attribute);
        return signature != null ? signature : TABLE.get(MagicAttribute.ARCANE);
    }

    static boolean complete() {
        return TABLE.size() == MagicAttribute.values().length;
    }

    /** How long the whole pattern runs, in ticks from its first strike's windup to its last. */
    public int length() {
        return switch (shape) {
            case NOVA, MAW -> gap;
            case RING -> gap;
            case SCATTER -> count * gap;
            default -> (count - 1) * gap;
        };
    }

    /**
     * Where and when the strikes fall, for a golem at {@code from} (its feet) aiming at {@code to}
     * (its target's feet), its body {@code reach} wide from middle to edge. Points are at the feet's
     * height on the line between: the caller sets each on the ground. Deterministic in {@code seed}.
     */
    public List<Strike> pattern(double[] from, double[] to, float reach, long seed) {
        List<Strike> out = new ArrayList<>();
        double dx = to[0] - from[0];
        double dz = to[2] - from[2];
        double flat = Math.sqrt(dx * dx + dz * dz);
        double ux = flat < 1.0E-4D ? 0.0D : dx / flat;
        double uz = flat < 1.0E-4D ? 1.0D : dz / flat;
        switch (shape) {
            case LINE -> {
                double start = reach + 1.0D;
                double end = Math.max(start, flat + 1.5D);
                for (int i = 0; i < count; i++) {
                    double t = count == 1 ? 1.0D : i / (double) (count - 1);
                    double along = start + (end - start) * t;
                    double y = from[1] + (to[1] - from[1]) * Math.min(1.0D, along / Math.max(flat, 1.0E-4D));
                    out.add(new Strike(from[0] + ux * along, y, from[2] + uz * along, i * gap, 1.0F));
                }
            }
            case RAIN -> {
                for (int i = 0; i < count; i++) {
                    // The golden angle and a square-root radius: as even a spread as a handful of points gets.
                    double a = i * 2.39996323D + unit(seed, i) * 0.6D;
                    double r = spread * Math.sqrt((i + 0.5D) / count);
                    out.add(new Strike(to[0] + Math.cos(a) * r, to[1], to[2] + Math.sin(a) * r, i * gap, 1.0F));
                }
            }
            case RING -> {
                int inner = count / 2;
                for (int i = 0; i < count; i++) {
                    boolean first = i < inner;
                    int k = first ? i : i - inner;
                    int n = first ? inner : count - inner;
                    double a = 2.0D * Math.PI * k / Math.max(1, n) + (first ? 0.0D : Math.PI / Math.max(1, n));
                    double r = reach + (first ? spread * 0.5D : spread);
                    out.add(new Strike(from[0] + Math.cos(a) * r, from[1], from[2] + Math.sin(a) * r, first ? 0 : gap, 1.0F));
                }
            }
            case NOVA -> out.add(new Strike(to[0], to[1], to[2], gap, 1.0F));
            case SCATTER -> {
                for (int i = 0; i < count; i++) {
                    double a = unit(seed, i * 3 + 1) * 2.0D * Math.PI;
                    double r = spread * Math.sqrt(unit(seed, i * 3 + 2));
                    int delay = (int) (unit(seed, i * 3 + 3) * count * gap);
                    out.add(new Strike(to[0] + Math.cos(a) * r, to[1], to[2] + Math.sin(a) * r, delay, 1.0F));
                }
            }
            case MAW -> out.add(new Strike(from[0] + ux * (reach + 1.0D), from[1], from[2] + uz * (reach + 1.0D), gap, 1.0F));
        }
        return out;
    }

    /** A hash of the seed and an index, 0..1. */
    static double unit(long seed, int i) {
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }
}
