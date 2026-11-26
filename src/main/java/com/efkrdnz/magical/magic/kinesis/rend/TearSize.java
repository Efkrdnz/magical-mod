package com.efkrdnz.magical.magic.kinesis.rend;

/**
 * How far an opening has been pulled after so many ticks, and what it is by then. Pure; both sides ask
 * it, and {@code TearSizeTest} pins it.
 */
public record TearSize(Kind kind, double width, double height) {
    /** Let go sooner than this and it was no tear. */
    public static final int TAP = 10;
    /** Ticks the hands take to be in the air up to the wrist: until then nothing has given. */
    public static final int BURIED = 6;
    /** The bottom of an opening is this far under the place the hands went in, about a wielder's feet. */
    public static final double BELOW = 1.45D;

    private static final double[] TICKS = {4.0D, BURIED, TAP, 20.0D, 40.0D, 100.0D};
    /** A gate, the moment it is one. */
    private static final double WHOLE = 40.0D;
    private static final double GATE = 4.0D;
    private static final double[] WIDTHS = {0.0D, 0.16D, 0.6D, 2.0D, 4.0D, 12.0D};
    private static final double[] HEIGHTS = {0.2D, 1.3D, 2.2D, 3.4D, 5.6D, 10.0D};
    private static final double SLOWEST = 0.5D;
    private static final double FASTEST = 2.5D;
    private static final double WIDEST = 16.0D;

    /** What an opening is; from {@link #SLIT} on each is dearer than the one before. */
    public enum Kind {
        NONE(0, 0, 0),
        /** The storage. */
        SLIT(10, 20, 0),
        /** The way into the pocket room. */
        DOOR(30, 180, 1100),
        /** The way to somewhere else. */
        GATE(60, 300, 1400);

        private final int mana;
        private final int clock;
        private final int life;

        Kind(int mana, int clock, int life) {
            this.mana = mana;
            this.clock = clock;
            this.life = life;
        }

        /** Scaled as every price is. */
        public int mana(float costScale) {
            return Math.round(mana * costScale);
        }

        public int clock() {
            return clock;
        }

        /** Ticks it stays open; 0 for as long as it is used. */
        public int life() {
            return life;
        }
    }

    /** @param size how wide a gate may go, as the skill's tuning has it; @param speed how fast it tears */
    public static TearSize of(double ticks, double size, double speed) {
        double t = ticks * Math.max(SLOWEST, Math.min(FASTEST, speed));
        Kind kind = t < TAP ? Kind.NONE : t < 20.0D ? Kind.SLIT : t < WHOLE ? Kind.DOOR : Kind.GATE;
        return new TearSize(kind, width(t, widest(size)), along(HEIGHTS, t));
    }

    public static double widest(double size) {
        return Math.max(GATE, Math.min(WIDEST, 12.0D * Math.sqrt(Math.max(0.0D, size))));
    }

    /** The opening a wielder gets who reached this one and can have no more than {@code most}. */
    public TearSize atMost(Kind most) {
        return kind.compareTo(most) <= 0 ? this : switch (most) {
            case NONE -> new TearSize(Kind.NONE, 0.0D, 0.0D);
            case SLIT -> new TearSize(Kind.SLIT, 0.6D, 2.2D);
            default -> new TearSize(Kind.DOOR, 2.0D, 3.4D);
        };
    }

    /** How far over the place the hands went in the middle of an opening this high is. */
    public static double rise(double height) {
        return Math.max(0.0D, height * 0.5D - BELOW);
    }

    /** Past a gate's four blocks it is the same pull, to however wide this one may go. */
    private static double width(double t, double widest) {
        double u = Math.min(1.0D, (t - WHOLE) / (TICKS[TICKS.length - 1] - WHOLE));
        return t <= WHOLE ? along(WIDTHS, t) : GATE + (widest - GATE) * u;
    }

    private static double along(double[] values, double t) {
        if (t <= TICKS[0]) {
            return values[0] * Math.max(0.0D, t / TICKS[0]);
        }
        for (int i = 1; i < TICKS.length; i++) {
            if (t <= TICKS[i]) {
                double u = (t - TICKS[i - 1]) / (TICKS[i] - TICKS[i - 1]);
                return values[i - 1] + (values[i] - values[i - 1]) * u;
            }
        }
        return values[values.length - 1];
    }
}
