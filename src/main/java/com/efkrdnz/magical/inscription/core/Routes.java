package com.efkrdnz.magical.inscription.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Where a slot goes. The nearest caster that can take it, over metal and whatever lets it through; an
 * exhaust only when no caster can. At a junction the preferred way, and the other only when the
 * preferred one leads nowhere.
 *
 * <p>A shortest way, not a search through every one: a plate can be cut with more ways than there is
 * time to walk.
 */
final class Routes {
    private final Circuit circuit;
    private final Predicate<Part> open;
    private final Predicate<Part> ready;

    /**
     * @param open whether this contact or gap lets charge over
     * @param ready whether this caster can take a slot
     */
    Routes(Circuit circuit, Predicate<Part> open, Predicate<Part> ready) {
        this.circuit = circuit;
        this.open = open;
        this.ready = ready;
    }

    Way from(Part battery) {
        Leg leg = nearest(battery, this::takes, true);
        if (leg == null) {
            // Two junctions that prefer each other: what is wanted is there, but not by preference.
            leg = nearest(battery, this::takes, false);
        }
        if (leg == null) {
            leg = nearest(battery, Routes::vents, true);
        }
        return leg == null ? null : way(leg);
    }

    private boolean takes(Part part) {
        return part.kind() == MarkKind.CASTER && ready.test(part) && circuit.ended(part.out());
    }

    private static boolean vents(Part part) {
        return part.kind() == MarkKind.EXHAUST;
    }

    /** A part reached, by the metal before it, from {@code last}. */
    private record Leg(Part part, List<Integer> metal, int net, Leg last, int length) {
    }

    private Leg nearest(Part battery, Predicate<Part> goal, boolean preferring) {
        PriorityQueue<Leg> found = new PriorityQueue<>(Comparator.comparingInt(Leg::length).thenComparingInt(leg -> leg.part().index()));
        boolean[] done = new boolean[circuit.parts().size()];
        done[battery.index()] = true;
        leave(battery, PortRole.OUT, null, 0, done, found);
        while (!found.isEmpty()) {
            Leg leg = found.poll();
            Part part = leg.part();
            if (done[part.index()]) {
                continue;
            }
            done[part.index()] = true;
            if (goal.test(part)) {
                return leg;
            }
            if (!lets(part)) {
                continue;
            }
            if (part.kind() != MarkKind.JUNCTION) {
                leave(part, PortRole.OUT, leg, leg.length(), done, found);
                continue;
            }
            boolean straight = leads(part, PortRole.OUT, goal);
            if (straight || !preferring) {
                leave(part, PortRole.OUT, leg, leg.length(), done, found);
            }
            if (!straight || !preferring) {
                leave(part, PortRole.OTHER, leg, leg.length(), done, found);
            }
        }
        return null;
    }

    private void leave(Part from, PortRole out, Leg leg, int length, boolean[] done, PriorityQueue<Leg> found) {
        int net = from.net(out);
        for (Part part : circuit.fedBy(net)) {
            List<Integer> metal = done[part.index()] ? null : circuit.between(from, out, part);
            if (metal != null) {
                found.add(new Leg(part, metal, net, leg, length + metal.size() + part.cells().size()));
            }
        }
    }

    /** Whether a slot can go through this part at all. */
    private boolean lets(Part part) {
        return switch (part.kind()) {
            case CONTACT, GAP -> open.test(part);
            case RESISTOR, INDUCTOR, JUNCTION -> true;
            // An event rune opens for the moment its strike came due; any other rune lets a slot by.
            case RUNE -> !circuit.event(part) || open.test(part);
            default -> false;
        };
    }

    /** Whether this side of a junction leads to what is wanted, without coming back through it. */
    private boolean leads(Part junction, PortRole out, Predicate<Part> goal) {
        boolean[] seen = new boolean[circuit.nets()];
        ArrayDeque<Integer> nets = new ArrayDeque<>();
        reach(junction.net(out), seen, nets);
        while (!nets.isEmpty()) {
            for (Part part : circuit.fedBy(nets.poll())) {
                if (goal.test(part)) {
                    return true;
                }
                if (part.index() != junction.index() && lets(part)) {
                    reach(part.out(), seen, nets);
                    reach(part.kind() == MarkKind.JUNCTION ? part.aux() : -1, seen, nets);
                }
            }
        }
        return false;
    }

    private static void reach(int net, boolean[] seen, ArrayDeque<Integer> nets) {
        if (net >= 0 && !seen[net]) {
            seen[net] = true;
            nets.add(net);
        }
    }

    private static Way way(Leg last) {
        List<Leg> legs = new ArrayList<>();
        for (Leg leg = last; leg != null; leg = leg.last()) {
            legs.add(0, leg);
        }
        List<Integer> cells = new ArrayList<>();
        List<Integer> leaves = new ArrayList<>();
        int waited = 0;
        int turns = 0;
        long nets = 0L;
        for (Leg leg : legs) {
            nets |= 1L << leg.net();
            for (int cell : leg.metal()) {
                cells.add(cell);
                leaves.add(waited + steps(cells.size()));
            }
            cells.add(leg.part().first());
            waited += leg.part().kind() == MarkKind.RESISTOR ? leg.part().value() * Engine.STEPS_A_UNIT : 0;
            turns = leg.part().kind() == MarkKind.INDUCTOR ? Math.max(turns, leg.part().value()) : turns;
            leaves.add(waited + steps(cells.size()));
        }
        return new Way(last.part().index(), cells, leaves, turns, nets);
    }

    private static int steps(int cells) {
        return (cells + Engine.CELLS_A_STEP - 1) / Engine.CELLS_A_STEP;
    }
}
