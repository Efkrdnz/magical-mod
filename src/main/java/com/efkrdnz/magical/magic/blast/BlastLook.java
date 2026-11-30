package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * How an attribute's blast looks. A fireball is drawn as a temperature ramp, hottest first:
 * {@code core} (the white heart), {@code flame} (the body), {@code rim} (the cooling edge), and
 * then {@code smoke}, the alpha-blended cloud left behind - the one colour that may be dark,
 * because it is the only one not drawn additively. {@code smokeDensity} 0 leaves no cloud.
 *
 * <p>{@link Feature}s add the layers only some blasts have. Pure; the renderer, the particles and
 * the tests all read the same table.
 */
public record BlastLook(int core, int flame, int rim, int smoke, float smokeDensity, Set<Feature> features) {

    public enum Feature {
        /** Light streaks thrown out of the heart. */
        RAYS,
        /** Two flat rings of glyphs turning at the waist. */
        RUNES,
        /** A column of light standing up through the centre. */
        PILLAR,
        /** The cloud gathers into a cap on a rising stem. */
        MUSHROOM,
        /** A lens that pulls the picture inward before the bang. */
        LENS,
        /** Ghosts of the whole thing, offset in red and cyan, a few ticks out of time. */
        GLITCH,
        /** A dome of spray or shadow round the fireball. */
        DOME,
        /** The fireball is a shadow with a bright rim, not a light. */
        INVERTED,
        /** Matter thrown far: a heavy debris and dust share. */
        HEAVY_DEBRIS
    }

    private static final Map<MagicAttribute, BlastLook> TABLE = new EnumMap<>(MagicAttribute.class);

    static {
        put(MagicAttribute.ARCANE, 0xF4FDFF, 0x72E4FF, 0x2F5BFF, 0x1A2A4A, 0.30F, Feature.RAYS, Feature.RUNES);
        put(MagicAttribute.FIRE, 0xFFF4C8, 0xFF8A2A, 0xC2300A, 0x2B2420, 0.90F, Feature.MUSHROOM);
        put(MagicAttribute.WATER, 0xF2FCFF, 0x5BC0FF, 0x1A5BB0, 0xDCEEFF, 0.70F, Feature.DOME);
        put(MagicAttribute.SPATIAL, 0xFFFFFF, 0x9AE6FF, 0x5A4CFF, 0x10142A, 0.00F, Feature.LENS, Feature.RAYS);
        put(MagicAttribute.SOUL, 0xF2FCFF, 0x8FE8FF, 0x2F7A9C, 0x34454F, 0.35F, Feature.PILLAR);
        // Pure light: no cloud at all.
        put(MagicAttribute.DIVINE, 0xFFFFFF, 0xFFE17A, 0xFFA82E, 0xFFF0CC, 0.0F, Feature.PILLAR, Feature.RAYS);
        put(MagicAttribute.DARK, 0xE6CCFF, 0x8A4DFF, 0x3A1060, 0x0C0512, 1.00F, Feature.INVERTED, Feature.LENS);
        put(MagicAttribute.BLOOD, 0xFFD6D6, 0xE01834, 0x6A0010, 0x3A0008, 0.85F, Feature.DOME);
        put(MagicAttribute.CHAOS, 0xFFFFFF, 0xFF4FD8, 0x3FFFE0, 0x2A1030, 0.40F, Feature.GLITCH, Feature.RAYS);
        put(MagicAttribute.PRIMORDIAL, 0xFFF0C0, 0xE0A050, 0x7A5A2A, 0x6A5A42, 1.00F, Feature.HEAVY_DEBRIS, Feature.MUSHROOM);
        put(MagicAttribute.ELDRITCH, 0xDCFFEA, 0x2FBF9E, 0x0F5A48, 0x0A2420, 0.75F, Feature.INVERTED, Feature.RAYS);
        put(MagicAttribute.SWORD, 0xFFFFFF, 0xD9E4EE, 0x7C8A96, 0x3A3E44, 0.40F, Feature.RAYS);
        // Pale air and the dust it carries: a dome of wind, streaks thrown out of it.
        put(MagicAttribute.WIND, 0xF6FFFA, 0xB6EED4, 0x5FB894, 0xD6DFD2, 0.30F, Feature.DOME, Feature.RAYS);
    }

    private static void put(MagicAttribute attribute, int core, int flame, int rim, int smoke, float density, Feature... features) {
        EnumSet<Feature> set = EnumSet.noneOf(Feature.class);
        for (Feature feature : features) {
            set.add(feature);
        }
        TABLE.put(attribute, new BlastLook(core, flame, rim, smoke, density, Set.copyOf(set)));
    }

    public static BlastLook of(MagicAttribute attribute) {
        BlastLook look = TABLE.get(attribute);
        return look != null ? look : TABLE.get(MagicAttribute.ARCANE);
    }

    public boolean has(Feature feature) {
        return features.contains(feature);
    }

    static boolean complete() {
        return TABLE.size() == MagicAttribute.values().length;
    }

    /** {@code rgb} as three 0..255 channels. */
    public static int[] channels(int rgb) {
        return new int[] {rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255};
    }
}
