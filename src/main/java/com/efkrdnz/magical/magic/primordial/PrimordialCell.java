package com.efkrdnz.magical.magic.primordial;

/**
 * What a planned cell asks of the ground, packed into one int: the operation in the top four bits,
 * its argument (a block state id, or a law's own code) below. Pure.
 */
public final class PrimordialCell {
    /** Whatever stands there - stone, sand, water - becomes air. */
    public static final int ERASE = 0;
    /** The argument's state goes in, but only into air or something replaceable. */
    public static final int PLACE = 1;
    /** A standing solid block becomes the argument's state; air and fluids are left. */
    public static final int SOLIDIFY = 2;
    /** The law decides, from the argument, when the cell is applied. */
    public static final int CUSTOM = 3;
    /**
     * The cell names a column, not a block: its y is ignored, and when it is applied the topmost
     * block standing in the column is handed to the law, as for {@link #CUSTOM}.
     */
    public static final int COLUMN = 4;

    private static final int ARG_BITS = 28;
    private static final int ARG_MASK = (1 << ARG_BITS) - 1;

    private PrimordialCell() {}

    public static int of(int op, int arg) {
        return op << ARG_BITS | arg & ARG_MASK;
    }

    public static int erase() {
        return of(ERASE, 0);
    }

    public static int op(int payload) {
        return payload >>> ARG_BITS;
    }

    public static int arg(int payload) {
        return payload & ARG_MASK;
    }
}
