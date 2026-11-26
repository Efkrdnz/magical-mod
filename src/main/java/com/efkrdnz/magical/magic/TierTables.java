package com.efkrdnz.magical.magic;

/**
 * The tier-indexed numbers that are about rarity and penalty rather than power.
 *
 * <p>Each was a formula of the tier written out where it was used. They are tables here because
 * the tier shift moved the roster down without moving any of these: a demotion must not hand out
 * buffs, so a skill that took long to Envy, paid well when devoured or turned up late in the tower
 * keeps doing so at its new number. A table says that per tier, where a formula would have to be
 * bent to fit it.
 *
 * <p>Every table is indexed by code tier 0..4 (shown as Tier 1..5). A tier past the end reads the
 * last entry. A negative tier is forbidden or Authority magic, which the shift did not touch, so
 * each table names what a negative tier reads rather than borrowing a row.
 */
public final class TierTables {

    /**
     * Weight of each tier when a level-up rolls a skill reward; only tiers with a candidate left
     * take part. Keeps the odds from before the shift: the old lower three rows were 87 of 94 and
     * are Tier 1 now, the old Tier 4 and Tier 5 rows land where they always did.
     */
    static final int[] REWARD_WEIGHTS = {128, 6, 4, 1, 1};

    // The three Envy tables and Gluttony's below are exact for every skill the shift moved out of the
    // old Tier 4 and Tier 5; the old Tier 1-3 rows share one Tier 1 row now, the old Tier 2 one.

    /** Percent chance a full Envy gauge actually awakens the skill. */
    static final int[] ENVY_CHANCE = {100, 70, 35, 35, 35};

    /** Envy progress a skill needs, before its base mana cost is added on top. */
    static final int[] ENVY_REQUIRED_BASE = {160, 800, 1360, 1360, 1360};

    /** Envy progress per point of damage taken from the skill. */
    static final int[] ENVY_GAIN = {3, 5, 6, 6, 6};

    /** What a forbidden or Authority skill reads on the three Envy tables: the old tier-0 row, as it always did. */
    static final int ENVY_CHANCE_NEGATIVE = 100;
    static final int ENVY_REQUIRED_BASE_NEGATIVE = 80;
    static final int ENVY_GAIN_NEGATIVE = 2;

    /** Gluttony's reward rank for devouring a threat: mana, charge stacks and charge time all scale with it. */
    static final int[] DEVOUR_RANK = {2, 4, 5, 5, 5};
    static final int DEVOUR_RANK_NEGATIVE = 1;

    /** Proficiency a skill's hit earns its caster. */
    static final int[] HIT_PROFICIENCY = {1, 2, 3, 3, 3};
    static final int HIT_PROFICIENCY_NEGATIVE = 1;

    /** The first tower floor whose skill rewards may offer each tier: the old Tier 4 from floor 5, the old Tier 5 from floor 7. */
    static final int[] TOWER_FIRST_FLOOR = {0, 5, 7, 7, 7};

    private TierTables() {}

    public static int rewardWeight(int tier) {
        return at(REWARD_WEIGHTS, Math.max(0, tier));
    }

    public static int envyChance(int tier) {
        return tier < 0 ? ENVY_CHANCE_NEGATIVE : at(ENVY_CHANCE, tier);
    }

    public static int envyRequiredBase(int tier) {
        return tier < 0 ? ENVY_REQUIRED_BASE_NEGATIVE : at(ENVY_REQUIRED_BASE, tier);
    }

    public static int envyGain(int tier) {
        return tier < 0 ? ENVY_GAIN_NEGATIVE : at(ENVY_GAIN, tier);
    }

    /** The threat's raw tier, never a caster's boost: what was devoured is the spell, not who threw it. */
    public static int devourRank(int tier) {
        return tier < 0 ? DEVOUR_RANK_NEGATIVE : at(DEVOUR_RANK, tier);
    }

    public static int hitProficiency(int tier) {
        return tier < 0 ? HIT_PROFICIENCY_NEGATIVE : at(HIT_PROFICIENCY, tier);
    }

    /** The highest tier a floor's skill rewards may offer; tier 0 is offered everywhere. */
    public static int towerMaxTier(int floor) {
        int max = 0;
        for (int tier = 1; tier < TOWER_FIRST_FLOOR.length; tier++) {
            if (floor >= TOWER_FIRST_FLOOR[tier]) {
                max = tier;
            }
        }
        return max;
    }

    private static int at(int[] table, int tier) {
        return table[Math.min(table.length - 1, tier)];
    }
}
