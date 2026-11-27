package com.efkrdnz.magical.beast;

/** A role multiplies the rank's base, so a pack of wolves is not a pack of bears. Pure. */
public enum BeastRole {
    BRUTE(1.6, 1.2),
    HUNTER(1.0, 1.0),
    STALKER(0.6, 1.3),
    CASTER(0.8, 0.9),
    PACK(0.5, 0.7);

    private final double health;
    private final double damage;

    BeastRole(double health, double damage) {
        this.health = health;
        this.damage = damage;
    }

    public double healthFactor() {
        return health;
    }

    public double damageFactor() {
        return damage;
    }

    /** Max health of a beast of this role at a rank. */
    public double health(BeastRank rank) {
        return rank.baseHealth() * health;
    }

    /** Its heavy hit at a rank; every other hit is written as a share of this. */
    public double heavyHit(BeastRank rank) {
        return rank.baseHeavyHit() * damage;
    }
}
