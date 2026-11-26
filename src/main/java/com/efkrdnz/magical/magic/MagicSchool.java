package com.efkrdnz.magical.magic;

public enum MagicSchool {
    ARCANE(0x72E4FF),
    FIRE(0xFF7A45),
    WATER(0x5BC0FF),
    SPATIAL(0x88DFFF),
    SOUL(0xD8F0FF),
    LIGHT(0xFFE17A),
    VOID(0xA57DFF),
    // The forbidden schools, one per negative pyramid layer. Each is defined by what it costs the
    // caster rather than by what it does: body, decay, certainty, the world, being noticed.
    BLOOD(0xC4122B),
    /** Not VOID. Void is absence; Dark is a debt you signed. See MagicAttribute.DARK, which both share. */
    DARK(0x5B3A78),
    CHAOS(0xFF4FD8),
    PRIMORDIAL(0x7A6A4A),
    ELDRITCH(0x2FBF9E),
    /**
     * Pewter, and the near-neutral grey is the whole of the choice: the other twelve
     * schools are saturated, so a grey-steel row in the codex reads as steel before a
     * word of it has been parsed.
     */
    SWORD(0xB9C4CE),
    /**
     * The Esper line's school, every -kinesis path in one: a pale violet-white, because the paths
     * carry their element on the attribute and the school only has to say "a mind did this".
     * Positive, not forbidden - its skills sit in the ordinary rows by power.
     */
    KINESIS(0xD9CCFF);

    private final int color;

    MagicSchool(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    /**
     * True for the schools that live below the line and charge a price no positive tier asks for.
     *
     * <p>This is an {@code ==} chain rather than a switch, so a school added to the enum and
     * forgotten here compiles clean and is then treated as an ordinary positive school by
     * every caller. Adding a constant above without adding it below is a silent bug.
     */
    public boolean isForbidden() {
        return this == BLOOD || this == DARK || this == CHAOS || this == PRIMORDIAL
                || this == ELDRITCH || this == SWORD;
    }

    public String translationKey() {
        return "school.magical." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
