package com.efkrdnz.magical.magic.kinesis;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier a kinesis skill sits at, and the gestures it knows there. Pure: ids are plain paths in the
 * {@code magical} namespace, so {@code KinesisLadderTest} pins it without a bootstrap.
 *
 * <p>A skill's tier is a field of its registered definition and is read by the apex, the counters,
 * forbidden reach and the codex rows, so a signature skill that "climbs" is five skills that share a
 * name, one per rung, and evolving swaps the one a wielder owns for the next. This class is the only
 * place that knows which five belong together.</p>
 *
 * <p>A gesture is a hidden sub-skill (a <em>mode</em> here): it carries a price and a clock and comes
 * with the rung that introduces it, for good.</p>
 */
public final class KinesisLadder {
    /** Rungs per path, Tier 1 to Tier 5 (code tiers 0..4). */
    public static final int RUNGS = 5;

    /**
     * One path: its five rung ids, lowest first, and the modes each rung adds, so
     * {@code introduced.get(r)} is what rung {@code r} brings.
     */
    public record Family(String name, List<String> rungs, List<List<String>> introduced) {
        public Family {
            rungs = List.copyOf(rungs);
            introduced = introduced.stream().map(List::copyOf).toList();
            if (rungs.size() != RUNGS || introduced.size() != RUNGS) {
                throw new IllegalArgumentException(name + " must have " + RUNGS + " rungs");
            }
        }
    }

    public static final Family TELEKINESIS = new Family("telekinesis",
            List.of("telekinesis", "telekinesis_2", "telekinesis_3", "telekinesis_4", "telekinesis_5"),
            List.of(
                    List.of("telekinesis_launch", "telekinesis_whirl", "telekinesis_shake", "telekinesis_brawl"),
                    List.of("telekinesis_clench", "telekinesis_drink_life", "telekinesis_drink_mana"),
                    List.of("telekinesis_clap", "telekinesis_repulse", "telekinesis_pour", "telekinesis_knock", "telekinesis_batter", "telekinesis_guard"),
                    List.of("telekinesis_uproot", "telekinesis_stillness"),
                    List.of("telekinesis_ascension")));

    private static final List<Family> FAMILIES = List.of(TELEKINESIS);

    private KinesisLadder() {}

    public static List<Family> families() {
        return FAMILIES;
    }

    /** The family a rung or a mode belongs to, or null. */
    public static Family familyOf(String path) {
        for (Family family : FAMILIES) {
            if (family.rungs().contains(path)) {
                return family;
            }
            for (List<String> modes : family.introduced()) {
                if (modes.contains(path)) {
                    return family;
                }
            }
        }
        return null;
    }

    /** 0..4 for a ladder rung, -1 for anything else (a mode included). */
    public static int rungOf(String path) {
        for (Family family : FAMILIES) {
            int rung = family.rungs().indexOf(path);
            if (rung >= 0) {
                return rung;
            }
        }
        return -1;
    }

    public static boolean isLadder(String path) {
        return rungOf(path) >= 0;
    }

    /** The rung above, or null at the top or for a non-ladder id. */
    public static String next(String path) {
        Family family = familyOf(path);
        int rung = rungOf(path);
        return family == null || rung < 0 || rung + 1 >= RUNGS ? null : family.rungs().get(rung + 1);
    }

    /** Whether {@code lower} is a strictly lower rung of the same path as {@code higher}. */
    public static boolean isBelow(String lower, String higher) {
        Family family = familyOf(lower);
        return family != null && family == familyOf(higher)
                && rungOf(lower) >= 0 && rungOf(lower) < rungOf(higher);
    }

    /** Every mode a rung knows: those introduced at or below it, in order. Empty for a non-ladder id. */
    public static List<String> modesFor(String ladderPath) {
        Family family = familyOf(ladderPath);
        int rung = rungOf(ladderPath);
        if (family == null || rung < 0) {
            return List.of();
        }
        List<String> modes = new ArrayList<>();
        for (int r = 0; r <= rung; r++) {
            modes.addAll(family.introduced().get(r));
        }
        return List.copyOf(modes);
    }

    // ---- what a rung reaches: every mode reads these off the caster's rung, never its own record ----

    private static final int[] RANGE = {16, 24, 32, 48, 64};
    private static final int[] BODIES = {1, 1, 6, 12, 24};
    private static final float[] FORCE = {1.0F, 1.25F, 1.5F, 1.8F, 2.2F};

    /** Blocks from the eye the hand can take hold at. */
    public static int range(int rung) {
        return RANGE[clampRung(rung)];
    }

    /** How many things one hand holds at once: one, until Hundred Hands. */
    public static int bodies(int rung) {
        return BODIES[clampRung(rung)];
    }

    /** Multiplier on every shove, pull and throw. */
    public static float force(int rung) {
        return FORCE[clampRung(rung)];
    }

    /** A block can be taken from Far Hand (rung 1) on. */
    public static boolean movesBlocks(int rung) {
        return rung >= 1;
    }

    /** Half-width of the clump of blocks a hand tears loose: one block, then three across from Hundred Hands. */
    public static int clumpRadius(int rung) {
        return rung >= 2 ? 1 : 0;
    }

    /**
     * The hardest block a rung can tear loose: stone and ores at Far Hand (3), deepslate at Hundred
     * Hands (5), and from World Lifter anything but what the game calls unbreakable (obsidian is 50).
     */
    public static float maxHardness(int rung) {
        return rung < 1 ? -1.0F : MAX_HARDNESS[clampRung(rung)];
    }

    private static final float[] MAX_HARDNESS = {-1.0F, 3.0F, 5.0F, 50.0F, 50.0F};

    private static int clampRung(int rung) {
        return Math.max(0, Math.min(RUNGS - 1, rung));
    }

    /** The rung a mode first appears at, or -1 if it is not a mode. */
    public static int firstRungOf(String modePath) {
        for (Family family : FAMILIES) {
            for (int r = 0; r < RUNGS; r++) {
                if (family.introduced().get(r).contains(modePath)) {
                    return r;
                }
            }
        }
        return -1;
    }
}
