package com.efkrdnz.magical.beast.owl;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.BeastRole;
import com.efkrdnz.magical.magic.physics.SpellNature;

/**
 * Every number of the Rimeplume Owl, indexed by rank (Feral first). Pure, pinned by
 * RimeplumeRulesTest. The rule: whatever it looks at freezes while it stands still, and moving thaws
 * it ({@link Chill}); the gauge is which way its head is turned ({@link Gaze}).
 *
 * <p>Every hit is a share of the rank's heavy hit (the stalker role on the rank's base).
 */
public final class RimeplumeRules {
    private RimeplumeRules() {
    }

    public static final BeastRole ROLE = BeastRole.STALKER;

    /** Cold; heat bites. */
    public static final BeastElement ELEMENT = BeastElement.of(SpellNature.COLD.bit(), SpellNature.HEAT.bit());

    /** Half its damage is body (talons, the swoop), half cold (the gaze, quills, screech, Dead Stillness). */
    public static final double PHYSICAL_SHARE = 0.5;

    /** The model stands 31 px to the top of its head: 1.94 blocks at scale 1. */
    public static final double MODEL_HEIGHT = 31.0 / 16.0;
    /** Head-top heights the plan sets, in blocks (the brief gives none). */
    private static final double[] HEIGHT = {0.9, 1.2, 1.7, 2.4, 3.3};
    private static final double[] STEP = {0.6, 0.6, 1.0, 1.0, 1.5};
    /** A heavy waddle on the ground; the rank's factor goes on top. */
    public static final double BASE_SPEED = 0.22;
    /** Blocks a tick in the air, before the rank's factor. */
    public static final double FLY_SPEED = 0.42;

    // ---------------------------------------------------------------- the gaze

    /** How far its gaze reaches, and half its cone in degrees. */
    private static final double[] GAZE_RANGE = {16, 18, 20, 22, 24};
    private static final double[] GAZE_HALF_ANGLE = {28, 30, 33, 36, 40};
    /** Degrees a tick the head turns toward what it hunts: outrun it by circling. */
    private static final double[] TURN_RATE = {5, 6, 7, 8, 10};
    /** Ticks of being watched while still that take a body from warm to frozen. */
    private static final int[] TICKS_TO_FREEZE = {80, 70, 60, 50, 40};
    /** The most a Feral's gaze does is slow: its chill stops short of frozen. */
    public static final double FERAL_CHILL_CAP = 0.6;
    /** How hard the chill slows, at full: a share of movement speed taken. */
    public static final double SLOW_AT_FULL = 0.6;
    public static final double SLOW_FROZEN = 0.9;
    /** A frozen body takes this share of the heavy hit as cold, every {@link #FROST_PULSE} ticks. */
    public static final double FROST_SHARE = 0.12;
    public static final int FROST_PULSE = 20;
    /** Head turn from the body, either way, as the model allows (an owl manages about this). */
    public static final double MAX_GAZE = 135.0;

    // ---------------------------------------------------------------- moves, in ticks (the README's "Event at")

    /** swoop is 1.2 s; the strike at 0.8 s, then it settles standing. */
    public static final int SWOOP_TICKS = 24;
    public static final int SWOOP_STRIKE = 16;
    /** rake is 0.8 s; the talons land at 0.45 s. */
    public static final int RAKE_TICKS = 16;
    public static final int RAKE_HIT = 9;
    /** quill_volley is 1.0 s; the shards leave at 0.5 s. */
    public static final int VOLLEY_TICKS = 20;
    public static final int VOLLEY_RELEASE = 10;
    /** head_snap is 0.45 s; the turn lands at 0.06 s. */
    public static final int SNAP_TICKS = 9;
    /** wing_eyes is 1.6 s; the false eyes are open from 0.35 s to 1.3 s. */
    public static final int WING_EYES_TICKS = 32;
    public static final int WING_EYES_FROM = 7;
    public static final int WING_EYES_UNTIL = 26;
    /** screech is 1.0 s; the cry from 0.35 s to 0.75 s. */
    public static final int SCREECH_TICKS = 20;
    public static final int SCREECH_FROM = 7;
    public static final int SCREECH_UNTIL = 15;
    /** takeoff is 0.8 s, off the ground at 0.3 s; land is 0.8 s, down at 0.35 s. */
    public static final int TAKEOFF_TICKS = 16;
    public static final int TAKEOFF_LEAVES = 6;
    public static final int LAND_TICKS = 16;
    public static final int LAND_TOUCH = 7;
    /** dead_stillness is 3.0 s; the freeze at 1.8 s. */
    public static final int STILLNESS_TICKS = 60;
    public static final int STILLNESS_FREEZE = 36;
    /** The death animation is 2.0 s and holds. */
    public static final int CORPSE_TICKS = 45;

    // ---------------------------------------------------------------- shares of the heavy hit

    public static final double RAKE_SHARE = 0.6;
    public static final double SWOOP_SHARE = 0.9;
    public static final double QUILL_SHARE = 0.2;
    /** What a quill adds to the chill of what it strikes. */
    public static final double QUILL_CHILL = 0.25;
    /** A screech shatters a frozen body for this; on one only chilled it is a shove and some cold. */
    public static final double SHATTER_SHARE = 1.2;
    public static final double SCREECH_CHILL = 0.2;
    public static final double STILLNESS_SHARE = 1.0;

    /** Quills a volley throws, and the degrees between them. */
    private static final int[] QUILLS = {0, 3, 5, 5, 7};
    public static final double QUILL_SPREAD = 11.0;
    public static final double QUILL_SPEED = 1.3;
    /** A quill that misses stands in the ground as ice this long, chilling what stands at it. */
    public static final int SHARD_TICKS = 120;
    public static final double SHARD_REACH = 1.0;

    /** The screech: a cone this wide either side, this long. */
    public static final double SCREECH_HALF_ANGLE = 35.0;
    public static final double SCREECH_RANGE = 10.0;
    /** The Elder's rime: ground under a body this chilled turns to ice, for this long. */
    public static final double RIME_FROM = 0.5;
    public static final int RIME_TICKS = 200;
    public static final int RIME_EVERY = 10;
    /** Dead Stillness: what has not moved for this long is frozen solid, this long, within this reach (at scale 1). */
    public static final int STILL_FOR = 30;
    public static final int FROZEN_SOLID_TICKS = 60;
    public static final double STILLNESS_REACH = 20.0;
    /** The Ancient turns its head this fast onto whoever casts behind it, once in this long. */
    public static final int SNAP_COOLDOWN = 40;

    /**
     * Frostfall: from the Elder the owl climbs {@link #STOOP_HEIGHT} over its quarry and stoops on it
     * like a falcon, and lands as a nova - a ring of ice spikes running out over {@link #NOVA_FRONT}
     * ticks that strikes, chills and throws back what stands in it. The Apex's sends three rings.
     */
    public static final double STOOP_HEIGHT = 12.0;
    /** The dive itself: the swoop animation's strike lands at 16. */
    public static final int STOOP_TICKS = 16;
    private static final double[] NOVA_RADIUS = {0, 0, 6, 8, 10};
    private static final int[] NOVA_RINGS = {0, 0, 1, 1, 3};
    public static final int NOVA_RING_GAP = 6;
    public static final int NOVA_FRONT = 8;
    public static final double STOOP_SHARE = 1.0;
    public static final double NOVA_SHARE = 0.6;
    public static final double NOVA_CHILL = 0.6;
    /** The ground round the landing turns to ice, this far out. */
    public static final double CRATER_RADIUS = 3.0;
    public static final int FROSTFALL_COOLDOWN = 220;

    /**
     * Glacial Gaze: from the Ancient its stare becomes a beam. The eyes flare and a thin line marks
     * where it starts for {@link #GLARE_WINDUP} ticks, then the head sweeps {@link #GLARE_ARC} degrees
     * through its quarry in {@link #GLARE_SWEEP} ticks, the beam from its eyes to the ground at a reach
     * a little past the quarry; what the beam touches is frozen through at once, and ice erupts along
     * the ground behind it. A wall stops it; jumping over its low end clears it.
     */
    public static final int GLARE_WINDUP = 14;
    public static final int GLARE_SWEEP = 30;
    public static final double GLARE_ARC = 100.0;
    public static final double GLARE_WIDTH = 0.8;
    public static final double GLARE_SHARE = 0.9;
    public static final double GLARE_NEAR = 5.0;
    public static final double GLARE_FAR = 18.0;
    public static final int GLARE_COOLDOWN = 260;

    /** Ice spikes (the nova's, the beam's): up in two ticks, stand this long, sink over this long. */
    public static final int SPIKE_HOLD = 30;
    public static final int SPIKE_SINK = 10;

    /** Cooldowns in ticks, before the age's clocks. */
    public static final int RAKE_COOLDOWN = 16;
    public static final int SWOOP_COOLDOWN = 80;
    public static final int VOLLEY_COOLDOWN = 70;
    public static final int SCREECH_COOLDOWN = 140;
    public static final int WING_EYES_COOLDOWN = 200;
    public static final int STILLNESS_COOLDOWN = 400;
    /** Ticks without sight of its quarry before it takes off to find another perch. */
    public static final int BLIND_TICKS = 20;
    /** It perches this far from its quarry, to watch. */
    public static final double PERCH_NEAR = 8.0;
    public static final double PERCH_FAR = 14.0;
    /** Longest it stays up before it comes down wherever it is. */
    public static final int AIR_LIMIT = 200;

    // ---------------------------------------------------------------- by rank

    private static int i(BeastRank rank) {
        return rank.number() - 1;
    }

    public static double height(BeastRank rank) {
        return HEIGHT[i(rank)];
    }

    public static double scale(BeastRank rank) {
        return height(rank) / MODEL_HEIGHT;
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

    public static double speed(BeastRank rank, BeastAge age) {
        return BASE_SPEED * rank.speed() * age.speed();
    }

    public static double flySpeed(BeastRank rank, BeastAge age) {
        return FLY_SPEED * rank.speed() * age.speed();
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

    public static double spellHit(BeastRank rank, BeastAge age, double share) {
        return hit(rank, share) * age.spellHit();
    }

    public static double gazeRange(BeastRank rank) {
        return GAZE_RANGE[i(rank)];
    }

    public static double gazeHalfAngle(BeastRank rank) {
        return GAZE_HALF_ANGLE[i(rank)];
    }

    public static double turnRate(BeastRank rank) {
        return TURN_RATE[i(rank)];
    }

    /** What a tick of being watched while still adds to a body's chill. */
    public static double chillRate(BeastRank rank, BeastAge age) {
        return 1.0 / BeastAge.ticks(TICKS_TO_FREEZE[i(rank)], age.spellClock());
    }

    /** The most its gaze can chill: a Feral only slows; from the Dire it freezes. */
    public static double chillCap(BeastRank rank) {
        return rank == BeastRank.FERAL ? FERAL_CHILL_CAP : 1.0;
    }

    public static boolean freezes(BeastRank rank) {
        return chillCap(rank) >= 1.0;
    }

    public static int quills(BeastRank rank) {
        return QUILLS[i(rank)];
    }

    public static boolean volleys(BeastRank rank) {
        return quills(rank) > 0;
    }

    /** From the Elder: rime under its gaze, slick ground, and the screech that shatters. */
    public static boolean rimes(BeastRank rank) {
        return rank.compareTo(BeastRank.ELDER) >= 0;
    }

    public static boolean screeches(BeastRank rank) {
        return rimes(rank);
    }

    /** From the Ancient: false eyes on the wings, and the head snaps to a cast behind it. */
    public static boolean wingEyes(BeastRank rank) {
        return rank.compareTo(BeastRank.ANCIENT) >= 0;
    }

    public static boolean snaps(BeastRank rank) {
        return wingEyes(rank);
    }

    /** The Apex: whiteout, immune to cold, Dead Stillness. */
    public static boolean deadStillness(BeastRank rank) {
        return rank.isApex();
    }

    public static double stillnessReach(BeastRank rank, BeastAge age) {
        return STILLNESS_REACH * Math.max(1.0, Math.sqrt(scale(rank, age)));
    }

    public static boolean frostfalls(BeastRank rank) {
        return rimes(rank);
    }

    public static double novaRadius(BeastRank rank, BeastAge age) {
        return NOVA_RADIUS[i(rank)] * Math.max(1.0, Math.sqrt(age.size()));
    }

    public static int novaRings(BeastRank rank) {
        return NOVA_RINGS[i(rank)];
    }

    /** How far out ring {@code k} of a nova reaches: each later ring half again as far. */
    public static double ringRadius(double radius, int k) {
        return radius * (1.0 + 0.5 * k);
    }

    /** Where a nova's front is, {@code ticks} after it left, eased out. */
    public static double novaFront(double radius, double ticks) {
        double f = Math.max(0.0, Math.min(1.0, ticks / NOVA_FRONT));
        return radius * (1.0 - (1.0 - f) * (1.0 - f));
    }

    public static boolean glares(BeastRank rank) {
        return wingEyes(rank);
    }

    /** Where the beam meets the ground: a little past the quarry, never under the owl's feet nor out of sight. */
    public static double glareReach(double gap) {
        return Math.max(GLARE_NEAR, Math.min(GLARE_FAR, gap + 2.0));
    }

    /** The beam's yaw {@code ticks} into the sweep, from {@code start} turning by {@code side} (+1 or -1). */
    public static double glareYaw(double start, int side, double ticks) {
        return start + side * GLARE_ARC * Math.max(0.0, Math.min(1.0, ticks / GLARE_SWEEP));
    }

    /** How high an ice spike stands, 0 to 1, {@code since} ticks after it was reached. */
    public static double iceSpike(double since) {
        if (since < 0) {
            return 0.0;
        }
        if (since < 2) {
            return since / 2.0;
        }
        if (since < 2 + SPIKE_HOLD) {
            return 1.0;
        }
        return Math.max(0.0, 1.0 - (since - 2 - SPIKE_HOLD) / SPIKE_SINK);
    }

    public static double rakeReach(BeastRank rank) {
        return 1.0 + 0.4 * scale(rank);
    }

    /** How much a body this chilled is slowed: none warm, {@link #SLOW_AT_FULL} near full, {@link #SLOW_FROZEN} frozen. */
    public static double slow(double chill) {
        if (chill >= 1.0) {
            return SLOW_FROZEN;
        }
        return SLOW_AT_FULL * Math.max(0.0, chill);
    }
}
