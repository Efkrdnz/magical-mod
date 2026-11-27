package com.efkrdnz.magical.beast.wolf;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.BeastRole;
import com.efkrdnz.magical.magic.physics.SpellNature;

/**
 * Every number of the Thunderhorn Wolf, indexed by rank (Feral first). Pure, pinned by
 * ThunderhornRulesTest. The rule: lightning runs between wolves and along the path each one ran.
 *
 * <p>Every hit is written as a share of the rank's heavy hit (the rank's base times the pack role), so
 * one change to {@link BeastRank} or {@link BeastRole} moves the whole kit together.
 */
public final class ThunderhornRules {
    private ThunderhornRules() {
    }

    public static final BeastRole ROLE = BeastRole.PACK;

    /**
     * How much of a Thunderhorn's damage is body rather than rule: the bite and the dash against
     * bolts, strikes, arcs, trails and the Overcharge. It is what an age's health balances against.
     */
    public static final double PHYSICAL_SHARE = 0.35;

    /** A Grizzled wolf holds its quarry between these, and backs off inside BACK_OFF while its horns are lit. */
    public static final double HOLD_NEAR = 8.0;
    public static final double HOLD_FAR = 14.0;
    public static final double BACK_OFF = 4.0;
    /** A Yearling casts only past this: inside it, it would rather bite. */
    public static final double YEARLING_CASTS_FROM = 6.0;

    public static final BeastElement ELEMENT = BeastElement.of(
            SpellNature.mask(SpellNature.PLASMA, SpellNature.COMBUSTION, SpellNature.HEAT),
            SpellNature.GROUNDED.bit());

    /** The model stands 24 px at the hump: 1.5 blocks at scale 1. */
    public static final double MODEL_SHOULDER = 1.5;
    /** The shoulder heights the design asks for, in blocks. */
    private static final double[] SHOULDER = {0.8, 1.1, 1.6, 2.3, 3.2};

    /** Blocks a wolf steps up without a jump, per rank (vanilla's mobs step 0.6). */
    private static final double[] STEP = {0.6, 0.6, 1.0, 1.0, 1.5};

    /** Knockback resistance: a bigger wolf is harder to shove. */
    private static final double[] KNOCKBACK = {0.0, 0.0, 0.2, 0.4, 0.6};

    /** Vanilla wolf pace; the rank's factor goes on top. */
    public static final double BASE_SPEED = 0.3;

    /** Levels of the horn gauge: the longest horn's segment count at that rank. */
    private static final int[] HORN_LEVELS = {3, 4, 4, 5, 6};
    /** Ticks for one dark level to relight; the clock restarts on every spend. */
    private static final int[] RELIGHT_TICKS = {100, 90, 80, 70, 60};

    /** Bolts spat at once: the Dire's forks in two. */
    private static final int[] BOLTS = {1, 2, 2, 2, 2};
    /** Degrees between the two forks. */
    public static final float FORK_SPREAD = 14.0F;
    /** Strikes called at once: from the Dire, three march in a line. */
    private static final int[] STRIKES = {1, 3, 3, 3, 3};
    /** Blocks between marching strikes, and ticks between one landing and the next. */
    public static final double STRIKE_STEP = 2.5;
    public static final int STRIKE_STAGGER = 5;
    /** Radius a strike hurts in. */
    public static final double STRIKE_RADIUS = 1.6;

    /** Dash length in blocks; the Feral has none, the Apex steps as lightning instead. */
    private static final double[] DASH = {0, 6, 10, 10, 0};
    /** The windup a dash shows before it goes (the dash_windup animation is 10 ticks). */
    public static final int DASH_WINDUP = 10;
    /** The dash itself (the dash animation is 9 ticks). */
    public static final int DASH_TICKS = 9;
    /** How long a trail left by a dash or a step stays live: from the Elder. */
    private static final int[] TRAIL_TICKS = {0, 0, 40, 60, 60};
    /** How long struck ground stays charged: from the Elder. */
    private static final int[] CHARGED_GROUND_TICKS = {0, 0, 60, 60, 60};

    /** Pack arcs: from the Elder, lightning jumps between wolves within this many blocks. */
    public static final double ARC_RANGE = 10.0;
    public static final int ARC_INTERVAL = 20;
    /** How near the line between two wolves a body must stand to be caught. */
    public static final double ARC_WIDTH = 0.9;

    /** Bodies a hit chains on to: from the Ancient. The Apex's chain comes back down it. */
    private static final int[] CHAIN = {0, 0, 0, 3, 6};
    public static final double CHAIN_REACH = 6.0;

    /** The Ancient dodges once every 3 s; the Apex up to 4 in a row before the same wait. */
    private static final int[] DODGES_IN_A_ROW = {0, 0, 0, 1, 4};
    public static final int DODGE_COOLDOWN = 60;
    public static final double DODGE_STEP = 4.0;

    /** Apex steps: 3-5 instant zigzag legs in half a second. */
    public static final int ZIGZAG_MIN = 3;
    public static final int ZIGZAG_MAX = 5;
    public static final int ZIGZAG_TICKS = 10;
    public static final double ZIGZAG_LEG = 3.5;
    /** Degrees each leg swings off the line to the target. */
    public static final float ZIGZAG_SWING = 35.0F;

    /** Overcharge: every trail still hanging detonates at once, 1.6 s into the 2.2 s animation. */
    public static final int OVERCHARGE_TICKS = 44;
    public static final int OVERCHARGE_DETONATE = 32;
    public static final int OVERCHARGE_COOLDOWN = 400;
    /** Trails it wants hanging before it bothers. */
    public static final int OVERCHARGE_MIN_TRAILS = 2;

    /**
     * The aura of arcs crackling round the body, 0 to 1 at full horns: faint at the Elder, strong at
     * the Ancient, constant at the Apex. It dims with the horns and is gone when they are dark, so
     * the aura is the gauge read from a distance.
     */
    private static final double[] AURA = {0.0, 0.0, 0.35, 0.7, 1.0};

    /**
     * Streaks: from the Elder a hunting wolf crosses ground at lightning speed, in legs of
     * {@link #STREAK_LEG} blocks a tick, to a flank of its quarry, leaving a bright trail that hurts
     * nobody. It needs a lit horn and spends none - dark horns, and it runs like a wolf.
     */
    private static final double[] STREAK = {0, 0, 6, 8, 12};
    private static final int[] STREAK_COOLDOWN = {0, 0, 70, 50, 25};
    public static final double STREAK_LEG = 4.5;
    public static final int STREAK_TRAIL_TICKS = 14;
    /** How far to the side of its quarry a streak ends, before its own half-width. */
    public static final double STREAK_FLANK_MIN = 2.5;
    public static final double STREAK_FLANK_SPREAD = 3.0;

    /**
     * The Bolt Lance: from the Dire the wolf <b>becomes</b> its own lightning, runs straight through
     * its quarry at {@link #LANCE_SPEED} blocks a tick and comes out {@link #LANCE_PIERCE} blocks the
     * far side. It is lightning while it runs, so nothing touches it then. The Ancient comes straight
     * back through (two passes), the Apex runs three passes that cross in the quarry like a star.
     */
    private static final int[] LANCE_PASSES = {0, 1, 1, 2, 3};
    /** The most one pass runs, start to finish. */
    private static final double[] LANCE_RANGE = {0, 12, 16, 20, 24};
    public static final int LANCE_WINDUP = 12;
    public static final double LANCE_SPEED = 3.0;
    public static final double LANCE_PIERCE = 3.0;
    /** Ticks it hangs, a ball of lightning, between one pass and the next. */
    public static final int LANCE_HANG = 3;
    /** How near the line a body must be to be run through. */
    public static final double LANCE_WIDTH = 0.6;
    public static final int LANCE_COOLDOWN = 100;
    /** On the quarry, and on anything else the line runs through. */
    public static final double LANCE_SHARE = 1.1;
    public static final double LANCE_GRAZE_SHARE = 0.5;

    /**
     * Skyfall: from the Ancient the wolf goes up as lightning, hangs in the sky while the ground
     * under its quarry crackles - the mark follows the quarry and stops {@link #SKYFALL_LOCK} ticks
     * before it lands - and comes down as the strike.
     */
    public static final int SKYFALL_WINDUP = 10;
    public static final double SKYFALL_HEIGHT = 22.0;
    /** The least sky it needs over itself to go up at all. */
    public static final double SKYFALL_MIN_ROOM = 6.0;
    public static final int SKYFALL_LOCK = 8;
    public static final double SKYFALL_RADIUS = 3.0;
    public static final double SKYFALL_SHARE = 1.6;
    /** Ticks it lies low after it lands: the opening. */
    public static final int SKYFALL_RECOVER = 14;
    public static final int SKYFALL_COOLDOWN = 240;

    /** A lightning rod draws strikes within this many blocks; an Ancient's or Apex's melts it. */
    public static final double ROD_REACH = 12.0;

    /** The moment in each animation the effect lands, in ticks (the model's "Event at" column). */
    public static final int BITE_HIT = 6;
    public static final int BITE_TICKS = 12;
    public static final int SPIT_RELEASE = 9;
    public static final int SPIT_TICKS = 18;
    public static final int CALL_TICKS = 32;

    /** Shares of the heavy hit. */
    public static final double BITE_SHARE = 0.5;
    public static final double BOLT_SHARE = 0.6;
    public static final double STRIKE_SHARE = 1.0;
    public static final double DASH_SHARE = 0.5;
    public static final double TRAIL_SHARE = 0.15;
    public static final double GROUND_SHARE = 0.1;
    public static final double ARC_SHARE = 0.2;
    public static final double CHAIN_SHARE = 0.5;
    public static final double OVERCHARGE_SHARE = 0.8;

    /** A dead wolf lies this long before it goes (the death animation is 32 ticks). */
    public static final int CORPSE_TICKS = 40;

    private static int at(int[] table, BeastRank rank) {
        return table[rank.ordinal()];
    }

    private static double at(double[] table, BeastRank rank) {
        return table[rank.ordinal()];
    }

    public static double shoulder(BeastRank rank) {
        return at(SHOULDER, rank);
    }

    /** The base of vanilla's scale attribute that puts the shoulder where the design says. */
    public static double scale(BeastRank rank) {
        return shoulder(rank) / MODEL_SHOULDER;
    }

    /**
     * Step height: the scale attribute does not move it, so a rank sets it too, or a wolf three
     * blocks at the shoulder is stopped by a single block.
     */
    public static double stepHeight(BeastRank rank) {
        return at(STEP, rank);
    }

    public static double knockbackResistance(BeastRank rank) {
        return at(KNOCKBACK, rank);
    }

    // ------------------------------------------------------------------ ages

    public static double scale(BeastRank rank, BeastAge age) {
        return scale(rank) * age.size();
    }

    public static double shoulder(BeastRank rank, BeastAge age) {
        return shoulder(rank) * age.size();
    }

    public static double maxHealth(BeastRank rank, BeastAge age) {
        return maxHealth(rank) * age.healthFactor(PHYSICAL_SHARE);
    }

    public static double speed(BeastRank rank, BeastAge age) {
        return speed(rank) * age.speed();
    }

    /** A body hit (bite, dash) at its share of the heavy hit. */
    public static double physicalHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.physicalHit();
    }

    /** A spell hit (bolt, strike, arc, trail, chain, Overcharge) at its share of the heavy hit. */
    public static double spellHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.spellHit();
    }

    public static int relightTicks(BeastRank rank, BeastAge age) {
        return BeastAge.ticks(relightTicks(rank), age.spellClock());
    }

    public static int streakCooldown(BeastRank rank, BeastAge age) {
        return BeastAge.ticks(streakCooldown(rank), age.physicalClock());
    }

    // ------------------------------------------------------------------

    public static double maxHealth(BeastRank rank) {
        return ROLE.health(rank);
    }

    public static double heavyHit(BeastRank rank) {
        return ROLE.heavyHit(rank);
    }

    public static double hit(BeastRank rank, double share) {
        return heavyHit(rank) * share;
    }

    public static double speed(BeastRank rank) {
        return BASE_SPEED * rank.speed();
    }

    public static int hornLevels(BeastRank rank) {
        return at(HORN_LEVELS, rank);
    }

    public static int relightTicks(BeastRank rank) {
        return at(RELIGHT_TICKS, rank);
    }

    public static int bolts(BeastRank rank) {
        return at(BOLTS, rank);
    }

    public static int strikes(BeastRank rank) {
        return at(STRIKES, rank);
    }

    public static double dash(BeastRank rank) {
        return at(DASH, rank);
    }

    public static boolean dashes(BeastRank rank) {
        return dash(rank) > 0;
    }

    /** Only the Apex moves as lightning. */
    public static boolean zigzags(BeastRank rank) {
        return rank.isApex();
    }

    public static int trailTicks(BeastRank rank) {
        return at(TRAIL_TICKS, rank);
    }

    public static int chargedGroundTicks(BeastRank rank) {
        return at(CHARGED_GROUND_TICKS, rank);
    }

    public static boolean arcs(BeastRank rank) {
        return rank.compareTo(BeastRank.ELDER) >= 0;
    }

    public static int chain(BeastRank rank) {
        return at(CHAIN, rank);
    }

    /** The Apex's chain runs back down to where it began. */
    public static boolean chainReturns(BeastRank rank) {
        return rank.isApex();
    }

    public static int dodgesInARow(BeastRank rank) {
        return at(DODGES_IN_A_ROW, rank);
    }

    /** From the Ancient, a strike drawn to a rod melts it (only with mobGriefing on). */
    public static boolean meltsRods(BeastRank rank) {
        return rank.compareTo(BeastRank.ANCIENT) >= 0;
    }

    /** The aura at this rank with {@code charges} of the horns lit: 0 when they are dark. */
    public static double aura(BeastRank rank, int charges) {
        int levels = hornLevels(rank);
        if (charges <= 0 || levels <= 0) {
            return 0.0;
        }
        double lit = Math.min(1.0, charges / (double) levels);
        return at(AURA, rank) * (0.25 + 0.75 * lit);
    }

    public static double streak(BeastRank rank) {
        return at(STREAK, rank);
    }

    public static boolean streaks(BeastRank rank) {
        return streak(rank) > 0;
    }

    public static int streakCooldown(BeastRank rank) {
        return at(STREAK_COOLDOWN, rank);
    }

    public static int lancePasses(BeastRank rank) {
        return at(LANCE_PASSES, rank);
    }

    public static boolean lances(BeastRank rank) {
        return lancePasses(rank) > 0;
    }

    public static double lanceRange(BeastRank rank) {
        return at(LANCE_RANGE, rank);
    }

    /**
     * Degrees each later pass turns from the first, about the quarry: the Ancient's comes straight
     * back (180), the Apex's three cross at 120 apart, so the lines through the quarry are a star.
     */
    public static double lanceTurn(BeastRank rank) {
        return lancePasses(rank) >= 3 ? 120.0 : 180.0;
    }

    /** Ticks a pass of this length takes, at the lance's speed. */
    public static int lanceTicks(double length) {
        return Math.max(1, (int) Math.ceil(length / LANCE_SPEED));
    }

    /** A pass starts this far back from the middle of the quarry and ends as far beyond it. */
    public static double lanceReach(double wolfWidth, double quarryWidth) {
        return (wolfWidth + quarryWidth) * 0.5 + LANCE_PIERCE;
    }

    public static boolean skyfalls(BeastRank rank) {
        return rank.compareTo(BeastRank.ANCIENT) >= 0;
    }

    /** How long it hangs in the sky: the rank's warning, never under a strike's howl. */
    public static int skyfallHang(BeastRank rank) {
        return Math.max(16, rank.warningTicks());
    }

    public static double skyfallRadius(BeastRank rank, BeastAge age) {
        return SKYFALL_RADIUS + 0.5 * scale(rank, age);
    }

    /** How many zigzag legs a step takes, from a roll in [0, 1). */
    public static int zigzagLegs(double roll) {
        return ZIGZAG_MIN + (int) Math.floor(roll * (ZIGZAG_MAX - ZIGZAG_MIN + 1));
    }
}
