package com.efkrdnz.magical.magic.apex;

/** What cold does to the ground, as {@link ApexHeat} does heat. Pure. */
public final class ApexFrost {
    public enum Outcome { NONE, ICE, OBSIDIAN, SNOW_ON_TOP, AIR }

    public static final double OBSIDIAN_AT = 0.7D;
    public static final double OBSIDIAN_WEIGHT = 0.3D;
    public static final double PLANT_AT = 0.5D;

    private ApexFrost() {}

    public static Outcome chill(ApexGround ground, double cold, double roll) {
        if (cold <= 0.0D) {
            return Outcome.NONE;
        }
        return switch (ground) {
            case WATER -> roll < cold ? Outcome.ICE : Outcome.NONE;
            case LAVA -> cold >= OBSIDIAN_AT && roll < OBSIDIAN_WEIGHT ? Outcome.OBSIDIAN : Outcome.NONE;
            case PLANT -> cold >= PLANT_AT && roll < cold ? Outcome.AIR : Outcome.NONE;
            case GRASS, DIRT, SAND, STONE, CLAY, LOG, STRIPPED_LOG, LEAVES, PACKED_ICE, ICE ->
                    roll < cold ? Outcome.SNOW_ON_TOP : Outcome.NONE;
            case SNOW, OTHER -> Outcome.NONE;
        };
    }
}
