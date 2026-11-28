package com.efkrdnz.magical.beast.bear;

import com.efkrdnz.magical.beast.BeastRank;

/**
 * The Ironclad Bear's plates: which one a hit lands on, what it lets through and how it breaks.
 * Pure, pinned by PlateArmourTest; the entity holds one and syncs {@link #pack}.
 *
 * <p>A hit is judged by where it came from against the bear's facing ({@link #zone}): the rear 120
 * degrees, or anything from steeply above, is the {@link Zone#BACK}; the two sides are the flanks; the
 * front is the {@link Zone#HEAD}, or the {@link Zone#BELLY} while the bear rears. Which zones carry a
 * plate is the rank's ({@link #covers}): the back from the Feral, the flanks from the Dire, the head
 * from the Elder, the belly only for the Apex, which is sealed all round.
 *
 * <ul>
 *   <li>The back plate stops all magic (kept from the Ancient, to be given back by the next slam) and
 *       lets a blow of the body through at half.</li>
 *   <li>Every other plate turns a light hit (under {@link #HEAVY}) away entirely; a heavy one goes
 *       through at half.</li>
 *   <li>Three heavy blows of the body crack a plate off; the back counts only those, the others count
 *       heavy magic too. Two blows inside {@link #CRACK_GAP} ticks are one blow.</li>
 *   <li>A plate heated (a heat or fire hit) and chilled (a cold hit) inside {@link #HOT_TICKS} shatters,
 *       and the cold hit goes through whole.</li>
 *   <li>From the Elder a broken plate left alone {@link #REGROW_TICKS} ticks grows back.</li>
 *   <li>Tier 4+ magic (the apex) goes through every plate untouched.</li>
 * </ul>
 */
public final class PlateArmour {
    public enum Zone { BACK, LEFT, RIGHT, HEAD, BELLY }

    /** What a hit did, for the entity to show. */
    public enum Event {
        /** No plate there: the hit lands on the bear. */
        BARE,
        /** Tier 4+ magic, through the plate as if it were not there. */
        PIERCED,
        /** The back took magic and nothing came of it. */
        STOPPED,
        /** The back took magic and kept it. */
        STORED,
        /** A light hit turned away. */
        BOUNCED,
        /** Through at half, no crack (a body blow on the back, or a heavy blow too soon after another). */
        GLANCED,
        /** Through at half, and a crack. */
        CRACKED,
        /** Through at half, and the plate came off. */
        BROKE,
        /** Heated and chilled: the plate shattered, and the cold went through whole. */
        SHATTERED
    }

    /** {@code factor} is the share of the hit the bear takes. */
    public record Outcome(Zone zone, Event event, double factor, boolean heated) {
    }

    /** A hit at least this big counts as a heavy blow. */
    public static final double HEAVY = 6.0;
    /** Heavy blows a plate takes before it comes off. */
    public static final int CRACKS = 3;
    /** Two heavy blows on one plate closer than this are counted once. */
    public static final int CRACK_GAP = 10;
    /** How long a heated plate stays hot. */
    public static final int HOT_TICKS = 100;
    /** From the Elder, a broken plate left alone this long grows back. */
    public static final int REGROW_TICKS = 200;
    /** What a plate lets through. */
    public static final double GLANCE = 0.5;
    /** Steeper than this from the bear's middle, a hit comes down on the back. */
    public static final double ABOVE_DEGREES = 50.0;

    private static final int ZONES = Zone.values().length;

    private final int[] cracks = new int[ZONES];
    private final boolean[] broken = new boolean[ZONES];
    private final boolean[] away = new boolean[ZONES];
    private final long[] hotUntil = new long[ZONES];
    private final long[] lastHit = new long[ZONES];
    private final long[] lastCrack = new long[ZONES];
    private double stored;

    public PlateArmour() {
        java.util.Arrays.fill(lastCrack, Long.MIN_VALUE / 2);
        java.util.Arrays.fill(hotUntil, Long.MIN_VALUE / 2);
    }

    /**
     * Where a hit lands. {@code relativeYaw} is the bearing of where it came from against the bear's
     * facing, in degrees, positive to the bear's left; {@code elevation} is how far above the bear's
     * middle it came from, in degrees.
     */
    public static Zone zone(double relativeYaw, double elevation, boolean rearing) {
        double yaw = Math.abs(wrap(relativeYaw));
        if (elevation > ABOVE_DEGREES || yaw >= 120.0) {
            return Zone.BACK;
        }
        if (yaw >= 60.0) {
            return wrap(relativeYaw) > 0 ? Zone.LEFT : Zone.RIGHT;
        }
        return rearing ? Zone.BELLY : Zone.HEAD;
    }

    private static double wrap(double degrees) {
        double d = degrees % 360.0;
        if (d > 180.0) {
            d -= 360.0;
        } else if (d <= -180.0) {
            d += 360.0;
        }
        return d;
    }

    /** Whether a bear of this rank carries a plate on this zone at all. */
    public static boolean covers(Zone zone, BeastRank rank) {
        int n = rank.number();
        return switch (zone) {
            case BACK -> n >= 1;
            case LEFT, RIGHT -> n >= 2;
            case HEAD -> n >= 3;
            case BELLY -> n >= 5;
        };
    }

    /** Whether the plate is on the bear right now: covered, not broken, not thrown. */
    public boolean plated(Zone zone, BeastRank rank) {
        int z = zone.ordinal();
        return covers(zone, rank) && !broken[z] && !away[z];
    }

    /**
     * Judges one hit on one zone and records what it did to the plate.
     *
     * @param magic    the hit is magic (a skill, a spell, a magic damage type)
     * @param apex     the hit is apex magic, which no plate stops
     * @param heat     the hit carries heat or fire
     * @param cold     the hit carries cold
     * @param storeCap what the back may keep in all; 0 keeps nothing
     */
    public Outcome hit(Zone zone, BeastRank rank, double amount, boolean magic, boolean apex,
                       boolean heat, boolean cold, long now, double storeCap) {
        int z = zone.ordinal();
        if (covers(zone, rank)) {
            // Any hit on a plated zone, bare or not, restarts the clock a broken plate regrows on.
            lastHit[z] = now;
        }
        if (!plated(zone, rank)) {
            return new Outcome(zone, Event.BARE, 1.0, false);
        }
        if (apex) {
            return new Outcome(zone, Event.PIERCED, 1.0, false);
        }
        if (cold && now < hotUntil[z]) {
            breakOff(zone, now);
            return new Outcome(zone, Event.SHATTERED, 1.0, false);
        }
        boolean heated = false;
        if (heat) {
            hotUntil[z] = now + HOT_TICKS;
            heated = true;
        }
        if (zone == Zone.BACK) {
            if (magic) {
                if (storeCap > 0 && stored < storeCap) {
                    stored = Math.min(storeCap, stored + Math.max(0.0, amount));
                    return new Outcome(zone, Event.STORED, 0.0, heated);
                }
                return new Outcome(zone, Event.STOPPED, 0.0, heated);
            }
            return amount >= HEAVY ? crack(zone, now, heated) : new Outcome(zone, Event.GLANCED, GLANCE, heated);
        }
        if (amount < HEAVY) {
            return new Outcome(zone, Event.BOUNCED, 0.0, heated);
        }
        return crack(zone, now, heated);
    }

    private Outcome crack(Zone zone, long now, boolean heated) {
        int z = zone.ordinal();
        if (now - lastCrack[z] < CRACK_GAP) {
            return new Outcome(zone, Event.GLANCED, GLANCE, heated);
        }
        lastCrack[z] = now;
        if (++cracks[z] >= CRACKS) {
            breakOff(zone, now);
            return new Outcome(zone, Event.BROKE, GLANCE, heated);
        }
        return new Outcome(zone, Event.CRACKED, GLANCE, heated);
    }

    /** Takes a plate off now: a charge into a wall, a shatter, the third heavy blow. */
    public void breakOff(Zone zone, long now) {
        int z = zone.ordinal();
        broken[z] = true;
        cracks[z] = 0;
        hotUntil[z] = Long.MIN_VALUE / 2;
        lastHit[z] = now;
    }

    /** Sets a plate's cracks outright; {@link #CRACKS} or more takes it off. For commands and captures. */
    public void setCracks(Zone zone, int count, long now) {
        if (count >= CRACKS) {
            breakOff(zone, now);
            return;
        }
        int z = zone.ordinal();
        broken[z] = false;
        cracks[z] = Math.max(0, count);
    }

    /**
     * Grows back, from the Elder, every broken plate left alone {@link #REGROW_TICKS}. Returns whether
     * anything grew.
     */
    public boolean regrow(BeastRank rank, long now) {
        if (rank.number() < 3) {
            return false;
        }
        boolean grew = false;
        for (Zone zone : Zone.values()) {
            int z = zone.ordinal();
            if (broken[z] && now - lastHit[z] >= REGROW_TICKS) {
                broken[z] = false;
                cracks[z] = 0;
                grew = true;
            }
        }
        return grew;
    }

    /** A thrown plate leaves the zone bare until it is home. */
    public void setAway(Zone zone, boolean isAway) {
        away[zone.ordinal()] = isAway;
    }

    public boolean away(Zone zone) {
        return away[zone.ordinal()];
    }

    public boolean broken(Zone zone) {
        return broken[zone.ordinal()];
    }

    public int cracks(Zone zone) {
        return cracks[zone.ordinal()];
    }

    public boolean hot(Zone zone, long now) {
        return now < hotUntil[zone.ordinal()];
    }

    /** Magic the back has kept. */
    public double stored() {
        return stored;
    }

    /** Gives back everything kept and empties the back. */
    public double release() {
        double out = stored;
        stored = 0.0;
        return out;
    }

    public void setStored(double amount) {
        stored = Math.max(0.0, amount);
    }

    // ---------------------------------------------------------------- the wire

    private static final int BITS = 5;

    /** Every zone in five bits: cracks (2), broken, away, hot. */
    public int pack(long now) {
        int out = 0;
        for (Zone zone : Zone.values()) {
            int z = zone.ordinal();
            int bits = Math.min(3, cracks[z]) | (broken[z] ? 4 : 0) | (away[z] ? 8 : 0) | (now < hotUntil[z] ? 16 : 0);
            out |= bits << (z * BITS);
        }
        return out;
    }

    private static int bits(int packed, Zone zone) {
        return (packed >>> (zone.ordinal() * BITS)) & 31;
    }

    public static int cracks(int packed, Zone zone) {
        return bits(packed, zone) & 3;
    }

    public static boolean broken(int packed, Zone zone) {
        return (bits(packed, zone) & 4) != 0;
    }

    public static boolean away(int packed, Zone zone) {
        return (bits(packed, zone) & 8) != 0;
    }

    public static boolean hot(int packed, Zone zone) {
        return (bits(packed, zone) & 16) != 0;
    }

    /** Whether the plate shows: covered at the rank, not broken, not thrown. */
    public static boolean shows(int packed, Zone zone, BeastRank rank) {
        return covers(zone, rank) && !broken(packed, zone) && !away(packed, zone);
    }

    /** How brightly a plate's crack glows: dim whole, brighter with every crack. The gauge. */
    public static double glow(int packed, Zone zone) {
        return 0.2 + 0.8 * cracks(packed, zone) / (double) (CRACKS - 1);
    }

    /** One heavy blow from coming off: the crack is drawn again, added, so it reads in daylight too. */
    public static boolean failing(int packed, Zone zone) {
        return cracks(packed, zone) >= CRACKS - 1;
    }

    // ---------------------------------------------------------------- save

    /** Cracks and broken per zone, as written to the save (hot and away are moments, not state). */
    public int[] saveState() {
        int[] out = new int[ZONES];
        for (int z = 0; z < ZONES; z++) {
            out[z] = cracks[z] | (broken[z] ? 4 : 0);
        }
        return out;
    }

    public void loadState(int[] state, long now) {
        for (int z = 0; z < ZONES && z < state.length; z++) {
            cracks[z] = Math.min(CRACKS - 1, state[z] & 3);
            broken[z] = (state[z] & 4) != 0;
            lastHit[z] = now;
        }
    }
}
