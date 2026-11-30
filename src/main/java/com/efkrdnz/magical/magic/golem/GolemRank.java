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
 * codex's own 1 to 5, so {@link com.efkrdnz.magical.magic.kinesis.Leveled} can read it straight.
 */
public record GolemRank(int rank) {
    public static final int MIN = 1;
    public static final int MAX = 5;

    public GolemRank {
        rank = Math.max(MIN, Math.min(MAX, rank));
    }

    public static GolemRank of(int rank) {
        return new GolemRank(rank);
    }

    private int k() {
        return rank - 1;
    }

    // ---- the body ----

    public float health() {
        return 60.0F * (1 << k());
    }

    public float melee() {
        return 8.0F + 5.0F * k();
    }

    public float armor() {
        return Math.min(20.0F, 4.0F + 3.0F * k());
    }

    public float toughness() {
        return 2.0F * k();
    }

    /** The vanilla {@code SCALE} attribute: hit box, model and step all grow with it. */
    public float scale() {
        return 1.0F + 0.3F * k();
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
        return new BlastSpec(attribute, melee() * 0.9F, 3.0F + 1.25F * k(), destruction, 1.2F + 0.5F * k());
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
        return new BlastSpec(attribute, melee() * 0.55F, 1.5F + 0.5F * k(), 0.0F, 0.7F + 0.25F * k());
    }

    // ---- the death: what is left of it goes all at once ----

    public BlastSpec death(MagicAttribute attribute, boolean griefing) {
        float destruction = griefing ? 1.5F + 1.5F * k() : 0.0F;
        return new BlastSpec(attribute, melee() * 2.0F, 5.0F + 2.5F * k(), destruction, 2.5F + 2.0F * k());
    }
}
