package com.efkrdnz.magical.entity;

/**
 * The tower aura's silhouette: its radius at each height, from {@code Radius} at the anchor to
 * {@code TopRadius} at the crown. The bend is a smoothstep, so the shell leaves the base and meets
 * the crown upright and does its turning in between, the way a wall that tapers bends, rather than
 * standing as a straight cone with a kink at each end. Pure: the entity's culling box and the
 * renderer both read it.
 */
public final class TowerAuraShape {
    private TowerAuraShape() {}

    /** The radius {@code fraction} of the way up (0 the anchor, 1 the crown; clamped). */
    public static float radiusAt(float bottom, float top, float fraction) {
        float t = Math.max(0.0F, Math.min(1.0F, fraction));
        float bend = t * t * (3.0F - 2.0F * t);
        return bottom + (top - bottom) * bend;
    }

    /** The widest the shell gets anywhere: the bend never reaches past either end. */
    public static float widest(float bottom, float top) {
        return Math.max(bottom, top);
    }
}
