package com.efkrdnz.magical.beast.bear;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.BeastRole;
import com.efkrdnz.magical.magic.physics.SpellNature;

/**
 * Every number of the Ironclad Bear, indexed by rank (Feral first). Pure, pinned by IroncladRulesTest.
 * The rule: plates. Magic does nothing to its back plate; what plates it has and how they break is
 * {@link PlateArmour}.
 *
 * <p>Every hit is a share of the rank's heavy hit (the rank's base times the brute role), as the
 * Thunderhorn's are, so one change to {@link BeastRank} or {@link BeastRole} moves the whole kit.
 */
public final class IroncladRules {
    private IroncladRules() {
    }

    public static final BeastRole ROLE = BeastRole.BRUTE;

    /** Its element is the ground it stands on; while it is plated nothing is its weakness. */
    public static final BeastElement ELEMENT = BeastElement.of(SpellNature.GROUNDED.bit(), 0);

    /**
     * How much of the bear's damage is body rather than rule: swipes, slams, charges and the Ironfall
     * against the stone ring, the stored release and the thrown plates. An age's health balances on it.
     */
    public static final double PHYSICAL_SHARE = 0.75;

    /** The model stands 31 px at the back: 1.9 blocks at scale 1. */
    public static final double MODEL_BACK = 1.9;
    /** The heights at the back the design asks for, in blocks. */
    private static final double[] BACK = {1.3, 1.8, 2.6, 3.8, 5.5};
    /** Blocks stepped up without a jump: the scale attribute does not move step height. */
    private static final double[] STEP = {0.6, 1.0, 1.0, 1.5, 2.0};

    /** Vanilla polar bear pace; the rank's factor goes on top. */
    public static final double BASE_SPEED = 0.25;

    // ---------------------------------------------------------------- shares of the heavy hit

    public static final double SWIPE_SHARE = 0.5;
    public static final double SLAM_SHARE = 1.0;
    public static final double CHARGE_SHARE = 0.8;
    public static final double RING_SHARE = 0.4;
    public static final double IRONFALL_SHARE = 1.2;
    public static final double THROWN_PLATE_SHARE = 0.3;
    public static final double FALLING_PLATE_SHARE = 0.4;

    // ---------------------------------------------------------------- moves

    /** swipe_left / swipe_right are 0.9 s; the claw lands at 0.45 s. */
    public static final int SWIPE_TICKS = 18;
    public static final int SWIPE_HIT = 9;
    /** rear_slam is 1.8 s, the slam at 1.25 s; the Apex's quick one 1.1 s, the slam at 0.7 s. */
    public static final int SLAM_TICKS = 36;
    public static final int SLAM_AT = 25;
    public static final int QUICK_SLAM_TICKS = 22;
    public static final int QUICK_SLAM_AT = 14;

    /** Radius of the stone ring a slam throws, from the Elder; 0 is none. */
    private static final double[] RING = {0, 0, 7, 9, 12};
    /** Ticks the ring takes to run out to its radius. */
    public static final int RING_TICKS = 14;
    /** How deep the ring's front is: a body this far inside it, or less, is struck as it passes. */
    public static final double RING_BAND = 1.4;
    /** A body this far above the ground the ring runs on is jumped clear of it. */
    public static final double RING_CLEARANCE = 1.2;

    /**
     * The Fault Line: from the Elder a rear-slam splits the ground toward the quarry and on past it,
     * the ground's own stone thrust up in spikes along a front that runs {@link #FAULT_SPEED} blocks a
     * tick. A body on the ground the front passes is struck and thrown up; one in the air is clear.
     * From the Ancient the line ends in an eruption. It edits no block.
     */
    private static final double[] FAULT = {0, 0, 14, 18, 24};
    public static final double FAULT_SPEED = 1.0;
    /** How far either side of the line the spikes reach. */
    public static final double FAULT_WIDTH = 1.3;
    public static final double FAULT_SHARE = 0.9;
    public static final double FAULT_LIFT = 0.8;
    public static final double FAULT_BURST_SHARE = 0.7;
    public static final double FAULT_BURST_RADIUS = 3.0;
    /** The spikes stand this long after the front passes, then sink. */
    public static final int FAULT_HOLD = 12;
    public static final int FAULT_SINK = 8;
    public static final int FAULT_COOLDOWN = 200;

    /** Charge length in blocks; the Feral does not charge. */
    private static final double[] CHARGE = {0, 8, 12, 12, 14};
    /** charge_windup is 0.6 s and holds; the charge goes when it ends. */
    public static final int CHARGE_WINDUP = 12;
    /** Blocks a tick, before the rank's speed. */
    public static final double CHARGE_SPEED = 0.8;
    /** stagger is 1.0 s: what a charge into a wall costs. */
    public static final int STAGGER_TICKS = 20;

    /** brace is 0.4 s and holds; the bear stays down this long. */
    public static final int BRACE_TICKS = 30;
    public static final int BRACE_COOLDOWN = 120;
    /** Braced, a blow to the body lands at this share. */
    public static final double BRACED_TAKES = 0.75;

    /** From the Ancient: how near a cast must be for the bear to turn its back to it, and for how long. */
    public static final double TURN_RANGE = 12.0;
    public static final int TURN_TICKS = 30;

    /** shake_off is 1.3 s; the plates leave at 0.5 s. The Apex's. */
    public static final int SHAKE_TICKS = 26;
    public static final int SHAKE_RELEASE = 10;
    /** A thrown plate flies out this long, hangs, then comes home through the target. */
    public static final int PLATE_OUT_TICKS = 14;
    public static final int PLATE_HANG_TICKS = 10;
    public static final int PLATE_HOME_TICKS = 16;
    /** Plates away longer than this are back whatever became of them (an unloaded chunk). */
    public static final int PLATES_AWAY_LIMIT = 120;

    /** ironfall is 1.6 s: crouch, leap at LEAP, land at LAND; the plates land at PLATES_LAND. */
    public static final int IRONFALL_TICKS = 32;
    public static final int IRONFALL_LEAP = 8;
    public static final int IRONFALL_LAND = 23;
    public static final int IRONFALL_PLATES_LAND = 19;
    public static final double IRONFALL_NEAR = 5.0;
    public static final double IRONFALL_FAR = 16.0;
    /** The ring the plates fall in round the landing, in blocks at scale 1. */
    public static final double IRONFALL_PLATE_RING = 2.2;

    /** Cooldowns in ticks, before the age's clocks. */
    public static final int SWIPE_COOLDOWN = 16;
    public static final int SLAM_COOLDOWN = 80;
    public static final int CHARGE_COOLDOWN = 100;
    public static final int THROW_COOLDOWN = 240;
    public static final int IRONFALL_COOLDOWN = 300;

    /** The death animation is 2.0 s and does its own fall; the body waits for it. */
    public static final int CORPSE_TICKS = 45;

    // ---------------------------------------------------------------- by rank

    private static int i(BeastRank rank) {
        return rank.number() - 1;
    }

    /** Height at the back, in blocks. */
    public static double back(BeastRank rank) {
        return BACK[i(rank)];
    }

    public static double back(BeastRank rank, BeastAge age) {
        return back(rank) * age.size();
    }

    /** The scale attribute that puts the model's back at the rank's height. */
    public static double scale(BeastRank rank) {
        return back(rank) / MODEL_BACK;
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

    /** A share of the heavy hit, as the rank writes it. */
    public static double hit(BeastRank rank, double share) {
        return heavyHit(rank) * share;
    }

    /** A blow of the body, as the age deals it. */
    public static double physicalHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.physicalHit();
    }

    /** A blow of the rule, as the age deals it. */
    public static double spellHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.spellHit();
    }

    /** Radius of the slam's stone ring; 0 below the Elder. */
    public static double fault(BeastRank rank) {
        return FAULT[i(rank)];
    }

    public static boolean faults(BeastRank rank) {
        return fault(rank) > 0;
    }

    /** From the Ancient the line ends in an eruption. */
    public static boolean faultBursts(BeastRank rank) {
        return rank.compareTo(BeastRank.ANCIENT) >= 0;
    }

    /** Ticks the front takes to run a line this long. */
    public static int faultTicks(double length) {
        return Math.max(1, (int) Math.ceil(length / FAULT_SPEED));
    }

    /**
     * How high a spike stands, 0 to 1 of its peak, {@code since} ticks after the front reached it:
     * up in three ticks, held, then down over the sink.
     */
    public static double spike(double since) {
        if (since < 0) {
            return 0.0;
        }
        if (since < 3) {
            double f = since / 3.0;
            return 1.0 - (1.0 - f) * (1.0 - f);
        }
        if (since < 3 + FAULT_HOLD) {
            return 1.0;
        }
        return Math.max(0.0, 1.0 - (since - 3 - FAULT_HOLD) / FAULT_SINK);
    }

    public static double ring(BeastRank rank) {
        return RING[i(rank)];
    }

    public static boolean throwsRing(BeastRank rank) {
        return ring(rank) > 0;
    }

    /** Charge length in blocks; 0 for the Feral. */
    public static double charge(BeastRank rank) {
        return CHARGE[i(rank)];
    }

    public static boolean charges(BeastRank rank) {
        return charge(rank) > 0;
    }

    /** From the Elder a charge into a wall cracks the head plate off. */
    public static boolean wallCracksHead(BeastRank rank) {
        return rank.number() >= 3;
    }

    /** From the Ancient, magic the back stops is kept and given back by the next slam. */
    public static boolean storesMagic(BeastRank rank) {
        return rank.number() >= 4;
    }

    /** What the back can keep: twice the rank's heavy hit. 0 below the Ancient. */
    public static double storeCap(BeastRank rank) {
        return storesMagic(rank) ? 2.0 * heavyHit(rank) : 0.0;
    }

    /** From the Ancient it turns its back on a cast. */
    public static boolean turnsBack(BeastRank rank) {
        return rank.number() >= 4;
    }

    /** The Apex rears for a second only. */
    public static boolean quickSlam(BeastRank rank) {
        return rank.isApex();
    }

    public static int slamTicks(BeastRank rank) {
        return quickSlam(rank) ? QUICK_SLAM_TICKS : SLAM_TICKS;
    }

    public static int slamAt(BeastRank rank) {
        return quickSlam(rank) ? QUICK_SLAM_AT : SLAM_AT;
    }

    /** The Apex throws its plates and has the Ironfall. */
    public static boolean throwsPlates(BeastRank rank) {
        return rank.isApex();
    }

    public static boolean ironfalls(BeastRank rank) {
        return rank.isApex();
    }

    /** Radius the slam crushes in front of the bear, in blocks. */
    public static double slamRadius(BeastRank rank) {
        return 1.5 + scale(rank);
    }

    /** Radius the Ironfall's landing crushes. */
    public static double landingRadius(BeastRank rank) {
        return 2.0 + 0.8 * scale(rank);
    }

    /** Reach of a swipe past the bear's own box. */
    public static double swipeReach(BeastRank rank) {
        return 1.2 + 0.5 * scale(rank);
    }
}
