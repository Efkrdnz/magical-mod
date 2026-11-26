package com.efkrdnz.magical.magic.apex;

/**
 * The Last Hour as arithmetic: a clock face of radius R laid on the land, twelve sectors round a hub,
 * a minute hand that sweeps it three times, each turn faster, and erupts every sector it reaches; then
 * the stroke of the hour, which strikes everything but the sector the hour hand points at. Pure; the
 * entity, the renderer and the codex readout read the same numbers.
 *
 * <p>Angles are radians on the ground plane from +x toward +z, which is clockwise seen from above (the
 * {@link Meridian.Bearings} convention). Sector k is centred on {@code theta0 + k * SECTOR}; sector 0,
 * "XII", faces the way the caster faced. The minute hand starts on the boundary just before XII, so a
 * sector erupts when the hand reaches its numeral, half a sector after entering it.
 */
public final class LastHour {
    public static final int SECTORS = 12;
    public static final int TURNS = 3;
    public static final double SECTOR = Math.PI * 2.0D / SECTORS;
    /** The three turns at tempo 1, in ticks, and the shortest any tempo can make one. */
    private static final int[] TURN_BASE = {240, 160, 100};
    public static final int TURN_MIN = 24;
    public static final int WINDING = 40;
    /** The tolling is never tempo-scaled: the warning before the stroke is the same for everyone. */
    public static final int TOLLING = 30;
    public static final int STROKE_HOLD = 20;
    public static final int SILENCE = 30;
    public static final int COUNTER_FROM = 28;
    public static final int COUNTER_UNTIL = WINDING;

    public static final double RADIUS_BASE = 100.0D;
    public static final double HUB_PER_HUNDRED = 8.0D;
    public static final double HUB_MIN = 5.0D;
    public static final double RANGE = 64.0D;
    /** The height band an eruption and the stroke reach below and above the centre. */
    public static final int BAND_BELOW = 16;
    public static final int BAND_ABOVE = 32;

    public static final double ERUPTION_SHARE = 0.03D;
    public static final double STROKE_SHARE = 0.25D;
    /** The heat an eruption writes, by turn; the stroke's; and the dial lines burned at the winding. */
    private static final double[] TURN_HEAT = {0.10D, 0.14D, 0.18D};
    public static final double STROKE_HEAT = 0.25D;
    public static final double LINE_HEAT = 0.6D;
    public static final double LINE_CERTAINTY = 0.97D;
    /** Half the width of a burned spoke, of the rim and of the hub's circle. */
    public static final double SPOKE_HALF = 1.0D;
    public static final double RIM_HALF = 1.0D;

    public static final int EDIT_CAP = 18000;
    public static final int COLUMN_VISITS = 420;
    /** Columns the winding tests for a dial line a tick. */
    public static final int STAMP_CHECKS = 1200;
    public static final double QUAKE_ERUPTION = 0.25D;
    public static final double QUAKE_STROKE = 0.9D;

    /** The one sector the stroke spares: III, where the hour hand stands after three turns. */
    private static final int STROKE_SAFE = 3;

    /** For game tests only: a radius above zero replaces the tuned one. */
    public static double testRadius;

    private LastHour() {}

    /** One cast's clock. {@code tollFrom} is when the three turns end; {@code stroke} when the hour strikes. */
    public record Times(double tempo, int[] turnStart, int[] turnTicks, int tollFrom, int stroke, int total) {
        public CatastropheTimeline timeline() {
            return new CatastropheTimeline(
                    new CatastropheTimeline.Length("winding", WINDING),
                    new CatastropheTimeline.Length("first_turn", turnTicks[0]),
                    new CatastropheTimeline.Length("second_turn", turnTicks[1]),
                    new CatastropheTimeline.Length("third_turn", turnTicks[2]),
                    new CatastropheTimeline.Length("tolling", TOLLING),
                    new CatastropheTimeline.Length("stroke", STROKE_HOLD),
                    new CatastropheTimeline.Length("silence", SILENCE));
        }
    }

    public static Times times(double tempo) {
        double t = Math.max(0.01D, tempo);
        int[] start = new int[TURNS];
        int[] ticks = new int[TURNS];
        int at = WINDING;
        for (int n = 0; n < TURNS; n++) {
            ticks[n] = Math.max(TURN_MIN, (int) Math.round(TURN_BASE[n] / t));
            start[n] = at;
            at += ticks[n];
        }
        int stroke = at + TOLLING;
        return new Times(t, start, ticks, at, stroke, stroke + STROKE_HOLD + SILENCE);
    }

    public static double turnHeat(int turn) {
        return TURN_HEAT[Math.max(0, Math.min(TURNS - 1, turn))];
    }

    public static double hub(double radius) {
        return Math.max(HUB_MIN, HUB_PER_HUNDRED * radius / 100.0D);
    }

    /** The sector a ground offset lies in. */
    public static int sectorOf(double dx, double dz, double theta0) {
        double bearing = Math.atan2(dz, dx);
        return Math.floorMod((int) Math.round((bearing - theta0) / SECTOR), SECTORS);
    }

    public static boolean inRing(double r, double hub, double radius) {
        return r >= hub && r <= radius;
    }

    /** Whether a column lies on a burned line of the dial: the rim, the hub's circle or a spoke. */
    public static boolean onDialLine(int dx, int dz, double radius, double hub, double theta0) {
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r > radius + RIM_HALF) {
            return false;
        }
        if (Math.abs(r - radius) <= RIM_HALF || Math.abs(r - hub) <= SPOKE_HALF) {
            return true;
        }
        if (r < hub || r > radius) {
            return false;
        }
        // spokes stand on the boundaries between sectors, half a sector off each numeral
        double a = Math.atan2(dz, dx) - theta0 - SECTOR * 0.5D;
        double off = a - SECTOR * Math.round(a / SECTOR);
        return r * Math.abs(Math.sin(off)) <= SPOKE_HALF;
    }

    /** The turn running at a tick, or -1 outside the three turns. */
    public static int turnAt(Times times, int tick) {
        for (int n = 0; n < TURNS; n++) {
            if (tick >= times.turnStart()[n] && tick < times.turnStart()[n] + times.turnTicks()[n]) {
                return n;
            }
        }
        return -1;
    }

    /** How many turns the minute hand has made, 0 to 3, continuously. */
    public static double progress(Times times, double tick) {
        if (tick <= times.turnStart()[0]) {
            return 0.0D;
        }
        for (int n = 0; n < TURNS; n++) {
            int start = times.turnStart()[n];
            int ticks = times.turnTicks()[n];
            if (tick < start + ticks) {
                return n + (tick - start) / ticks;
            }
        }
        return TURNS;
    }

    public static double minuteAngle(double theta0, Times times, double tick) {
        return theta0 - SECTOR * 0.5D + Math.PI * 2.0D * progress(times, tick);
    }

    /** The hour hand creeps one sector a turn: it points at I, II and III as the turns end. */
    public static double hourAngle(double theta0, Times times, double tick) {
        return theta0 + SECTOR * progress(times, tick);
    }

    /** The tick sector j erupts on turn n: when the minute hand reaches its numeral. */
    public static int eruptionTick(Times times, int turn, int sector) {
        return times.turnStart()[turn] + (int) Math.floor((sector + 0.5D) * times.turnTicks()[turn] / SECTORS);
    }

    /** The sector erupting at a tick, or -1. */
    public static int eruptionAt(Times times, int tick) {
        int turn = turnAt(times, tick);
        if (turn < 0) {
            return -1;
        }
        for (int j = 0; j < SECTORS; j++) {
            int at = eruptionTick(times, turn, j);
            if (at == tick) {
                return j;
            }
            if (at > tick) {
                return -1;
            }
        }
        return -1;
    }

    /** The sector struck most recently (safe until the hand comes round), or -1 before the first and after the turns. */
    public static int lastStruck(Times times, int tick) {
        int turn = turnAt(times, tick);
        if (turn < 0) {
            return -1;
        }
        int last = turn > 0 ? SECTORS - 1 : -1;
        for (int j = 0; j < SECTORS; j++) {
            if (eruptionTick(times, turn, j) <= tick) {
                last = j;
            } else {
                break;
            }
        }
        return last;
    }

    /** The sector the hand will strike next, or -1 when no eruption is left. */
    public static int armedSector(Times times, int tick) {
        int turn = turnAt(times, tick);
        if (turn < 0) {
            return -1;
        }
        for (int j = 0; j < SECTORS; j++) {
            if (eruptionTick(times, turn, j) >= tick) {
                return j;
            }
        }
        return turn < TURNS - 1 ? 0 : -1;
    }

    public static int strokeSafe() {
        return STROKE_SAFE;
    }

    /** The stroke strikes the hub and every sector but III. */
    public static boolean strokeStrikes(int sector, boolean inHub) {
        return inHub || sector != STROKE_SAFE;
    }

    public static double eruption(double damage) {
        return damage * ERUPTION_SHARE;
    }

    public static double stroke(double damage) {
        return damage * STROKE_SHARE;
    }

    public static double castRadius(double sizeFactor) {
        return testRadius > 0.0D ? testRadius : ApexScale.radius(RADIUS_BASE, sizeFactor);
    }

    public static int editCap(double radius) {
        return ApexScale.editCap(EDIT_CAP, radius, RADIUS_BASE);
    }
}
