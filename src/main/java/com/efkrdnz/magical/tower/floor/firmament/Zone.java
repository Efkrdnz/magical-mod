package com.efkrdnz.magical.tower.floor.firmament;

/** The Firmament's regions, one biome each, from whole to torn. */
public enum Zone {
    /** The intact land around the arrival. */
    PLATEAU("firmament_plateau"),
    /** Cracked land, the first plates pulling apart. */
    FRACTURES("firmament_fractures"),
    /** Islands drifting at every height. */
    DRIFT("firmament_drift"),
    /** Shattered fragments and the leaning shards. */
    SHARDFIELD("firmament_shardfield"),
    /** The Great Rift and its rim. */
    RIFT("firmament_rift"),
    /** The open air under the land and the sea of light. */
    ABYSS("firmament_abyss");

    /** Below this height every column is the abyss. */
    public static final int ABYSS_BELOW = 230;

    private final String biome;

    Zone(String biome) {
        this.biome = biome;
    }

    public String biome() {
        return biome;
    }

    public static Zone of(double breakage, double rift, int y) {
        if (y < ABYSS_BELOW) {
            return ABYSS;
        }
        if (rift < 1.5) {
            return RIFT;
        }
        if (breakage < 0.15) {
            return PLATEAU;
        }
        if (breakage < 0.45) {
            return FRACTURES;
        }
        return breakage < 0.75 ? DRIFT : SHARDFIELD;
    }
}
