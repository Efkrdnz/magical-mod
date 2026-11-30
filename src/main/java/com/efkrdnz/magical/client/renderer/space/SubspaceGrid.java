package com.efkrdnz.magical.client.renderer.space;

/**
 * The boundary of a subspace is a coordinate grid laid on the sphere, and every law written in the
 * domain bends it: gravity sags the parallels, velocity sets how fast the grid flows round the
 * wall, acceleration winds it, pressure packs it tighter, mass dimples it into wells, time flow
 * sets the pace of the pulses that climb it - and a law that stops or holds something freezes the
 * part of the grid it governs.
 *
 * <p>The shader cannot be handed twelve laws through a uniform, because every domain on screen is
 * drawn by the same program in the same batch; so each domain's laws ride on its own vertices.
 * A law is one of eight codes (none, or a {@code SpaceRuleChange} other than RESTORE, which is no
 * law at all), three bits each, thirty-six bits for the twelve: twenty-four in the vertex colour's
 * RGB, six in the low bits of the magic vertex's phase byte and six in its seed and mode. The two
 * bits left in each of those carry how far below the centre the wall meets the floor, which is
 * the one thing about the radius the haze needs. Pinned by {@code SubspaceGridTest}, and the
 * shader's decoder is the mirror of {@link #unpack}.
 *
 * <p>Everything that moves is a whole number of cycles over {@link #TIME_WRAP}, so the clock can
 * wrap without the grid jumping.
 */
public final class SubspaceGrid {

    /** The caster eye above the sphere centre: 1.62 of eye height less 1.80/2 of body. */
    public static final double EYE_OFFSET = 0.72;
    /**
     * How far below the centre the wall meets the floor a caster is standing on: a third of a
     * block above their feet, so the ring the haze stands on is not swallowed by the floor.
     */
    public static final double FOOTPRINT_DROP = 0.62;

    /** The clock the shader reads, in ticks, wrapped here. */
    public static final int TIME_WRAP = 192000;
    /** Ticks for the grid to flow one cell round the wall at a rate of one. */
    public static final int FLOW_PERIOD = 1200;
    /** Ticks for a pulse to climb one band of the grid at a rate of one. */
    public static final int PULSE_PERIOD = 240;
    /** Ticks between two frozen frames of the entropy jitter, which is cross-faded between them. */
    public static final int JITTER_PERIOD = 400;
    /** How many jitter frames there are before they repeat; it divides the wrap's frame count. */
    public static final int JITTER_FRAMES = 32;

    /** No law is written in this category. */
    public static final int NONE = 0;
    /** A code has three bits. */
    public static final int CODES = 8;
    /** The number of steps the floor's depth is carried in. */
    public static final int FOOT_LEVELS = 16;
    /** The deepest floor a level can say, in sine-latitude below the centre: radius five. */
    public static final double FOOT_DEEPEST = 0.13;

    private static final int RESTORE = 7;
    private static final int SLOTS = 12;

    private SubspaceGrid() {}

    /** The code a written change is carried as: 0 for no law, else its ordinal plus one. */
    public static int code(int change) {
        if (change < 0 || change >= RESTORE) {
            return NONE;
        }
        return change + 1;
    }

    /** The step the floor's depth is carried in, for a domain of this radius. */
    public static int footLevel(double radius) {
        double depth = FOOTPRINT_DROP / Math.max(1.0, radius);
        int level = (int) Math.round(depth / FOOT_DEEPEST * (FOOT_LEVELS - 1));
        return Math.max(0, Math.min(FOOT_LEVELS - 1, level));
    }

    /** The floor's depth below the centre a level stands for, in sine-latitude, as the shader reads it. */
    public static double footDepth(int level) {
        return level * FOOT_DEEPEST / (FOOT_LEVELS - 1);
    }

    /**
     * Packs twelve codes and a floor level into the bits a vertex has spare.
     *
     * @param codes one per {@code SpaceRuleCategory}, each 0..7
     */
    public static Packed pack(int[] codes, int footLevel) {
        int colour = 0;
        for (int k = 0; k < 8; k++) {
            colour |= (codes[k] & 7) << (3 * k);
        }
        int phase = (codes[8] & 7) | (codes[9] & 7) << 3 | ((footLevel >> 2) & 3) << 6;
        int low = (codes[10] & 7) | (codes[11] & 7) << 3 | (footLevel & 3) << 6;
        return new Packed(colour & 0xFFFFFF, phase, low & 63, (low >> 6) & 3);
    }

    /** The twelve codes back out of what {@link #pack} wrote, exactly as the shader reads them. */
    public static int[] unpack(Packed packed) {
        int[] codes = new int[SLOTS];
        for (int k = 0; k < 8; k++) {
            codes[k] = (packed.rgb >> (3 * k)) & 7;
        }
        codes[8] = packed.phase & 7;
        codes[9] = (packed.phase >> 3) & 7;
        int low = packed.seed | packed.mode << 6;
        codes[10] = low & 7;
        codes[11] = (low >> 3) & 7;
        return codes;
    }

    /** The floor level back out of what {@link #pack} wrote. */
    public static int footLevelOf(Packed packed) {
        return ((packed.phase >> 6) & 3) << 2 | (packed.mode & 3);
    }

    /**
     * What one domain hands the shader on every vertex.
     *
     * @param rgb   the vertex colour's red, green and blue as one 24-bit int
     * @param phase the magic vertex's phase byte, 0..255
     * @param seed  its seed, 0..63
     * @param mode  its mode, 0..3
     */
    public record Packed(int rgb, int phase, int seed, int mode) {}
}
