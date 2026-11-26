package com.efkrdnz.magical.magic.apex;

/**
 * Judgement as arithmetic: its timeline at a tempo, its heat falling from the core to the rim, its
 * damage as shares of the skill's damage stat D. No Minecraft in here; the entity, the codex readout
 * and {@code FinalJudgementTest} read the same functions.
 *
 * <p>The Verdict is read in {@code round(60 / tempo)} ticks (36 to 90), the pillar descends in 10, the
 * Sentence lasts 200 and the Silence 30. The radius R is 100 at no Size points; the core is 10 to 12
 * per hundred of it, and the heat outside the core is {@code (1 - s)^2} of the way to the rim.
 */
public final class FinalJudgement {
    public static final int VERDICT_BASE = 60;
    public static final int VERDICT_MIN = 36;
    public static final int VERDICT_MAX = 90;
    public static final int DESCENT = 10;
    public static final int SENTENCE = 200;
    public static final int SILENCE = 30;
    /** The counter is offered from this long before the Verdict ends until this long after. */
    public static final int COUNTER_LEAD = 10;
    public static final int COUNTER_TAIL = 2;
    /** A lock stops following its body this long before the Verdict ends. */
    public static final int LOCK_LEAD = 20;

    /** Range of the aim. */
    public static final double RANGE = 64.0D;
    public static final double LOCK_FOLLOW = 0.3D;
    /** In the Sentence a locked pillar walks toward its body this fast, this far at most. */
    public static final double WALK = 0.06D;
    public static final double WALK_MAX = 12.0D;
    /** Speed multipliers: a body Arraigned in the core during the Verdict, and the channelling caster. */
    public static final double ARRAIGNED = 0.5D;
    public static final double CHANNEL = 0.3D;

    /** The radius of the Sentence at no Size points, in blocks. */
    public static final double RADIUS_BASE = 100.0D;
    /** The core per hundred blocks of radius, at the impact and at the end of the Sentence. */
    public static final double CORE_START = 10.0D;
    public static final double CORE_END = 12.0D;
    /** The core reaches this far under the anchor; above it, to the top. */
    public static final double CORE_BELOW = 24.0D;
    /** The top of the pillar stands this far over the world's highest block. */
    public static final int TOP_ABOVE_MAX_Y = 48;
    /** The heat front reaches the rim this long after the impact, at tempo 1. */
    public static final int FRONT_TICKS = 120;

    public static final double IMPACT_SHARE = 0.5D;
    public static final double PULSE_SHARE = 0.0375D;
    public static final int PULSE_EVERY = 5;
    public static final double BLAST_SHARE = 0.08D;
    /** The blast ring runs out from the impact this many blocks a tick. */
    public static final double BLAST_SPEED = 4.0D;
    public static final double HEAT_SHARE = 0.0125D;
    public static final int HEAT_EVERY = 10;
    public static final double SCORCH_STEP = 0.15D;
    public static final int SCORCH_CAP = 8;
    /** One Scorch stack is shed this often by a body outside the heat. */
    public static final int SCORCH_SHED_EVERY = 20;

    /** The terrain the heat may write at R 100, and the columns it may read a tick. */
    public static final int EDIT_CAP = 14000;
    public static final int COLUMN_VISITS = 400;
    /** Inside this share of R, grass is all but certain to scorch, so the scar reads from above. */
    public static final double CERTAIN_WITHIN = 0.6D;
    public static final double GRASS_CERTAINTY = 0.97D;

    /** An interrupt in the Verdict: knocked this far within this many ticks. */
    public static final double INTERRUPT_DISTANCE = 3.0D;
    public static final int INTERRUPT_WINDOW = 10;

    public static final double QUAKE_IMPACT = 0.9D;
    public static final double QUAKE_IMPACT_REACH = 1.6D;
    public static final int QUAKE_IMPACT_TICKS = 30;
    public static final double RUMBLE = 0.12D;
    public static final int RUMBLE_EVERY = 20;

    public static final int PRISM_SIDES = 12;
    public static final int SEALS = CircleStack.SEAL_DROP.length;

    /** For game tests only: a radius above zero replaces the tuned one, so a small template can hold a rim. */
    public static double testRadius;

    private FinalJudgement() {}

    /** One cast's clock at its tempo. */
    public record Times(double tempo, int verdict, int impact, int sentenceEnd, int total) {
        public int counterFrom() {
            return verdict - COUNTER_LEAD;
        }

        public int counterUntil() {
            return verdict + COUNTER_TAIL;
        }

        public int lockUntil() {
            return verdict - LOCK_LEAD;
        }

        /** Ticks from the impact to the heat reaching the rim. */
        public int frontTicks() {
            return (int) Math.max(1L, Math.round(FRONT_TICKS / tempo));
        }

        /** How many of the five seals stand lit at a tick, from the top down across the Verdict. */
        public int sealsLit(int tick) {
            if (tick < 0) {
                return 0;
            }
            return Math.min(SEALS, tick * SEALS / Math.max(1, verdict) + 1);
        }

        public boolean pulseAt(int tick) {
            return tick > impact && tick <= sentenceEnd && (tick - impact) % PULSE_EVERY == 0;
        }

        public boolean heatAt(int tick) {
            return tick > impact && tick <= sentenceEnd && (tick - impact) % HEAT_EVERY == 0;
        }

        public CatastropheTimeline timeline() {
            return new CatastropheTimeline(
                    new CatastropheTimeline.Length("verdict", verdict),
                    new CatastropheTimeline.Length("descent", DESCENT),
                    new CatastropheTimeline.Length("sentence", SENTENCE),
                    new CatastropheTimeline.Length("silence", SILENCE));
        }
    }

    public static Times times(double tempo) {
        int verdict = verdictTicks(tempo);
        int impact = verdict + DESCENT;
        int sentenceEnd = impact + SENTENCE;
        return new Times(tempo, verdict, impact, sentenceEnd, sentenceEnd + SILENCE);
    }

    /** The clock at no Speed points. */
    public static final Times DEFAULT = times(1.0D);

    /** How long the Verdict lasts at a tempo: 60 ticks at 1, between 36 and 90. */
    public static int verdictTicks(double tempo) {
        return (int) Math.max(VERDICT_MIN, Math.min(VERDICT_MAX, Math.round(VERDICT_BASE / tempo)));
    }

    /** The Sentence's radius at a size factor. */
    public static double radius(double sizeFactor) {
        return ApexScale.radius(RADIUS_BASE, sizeFactor);
    }

    /** The radius a cast takes: the tuned one, or the test's. */
    public static double castRadius(double sizeFactor) {
        return testRadius > 0.0D ? testRadius : radius(sizeFactor);
    }

    public static int editCap(double radius) {
        return ApexScale.editCap(EDIT_CAP, radius, RADIUS_BASE);
    }

    public static double top(int maxY) {
        return maxY + TOP_ABOVE_MAX_Y;
    }

    /** The core's radius: 10 per hundred of R until the impact, growing to 12 over the Sentence. */
    public static double coreRadius(double radius, Times times, int tick) {
        double scale = radius / RADIUS_BASE;
        if (tick <= times.impact()) {
            return CORE_START * scale;
        }
        double f = Math.min(1.0D, (tick - times.impact()) / (double) SENTENCE);
        return (CORE_START + (CORE_END - CORE_START) * f) * scale;
    }

    /** The heat at {@code r} from the axis: 1 in the core, {@code (1 - s)^2} beyond it, 0 past the rim. */
    public static double heat(double r, double core, double radius) {
        if (r <= core) {
            return 1.0D;
        }
        if (r >= radius || radius <= core) {
            return 0.0D;
        }
        double left = 1.0D - (r - core) / (radius - core);
        return left * left;
    }

    /** How far the heat has reached: the core's edge at the impact, the rim {@link Times#frontTicks} later. */
    public static double front(double radius, double core, Times times, int tick) {
        if (tick < times.impact()) {
            return 0.0D;
        }
        double f = Math.min(1.0D, (tick - times.impact()) / (double) times.frontTicks());
        return core + (radius - core) * f;
    }

    /** How far the blast ring has run out from the impact; negative before it. */
    public static double blastReach(Times times, int tick) {
        return tick < times.impact() ? -1.0D : (tick - times.impact()) * BLAST_SPEED;
    }

    public static double impact(double damage) {
        return damage * IMPACT_SHARE;
    }

    public static double pulse(double damage) {
        return damage * PULSE_SHARE;
    }

    public static double blast(double damage, double heat) {
        return damage * BLAST_SHARE * heat;
    }

    /** One heat pulse on a body carrying {@code stacks} of Scorch: +15% a stack, eight at most. */
    public static double heatDamage(double damage, double heat, int stacks) {
        return damage * HEAT_SHARE * heat * (1.0D + SCORCH_STEP * Math.max(0, Math.min(SCORCH_CAP, stacks)));
    }

    public static int pulses() {
        return SENTENCE / PULSE_EVERY;
    }

    /** What a body that never leaves the core takes from the impact and every pulse. */
    public static double fullExposure(double damage) {
        return impact(damage) + pulses() * pulse(damage);
    }

    /** The scar's certainty floor at {@code r}: near-certain inside {@link #CERTAIN_WITHIN} of R. */
    public static double certainty(double r, double radius) {
        return r <= CERTAIN_WITHIN * radius ? GRASS_CERTAINTY : 0.0D;
    }
}
