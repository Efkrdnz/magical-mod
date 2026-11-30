package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;

/**
 * How big a golem is, and every number that follows from it. Pure; the attribute never moves a
 * number here except through {@link GolemNature}, so a rank-3 Fire golem and a rank-3 Soul golem are
 * the same weight of stone that behaves differently.
 *
 * <p>The scaling is written as formulas over {@code k = rank - 1} rather than a table, so a sixth
 * rank is one constant away: health doubles a rank (60 to 960), a blow grows by five (8 to 28), the
 * body by three tenths (1.0 to 2.2 blocks of scale), and the three blasts a golem sets off - its slam,
 * its bolts and its death - grow in power with its blow and in size with its body. Rank is the
 * codex's own 1 to 5, so {@link com.efkrdnz.magical.magic.kinesis.Leveled} can read it straight;
 * ranks 6 and 7 are the titans, bosses of two and three attributes, half again bigger than the
 * formula alone would make them and matching the Ascendants' own tiers 6 and 7.
 */
public record GolemRank(int rank) {
    public static final int MIN = 1;
    /** The highest rank of a common golem; above it are the titans. */
    public static final int COMMON_MAX = 5;
    /** The titans' ranks: a titan is 6 or 7. */
    public static final int TITAN_MIN = 6;
    public static final int MAX = 7;
    /** How much bigger a titan is than a common golem of the same rank would be. */
    public static final float TITAN_SCALE = 1.6F;

    public GolemRank {
        rank = Math.max(MIN, Math.min(MAX, rank));
    }

    public static GolemRank of(int rank) {
        return new GolemRank(rank);
    }

    /** Whether a golem of this rank is a titan: a boss of two or three attributes. */
    public static boolean isTitan(int rank) {
        return rank >= TITAN_MIN;
    }

    public boolean titan() {
        return isTitan(rank);
    }

    /** How many attributes a golem of this rank carries: one, or two at rank 6 and three at rank 7. */
    public int attributes() {
        return titan() ? rank - TITAN_MIN + 2 : 1;
    }

    private int k() {
        return rank - 1;
    }

    // ---- the body ----

    /** What it takes to kill it: the health a titan has is more than vanilla lets a body carry. */
    public float health() {
        return 60.0F * (1 << k());
    }

    /** Vanilla's ceiling on {@code max_health}; past it the rest of a rank's health is {@link #fortitude()}. */
    public static final float HEALTH_CAP = 1024.0F;

    /** The {@code max_health} the body is given: its health, held under vanilla's ceiling. */
    public float vitality() {
        return Math.min(health(), HEALTH_CAP);
    }

    /**
     * What a blow is divided by, so a body of {@link #vitality()} lasts as long as one of {@link
     * #health()}: 1 for every common golem, 1.875 and 3.75 for the titans.
     */
    public float fortitude() {
        return health() / vitality();
    }

    /** A blow, and the unit every blast it sets off is measured in: 9 to 33 for ranks 1-5, times its {@link #might()}. */
    public float melee() {
        return (9.0F + 6.0F * k()) * might();
    }

    /** A titan is a boss and hits like one: 1.3 at rank 6, 1.6 at rank 7, 1 for every common golem. */
    public float might() {
        return titan() ? 1.0F + 0.3F * (rank - TITAN_MIN + 1) : 1.0F;
    }

    public float armor() {
        return Math.min(20.0F, 4.0F + 3.0F * k());
    }

    public float toughness() {
        return 2.0F * k();
    }

    /** The vanilla {@code SCALE} attribute: hit box, model and step all grow with it. */
    public float scale() {
        float scale = 1.0F + 0.3F * k();
        return titan() ? scale * TITAN_SCALE : scale;
    }

    public float speed() {
        return 0.25F - 0.01F * k();
    }

    public float knockbackResistance() {
        return Math.min(1.0F, 0.5F + 0.125F * k());
    }

    public int experience() {
        return 10 * (1 << k());
    }

    // ---- the slam: a blast at its own feet, against what is close ----

    /** Ticks between slams. */
    public int slamCooldown() {
        return 120 - 10 * k();
    }

    /** Ticks it rears before the slam lands: the warning a player reads. */
    public int slamWindup() {
        return 16 + 2 * k();
    }

    /** How near a target must be for it to slam rather than swing. */
    public float slamReach() {
        return 3.0F + 0.75F * k();
    }

    public BlastSpec slam(MagicAttribute attribute, boolean griefing) {
        float destruction = griefing ? 0.75F + 0.75F * k() : 0.0F;
        return new BlastSpec(attribute, melee() * 1.1F, 3.0F + 1.25F * k(), destruction, 1.2F + 0.5F * k());
    }

    // ---- the bolt: an orb of its attribute, lobbed at what is far ----

    public int boltCooldown() {
        return 70 - 8 * k();
    }

    public float boltRange() {
        return 24.0F + 4.0F * k();
    }

    /** Blocks a tick a bolt flies. */
    public float boltSpeed() {
        return 0.9F + 0.1F * k();
    }

    public BlastSpec bolt(MagicAttribute attribute) {
        return new BlastSpec(attribute, melee() * 0.7F, 1.5F + 0.5F * k(), 0.0F, 0.7F + 0.25F * k());
    }

    // ---- the death: what is left of it goes all at once ----

    public BlastSpec death(MagicAttribute attribute, boolean griefing) {
        float destruction = griefing ? 1.5F + 1.5F * k() : 0.0F;
        return new BlastSpec(attribute, melee() * 2.5F, 5.0F + 2.5F * k(), destruction, 2.5F + 2.0F * k());
    }
}
