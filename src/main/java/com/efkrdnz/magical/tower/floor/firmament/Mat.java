package com.efkrdnz.magical.tower.floor.firmament;

/** What the Firmament is made of. {@code FirmamentPalette} turns each into a block. */
public enum Mat {
    AIR,
    // the land's own stone, vanilla
    STARMOSS,
    CALCITE,
    TUFF,
    DRIPSTONE,
    SMOOTH_BASALT,
    DEEPSLATE,
    COBBLED_DEEPSLATE,
    AMETHYST,
    BLACKSTONE,
    // the tear
    VEINED_STONE,
    VEINED_DEEPSLATE,
    TORN_CRUST,
    SEAM_STONE,
    RIFT_CRYSTAL,
    RIFT_LIGHT,
    // water
    WATER,
    UPFALL,
    // flora
    GLIMMER_GRASS,
    FROND_LOWER,
    FROND_UPPER,
    CRYSTAL_SHRUB,
    VEIL_VINE;

    public boolean solid() {
        return switch (this) {
            case AIR, WATER, UPFALL, RIFT_LIGHT, GLIMMER_GRASS, FROND_LOWER, FROND_UPPER, CRYSTAL_SHRUB, VEIL_VINE -> false;
            default -> true;
        };
    }
}
