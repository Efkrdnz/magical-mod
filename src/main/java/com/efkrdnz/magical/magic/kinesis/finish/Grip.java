package com.efkrdnz.magical.magic.kinesis.finish;

/** How many hands a finisher has, which is all the server has to know of one. Sent by ordinal. */
public enum Grip {
    /** None: a slam or a plunge has already done it. */
    FLAT(0, 0),
    ONE(17, 26),
    BOTH(27, 40),
    /** A sword, and two. Where it was struck, and no hand is on it. */
    EDGE(30, 44),
    EDGES(30, 44),
    /** The swords of a Host. */
    HOST(40, 52),
    /** A wire went through it, and it is dead already. */
    WIRE(3, 30),
    /** On strings: jerked up, and it is dead already, but the strings come out of it one by one. */
    STRUNG(14, 50),
    /** A web of wire went through it: dead already, in nine pieces. */
    WEB(3, 34),
    // Mayhem: a blow that kills is the finisher, where it was struck, and over almost as soon as it lands.
    /** A punch. */
    FIST(4, 30),
    /** The edge of an open hand, across. */
    CHOP(4, 30),
    /** Four fingers, straight, driven through. */
    SPEAR(5, 38),
    /** Both palms, together. */
    CLAP(6, 32),
    /** Both fists, down, on what stands on the ground. */
    CRUSH(7, 44);

    private static final Grip[] VALUES = values();

    private final int climax;
    private final int total;

    Grip(int climax, int total) {
        this.climax = climax;
        this.total = total;
    }

    /** Where it was struck, as it stood. */
    public boolean isSteel() {
        return this == EDGE || this == EDGES || this == HOST || this == WIRE || this == STRUNG || this == WEB;
    }

    /** A blow of Mayhem: it is done where it landed, at once, by the hand that dealt it. */
    public boolean isMayhem() {
        return this == FIST || this == CHOP || this == SPEAR || this == CLAP || this == CRUSH;
    }

    /** It is done to the body where it stood, turned as it stood. */
    public boolean standsThere() {
        return isSteel() || isMayhem();
    }

    /** Nobody's hands are at it: it is shown, and no more. */
    public boolean isShown() {
        return this == FLAT || this == WIRE || this == STRUNG || this == WEB;
    }

    /** Ticks from the killing blow to the death. */
    public int climax() {
        return climax;
    }

    /** Ticks the hands are at it. */
    public int total() {
        return total;
    }

    public static Grip byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : FLAT;
    }
}
