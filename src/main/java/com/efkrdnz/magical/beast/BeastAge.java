package com.efkrdnz.magical.beast;

import java.util.Locale;

/**
 * The three ages of a floor beast (design: docs/superpowers/specs/2026-11-24-floor-beasts-design.md,
 * section "Ages"). Rank is how strong a beast is; age is how it fights. A Yearling leans on its body,
 * a Grizzled one on its rule. Pure: no Minecraft.
 *
 * <p>Four rules. An age never adds or removes a move (the moveset is the rank's). It never touches
 * what the rank owns - the warning, the resistance, the holds, piercing wards, the level. It is a
 * trade, not a buff: {@link #healthFactor} is set so that health times damage rate is the Prime's for
 * every beast. And it is on the body - size within the rank, coat, posture, pace - never on a gauge.
 */
public enum BeastAge {
    //       speed  phys  physClock spell spellClock size  pace  glow
    YEARLING(1.15, 1.15, 0.90, 0.85, 1.10, 0.92, 1.20, 0.80),
    PRIME(1.00, 1.00, 1.00, 1.00, 1.00, 1.00, 1.00, 1.00),
    GRIZZLED(0.85, 0.85, 1.10, 1.15, 0.90, 1.05, 0.85, 1.15);

    private final double speed;
    private final double physicalHit;
    private final double physicalClock;
    private final double spellHit;
    private final double spellClock;
    private final double size;
    private final double pace;
    private final double glow;

    BeastAge(double speed, double physicalHit, double physicalClock, double spellHit, double spellClock,
             double size, double pace, double glow) {
        this.speed = speed;
        this.physicalHit = physicalHit;
        this.physicalClock = physicalClock;
        this.spellHit = spellHit;
        this.spellClock = spellClock;
        this.size = size;
        this.pace = pace;
        this.glow = glow;
    }

    /** The saved and commanded name: {@code yearling}, {@code prime}, {@code grizzled}. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** By its name, any case; anything else is Prime, so a save from before ages loads as one. */
    public static BeastAge of(String key) {
        if (key != null) {
            for (BeastAge age : values()) {
                if (age.key().equalsIgnoreCase(key.trim())) {
                    return age;
                }
            }
        }
        return PRIME;
    }

    /** By its ordinal, as synced; out of range is Prime. */
    public static BeastAge byId(int id) {
        BeastAge[] all = values();
        return id >= 0 && id < all.length ? all[id] : PRIME;
    }

    /** Move speed, times the rank's. */
    public double speed() {
        return speed;
    }

    /** Body hits: a bite, a charge, a dash, a swipe. */
    public double physicalHit() {
        return physicalHit;
    }

    /** The clocks of body moves - bite, dash, streak, dodge, charge: above 1 is slower to come back. */
    public double physicalClock() {
        return physicalClock;
    }

    /** Spell hits: bolts, strikes, arcs, trails, the signature. */
    public double spellHit() {
        return spellHit;
    }

    /** The clocks of spells and of the gauge refilling. */
    public double spellClock() {
        return spellClock;
    }

    /** Size, on top of the rank's. */
    public double size() {
        return size;
    }

    /** How fast the idle and the walk play: the pace of the body, nothing it does. */
    public double pace() {
        return pace;
    }

    /** The glow's strength: brighter the stronger the rule. */
    public double glow() {
        return glow;
    }

    /** A clock scaled by a factor, never under one tick. */
    public static int ticks(int base, double factor) {
        return Math.max(1, (int) Math.round(base * factor));
    }

    /** Body damage per unit time, against the Prime's. */
    public double physicalRate() {
        return physicalHit / physicalClock;
    }

    /** Spell damage per unit time, against the Prime's. */
    public double spellRate() {
        return spellHit / spellClock;
    }

    /** All damage per unit time for a beast whose damage is {@code physicalShare} body (0..1). */
    public double damageRate(double physicalShare) {
        double s = Math.max(0.0, Math.min(1.0, physicalShare));
        return s * physicalRate() + (1.0 - s) * spellRate();
    }

    /**
     * Health, times the rank's: whatever keeps health times damage rate at the Prime's. An old body
     * beast keeps more hide, an old spell beast less.
     */
    public double healthFactor(double physicalShare) {
        return 1.0 / damageRate(physicalShare);
    }

    /** The lang key of the word an age puts before the name; Prime has none. */
    public String langKey() {
        return this == PRIME ? null : "beast.magical.age." + key();
    }
}
