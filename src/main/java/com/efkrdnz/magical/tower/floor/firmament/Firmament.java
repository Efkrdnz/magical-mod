package com.efkrdnz.magical.tower.floor.firmament;

/**
 * Floor 1, the Torn Firmament: a world torn open. Intact land at the arrival cracks, then splits into
 * drifting islands, then shatters into shard fields around the Great Rift, over a sea of light.
 *
 * <p>The world is the same in every save. Its terrain hangs on {@link #SEED}, not on the world's
 * seed, so a structure built to fit one spot fits it everywhere.
 */
public final class Firmament {
    public static final int MIN_Y = -64;
    public static final int HEIGHT = 1536;
    public static final int MAX_Y = MIN_Y + HEIGHT - 1;
    /** The intact plateau's surface, and the plane every island is lifted from. */
    public static final int BASE = 560;
    /** The sea of light: its blocks fill y {@value #SEA_BOTTOM}..{@value #SEA_TOP}. */
    public static final int SEA_BOTTOM = 3;
    public static final int SEA_TOP = 5;
    /** No land reaches lower than this, so the sea always lies open under it. */
    public static final int LOWEST_LAND = 14;
    /** No upfall climbs past this. */
    public static final int UPFALL_CEILING = 1400;
    public static final long SEED = 0x7F1A3E5DC0DE2026L;

    private Firmament() {}
}
