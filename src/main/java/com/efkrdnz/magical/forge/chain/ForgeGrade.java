package com.efkrdnz.magical.forge.chain;

import java.util.Locale;
import java.util.Optional;

public enum ForgeGrade {
    CRUDE(1, 0, 15, 6, 2.0f, 0.50f, ForgeMaterial.WOOD, 200),
    FINE(2, 1, 28, 12, 3.5f, 0.56f, ForgeMaterial.WOOD, 400),
    HIGH(3, 2, 42, 20, 5.0f, 0.62f, ForgeMaterial.IRON, 900),
    MASTER(4, 3, 58, 30, 6.0f, 0.68f, ForgeMaterial.DIAMOND, 1800),
    MYTHIC(5, 5, 75, 42, 8.5f, 0.74f, ForgeMaterial.NETHERITE, 3600),
    // Divine spends less of the pool than Mythic on purpose. At 100 the cost clamped to the whole
    // pool and the per-rune mana vanished, which made stacking free exactly where it should cost
    // most; 70 leaves about three runes of headroom.
    DIVINE(6, 7, 70, 55, 11.0f, 0.80f, ForgeMaterial.IRON, 6000);

    private final int formSlots;
    private final int modifierSlots;
    private final int manaPercent;
    private final int classXp;
    private final float baseDamage;
    private final float sigilAcceptScore;
    private final ForgeMaterial materialFloor;
    private final int reforgeCooldownTicks;

    ForgeGrade(int formSlots, int modifierSlots, int manaPercent, int classXp, float baseDamage,
            float sigilAcceptScore, ForgeMaterial materialFloor, int reforgeCooldownTicks) {
        this.formSlots = formSlots;
        this.modifierSlots = modifierSlots;
        this.manaPercent = manaPercent;
        this.classXp = classXp;
        this.baseDamage = baseDamage;
        this.sigilAcceptScore = sigilAcceptScore;
        this.materialFloor = materialFloor;
        this.reforgeCooldownTicks = reforgeCooldownTicks;
    }

    public int formSlots() {
        return formSlots;
    }

    /**
     * How many element runes a chain of this grade may hold: the blade's own core and then one more for
     * each form that is to burn with its own. A fused pair spends two.
     */
    public int elementSlots() {
        return switch (this) {
            case CRUDE, FINE -> 1;
            case HIGH -> 2;
            case MASTER -> 3;
            case MYTHIC -> 4;
            case DIVINE -> 5;
        };
    }

    /**
     * Whether a chain of this grade may fuse two cores into one. It sits at MYTHIC and above on top of the
     * class and skill gates, which finally gives MYTHIC a reason to exist rather than being a cheaper DIVINE.
     */
    public boolean fuses() {
        return ordinal() >= MYTHIC.ordinal();
    }

    /**
     * How many operator runes a chain of this grade may hold.
     *
     * <p>An operator does not add a property, it changes how the runes around it are read, so one
     * is worth far more than one extra modifier. They start at HIGH and stay scarce.
     */
    public int operatorSlots() {
        return switch (this) {
            case CRUDE, FINE -> 0;
            case HIGH, MASTER -> 1;
            case MYTHIC -> 2;
            case DIVINE -> 4;
        };
    }

    public int modifierSlots() {
        return modifierSlots;
    }

    public int manaPercent() {
        return manaPercent;
    }

    public int classXp() {
        return classXp;
    }

    public float baseDamage() {
        return baseDamage;
    }

    public float sigilAcceptScore() {
        return sigilAcceptScore;
    }

    public ForgeMaterial materialFloor() {
        return materialFloor;
    }

    public int reforgeCooldownTicks() {
        return reforgeCooldownTicks;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<ForgeGrade> byName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        for (ForgeGrade grade : values()) {
            if (grade.name().equalsIgnoreCase(name)) {
                return Optional.of(grade);
            }
        }
        return Optional.empty();
    }
}
