package com.efkrdnz.magical.magic.apex;

/**
 * One Ten Thousand Years cast's memory of the ground, a byte per column of its disc: how many steps
 * the column took, whether this cast carried it to the end of its chain, and whether it was already
 * there (or never ages) when first read. Pure.
 *
 * <p>The difference between the last two is the escape rule. A body standing on ground <em>this
 * cast</em> finished is spared - there is nothing left to take. A body standing on ground that was
 * dust before the cast began (a desert) is not: that would make every beach a ward.
 */
public final class AgeLedger {
    public static final int STEPS = 0x07;
    public static final int ENDED = 0x08;
    public static final int INERT = 0x10;
    /** A column that has been read at least once. */
    private static final int SEEN = 0x20;

    private final int radius;
    private final int side;
    private final byte[] cells;

    public AgeLedger(int radius) {
        this.radius = Math.max(0, radius);
        this.side = this.radius * 2 + 1;
        this.cells = new byte[side * side];
    }

    public int radius() {
        return radius;
    }

    public boolean inside(int dx, int dz) {
        return dx >= -radius && dx <= radius && dz >= -radius && dz <= radius;
    }

    private int index(int dx, int dz) {
        return (dx + radius) * side + (dz + radius);
    }

    private int get(int dx, int dz) {
        return inside(dx, dz) ? cells[index(dx, dz)] & 0xFF : 0;
    }

    public int steps(int dx, int dz) {
        return get(dx, dz) & STEPS;
    }

    public boolean ended(int dx, int dz) {
        return (get(dx, dz) & ENDED) != 0;
    }

    public boolean inert(int dx, int dz) {
        return (get(dx, dz) & INERT) != 0;
    }

    /** Records one walk of a column; an unloaded one was never read and leaves no trace. */
    public void record(int dx, int dz, ApexDecay.Ground ground) {
        if (!inside(dx, dz) || ground == ApexDecay.Ground.UNLOADED) {
            return;
        }
        int i = index(dx, dz);
        int v = cells[i] & 0xFF;
        boolean first = (v & SEEN) == 0;
        v |= SEEN;
        switch (ground) {
            case AGED -> v = (v & ~STEPS) | Math.min(STEPS, (v & STEPS) + 1);
            case ENDED -> v = (v & ~STEPS) | Math.min(STEPS, (v & STEPS) + 1) | ENDED;
            case AT_END, STILL -> {
                if (first) {
                    v |= INERT;
                }
            }
            default -> { }
        }
        cells[i] = (byte) v;
    }

    /** A column with nothing left to do: finished by this cast, or found not to age at all. */
    public boolean skip(int dx, int dz) {
        return (get(dx, dz) & (ENDED | INERT)) != 0;
    }

    /** True where a body is spared: ground this cast carried to its end. */
    public boolean spares(int dx, int dz) {
        return ended(dx, dz);
    }
}
