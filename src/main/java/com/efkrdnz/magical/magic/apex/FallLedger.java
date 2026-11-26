package com.efkrdnz.magical.magic.apex;

/**
 * Fall damage in a world whose down is the core: what a body has closed toward the core since it last
 * stood on something, billed when it lands. Vanilla's fall distance counts blocks dropped along y,
 * which is meaningless when the fall is sideways or up, so the well zeroes it and keeps this instead.
 *
 * <p>The first {@link #FREE_BLOCKS} are free, as vanilla's first three are; every block past them
 * costs {@link #SHARE} of D, and no one landing more than {@link #CAP} of D, because a field a hundred
 * blocks across makes falls five times longer than the one this was written for. No Minecraft in
 * here; {@code FallLedgerTest} pins it.
 */
public final class FallLedger {
    public static final double FREE_BLOCKS = 3.0D;
    public static final double SHARE = 0.012D;
    public static final double CAP = 0.25D;

    private FallLedger() {}

    /** What a landing deals after closing {@code closed} blocks toward the core, at damage stat {@code damage}. */
    public static double damage(double closed, double damage) {
        return closed <= FREE_BLOCKS ? 0.0D : Math.min(CAP, (closed - FREE_BLOCKS) * SHARE) * damage;
    }

    /**
     * One body's fall. While it touches something - the ground, a wall, the core itself - its
     * distance to the core is the baseline; once airborne the baseline keeps the farthest it got, so
     * a body thrown outward and falling back is billed for all of the way back.
     */
    public static final class Track {
        private double baseline = Double.NaN;
        private boolean airborne;

        /**
         * One tick: the body is {@code distance} from the core and is or is not touching something.
         * Returns the blocks closed on the tick it lands, and 0 on every other tick.
         */
        public double step(double distance, boolean touching) {
            if (Double.isNaN(baseline)) {
                baseline = distance;
                airborne = !touching;
                return 0.0D;
            }
            if (!touching) {
                airborne = true;
                baseline = Math.max(baseline, distance);
                return 0.0D;
            }
            double closed = airborne ? Math.max(0.0D, baseline - distance) : 0.0D;
            airborne = false;
            baseline = distance;
            return closed;
        }

        public boolean airborne() {
            return airborne;
        }
    }
}
