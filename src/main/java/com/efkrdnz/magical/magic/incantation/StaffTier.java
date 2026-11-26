package com.efkrdnz.magical.magic.incantation;

import java.util.Locale;

/**
 * The crafted staffs, worst first. A staff holds no verses: held in either hand it imbues every press
 * of an incantation. {@code manaScale} multiplies the verses' mana, {@code rechargeScale} the cooldown a
 * press leaves, {@code extraBreath} is added to the incantation's breath, {@code damage} (half hearts) is
 * added to every body and {@code spread} (degrees, negative tightens) to every body's spread; {@code
 * sockets} is how many modifier verses it can be imbued with. Gold is the caster's metal: cheaper mana
 * than diamond and a socket a tier early, for less of the rest.
 */
public enum StaffTier {
    WOODEN(1.00D, 1.00D, 0, 0.0D, -5.0D, 0),
    IRON(0.95D, 0.90D, 0, 0.5D, -10.0D, 0),
    GOLDEN(0.80D, 0.85D, 0, 0.5D, -10.0D, 1),
    DIAMOND(0.90D, 0.80D, 1, 1.0D, -15.0D, 1),
    NETHERITE(0.85D, 0.70D, 1, 1.5D, -20.0D, 2);

    private final double manaScale;
    private final double rechargeScale;
    private final int extraBreath;
    private final double damage;
    private final double spread;
    private final int sockets;

    StaffTier(double manaScale, double rechargeScale, int extraBreath, double damage, double spread, int sockets) {
        this.manaScale = manaScale;
        this.rechargeScale = rechargeScale;
        this.extraBreath = extraBreath;
        this.damage = damage;
        this.spread = spread;
        this.sockets = sockets;
    }

    public double manaScale() {
        return manaScale;
    }

    public double rechargeScale() {
        return rechargeScale;
    }

    public int extraBreath() {
        return extraBreath;
    }

    public double damage() {
        return damage;
    }

    public double spread() {
        return spread;
    }

    public int sockets() {
        return sockets;
    }

    /** {@code wooden_staff} and so on: the item's registry path. */
    public String itemPath() {
        return name().toLowerCase(Locale.ROOT) + "_staff";
    }
}
