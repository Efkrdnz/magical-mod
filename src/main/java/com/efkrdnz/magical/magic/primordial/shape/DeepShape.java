package com.efkrdnz.magical.magic.primordial.shape;

/**
 * The Deep, the first sea, as a function of time alone: how high the sea stands, how far it reaches,
 * where its waves are, when the teeth bite and when the waterline passes each column on its way out.
 * The law, the renderer, the client mover and the screen all read this. Times are ticks since the law
 * began; offsets are blocks from the aim, heights from the aim's surface.
 *
 * <p>The plain sea wells up across the radius to {@link #DEPTH} over {@link #RISE_TICKS}, rolls with
 * three Gerstner trains, and drains over the last {@link #DRAIN_TICKS} from the rim inward; the
 * waterline's passing is when the scour takes a column ({@link #drainDue}). <b>Still Water</b> is the
 * same sea without a wave or a current. <b>Brine Wall</b> stands no sea: one wave runs out from the
 * aim ({@link #wallFront}, {@link #water}). <b>Undertow</b> stands none either: the ground opens in
 * channels ({@link DeepChannels}) and their water stands at {@link #CHANNEL_LEVEL}.
 */
public final class DeepShape {
    public static final double DEPTH = 24.0D;
    public static final int RISE_TICKS = 160;
    public static final int DRAIN_TICKS = 200;
    public static final int TEETH_EVERY = 40;
    /** The ring of teeth closes this many ticks before it bites. */
    public static final int TEETH_LEAD = 12;
    public static final double WAVE_AMP = 0.8D;
    /** Ticks the Brine Wall takes to run out to its radius. */
    public static final int WALL_TICKS = 200;
    public static final double WALL_HEIGHT = 40.0D;
    /** How far behind its crest the wave's back runs down to the wash. */
    public static final double WALL_BACK = 22.0D;
    /** Ticks the wave's wash lingers after it, before the law ends. */
    public static final int WALL_TAIL = 120;
    /** Radius of the mound the scour leaves at the heart. */
    public static final int BASIN = 12;
    public static final double CURRENT = 0.035D;
    public static final double SINK = 0.025D;
    /** Undertow's water line, against the aim's surface, and how deep its channels open. */
    public static final double CHANNEL_LEVEL = -1.0D;
    public static final int CHANNEL_DEPTH = 18;
    public static final int SCOUR_GAP = 6;

    public enum Mode { SEA, STILL, WALL, UNDERTOW }

    private static final double[][] TRAINS = {
        // wavelength, amplitude share, heading offset
        {23.0D, 0.47D, 0.0D},
        {13.0D, 0.32D, 1.9D},
        {7.0D, 0.21D, 4.1D},
    };

    private final Mode mode;
    private final double radius;
    private final int duration;
    private final double angle;
    private final DeepChannels channels;

    private DeepShape(Mode mode, double radius, int duration, double angle) {
        this.mode = mode;
        this.radius = Math.max(16.0D, radius);
        this.duration = Math.max(RISE_TICKS + DRAIN_TICKS + 80, duration);
        this.angle = angle;
        this.channels = mode == Mode.UNDERTOW ? new DeepChannels(this.radius, angle) : null;
    }

    public static DeepShape of(String perk, double radius, int duration, double angle) {
        Mode mode = switch (perk) {
            case "still_water" -> Mode.STILL;
            case "brine_wall" -> Mode.WALL;
            case "undertow" -> Mode.UNDERTOW;
            default -> Mode.SEA;
        };
        return new DeepShape(mode, radius, duration, angle);
    }

    public Mode mode() { return mode; }
    public double radius() { return radius; }
    public boolean sea() { return mode == Mode.SEA || mode == Mode.STILL; }
    public boolean still() { return mode == Mode.STILL; }
    public boolean wall() { return mode == Mode.WALL; }
    public boolean undertow() { return mode == Mode.UNDERTOW; }
    public DeepChannels channels() { return channels; }

    public int length() {
        return mode == Mode.WALL ? WALL_TICKS + WALL_TAIL : duration;
    }

    // ---- The standing sea ----

    public int drainStart() {
        return length() - DRAIN_TICKS;
    }

    /** How far the sea has risen, 0..1. */
    public double risen(double t) {
        return smooth(t / RISE_TICKS);
    }

    /** How far the sea has drained, 0..1, rim first. */
    public double drained(double t) {
        double x = clamp((t - drainStart()) / DRAIN_TICKS);
        return 1.0D - (1.0D - x) * (1.0D - x);
    }

    /** The sea's mean height over the aim's surface. */
    public double level(double t) {
        if (!sea() || t < 0.0D) {
            return 0.0D;
        }
        return DEPTH * risen(t) * (1.0D - 0.7D * drained(t));
    }

    /** How far out the water reaches. */
    public double extent(double t) {
        if (t < 0.0D) {
            return 0.0D;
        }
        return switch (mode) {
            case SEA, STILL -> radius * (1.0D - drained(t));
            case WALL -> wallFront(t);
            case UNDERTOW -> channels.front(t, length());
        };
    }

    /** How much the waves are running, 0..1. */
    public double swell(double t) {
        return mode == Mode.SEA ? risen(t) * (1.0D - drained(t)) : 0.0D;
    }

    /** The waves' height at {@code (x, z)}: three Gerstner trains crossing, vertical only. */
    public double wave(double x, double z, double t) {
        double sum = 0.0D;
        for (double[] train : TRAINS) {
            double k = 2.0D * Math.PI / train[0];
            double heading = angle + train[2];
            double w = 0.35D * Math.sqrt(k);
            double p = (Math.cos(heading) * x + Math.sin(heading) * z) * k - w * t + train[2] * 3.1D;
            sum += train[1] * Math.sin(p);
        }
        return sum * WAVE_AMP;
    }

    /** Where the surface stands at {@code (x, z)}. */
    public double surface(double x, double z, double t) {
        double s = swell(t);
        return level(t) + (s > 0.0D ? wave(x, z, t) * s : 0.0D);
    }

    /** Whether a point is under water. {@code y} is from the aim's surface. */
    public boolean inSea(double x, double y, double z, double t) {
        if (t < 0.0D || t > length()) {
            return false;
        }
        double d = Math.sqrt(x * x + z * z);
        return switch (mode) {
            case SEA, STILL -> d < extent(t) && y < surface(x, z, t) && level(t) > 0.5D;
            case WALL -> y < water(d, t) && d <= wallFront(t) + 1.0D;
            case UNDERTOW -> y < CHANNEL_LEVEL && y > -CHANNEL_DEPTH - 8.0D
                    && channels.open((int) Math.floor(x), (int) Math.floor(z), t, length());
        };
    }

    /** Whether a submerged point lies in the deepest third, where the teeth reach. */
    public boolean deepest(double y, double t) {
        return switch (mode) {
            case SEA, STILL -> y <= level(t) / 3.0D;
            case UNDERTOW -> y <= CHANNEL_LEVEL - CHANNEL_DEPTH * 2.0D / 3.0D;
            case WALL -> false;
        };
    }

    /** The pull toward the heart, per tick, at distance {@code d}. */
    public double current(double d, double t) {
        if (mode != Mode.SEA) {
            return 0.0D;
        }
        return CURRENT * Math.min(1.0D, d / 16.0D) * swell(t);
    }

    /** How hard the water pulls down, per tick. Undertow drags into its abyss. */
    public double sink() {
        return switch (mode) {
            case SEA -> SINK;
            case UNDERTOW -> SINK * 2.5D;
            default -> 0.0D;
        };
    }

    /** Whether the teeth bite at {@code t}. */
    public boolean teethAt(int t) {
        if (mode == Mode.WALL || t % TEETH_EVERY != 0) {
            return false;
        }
        int first = mode == Mode.UNDERTOW ? 80 : RISE_TICKS;
        int last = mode == Mode.UNDERTOW ? length() - 20 : drainStart();
        return t >= first && t < last;
    }

    /** The tick the waterline passes {@code d} as the sea drains, rim first. */
    public int drainDue(double d) {
        double x = 1.0D - Math.sqrt(clamp(d / radius));
        return drainStart() + (int) Math.ceil(x * DRAIN_TICKS);
    }

    // ---- The Brine Wall ----

    /** Where the wave's crest stands: it runs out fast and slows as it spreads. */
    public double wallFront(double t) {
        double x = clamp(t / WALL_TICKS);
        return 4.0D + (radius - 4.0D) * (1.0D - (1.0D - x) * (1.0D - x));
    }

    /** The tick the crest reaches {@code d}: the inverse of {@link #wallFront}. */
    public int wallDue(double d) {
        double f = clamp((d - 4.0D) / (radius - 4.0D));
        return (int) Math.ceil((1.0D - Math.sqrt(1.0D - f)) * WALL_TICKS);
    }

    /** How tall the crest stands: lower as it spreads, falling in after it has run its course. */
    public double wallHeight(double t) {
        double p = clamp(t / WALL_TICKS);
        double grow = clamp(t / 20.0D);
        double fall = 1.0D - clamp((t - WALL_TICKS) / 40.0D);
        return WALL_HEIGHT * (0.45D + 0.55D * (1.0D - p)) * grow * fall;
    }

    /** The water standing at {@code d}: the wave's back behind its crest, then a wash that runs off. */
    public double water(double d, double t) {
        if (mode != Mode.WALL || t < 0.0D) {
            return 0.0D;
        }
        double front = wallFront(t);
        double u = (front - d) / WALL_BACK;
        if (u < 0.0D) {
            return 0.0D;
        }
        double wash = 2.5D * (1.0D - clamp((t - wallDue(d)) / 80.0D));
        if (u > 1.0D) {
            return wash;
        }
        return Math.max(wash, wallHeight(t) * (0.12D + 0.88D * Math.pow(1.0D - u, 1.7D)));
    }

    /** Whether a body at {@code d}, {@code y} is caught in the wave's face and carried. */
    public boolean carries(double d, double y, double t) {
        double front = wallFront(t);
        return mode == Mode.WALL && t <= WALL_TICKS + 10 && d >= front - WALL_BACK && d <= front + 1.5D
                && y < water(Math.min(d, front), t) + 0.5D;
    }

    static double clamp(double v) {
        return v < 0.0D ? 0.0D : v > 1.0D ? 1.0D : v;
    }

    static double smooth(double v) {
        double c = clamp(v);
        return c * c * (3.0D - 2.0D * c);
    }
}
