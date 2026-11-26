package com.efkrdnz.magical.magic.kinesis.steel;

/** How a weapon is fought with by a hand of Swordhand. Sent by ordinal: add at the end. Pure. */
public enum WeaponKind {
    /** A sword, and whatever is nothing else. */
    SWORD(120.0D, 1.0D, 1.0D, 1.0D),
    /** A greatsword or a scythe: wide and slow. */
    GREAT(160.0D, 1.1D, 1.0D, 1.5D),
    /** A chop, which beats a raised shield down. */
    AXE(60.0D, 1.0D, 1.5D, 1.2D),
    /** Down on the ground, with a shock round it. */
    MACE(60.0D, 1.0D, 1.3D, 1.5D),
    /** A trident or a spear: thrust, or thrown and back. */
    POLE(40.0D, 1.4D, 1.0D, 1.0D),
    /** A dagger or claws: twice for a press. */
    TWIN(100.0D, 0.85D, 0.6D, 0.9D),
    BOW(0.0D, 1.0D, 1.0D, 1.0D),
    CROSSBOW(0.0D, 1.0D, 1.0D, 1.5D),
    /** Ground in the shape of a sword, in both hands. */
    GROUND(170.0D, 1.0D, 1.0D, 2.0D);

    private static final WeaponKind[] VALUES = values();

    private final double arc;
    private final double reach;
    private final double power;
    private final double pace;

    WeaponKind(double arc, double reach, double power, double pace) {
        this.arc = arc;
        this.reach = reach;
        this.power = power;
        this.pace = pace;
    }

    /** Degrees, side to side, of a plain cut of it. */
    public double arc() {
        return arc;
    }

    public double reach() {
        return reach;
    }

    public double power() {
        return power;
    }

    /** What it makes of the clock of a swing. */
    public double pace() {
        return pace;
    }

    /** Whether it cuts through a body: what thrusts, breaks or shoots does not. */
    public boolean hasEdge() {
        return this == SWORD || this == GREAT || this == AXE || this == TWIN;
    }

    /** Drawn and let go of, not swung. */
    public boolean isDrawn() {
        return this == BOW || this == CROSSBOW;
    }

    public static WeaponKind byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : SWORD;
    }
}
