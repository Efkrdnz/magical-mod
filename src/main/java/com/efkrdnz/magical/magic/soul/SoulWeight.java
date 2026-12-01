package com.efkrdnz.magical.magic.soul;

/**
 * What a soul weighs: how much it has done that a soul is weighed for. Pure; {@code SoulWeightTest}
 * pins it. A weight runs 0 (a feather) to 1 (damned), and Weigh lands {@link #damage} by it, so the
 * same skill barely touches a lamb and crushes a murderer.
 */
public final class SoulWeight {
    /** What kind of soul it is, before anything it has done: a monster starts heavier than a cow. */
    public enum Kind {
        PLAYER(0.10F), MONSTER(0.35F), NEUTRAL(0.15F), INNOCENT(0.05F);

        private final float base;

        Kind(float base) {
            this.base = base;
        }

        public float base() {
            return base;
        }
    }

    /** How the scale comes down, lightest first. */
    public enum Verdict {
        FEATHER, LIGHT, HEAVY, DAMNED;

        public static Verdict of(float weight) {
            if (weight < 0.2F) {
                return FEATHER;
            }
            if (weight < 0.45F) {
                return LIGHT;
            }
            return weight < 0.75F ? HEAVY : DAMNED;
        }
    }

    /** The sins a soul can own. */
    public static final int SINS = 7;
    /** Shares of the weight. */
    static final float SIN_SHARE = 0.30F;
    static final float GAUGE_SHARE = 0.15F;
    static final float CORRUPTION_SHARE = 0.15F;
    static final float PLAYER_KILL_SHARE = 0.25F;
    static final float KILL_SHARE = 0.25F;
    /** Kills that fill each share. */
    static final int PLAYER_KILLS_FULL = 10;
    static final int PLAYER_MOB_KILLS_FULL = 400;
    static final int MOB_KILLS_FULL = 5;
    /** What a feather and the damned take of the base, and every weight between on a line. */
    public static final float LIGHTEST = 0.2F;
    public static final float HEAVIEST = 2.0F;

    /**
     * One soul's record.
     *
     * @param sins        sins owned, 0..7
     * @param gauge       the fullest sin gauge as a share, 0..1
     * @param corruption  the blood debt as a share, 0..1
     * @param playerKills players it has killed
     * @param kills       everything else it has killed
     */
    public record Reading(Kind kind, int sins, float gauge, float corruption, int playerKills, int kills) {
        public static Reading of(Kind kind, int playerKills, int kills) {
            return new Reading(kind, 0, 0.0F, 0.0F, playerKills, kills);
        }
    }

    private SoulWeight() {}

    public static float weigh(Reading reading) {
        float weight = reading.kind().base();
        weight += SIN_SHARE * clamp(reading.sins() / (float) SINS);
        weight += GAUGE_SHARE * clamp(reading.gauge());
        weight += CORRUPTION_SHARE * clamp(reading.corruption());
        weight += PLAYER_KILL_SHARE * clamp(reading.playerKills() / (float) PLAYER_KILLS_FULL);
        int full = reading.kind() == Kind.PLAYER ? PLAYER_MOB_KILLS_FULL : MOB_KILLS_FULL;
        weight += KILL_SHARE * clamp(reading.kills() / (float) full);
        return clamp(weight);
    }

    /** What Weigh lands on a soul of this weight, of the skill's {@code base} damage. */
    public static float damage(float base, float weight) {
        return base * (LIGHTEST + (HEAVIEST - LIGHTEST) * clamp(weight));
    }

    private static float clamp(float value) {
        return Float.isNaN(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
    }
}
