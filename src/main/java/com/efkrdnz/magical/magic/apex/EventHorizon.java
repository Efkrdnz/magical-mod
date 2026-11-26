package com.efkrdnz.magical.magic.apex;

import java.util.Arrays;

/**
 * Event Horizon as arithmetic: its timeline, the reach R and the tempo tuning sets, the core's
 * damage, the bite that eats the ground round the core and the strip that runs out to R. The pull
 * itself is {@link GravityWell} and the fall damage {@link FallLedger}. No Minecraft in here, so
 * {@code EventHorizonTest} pins every number.
 *
 * <p>Damage is a share of the skill's damage stat D, as Judgement's is. R is 100 at no Size points.
 * On the ground the core bites a crater, a bowl {@link #CRATER_RADIUS} wide that is {@link #CRATER_RIM}
 * deep at its rim and seven under the core, and everything over the ground within the same reach;
 * past the rim the surface is stripped out to R by a front that leaves the core with the Fall and
 * reaches R in {@link #FRONT_TICKS} at tempo 1. The strip is a dish that shallows and thins toward R,
 * cut into connected patches and gouges that point at the core rather than single pits.
 */
public final class EventHorizon {
    public static final int LENSING_END = GravityWell.FALL_START;
    public static final int IMPLOSION = GravityWell.SETTLE_START;
    public static final int TOTAL = GravityWell.SETTLE_START + GravityWell.SETTLE_TICKS;
    public static final CatastropheTimeline TIMELINE = new CatastropheTimeline(
            new CatastropheTimeline.Length("lensing", LENSING_END),
            new CatastropheTimeline.Length("fall", IMPLOSION - LENSING_END),
            new CatastropheTimeline.Length("settle", TOTAL - IMPLOSION));

    /** The aim's reach. */
    public static final double RANGE = 96.0D;
    /** Aimed at nothing, the core hangs this far along the look. */
    public static final double AIR_DISTANCE = 64.0D;
    /** A ground core sits this far off the face it was aimed at. */
    public static final double GROUND_LIFT = 2.0D;

    /** The well's reach at no Size points, and the widest tuning can make it. */
    public static final double RADIUS_BASE = 100.0D;
    public static final double RADIUS_MAX = RADIUS_BASE * ApexScale.RADIUS_CEILING;
    /** The pull a tick at tempo 1, and the top speed it builds to. */
    public static final double PULL_BASE = GravityWell.PULL;
    public static final double TOP_SPEED_BASE = GravityWell.MAX_SPEED;

    /** The counter is offered over the last ticks of the Lensing, to players inside the field. */
    public static final int COUNTER_FROM = 58;
    public static final int COUNTER_UNTIL = 70;

    /**
     * The crater: this wide at the ground, {@link #CRATER_RIM} layers deep at its rim and
     * {@link #CRATER_DEPTH} more under the core, a paraboloid between, so it meets the strip's
     * deepest layers at the rim and falls away into the middle.
     */
    public static final double CRATER_RADIUS = 20.0D;
    public static final double CRATER_RIM = 4.0D;
    public static final double CRATER_DEPTH = 3.0D;
    /** A grounded core's cell stands this many over the top block of the ground it was aimed at. */
    public static final int CORE_OVER_GROUND = (int) GROUND_LIFT + 1;
    /** An airborne core bites only when the ground is within this of it, the deepest the crater reaches. */
    public static final int BITE_BELOW = CORE_OVER_GROUND + (int) (CRATER_RIM + CRATER_DEPTH);
    /** The bite grows this much a tick from the Fall, to the crater's whole width at tick 190; no 3D carve reaches past it. */
    public static final double APPETITE_RATE = CRATER_RADIUS / 120.0D;
    public static final double APPETITE_MAX = CRATER_RADIUS;
    /** Of the cast's edits in a tick, the bite takes at most this many, so the strip's front keeps moving. */
    public static final int BITE_EDITS_PER_TICK = 64;
    /** The strip's front reaches R this long after the Fall begins, at tempo 1. */
    public static final int FRONT_TICKS = 120;
    /** Columns of the strip read in one tick, stripped or not. */
    public static final int COLUMN_VISITS = 400;
    /** The share of the ground the strip's patches cover at the crater's rim, and how it falls toward R. */
    public static final double STRIP_CHANCE = 0.75D;
    public static final double STRIP_FALL = 2.4D;
    /** The strip's depth: one layer and up to {@link #STRIP_DEPTH_SPAN} more at the rim, falling away by {@link #STRIP_DEPTH_FALL}. */
    public static final double STRIP_DEPTH_SPAN = 3.2D;
    public static final double STRIP_DEPTH_FALL = 2.4D;
    /** The deepest a gouge cuts, and the most a stripped column is changed, leaves included. */
    public static final int GOUGE_DEPTH_MAX = 5;
    public static final int STRIP_EDITS = 6;
    public static final double FOLIAGE_FALL = 0.6D;
    /**
     * Gouges: grooves dragged toward the core, cut where the streak noise ({@link #GOUGE_CELLS} round,
     * {@link #GOUGE_LENGTH} blocks long) rises past {@link #GOUGE_EDGE}, only inside {@link #GOUGE_REACH}
     * of the way across the strip and only round a core that bit, one layer deeper than the strip there.
     */
    public static final int GOUGE_CELLS = 40;
    public static final double GOUGE_LENGTH = 26.0D;
    public static final double GOUGE_EDGE = 0.85D;
    public static final double GOUGE_REACH = 0.8D;
    /** The terrain the cast may write at R 100. */
    public static final int EDIT_CAP = 14000;

    /** Landing on the core: a share once, then a share every {@link #CORE_EVERY} ticks while pinned. */
    public static final double CORE_SHARE = 0.35D;
    public static final double CORE_TICK_SHARE = 0.03D;
    public static final int CORE_EVERY = 10;

    /** The Implosion reaches this far per hundred blocks of R. */
    public static final double IMPLOSION_PER_HUNDRED = 24.0D;
    public static final double IMPLOSION_SHARE = 0.6D;
    public static final double IMPLOSION_BONUS_MAX = 0.5D;
    /** How hard the Implosion throws a body out, and how much of it is up. */
    public static final double THROW_SPEED = 1.6D;
    public static final double THROW_LIFT = 0.45D;

    public static final double QUAKE_IMPLOSION = 0.8D;
    public static final double QUAKE_IMPLOSION_REACH = 1.6D;
    public static final int QUAKE_IMPLOSION_TICKS = 24;
    public static final double RUMBLE = 0.1D;
    public static final int RUMBLE_EVERY = 20;

    /** A new mass of eaten blocks leaves for the core this often, and takes this long to arrive. */
    public static final int MASS_EVERY = 2;
    public static final int MASS_FLIGHT = 16;

    /** For game tests only: a radius above zero replaces the tuned one, so a stage can hold a rim. */
    public static double testRadius;
    /** For game tests only: a seed other than zero replaces the cast's own, so the strip's patches fall the same way every run. */
    public static long testSeed;

    private EventHorizon() {}

    /** The well's reach at a size factor. */
    public static double radius(double sizeFactor) {
        return ApexScale.radius(RADIUS_BASE, sizeFactor);
    }

    /** The reach a cast takes: the tuned one, or the test's. */
    public static double castRadius(double sizeFactor) {
        return testRadius > 0.0D ? testRadius : radius(sizeFactor);
    }

    public static int editCap(double radius) {
        return ApexScale.editCap(EDIT_CAP, radius, RADIUS_BASE);
    }

    /** The pull a tick at a tempo. */
    public static double pull(double tempo) {
        return PULL_BASE * tempo;
    }

    public static double topSpeed(double tempo) {
        return TOP_SPEED_BASE * Math.sqrt(tempo);
    }

    /** How far the bite reaches at a tick: nothing in the Lensing, a sixth of a block a tick from the Fall, 20 at most. */
    public static double appetite(int tick) {
        if (tick <= LENSING_END) {
            return 0.0D;
        }
        return Math.min(APPETITE_MAX, APPETITE_RATE * (tick - LENSING_END));
    }

    /** The first tick the bite stands at its full reach. */
    public static int appetiteReached() {
        return LENSING_END + (int) Math.round(APPETITE_MAX / APPETITE_RATE);
    }

    /** How far out the strip has run at a tick: nothing in the Lensing, then {@code R/120} a tick at tempo 1, R at most. */
    public static double front(double radius, double tempo, int tick) {
        if (tick <= LENSING_END) {
            return 0.0D;
        }
        return Math.min(radius, (tick - LENSING_END) * radius / FRONT_TICKS * tempo);
    }

    /** Where the strip starts as a share of R: the crater's rim round a core that bit, the core itself round one that did not. */
    public static double stripFrom(boolean bit, double radius) {
        return bit && radius > 0.0D ? Math.min(1.0D, CRATER_RADIUS / radius) : 0.0D;
    }

    /** How far across the strip {@code ratio} = distance / R lies: 0 where it starts, 1 at R. */
    public static double across(double ratio, double from) {
        if (from >= 1.0D) {
            return 1.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, (ratio - from) / (1.0D - from)));
    }

    /**
     * Layers a stripped column loses {@code across} the strip, {@code 1 + floor(3.2 (1 - across)^2.4)}:
     * four where it starts, as deep as the crater's rim, three a little way out, one from about half way.
     */
    public static int stripDepth(double across) {
        if (across >= 1.0D) {
            return 0;
        }
        return 1 + (int) Math.floor(STRIP_DEPTH_SPAN * Math.pow(1.0D - Math.max(0.0D, across), STRIP_DEPTH_FALL));
    }

    /** A gouge's depth: a layer under the strip's, {@link #GOUGE_DEPTH_MAX} at most. */
    public static int gougeDepth(double across) {
        return across >= 1.0D ? 0 : Math.min(GOUGE_DEPTH_MAX, stripDepth(across) + 1);
    }

    /** True where a gouge may run: inside {@link #GOUGE_REACH} of the way across. */
    public static boolean gouges(double across) {
        return across < GOUGE_REACH;
    }

    /**
     * The share of the ground the patches cover {@code across} the strip, {@code 0.75 (1 - across)^2.4}:
     * the blob noise under it is stripped, so the cover comes in connected patches, near whole at the
     * crater's rim and breaking up toward R.
     */
    public static double stripChance(double across) {
        return across >= 1.0D ? 0.0D : STRIP_CHANCE * Math.pow(1.0D - Math.max(0.0D, across), STRIP_FALL);
    }

    /** The chance a leaf, plant or snow layer is taken at {@code ratio}: {@code (1 - ratio)^0.6}. */
    public static double foliageChance(double ratio) {
        return ratio >= 1.0D ? 0.0D : Math.pow(1.0D - Math.max(0.0D, ratio), FOLIAGE_FALL);
    }

    public static double corePin(double damage) {
        return damage * CORE_SHARE;
    }

    public static double coreTick(double damage) {
        return damage * CORE_TICK_SHARE;
    }

    /** How far the Implosion reaches: 24 at R 100. */
    public static double implosionRadius(double radius) {
        return IMPLOSION_PER_HUNDRED * radius / RADIUS_BASE;
    }

    /** The Implosion: 0.6 D, grown by up to half again with the blocks eaten, whole by half the cap. */
    public static double implosion(double damage, int eaten, int cap) {
        return damage * IMPLOSION_SHARE * implosionScale(eaten, cap);
    }

    public static double implosionScale(int eaten, int cap) {
        return 1.0D + Math.min(IMPLOSION_BONUS_MAX, Math.max(0, eaten) / (double) Math.max(1, cap));
    }

    /**
     * The velocity the Implosion throws a body with, from its offset off the core ({@code dx, dy, dz},
     * body minus core): straight out at {@link #THROW_SPEED}, plus a lift; a body on the core goes up.
     */
    public static double[] throwVelocity(double dx, double dy, double dz) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-3D) {
            return new double[] {0.0D, THROW_SPEED, 0.0D};
        }
        return new double[] {dx / length * THROW_SPEED, dy / length * THROW_SPEED + THROW_LIFT, dz / length * THROW_SPEED};
    }

    /**
     * The bite's reach at which the cell {@code x, y, z} off the core's cell is taken, the crater
     * growing as one bowl scaled up: at or over the core's level the plain distance (everything
     * standing round the core goes), between the core and the ground the distance across, and in the
     * ground the scale {@code k} at which a bowl of k times the crater's width and depth first holds
     * the cell's bottom, times the crater's width. Every cell this returns {@link #CRATER_RADIUS} or less
     * for is in the crater.
     */
    public static double biteReach(int x, int y, int z) {
        double across2 = (double) x * x + (double) z * z;
        if (y >= 0) {
            return Math.sqrt(across2 + (double) y * y);
        }
        double across = Math.sqrt(across2);
        int under = -y - CORE_OVER_GROUND;
        if (under < 0) {
            return across;
        }
        double full = CRATER_RIM + CRATER_DEPTH;
        double bottom = under + 1.0D;
        double k = (bottom + Math.sqrt(bottom * bottom + 4.0D * full * CRATER_DEPTH * across2 / (CRATER_RADIUS * CRATER_RADIUS)))
                / (2.0D * full);
        return CRATER_RADIUS * Math.max(across / CRATER_RADIUS, k);
    }

    /** The crater's cells as x, y, z triples, in the order the bite takes them; see {@link #biteReaches}. */
    public static int[] biteCells() {
        return Bite.CELLS;
    }

    /** The reach each of {@link #biteCells} is taken at, ascending; ties go from the top down. */
    public static float[] biteReaches() {
        return Bite.REACHES;
    }

    /** Built once, by whichever thread asks first: a cast warms it off the server thread. */
    private static final class Bite {
        private static final int[] CELLS;
        private static final float[] REACHES;

        static {
            int across = (int) Math.ceil(CRATER_RADIUS);
            int deepest = BITE_BELOW;
            long[] keyed = new long[(2 * across + 1) * (2 * across + 1) * (across + deepest + 1)];
            int n = 0;
            for (int x = -across; x <= across; x++) {
                for (int y = -deepest; y <= across; y++) {
                    for (int z = -across; z <= across; z++) {
                        double reach = biteReach(x, y, z);
                        if (reach > CRATER_RADIUS) {
                            continue;
                        }
                        // the reach in 1/4096 of a block, then the top down, then the pair: a total order
                        keyed[n++] = Math.round(reach * 4096.0D) << 18 | (long) (32 - y) << 12 | (long) (x + 32) << 6 | (z + 32);
                    }
                }
            }
            long[] sorted = Arrays.copyOf(keyed, n);
            Arrays.sort(sorted);
            CELLS = new int[n * 3];
            REACHES = new float[n];
            for (int i = 0; i < n; i++) {
                long key = sorted[i];
                int x = (int) (key >> 6 & 63L) - 32;
                int y = 32 - (int) (key >> 12 & 63L);
                int z = (int) (key & 63L) - 32;
                CELLS[i * 3] = x;
                CELLS[i * 3 + 1] = y;
                CELLS[i * 3 + 2] = z;
                // the quantised reach the order was sorted by, so the list never steps back
                REACHES[i] = (float) ((key >>> 18) / 4096.0D);
            }
        }
    }
}
