package com.efkrdnz.magical.magic.blast;

/**
 * How a blast reaches a body: damage and throw as functions of distance, radius and cover. Pure.
 *
 * <p>Damage falls as {@code (1 - d/r)^1.4}, so the heart is lethal and the edge stings; cover can
 * take at most {@link #COVER_SHARE} of it away, because magic is not stopped by a wall the way a
 * pressure wave is - a body crouched behind stone still feels a quarter of it.
 */
public final class BlastFalloff {
    /** At most this much of a hit a full wall takes off. */
    public static final float COVER_SHARE = 0.75F;
    private static final float DAMAGE_CURVE = 1.4F;
    /** Throw speed in blocks a tick at the heart of a one-knockback, four-block blast. */
    private static final float THROW = 1.1F;

    private BlastFalloff() {}

    /** 1 at the centre, 0 at and past the radius. */
    public static float reach(double distance, float radius) {
        if (radius <= 0.0F || distance >= radius) {
            return 0.0F;
        }
        return (float) (1.0D - Math.max(0.0D, distance) / radius);
    }

    /** {@code seen}: the share of the body the centre can see (vanilla's seen percent), 0..1. */
    public static float damage(float power, double distance, float radius, float seen) {
        return damage(power, distance, radius, seen, false);
    }

    /** As above; with {@code lineOfSight} cover takes everything it hides, as it does from light. */
    public static float damage(float power, double distance, float radius, float seen, boolean lineOfSight) {
        float f = reach(distance, radius);
        if (f <= 0.0F || power <= 0.0F) {
            return 0.0F;
        }
        float visible = Math.max(0.0F, Math.min(1.0F, seen));
        float cover = lineOfSight ? visible : 1.0F - COVER_SHARE * (1.0F - visible);
        return power * (float) Math.pow(f, DAMAGE_CURVE) * cover;
    }

    /** Speed thrown, blocks a tick; bigger blasts throw further but not in proportion. */
    public static float throwSpeed(float knockback, double distance, float radius, float seen, float resistance) {
        float f = reach(distance, radius);
        if (f <= 0.0F || knockback <= 0.0F) {
            return 0.0F;
        }
        float size = (float) Math.sqrt(radius / 4.0F);
        float kept = 1.0F - Math.max(0.0F, Math.min(1.0F, resistance));
        return THROW * knockback * f * size * (0.4F + 0.6F * Math.max(0.0F, Math.min(1.0F, seen))) * kept;
    }
}
