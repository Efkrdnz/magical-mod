package com.efkrdnz.magical.magic.apex;

/**
 * Ten Thousand Years as a table: what a surface block is, and what one wave of aging makes of it.
 * Pure, and kept apart from {@link ApexGround} and {@link ApexHeat} so aging can never change how
 * Judgement or the Meridian burn and freeze.
 *
 * <p>The ground ages one step a wave down a chain that ends in dust that stays: stone to cobble to
 * gravel to sand, grass to dirt to coarse dirt to sand, masonry cracks first. Nothing in the ground
 * ever becomes air. Vegetation is the one exception: a leaf, a plant or a crop withers, and where a
 * dead bush cannot stand it is gone, because vanilla has no dead leaf and a dead bush does not hang
 * in the air. Withering moves no ground and starts no fall.
 */
public final class ApexDecay {
    /** What a surface block counts as for aging. */
    public enum Kind {
        STONE, POLISHED, MASONRY, CRACKED_MASONRY, COBBLE, GRAVEL, SANDSTONE,
        GRASS, DIRT, COARSE, SAND,
        LOG, STRIPPED_LOG, LEAVES, PLANT, CROP, DEAD,
        COPPER, ANVIL, SNOW_LAYER, FLUID, OTHER
    }

    /** What one wave does to a cell. */
    public enum Outcome { NONE, BASE_STONE, CRACKED, COBBLE, GRAVEL, SAND, DIRT, COARSE_DIRT, STRIPPED, NEXT_COPPER, NEXT_ANVIL, WITHER }

    /** What a column's walk did, for the ledger. */
    public enum Ground {
        /** Its chunk was not loaded: nothing was read. */
        UNLOADED,
        /** The ground there does not age (or a step was refused). */
        STILL,
        /** The ground took a step and has more to go. */
        AGED,
        /** The ground took the step that ended its chain: this cast made it dust. */
        ENDED,
        /** The ground was already at the end of its chain when it was read. */
        AT_END
    }

    private ApexDecay() {}

    /** One wave's step for a kind. */
    public static Outcome age(Kind kind) {
        return switch (kind) {
            case STONE, CRACKED_MASONRY -> Outcome.COBBLE;
            case POLISHED -> Outcome.BASE_STONE;
            case MASONRY -> Outcome.CRACKED;
            case COBBLE -> Outcome.GRAVEL;
            case GRAVEL, SANDSTONE, COARSE -> Outcome.SAND;
            case GRASS -> Outcome.DIRT;
            case DIRT -> Outcome.COARSE_DIRT;
            case LOG -> Outcome.STRIPPED;
            case COPPER -> Outcome.NEXT_COPPER;
            case ANVIL -> Outcome.NEXT_ANVIL;
            case LEAVES, PLANT, CROP, SNOW_LAYER -> Outcome.WITHER;
            case SAND, STRIPPED_LOG, DEAD, FLUID, OTHER -> Outcome.NONE;
        };
    }

    /**
     * The kind a cell becomes after an outcome, for following a chain. A copper or anvil step keeps
     * the kind (the next stage is the level's to find); a withered cell is dead.
     */
    public static Kind after(Outcome outcome, Kind before) {
        return switch (outcome) {
            case NONE, NEXT_COPPER, NEXT_ANVIL -> before;
            case BASE_STONE -> Kind.STONE;
            case CRACKED -> Kind.CRACKED_MASONRY;
            case COBBLE -> Kind.COBBLE;
            case GRAVEL -> Kind.GRAVEL;
            case SAND -> Kind.SAND;
            case DIRT -> Kind.DIRT;
            case COARSE_DIRT -> Kind.COARSE;
            case STRIPPED -> Kind.STRIPPED_LOG;
            case WITHER -> Kind.DEAD;
        };
    }

    /** What stands on the ground: a column walks through it, stepping each, and goes on down. */
    public static boolean vegetation(Kind kind) {
        return switch (kind) {
            case LOG, STRIPPED_LOG, LEAVES, PLANT, CROP, DEAD, SNOW_LAYER -> true;
            default -> false;
        };
    }

    /** The end of a ground chain: dust. */
    public static boolean chainEnd(Kind kind) {
        return kind == Kind.SAND;
    }

    /**
     * Gravel or sand over a free cell would fall, and a falling block is a cascade the cast never
     * asked for: there it becomes coarse dirt, which stands, and which ends the chain.
     */
    public static Outcome settle(Outcome outcome, boolean belowFree) {
        if (belowFree && (outcome == Outcome.GRAVEL || outcome == Outcome.SAND)) {
            return Outcome.COARSE_DIRT;
        }
        return outcome;
    }

    /** A column's walk as one int: the edits it made and what its ground did. */
    public static int pack(int edits, Ground ground) {
        return Math.max(0, edits) << 3 | ground.ordinal();
    }

    public static int edits(int packed) {
        return packed >>> 3;
    }

    public static Ground ground(int packed) {
        return Ground.values()[packed & 7];
    }
}
