package com.efkrdnz.magical.beast.lion;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.BeastRole;
import com.efkrdnz.magical.magic.physics.SpellNature;

/**
 * Every number of the Ashmane Lion, indexed by rank (Feral first). Pure, pinned by AshmaneRulesTest.
 * The rule: the mane is its fire ({@link Mane}). It grows as the lion burns things and is spent by
 * roaring; water halves it.
 *
 * <p>Every hit is a share of the rank's heavy hit (the hunter role is the rank's base), and every
 * hit of fire is scaled again by the mane ({@link Mane#fireScale}).
 */
public final class AshmaneRules {
    private AshmaneRules() {
    }

    public static final BeastRole ROLE = BeastRole.HUNTER;

    /** Fire and heat; water douses it. */
    public static final BeastElement ELEMENT = BeastElement.of(
            SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT), SpellNature.LIQUID.bit());
    /** A spent mane keeps nothing of its fire: it resists nothing, and water still bites. */
    public static final BeastElement SPENT = BeastElement.of(0, SpellNature.LIQUID.bit());

    /** Half its damage is body (claws, the leap), half fire (ember, roar, ground, ring, heat). */
    public static final double PHYSICAL_SHARE = 0.5;

    /** The model stands 22 px at the shoulder: 1.4 blocks at scale 1. */
    public static final double MODEL_SHOULDER = 1.4;
    private static final double[] SHOULDER = {1.0, 1.4, 2.0, 2.8, 3.8};
    private static final double[] STEP = {0.6, 0.6, 1.0, 1.0, 1.5};
    /** A big cat's pace; the rank's factor goes on top. */
    public static final double BASE_SPEED = 0.3;

    // ---------------------------------------------------------------- shares of the heavy hit

    public static final double SWIPE_SHARE = 0.5;
    public static final double EMBER_SHARE = 0.5;
    public static final double ROAR_SHARE = 0.6;
    public static final double LEAP_SHARE = 0.7;
    /** A pulse of burning ground, every {@link #GROUND_PULSE} ticks. */
    public static final double GROUND_SHARE = 0.1;
    public static final double RING_SHARE = 1.0;
    /** The Apex's heat field, a second. */
    public static final double HEAT_SHARE = 0.05;

    /** Ticks a body burns for, by what set it alight. */
    public static final int SWIPE_BURN = 60;
    public static final int EMBER_BURN = 80;
    public static final int ROAR_BURN = 100;
    public static final int GROUND_BURN = 40;
    public static final int RING_BURN = 160;
    public static final int HEAT_BURN = 40;

    // ---------------------------------------------------------------- moves

    /** swipe_left / swipe_right are 0.7 s; the claw lands at 0.35 s. */
    public static final int SWIPE_TICKS = 14;
    public static final int SWIPE_HIT = 7;
    /** spit_ember is 0.7 s; the ember leaves at 0.35 s. */
    public static final int SPIT_TICKS = 14;
    public static final int SPIT_RELEASE = 7;
    /** roar is 1.6 s; its cone burns from 0.5 s to 1.35 s. */
    public static final int ROAR_TICKS = 32;
    public static final int ROAR_FROM = 10;
    public static final int ROAR_UNTIL = 27;
    /** Half the roar's cone, in degrees. */
    public static final double ROAR_HALF_ANGLE = 35.0;
    private static final double[] ROAR_RANGE = {0, 8, 10, 12, 14};
    /** leap_windup is 0.5 s and holds; leap is 1.0 s, off the ground at 0.12 s, down at 0.65 s. */
    public static final int LEAP_WINDUP = 10;
    public static final int LEAP_TICKS = 20;
    public static final int LEAP_OFF = 2;
    public static final int LEAP_LAND = 13;
    private static final double[] LEAP = {0, 0, 10, 12, 14};
    /** answer_fire is 1.0 s; the fire is taken at 0.3 s, then it roars. */
    public static final int ANSWER_TICKS = 20;
    public static final int ANSWER_TAKES = 6;
    public static final int ANSWER_COOLDOWN = 120;
    /** doused is 1.4 s. */
    public static final int DOUSED_TICKS = 28;
    /** sun_roar is 2.6 s; the ring rises at 1.3 s. */
    public static final int SUN_TICKS = 52;
    public static final int SUN_RING = 26;

    /** Burning ground: how long it burns, how often it bites, how wide it is at scale 1. */
    public static final int GROUND_LIFE = 100;
    public static final int GROUND_PULSE = 10;
    public static final double GROUND_RADIUS = 2.0;

    /** The Apex's heat field reaches this far past 3 blocks per unit of scale. */
    public static final int HEAT_PULSE = 20;

    /** Cooldowns in ticks, before the age's clocks. */
    public static final int SWIPE_COOLDOWN = 14;
    public static final int SPIT_COOLDOWN = 40;
    public static final int ROAR_COOLDOWN = 100;
    public static final int LEAP_COOLDOWN = 80;
    public static final int SUN_COOLDOWN = 400;

    /**
     * The Blaze Rush: from the Dire the lion sprints straight through its quarry wreathed in its own
     * fire, bowling aside and setting alight everything on the line, and leaves a line of burning
     * ground behind it. It costs {@link #RUSH_MANE} of the mane, so a spent lion cannot rush.
     */
    private static final double[] RUSH = {0, 10, 12, 14, 16};
    public static final int RUSH_WINDUP = 8;
    public static final double RUSH_SPEED = 1.2;
    /** Blocks it runs on past the quarry. */
    public static final double RUSH_PIERCE = 3.0;
    public static final double RUSH_SHARE = 0.7;
    public static final double RUSH_MANE = 2.0;
    /** A burning patch every this many blocks of the run. */
    public static final double RUSH_PATCH_EVERY = 3.0;
    public static final int RUSH_BURN = 100;
    public static final int RUSH_COOLDOWN = 120;

    /** The death animation is 2.0 s and does its own fall. */
    public static final int CORPSE_TICKS = 45;

    // ---------------------------------------------------------------- by rank

    private static int i(BeastRank rank) {
        return rank.number() - 1;
    }

    public static double shoulder(BeastRank rank) {
        return SHOULDER[i(rank)];
    }

    public static double shoulder(BeastRank rank, BeastAge age) {
        return shoulder(rank) * age.size();
    }

    public static double scale(BeastRank rank) {
        return shoulder(rank) / MODEL_SHOULDER;
    }

    public static double scale(BeastRank rank, BeastAge age) {
        return scale(rank) * age.size();
    }

    public static double stepHeight(BeastRank rank) {
        return STEP[i(rank)];
    }

    public static double maxHealth(BeastRank rank) {
        return ROLE.health(rank);
    }

    public static double maxHealth(BeastRank rank, BeastAge age) {
        return maxHealth(rank) * age.healthFactor(PHYSICAL_SHARE);
    }

    public static double speed(BeastRank rank) {
        return BASE_SPEED * rank.speed();
    }

    public static double speed(BeastRank rank, BeastAge age) {
        return speed(rank) * age.speed();
    }

    public static double heavyHit(BeastRank rank) {
        return ROLE.heavyHit(rank);
    }

    public static double hit(BeastRank rank, double share) {
        return heavyHit(rank) * share;
    }

    public static double physicalHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.physicalHit();
    }

    /** A hit of fire, as the age deals it and the mane feeds it. */
    public static double fireHit(BeastRank rank, BeastAge age, double share, double mane) {
        return hit(rank, share) * age.spellHit() * Mane.fireScale(mane);
    }

    public static boolean roars(BeastRank rank) {
        return roarRange(rank) > 0;
    }

    public static double roarRange(BeastRank rank) {
        return ROAR_RANGE[i(rank)];
    }

    public static double rush(BeastRank rank) {
        return RUSH[i(rank)];
    }

    public static boolean rushes(BeastRank rank) {
        return rush(rank) > 0;
    }

    /** The longest a rush may run: through a quarry {@code gap} away and on past it, never past the rank's length. */
    public static double rushLength(BeastRank rank, double gap) {
        return Math.min(rush(rank), gap + RUSH_PIERCE);
    }

    public static boolean leaps(BeastRank rank) {
        return leap(rank) > 0;
    }

    public static double leap(BeastRank rank) {
        return LEAP[i(rank)];
    }

    /** From the Elder it takes mane from burning ground. */
    public static boolean feedsOnGround(BeastRank rank) {
        return rank.number() >= 3;
    }

    /** From the Ancient a fire spell feeds the mane and it roars back. */
    public static boolean answersFire(BeastRank rank) {
        return rank.number() >= 4;
    }

    /** The Apex: white mane, a heat field, immune to fire, the Sun Roar. */
    public static boolean sunRoars(BeastRank rank) {
        return rank.isApex();
    }

    public static boolean heatField(BeastRank rank) {
        return rank.isApex();
    }

    /** How far the heat field reaches. */
    public static double heatRadius(BeastRank rank) {
        return 3.0 + scale(rank);
    }

    public static double groundRadius(BeastRank rank) {
        return GROUND_RADIUS * Math.max(0.75, Math.sqrt(scale(rank)));
    }

    public static double swipeReach(BeastRank rank) {
        return 1.0 + 0.4 * scale(rank);
    }

    /** Where the leap's landing burns and crushes. */
    public static double landingRadius(BeastRank rank) {
        return 1.5 + 0.5 * scale(rank);
    }
}
