package com.efkrdnz.magical.magic.blast;

/**
 * Where the pieces of a blast's drawing sit, as pure functions of its seed: the lobes that make a
 * fireball lumpy rather than a ball, the puffs of its cloud, its rays. In units of the fireball's
 * radius (lobes, puffs) or of its visual size (rays), so the renderer scales and a test can measure
 * the whole drawing against {@link BlastTimeline#reach()}.
 */
public final class BlastShape {
    public static final int LOBES = 7;
    public static final int PUFFS = 12;
    public static final int RAYS = 12;

    private BlastShape() {}

    /** A point in a lobe's or a puff's frame: x, y, z and a size, all in fireball radii. */
    public record Piece(float x, float y, float z, float size) {}

    /** Lobe {@code i}: the first is the middle, the rest bulge out of it, more of them up than down. */
    public static Piece lobe(int seed, int i) {
        if (i == 0) {
            return new Piece(0.0F, 0.0F, 0.0F, 0.78F);
        }
        float[] d = direction(seed, i, 0.35F);
        float out = 0.38F + 0.12F * BlastCrater.unit(seed, i, 41, 2);
        float size = 0.5F + 0.2F * BlastCrater.unit(seed, i, 43, 5);
        return new Piece(d[0] * out, d[1] * out, d[2] * out, size);
    }

    /**
     * Puff {@code j} at {@code k}, 0 at the bang to 1 at the end of the blast's life: born on the
     * fireball's surface, drifting out and swelling. The rise is added by the renderer.
     */
    public static Piece puff(int seed, int j, float k) {
        float[] d = direction(seed, j + 100, 0.55F);
        float out = 0.7F + 0.6F * k + 0.15F * BlastCrater.unit(seed, j, 51, 3);
        float size = (0.55F + 0.3F * BlastCrater.unit(seed, j, 53, 8)) * (1.0F + 0.9F * k);
        return new Piece(d[0] * out, d[1] * out, d[2] * out, size);
    }

    /** Puff {@code j} of a mushroom's cap: a ring round the top of the stem, rolling outward as it widens. */
    public static Piece cap(int seed, int j, float k) {
        float a = (j + 0.35F * BlastCrater.unit(seed, j, 61, 1)) / PUFFS * (float) (Math.PI * 2.0D);
        float ring = 0.7F + 0.55F * k;
        float y = 0.15F * (BlastCrater.unit(seed, j, 63, 4) - 0.5F);
        float size = (0.5F + 0.25F * BlastCrater.unit(seed, j, 65, 7)) * (1.0F + 0.7F * k);
        return new Piece((float) Math.cos(a) * ring, y, (float) Math.sin(a) * ring, size);
    }

    /** Ray {@code r}'s direction, a unit vector, leaning up. */
    public static float[] ray(int seed, int r) {
        return direction(seed, r + 200, 0.25F);
    }

    /** A unit vector hashed from the seed; {@code lift} pushes it up (0 none, 1 all the way). */
    static float[] direction(int seed, int i, float lift) {
        float a = BlastCrater.unit(seed, i, 11, 13) * (float) (Math.PI * 2.0D);
        float y = BlastCrater.unit(seed, i, 17, 19) * 2.0F - 1.0F;
        y = y + (1.0F - y) * lift * 0.5F;
        y = Math.max(-1.0F, Math.min(1.0F, y));
        float flat = (float) Math.sqrt(Math.max(0.0F, 1.0F - y * y));
        return new float[] {(float) Math.cos(a) * flat, y, (float) Math.sin(a) * flat};
    }
}
