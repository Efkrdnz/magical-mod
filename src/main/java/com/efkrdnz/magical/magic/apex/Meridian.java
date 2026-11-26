package com.efkrdnz.magical.magic.apex;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Celestial Meridian as arithmetic: a sphere of radius R split by a vertical great circle into a Day
 * half and a Night half, the circle turning about the vertical through the centre. Pure; the entity,
 * the renderer, the client matter and the codex readout read the same numbers.
 *
 * <p>Angles are radians on the ground plane, measured from +x toward +z, so the Day half is where
 * {@code dx cos(angle) + dz sin(angle) > 0}. The circle stands still through the Dawn, turns once every
 * {@link #TURN_BASE} ticks at tempo 1 through the Turning, and stands where it stopped through the
 * Dusk. A Solstice never turns.
 */
public final class Meridian {
    /** The sphere's radius at no Size points, and the widest tuning can make it. */
    public static final double RADIUS_BASE = 100.0D;
    public static final double RADIUS_MAX = RADIUS_BASE * ApexScale.RADIUS_CEILING;
    /** One full turn at tempo 1, in ticks. */
    public static final int TURN_BASE = 240;

    public static final int DAWN_END = 40;
    public static final int TURNING_END = 280;
    public static final int TOTAL = 300;
    /** The counter is offered over the last ticks of the Dawn, to players inside the sphere. */
    public static final int COUNTER_FROM = 28;
    public static final int COUNTER_UNTIL = DAWN_END;
    public static final CatastropheTimeline TIMELINE = new CatastropheTimeline(
            new CatastropheTimeline.Length("dawn", DAWN_END),
            new CatastropheTimeline.Length("turning", TURNING_END - DAWN_END),
            new CatastropheTimeline.Length("dusk", TOTAL - TURNING_END));

    /** The aim's reach; a hit hangs the centre this far over it, a miss this far along the look. */
    public static final double AIM_RANGE = 96.0D;
    public static final double HIT_LIFT = 12.0D;
    public static final double AIR_DISTANCE = 64.0D;

    /** Day and Night act every this many ticks of the Turning. */
    public static final int PULSE_EVERY = 10;
    /** A Day pulse, as a share of the damage stat, before Scorch; the fire it leaves. */
    public static final double DAY_SHARE = 0.012D;
    public static final double SCORCH_STEP = 0.15D;
    public static final int SCORCH_CAP = 8;
    public static final int DAY_FIRE_TICKS = 60;
    /** Rime a Night pulse adds, on top of what moving feeds it. */
    public static final double RIME_PER_PULSE = 12.0D;
    /** Crossing the circle: Day into Night, Night into Day, and any crossing while Frozen. */
    public static final double QUENCH_SHARE = 0.03D;
    public static final double THAW_SHARE = 0.05D;
    public static final double SHATTER_SHARE = 0.2D;
    /** One crossing hit a body this often, at most. */
    public static final int CROSSING_GAP = 20;
    public static final double CROSSING_QUAKE = 0.15D;
    public static final int CROSSING_QUAKE_TICKS = 8;
    /** A Solstice's halves bite this much harder. */
    public static final double SOLSTICE_FACTOR = 1.5D;
    /** A Solstice writes its ground once, in a wave out from the centre that reaches R at this tick. */
    public static final int SOLSTICE_WAVE_END = 160;

    /** The heat a Day pass writes at the centre, falling to nothing at R; Night's cold is the whole share. */
    public static final double DAY_HEAT = 0.6D;
    /** The terrain the cast may write at R 100, and the columns it may read a tick. */
    public static final int EDIT_CAP = 16000;
    public static final int COLUMN_VISITS = 420;

    /** For game tests only: a radius above zero replaces the tuned one, so a stage can hold the sphere. */
    public static double testRadius;

    private Meridian() {}

    public static double radius(double sizeFactor) {
        return ApexScale.radius(RADIUS_BASE, sizeFactor);
    }

    public static double castRadius(double sizeFactor) {
        return testRadius > 0.0D ? testRadius : radius(sizeFactor);
    }

    public static int editCap(double radius) {
        return ApexScale.editCap(EDIT_CAP, radius, RADIUS_BASE);
    }

    /** How many ticks one turn takes at a tempo. */
    public static double turnTicks(double tempo) {
        return TURN_BASE / tempo;
    }

    /** The circle's angle at a moment of the timeline: still in the Dawn and the Dusk, and always for a Solstice. */
    public static double angle(double theta0, double tempo, double tick, boolean solstice) {
        if (solstice || tick <= DAWN_END) {
            return theta0;
        }
        double turning = Math.min(tick, TURNING_END) - DAWN_END;
        return theta0 + Math.PI * 2.0D * tempo * turning / TURN_BASE;
    }

    /** True when an offset off the centre lies on the Day side of a circle at {@code angle}. */
    public static boolean day(double dx, double dz, double angle) {
        return dx * Math.cos(angle) + dz * Math.sin(angle) > 0.0D;
    }

    /** True while the Day and the Night act: the Turning. */
    public static boolean turning(int tick) {
        return tick >= DAWN_END && tick < TURNING_END;
    }

    public static boolean pulseAt(int tick) {
        return turning(tick) && (tick - DAWN_END) % PULSE_EVERY == 0;
    }

    /** One Day pulse on a body carrying {@code scorch} stacks. */
    public static double dayBurn(double damage, int scorch) {
        return damage * DAY_SHARE * (1.0D + SCORCH_STEP * Math.max(0, Math.min(SCORCH_CAP, scorch)));
    }

    public static double dayPulse(double damage, int scorch, boolean solstice) {
        return dayBurn(damage, scorch) * (solstice ? SOLSTICE_FACTOR : 1.0D);
    }

    public static double rimePulse(boolean solstice) {
        return RIME_PER_PULSE * (solstice ? SOLSTICE_FACTOR : 1.0D);
    }

    /** Day into Night: the scorch carried is quenched. */
    public static double quench(double damage, int scorch) {
        return damage * QUENCH_SHARE * (1.0D + SCORCH_STEP * Math.max(0, Math.min(SCORCH_CAP, scorch)));
    }

    /** Night into Day: the rime carried thaws. */
    public static double thaw(double damage, double rime) {
        return damage * THAW_SHARE * Math.max(0.0D, Math.min(RimeGauge.MAX, rime)) / RimeGauge.MAX;
    }

    public static double shatter(double damage) {
        return damage * SHATTER_SHARE;
    }

    /** The heat a Day pass writes at {@code ratio} = distance / R. */
    public static double heat(double ratio) {
        return ratio >= 1.0D ? 0.0D : DAY_HEAT * (1.0D - Math.max(0.0D, ratio));
    }

    /** The cold a Night pass writes at {@code ratio}. */
    public static double cold(double ratio) {
        return ratio >= 1.0D ? 0.0D : 1.0D - Math.max(0.0D, ratio);
    }

    /** How far out a Solstice has written its ground at a tick. */
    public static double solsticeFront(double radius, int tick) {
        double f = (tick - DAWN_END) / (double) (SOLSTICE_WAVE_END - DAWN_END);
        return radius * Math.max(0.0D, Math.min(1.0D, f));
    }

    /**
     * Every column of a disc in order of bearing, so a turning circle can find the columns it swept
     * since the last tick by two binary searches. A bearing is in {@code [0, 2pi)} from +x toward +z;
     * a position along a circle that has turned several times is counted in units, {@code N} a turn.
     */
    public static final class Bearings {
        private static final int MAX_RADIUS = 200;
        private static final Map<Integer, Bearings> CACHE = new ConcurrentHashMap<>();
        private final short[] dx;
        private final short[] dz;
        private final double[] bearing;

        private Bearings(short[] dx, short[] dz, double[] bearing) {
            this.dx = dx;
            this.dz = dz;
            this.bearing = bearing;
        }

        public static Bearings of(int radius) {
            int r = Math.max(0, Math.min(MAX_RADIUS, radius));
            return CACHE.computeIfAbsent(r, Bearings::build);
        }

        private static Bearings build(int radius) {
            List<double[]> cells = new ArrayList<>();
            long r2 = (long) radius * radius;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if ((long) x * x + (long) z * z <= r2) {
                        cells.add(new double[] {x, z, wrap(Math.atan2(z, x))});
                    }
                }
            }
            cells.sort(Comparator.comparingDouble((double[] c) -> c[2]).thenComparingDouble(c -> c[0] * c[0] + c[1] * c[1]));
            short[] dx = new short[cells.size()];
            short[] dz = new short[cells.size()];
            double[] bearing = new double[cells.size()];
            for (int i = 0; i < cells.size(); i++) {
                dx[i] = (short) cells.get(i)[0];
                dz[i] = (short) cells.get(i)[1];
                bearing[i] = cells.get(i)[2];
            }
            return new Bearings(dx, dz, bearing);
        }

        public int size() {
            return dx.length;
        }

        public int dx(long unit) {
            return dx[(int) Math.floorMod(unit, (long) dx.length)];
        }

        public int dz(long unit) {
            return dz[(int) Math.floorMod(unit, (long) dz.length)];
        }

        /** The units a circle edge at {@code angle} has passed: every column whose bearing it has turned beyond. */
        public long unitsAt(double angle) {
            double turns = Math.floor(angle / (Math.PI * 2.0D));
            double within = angle - turns * Math.PI * 2.0D;
            return (long) turns * dx.length + below(within);
        }

        private int below(double within) {
            int low = 0;
            int high = bearing.length;
            while (low < high) {
                int mid = (low + high) >>> 1;
                if (bearing[mid] < within) {
                    low = mid + 1;
                } else {
                    high = mid;
                }
            }
            return low;
        }

        static double wrap(double angle) {
            double turn = Math.PI * 2.0D;
            double w = angle % turn;
            return w < 0.0D ? w + turn : w;
        }
    }
}
