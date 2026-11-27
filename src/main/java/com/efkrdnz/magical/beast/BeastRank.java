package com.efkrdnz.magical.beast;

/**
 * The five ranks of a floor beast (design: docs/superpowers/specs/2026-11-24-floor-beasts-design.md).
 * Called ranks because tier is a skill's, grade is a circle's and level is a player's.
 *
 * <p>Pure: no Minecraft. A rank adds a move as well as numbers; the moves are each beast's own, the
 * numbers here are shared. Every number is a first guess to be tuned in play.
 */
public enum BeastRank {
    //    size  health heavy speed warn resist holds  colour
    FERAL(0.9, 40, 6, 1.00, 30, 0.00, 1.00, 0xAAAAAA),
    DIRE(1.2, 80, 12, 1.10, 24, 0.25, 1.00, 0xFFFFFF),
    ELDER(1.7, 150, 20, 1.20, 20, 0.50, 0.50, 0x55AAFF),
    ANCIENT(2.4, 280, 30, 1.35, 16, 0.75, 0.25, 0xB57BFF),
    APEX(3.5, 500, 45, 1.50, 12, 1.00, 0.00, 0xFFD700);

    /** A weakness is this at every rank and never shrinks. */
    public static final double WEAKNESS = 1.5;

    private final double size;
    private final double baseHealth;
    private final double baseHeavyHit;
    private final double speed;
    private final int warningTicks;
    private final double resist;
    private final double holds;
    private final int nameColour;

    BeastRank(double size, double baseHealth, double baseHeavyHit, double speed, int warningTicks,
              double resist, double holds, int nameColour) {
        this.size = size;
        this.baseHealth = baseHealth;
        this.baseHeavyHit = baseHeavyHit;
        this.speed = speed;
        this.warningTicks = warningTicks;
        this.resist = resist;
        this.holds = holds;
        this.nameColour = nameColour;
    }

    /** 1 for Feral to 5 for Apex: the number shown, saved and synced. */
    public int number() {
        return ordinal() + 1;
    }

    /** The rank numbered 1-5; anything outside clamps to the nearest end. */
    public static BeastRank of(int number) {
        BeastRank[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, number - 1))];
    }

    /** The default size, times the real animal; a beast's own table wins where it gives one. */
    public double size() {
        return size;
    }

    public double baseHealth() {
        return baseHealth;
    }

    public double baseHeavyHit() {
        return baseHeavyHit;
    }

    /** Move speed, times the beast's own. */
    public double speed() {
        return speed;
    }

    /** How long the ground or the body shows a heavy hit before it lands. */
    public int warningTicks() {
        return warningTicks;
    }

    /** How much of a hit of its own element it shrugs off: 0 to 1, where 1 is immune. */
    public double resist() {
        return resist;
    }

    /** What share of a hold (root, sleep, polymorph, exile) it sits through: 1 full, 0 none. */
    public double holds() {
        return holds;
    }

    public int nameColour() {
        return nameColour;
    }

    /** Only an Apex carries a signature, and only an Apex's hits go through wards. */
    public boolean isApex() {
        return this == APEX;
    }

    /** From Ancient up a beast reacts to you (a dodge or an answer, on a cooldown). */
    public boolean reacts() {
        return compareTo(ANCIENT) >= 0;
    }

    /** The lang key of the rank's word: {@code beast.magical.rank.<name>}. */
    public String langKey() {
        return "beast.magical.rank." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** A duration of a hold, as this rank sits through it; 0 means the hold is refused. */
    public int holdTicks(int ticks) {
        return (int) Math.floor(ticks * holds);
    }
}
