package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.magic.MagicAttribute;

/**
 * Everything a magical explosion is, as four independent axes and an attribute. Nothing here
 * derives one axis from another: a blast can be huge and harmless, tiny and ruinous, or look like
 * a firestorm while reaching three blocks.
 *
 * <ul>
 *   <li>{@code attribute} - what it is made of: its colours, its matter, what it does to a body and
 *       how it treats the ground ({@link BlastNature}, {@link BlastLook}).</li>
 *   <li>{@code power} - damage at the centre, in half-hearts, before falloff and cover.</li>
 *   <li>{@code radius} - the functional reach in blocks: who is hurt and thrown.</li>
 *   <li>{@code destruction} - how hard it is on blocks, in vanilla explosion-power units (TNT is
 *       4). Zero breaks nothing. It decides the crater on its own ({@link BlastCrater}).</li>
 *   <li>{@code visualSize} - how big it looks, in blocks of fireball radius. Only the drawing and
 *       the particles read it.</li>
 * </ul>
 *
 * <p>Pure: no Minecraft. A golem's death blast, a skill or a command each build one of these and
 * hand it to the service.
 */
public record BlastSpec(MagicAttribute attribute, float power, float radius, float destruction, float visualSize) {
    public static final float MAX_POWER = 1000.0F;
    public static final float MIN_RADIUS = 0.5F;
    public static final float MAX_RADIUS = 48.0F;
    public static final float MAX_DESTRUCTION = 12.0F;
    public static final float MIN_VISUAL = 0.25F;
    public static final float MAX_VISUAL = 32.0F;

    public BlastSpec {
        if (attribute == null) {
            attribute = MagicAttribute.ARCANE;
        }
        power = clamp(power, 0.0F, MAX_POWER, 0.0F);
        radius = clamp(radius, MIN_RADIUS, MAX_RADIUS, 4.0F);
        destruction = clamp(destruction, 0.0F, MAX_DESTRUCTION, 0.0F);
        visualSize = clamp(visualSize, MIN_VISUAL, MAX_VISUAL, radius);
    }

    /** A blast that looks as big as it reaches. */
    public static BlastSpec of(MagicAttribute attribute, float power, float radius, float destruction) {
        return new BlastSpec(attribute, power, radius, destruction, radius * 0.6F);
    }

    public BlastSpec withVisualSize(float size) {
        return new BlastSpec(attribute, power, radius, destruction, size);
    }

    /** What the attribute does to the destruction it is given. */
    public float effectiveDestruction() {
        return Math.min(MAX_DESTRUCTION, destruction * BlastNature.of(attribute).destruction());
    }

    private static float clamp(float value, float low, float high, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value) && value < 0.0F) {
            return Math.max(low, Math.min(high, fallback));
        }
        return Math.max(low, Math.min(high, value));
    }
}
