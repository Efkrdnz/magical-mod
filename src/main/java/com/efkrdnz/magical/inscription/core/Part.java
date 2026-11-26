package com.efkrdnz.magical.inscription.core;

import java.util.List;

/**
 * One working part of a circuit: a mark that is not metal, or a run of capacitors, which is a battery.
 * A net of -1 is a side nothing touches. {@code aux} is a gap's control or a junction's other way.
 */
public record Part(int index, MarkKind kind, List<Integer> cells, Facing facing, int value, boolean flag, Spell spell,
                   int in, int out, int aux) {
    public int first() {
        return cells.get(0);
    }

    public int last() {
        return cells.get(cells.size() - 1);
    }

    public Trigger trigger() {
        return Trigger.of(value);
    }

    /** How many slots it holds: none for anything but a capacitor of level I and up. */
    public int slots() {
        return holdsSlots() ? cells.size() : 0;
    }

    public boolean holdsSlots() {
        return kind == MarkKind.CAPACITOR && value > 0;
    }

    /** The net on this side of it. */
    public int net(PortRole role) {
        return switch (role) {
            case IN -> in;
            case OUT -> out;
            case OTHER, CONTROL -> aux;
            case NONE, JOIN -> -1;
        };
    }
}
