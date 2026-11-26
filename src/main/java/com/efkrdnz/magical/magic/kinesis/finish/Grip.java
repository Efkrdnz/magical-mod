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
    /** A thrust went through it, and it is on the blade: held there, and the sword turned in it. Not where it was struck. */
    POINT(32, 44);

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
