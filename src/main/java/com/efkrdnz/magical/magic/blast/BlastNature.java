package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.EnumMap;
import java.util.Map;

/**
 * What an attribute's blast does, as opposed to how it looks ({@link BlastLook}). Pure numbers and
 * names: the service turns an {@link Affliction} into a vanilla effect, so this class can be read
 * by a test, a golem's resistance table or a tooltip without touching a registry.
 *
 * @param knockback     how hard bodies are thrown, against an Arcane blast's 1
 * @param destruction   how hard it is on blocks, against the spec's own destruction
 * @param implodes      draws bodies in during a charge before it bursts outward
 * @param chargeTicks   ticks between the cast and the bang (0: at once)
 * @param ignites       seconds a body it hurts burns for, and whether the crater is left alight
 * @param douses        puts out burning bodies and the fire in its reach
 * @param drains        share of the damage dealt that heals whoever owns the blast
 * @param undeadBonus   damage multiplier on the undead
 * @param affliction    the effect a hurt body carries away
 * @param afflictTicks  for how long
 * @param scatters      throws bodies in a direction of its own choosing rather than outward
 */
public record BlastNature(
        float knockback,
        float destruction,
        boolean implodes,
        int chargeTicks,
        int ignites,
        boolean douses,
        float drains,
        float undeadBonus,
        Affliction affliction,
        int afflictTicks,
        boolean scatters) {

    /** What a hurt body carries away. Mapped to vanilla effects by {@code MagicExplosionService}. */
    public enum Affliction {
        NONE, SLOW, WEAKEN, WITHER, GLOW, NAUSEA, DARKNESS, STAGGER
    }

    private static final Map<MagicAttribute, BlastNature> TABLE = new EnumMap<>(MagicAttribute.class);

    static {
        put(MagicAttribute.ARCANE, new BlastNature(1.3F, 1.0F, false, 0, 0, false, 0.0F, 1.0F, Affliction.NONE, 0, false));
        put(MagicAttribute.FIRE, new BlastNature(1.0F, 1.0F, false, 0, 6, false, 0.0F, 1.0F, Affliction.NONE, 0, false));
        // Water is a hammer of spray: it throws hardest, digs least, and leaves nothing burning.
        put(MagicAttribute.WATER, new BlastNature(1.7F, 0.6F, false, 0, 0, true, 0.0F, 1.0F, Affliction.SLOW, 40, false));
        // Space folds in on itself first, then lets go.
        put(MagicAttribute.SPATIAL, new BlastNature(0.8F, 1.1F, true, 16, 0, false, 0.0F, 1.0F, Affliction.NAUSEA, 60, false));
        put(MagicAttribute.SOUL, new BlastNature(0.7F, 0.5F, false, 0, 0, false, 0.0F, 1.0F, Affliction.WEAKEN, 120, false));
        put(MagicAttribute.DIVINE, new BlastNature(1.0F, 0.8F, false, 0, 0, false, 0.0F, 2.0F, Affliction.GLOW, 160, false));
        // Dark does not charge: it collapses after the bang (BlastSignature.COLLAPSE).
        put(MagicAttribute.DARK, new BlastNature(0.9F, 1.0F, false, 0, 0, false, 0.0F, 1.0F, Affliction.WITHER, 100, false));
        put(MagicAttribute.BLOOD, new BlastNature(0.8F, 0.7F, false, 0, 0, false, 0.25F, 1.0F, Affliction.WEAKEN, 60, false));
        put(MagicAttribute.CHAOS, new BlastNature(1.4F, 1.0F, false, 0, 0, false, 0.0F, 1.0F, Affliction.NAUSEA, 80, true));
        // The world's own blast: it is mostly ground thrown.
        put(MagicAttribute.PRIMORDIAL, new BlastNature(1.2F, 1.5F, false, 0, 0, false, 0.0F, 1.0F, Affliction.STAGGER, 40, false));
        put(MagicAttribute.ELDRITCH, new BlastNature(0.9F, 0.9F, false, 0, 0, false, 0.0F, 1.0F, Affliction.DARKNESS, 120, false));
        put(MagicAttribute.SWORD, new BlastNature(1.1F, 0.9F, false, 0, 0, false, 0.0F, 1.0F, Affliction.NONE, 0, false));
        // Air: it throws hardest of all, takes only what is loose, and blows a fire out.
        put(MagicAttribute.WIND, new BlastNature(2.2F, 0.45F, false, 0, 0, true, 0.0F, 1.0F, Affliction.STAGGER, 30, false));
    }

    private static void put(MagicAttribute attribute, BlastNature nature) {
        TABLE.put(attribute, nature);
    }

    public static BlastNature of(MagicAttribute attribute) {
        BlastNature nature = TABLE.get(attribute);
        return nature != null ? nature : TABLE.get(MagicAttribute.ARCANE);
    }

    /** Whether every attribute has a row; a test holds it. */
    static boolean complete() {
        return TABLE.size() == MagicAttribute.values().length;
    }
}
