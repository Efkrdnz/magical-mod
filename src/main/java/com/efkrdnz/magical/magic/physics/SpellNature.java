package com.efkrdnz.magical.magic.physics;

/**
 * What a spell physically is, as far as a Space law is concerned. A skill carries a set of these as
 * a bitmask ({@link SpellNatures}); a law scales or snuffs each nature it touches ({@link MagicPhysics}).
 *
 * <p>MYTHIC is the one nature no law reaches: it is magic that does not work by physics at all - the
 * Black Flames, the Black Sun, Void and Dark and Soul, the other Authorities - and a skill that carries
 * it ignores every law whatever else it carries.
 */
public enum SpellNature {
    /** Burns: needs oxygen. A vacuum puts it out. */
    COMBUSTION,
    /** Carries heat by contact or convection: no air, no transfer. */
    HEAT,
    /** Moving air. Nothing to move in a vacuum. */
    WIND,
    /** A pressure wave. Silent in a vacuum. */
    SOUND,
    /** Light and radiation. Crosses a vacuum untouched. */
    RADIANT,
    /** Matter hot enough to carry its own fire. Burns in a vacuum. */
    PLASMA,
    /** Water, blood, brine. */
    LIQUID,
    /** Cold carried by contact, like heat. */
    COLD,
    /** Mass in motion: blades, bolts, rocks, tentacles. */
    KINETIC,
    /** Something dropped: it hits as hard as gravity lets it. */
    FALLING,
    /** Travels through the ground. */
    GROUNDED,
    /** Not physics. No law reaches it. */
    MYTHIC;

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    public static int mask(SpellNature... natures) {
        int mask = 0;
        for (SpellNature nature : natures) {
            mask |= nature.bit();
        }
        return mask;
    }
}
