package com.efkrdnz.magical.inscription.core;

/** Which way charge goes through a mark. Clockwise, with y down, as a plate is drawn. */
public enum Facing {
    EAST(1, 0),
    SOUTH(0, 1),
    WEST(-1, 0),
    NORTH(0, -1);

    private static final Facing[] ALL = values();

    private final int dx;
    private final int dy;

    Facing(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    /** The bit a conduit keeps for an arm this way. */
    public int bit() {
        return 1 << ordinal();
    }

    public Facing turned() {
        return ALL[(ordinal() + 1) & 3];
    }

    public Facing opposite() {
        return ALL[(ordinal() + 2) & 3];
    }

    /** The left hand of something facing this way. */
    public Facing left() {
        return ALL[(ordinal() + 3) & 3];
    }

    public Facing right() {
        return turned();
    }

    /** The way one step of this many cells goes; across wins over up and down when it is as long. */
    public static Facing toward(int dx, int dy) {
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx < 0 ? WEST : EAST;
        }
        return dy < 0 ? NORTH : SOUTH;
    }

    public static Facing of(int ordinal) {
        return ALL[ordinal & 3];
    }
}
