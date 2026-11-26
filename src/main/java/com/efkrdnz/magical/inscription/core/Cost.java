package com.efkrdnz.magical.inscription.core;

import java.util.Arrays;

/**
 * What engraving takes when costs are on: etching dust for the cutting, a caster stone for every caster and
 * a slot crystal of its level for every slot. Stones and crystals stay in the item and come back out when
 * it is cut again without them or scraped clean; dust is spent.
 *
 * <p>Positive numbers are taken from the engraver, negative ones given back. Pure.
 */
public record Cost(int dust, int stones, int[] crystals) {
    /** How many cells one measure of etching dust cuts. */
    public static final int CELLS_A_DUST = 6;
    public static final Cost NONE = new Cost(0, 0, new int[SlotLevels.MAX + 1]);

    public Cost {
        crystals = Arrays.copyOf(crystals, SlotLevels.MAX + 1);
        crystals[0] = 0;
    }

    /** The crystals of this level, I to V. */
    public int crystals(int level) {
        return level < 1 || level > SlotLevels.MAX ? 0 : crystals[level];
    }

    /** What stays in a design: its stones and its crystals, with no dust. */
    public static Cost kept(Design design) {
        if (design == null) {
            return NONE;
        }
        int[] crystals = new int[SlotLevels.MAX + 1];
        int stones = 0;
        for (int cell = 0; cell < design.plate().cells(); cell++) {
            Mark mark = design.at(cell);
            if (mark == null) {
                continue;
            }
            if (mark.is(MarkKind.CASTER)) {
                stones++;
            } else if (mark.is(MarkKind.CAPACITOR) && mark.value() > 0) {
                crystals[Math.min(SlotLevels.MAX, mark.value())]++;
            }
        }
        return new Cost(0, stones, crystals);
    }

    /**
     * Cutting {@code after} into an item that has {@code before} cut into it. {@code paid} is whether what is
     * in it was paid for: only what was paid for comes back, and every cell of an unpaid one is cut afresh.
     */
    public static Cost recut(Design before, boolean paid, Design after) {
        Design was = paid ? before : null;
        Cost in = kept(after);
        Cost out = kept(was);
        int changed = 0;
        for (int cell = 0; cell < after.plate().cells(); cell++) {
            Mark mark = after.at(cell);
            boolean same = was != null && was.plate() == after.plate() && mark != null && mark.equals(was.at(cell));
            changed += mark != null && !same ? 1 : 0;
        }
        int[] crystals = new int[SlotLevels.MAX + 1];
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            crystals[level] = in.crystals[level] - out.crystals[level];
        }
        return new Cost((changed + CELLS_A_DUST - 1) / CELLS_A_DUST, in.stones - out.stones, crystals);
    }

    /** Only what is taken: everything given back counted as nothing. */
    public Cost taken() {
        int[] wanted = new int[SlotLevels.MAX + 1];
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            wanted[level] = Math.max(0, crystals[level]);
        }
        return new Cost(Math.max(0, dust), Math.max(0, stones), wanted);
    }

    public boolean isFree() {
        return taken().equals(NONE);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Cost cost && cost.dust == dust && cost.stones == stones && Arrays.equals(cost.crystals, crystals);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * dust + stones) + Arrays.hashCode(crystals);
    }

    @Override
    public String toString() {
        return "Cost[dust=" + dust + ", stones=" + stones + ", crystals=" + Arrays.toString(crystals) + "]";
    }
}
