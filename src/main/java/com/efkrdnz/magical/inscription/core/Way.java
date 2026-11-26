package com.efkrdnz.magical.inscription.core;

import java.util.List;

/**
 * The way one slot takes. {@code cells} are what it goes through, battery to caster, and {@code leaves}
 * is the step, counted from its start, at which it leaves each of them. {@code turns} is the strongest
 * inductor on it.
 */
public record Way(int target, List<Integer> cells, List<Integer> leaves, int turns, long nets) {
    public Way {
        cells = List.copyOf(cells);
        leaves = List.copyOf(leaves);
    }

    /** Steps from the battery to the caster. */
    public int steps() {
        return leaves.isEmpty() ? 1 : Math.max(1, leaves.get(leaves.size() - 1));
    }

    /** How far along {@code cells} it is, in cells, at this age. */
    public float along(float age) {
        float from = 0.0F;
        for (int i = 0; i < leaves.size(); i++) {
            float to = leaves.get(i);
            if (age < to) {
                return i + (to <= from ? 1.0F : (age - from) / (to - from));
            }
            from = to;
        }
        return cells.size();
    }
}
