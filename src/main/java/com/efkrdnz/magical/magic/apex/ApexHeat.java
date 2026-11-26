package com.efkrdnz.magical.magic.apex;

/**
 * What heat does to the ground, as a table: each kind has a threshold, and past it a cell goes with a
 * chance of the (patchy) heat times a weight. Pure - the level side maps kinds and outcomes to blocks.
 */
public final class ApexHeat {
    public enum Outcome { NONE, GLASS, DIRT, COARSE_DIRT, MAGMA, TERRACOTTA, AIR, MELT, EVAPORATE, BURN_AWAY, STRIPPED }

    public static final double GLASS_AT = 0.35D;
    public static final double DIRT_AT = 0.10D;
    public static final double COARSE_AT = 0.45D;
    public static final double MAGMA_AT = 0.75D;
    public static final double MAGMA_WEIGHT = 0.7D;
    public static final double TERRACOTTA_AT = 0.5D;
    public static final double PACKED_MELT_AT = 0.4D;
    public static final double EVAPORATE_AT = 0.3D;
    public static final double LEAVES_AT = 0.15D;
    public static final double STRIP_AT = 0.3D;
    public static final double LOG_ASH_AT = 0.8D;
    public static final double LOG_ASH_WEIGHT = 0.5D;
    public static final double PLANT_AT = 0.05D;

    private ApexHeat() {}

    /**
     * @param heat the patchy heat at the cell, 0..1
     * @param roll the cell's roll, 0..1
     * @param certainty a floor on the chance grass is scorched and a plant burnt (0 for none):
     *                  Judgement makes its inner scar near-certain so it reads from above, so a
     *                  certainty also waives the threshold
     */
    public static Outcome burn(ApexGround ground, double heat, double roll, double certainty) {
        if (heat <= 0.0D) {
            return Outcome.NONE;
        }
        return switch (ground) {
            case SAND -> heat >= GLASS_AT && roll < heat ? Outcome.GLASS : Outcome.NONE;
            case GRASS -> (heat >= DIRT_AT || certainty > 0.0D) && roll < Math.max(heat, certainty)
                    ? heat >= COARSE_AT ? Outcome.COARSE_DIRT : Outcome.DIRT : Outcome.NONE;
            case DIRT -> heat >= COARSE_AT && roll < heat ? Outcome.COARSE_DIRT : Outcome.NONE;
            case STONE -> heat >= MAGMA_AT && roll < heat * MAGMA_WEIGHT ? Outcome.MAGMA : Outcome.NONE;
            case CLAY -> heat >= TERRACOTTA_AT && roll < heat ? Outcome.TERRACOTTA : Outcome.NONE;
            case SNOW -> roll < heat ? Outcome.AIR : Outcome.NONE;
            case ICE -> roll < heat ? Outcome.MELT : Outcome.NONE;
            case PACKED_ICE -> heat >= PACKED_MELT_AT && roll < heat ? Outcome.MELT : Outcome.NONE;
            case WATER -> heat >= EVAPORATE_AT && roll < heat ? Outcome.EVAPORATE : Outcome.NONE;
            case LEAVES -> heat >= LEAVES_AT && roll < heat ? Outcome.BURN_AWAY : Outcome.NONE;
            case LOG -> heat >= LOG_ASH_AT && roll < heat * LOG_ASH_WEIGHT ? Outcome.BURN_AWAY
                    : heat >= STRIP_AT && roll < heat ? Outcome.STRIPPED : Outcome.NONE;
            case STRIPPED_LOG -> heat >= LOG_ASH_AT && roll < heat * LOG_ASH_WEIGHT ? Outcome.BURN_AWAY : Outcome.NONE;
            case PLANT -> (heat >= PLANT_AT || certainty > 0.0D) && roll < Math.max(heat, certainty) ? Outcome.AIR : Outcome.NONE;
            case LAVA, OTHER -> Outcome.NONE;
        };
    }
}
