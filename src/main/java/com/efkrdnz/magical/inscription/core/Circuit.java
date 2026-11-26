package com.efkrdnz.magical.inscription.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A design, understood: its nets and its parts. The same design gives the same numbers on every
 * machine, which is how a client can be told which nets are live with one long.
 */
public final class Circuit {
    private static final List<Integer> APART = List.of(-1);

    private final Design design;
    private final int nets;
    private final int[] netOfCell;
    private final boolean[] ended;
    private final List<Part> parts;
    private final List<List<Part>> fedBy;
    private final int[] partOfCell;
    /** What has been found by {@link #between}. A circuit may be shared by a client and its own server. */
    private final Map<Integer, List<Integer>> between = new ConcurrentHashMap<>();
    /** Which parts are event runes ({@link RuneProgram#eventRunes}); worked out once, when first asked. */
    private volatile boolean[] events;

    private Circuit(Design design, int nets, int[] netOfCell, boolean[] ended, List<Part> parts) {
        this.design = design;
        this.nets = nets;
        this.netOfCell = netOfCell;
        this.ended = ended;
        this.parts = List.copyOf(parts);
        this.fedBy = new ArrayList<>();
        for (int net = 0; net < nets; net++) {
            fedBy.add(new ArrayList<>());
        }
        this.partOfCell = new int[design.plate().cells()];
        Arrays.fill(partOfCell, -1);
        for (Part part : parts) {
            for (int cell : part.cells()) {
                partOfCell[cell] = part.index();
            }
            if (part.in() >= 0) {
                fedBy.get(part.in()).add(part);
            }
        }
    }

    public Design design() {
        return design;
    }

    public int nets() {
        return nets;
    }

    public List<Part> parts() {
        return parts;
    }

    /** The net of a metal cell, or -1. */
    public int netAt(int cell) {
        return cell >= 0 && cell < netOfCell.length ? netOfCell[cell] : -1;
    }

    public Part partAt(int cell) {
        return cell >= 0 && cell < partOfCell.length && partOfCell[cell] >= 0 ? parts.get(partOfCell[cell]) : null;
    }

    /** Whether an End is on this net. */
    public boolean ended(int net) {
        return net >= 0 && ended[net];
    }

    /** Every part whose in is on this net, in reading order. */
    public List<Part> fedBy(int net) {
        return net < 0 ? List.of() : fedBy.get(net);
    }

    public int slots(int level) {
        int slots = 0;
        for (Part part : parts) {
            slots += part.holdsSlots() && (level <= 0 || part.value() == level) ? part.slots() : 0;
        }
        return slots;
    }

    /**
     * Whether this part is an event rune: a trigger, fuse or wake with no form after it, which passes charge
     * only for a moment, when the strike of its form lands, burns down or ends.
     */
    public boolean event(Part part) {
        boolean[] found = events;
        if (found == null) {
            found = RuneProgram.eventRunes(this);
            events = found;
        }
        return part.index() < found.length && found[part.index()];
    }

    public static Circuit compile(Design design) {
        return new Compiler(design).run();
    }

    /**
     * The metal between two parts on one net, as cells, the shortest way. Empty when they touch, null
     * when they do not meet.
     */
    public List<Integer> between(Part from, PortRole out, Part to) {
        int key = (from.index() * 2 + (out == PortRole.OUT ? 0 : 1)) * Design.MAX_PARTS * 4 + to.index();
        List<Integer> metal = between.get(key);
        if (metal == null) {
            metal = find(from, out, to);
            metal = metal == null ? APART : metal;
            between.put(key, metal);
        }
        return metal == APART ? null : metal;
    }

    private List<Integer> find(Part from, PortRole out, Part to) {
        PlateKind plate = design.plate();
        Facing leaving = design.at(from.last()).side(out);
        Facing entering = design.at(to.first()).side(PortRole.IN);
        if (leaving == null || entering == null) {
            return null;
        }
        int start = plate.beside(from.last(), leaving);
        int goal = plate.beside(to.first(), entering);
        if (start == to.first() && goal == from.last()) {
            return List.of();
        }
        if (netAt(start) < 0 || netAt(goal) < 0) {
            return null;
        }
        int[] came = new int[plate.cells()];
        Arrays.fill(came, -2);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        came[start] = -1;
        open.add(start);
        while (!open.isEmpty()) {
            int cell = open.poll();
            if (cell == goal) {
                List<Integer> path = new ArrayList<>();
                for (int at = cell; at >= 0; at = came[at]) {
                    path.add(0, at);
                }
                return path;
            }
            for (int next : metalBeside(cell)) {
                if (came[next] == -2) {
                    came[next] = cell;
                    open.add(next);
                }
            }
        }
        return null;
    }

    private List<Integer> metalBeside(int cell) {
        List<Integer> beside = new ArrayList<>(4);
        for (Facing way : Facing.values()) {
            int next = design.plate().beside(cell, way);
            if (next >= 0 && netOfCell[next] >= 0 && design.joined(cell, way)) {
                beside.add(next);
            }
        }
        Mark mark = design.at(cell);
        if (mark.is(MarkKind.LINK)) {
            for (int other : design.cellsOf(MarkKind.LINK)) {
                if (other != cell && design.at(other).value() == mark.value()) {
                    beside.add(other);
                }
            }
        }
        return beside;
    }

    /** Union-find over the four sides of every cell. */
    private static final class Compiler {
        private final Design design;
        private final PlateKind plate;
        private final int[] parent;

        private Compiler(Design design) {
            this.design = design;
            this.plate = design.plate();
            this.parent = new int[plate.cells() * 4];
            for (int i = 0; i < parent.length; i++) {
                parent[i] = i;
            }
        }

        private Circuit run() {
            int[] firstLink = new int[MarkKind.LINK.most() + 1];
            Arrays.fill(firstLink, -1);
            for (int cell = 0; cell < plate.cells(); cell++) {
                Mark mark = design.at(cell);
                if (mark == null) {
                    continue;
                }
                for (Facing way : Facing.values()) {
                    if (mark.kind().metal() && way != Facing.EAST) {
                        union(node(cell, Facing.EAST), node(cell, way));
                    }
                    if (design.joined(cell, way)) {
                        union(node(cell, way), node(plate.beside(cell, way), way.opposite()));
                    }
                }
                if (mark.is(MarkKind.LINK)) {
                    if (firstLink[mark.value()] >= 0) {
                        union(node(cell, Facing.EAST), node(firstLink[mark.value()], Facing.EAST));
                    } else {
                        firstLink[mark.value()] = cell;
                    }
                }
            }
            return number();
        }

        private Circuit number() {
            int[] netOf = new int[parent.length];
            Arrays.fill(netOf, -1);
            int[] netOfCell = new int[plate.cells()];
            Arrays.fill(netOfCell, -1);
            int nets = 0;
            for (int cell = 0; cell < plate.cells(); cell++) {
                Mark mark = design.at(cell);
                if (mark == null) {
                    continue;
                }
                for (Facing way : Facing.values()) {
                    if (mark.kind().metal() || design.joined(cell, way)) {
                        int root = find(node(cell, way));
                        if (netOf[root] < 0) {
                            netOf[root] = nets++;
                        }
                    }
                }
                if (mark.kind().metal()) {
                    netOfCell[cell] = netOf[find(node(cell, Facing.EAST))];
                }
            }
            boolean[] ended = new boolean[nets];
            for (int cell : design.cellsOf(MarkKind.END)) {
                ended[netOfCell[cell]] = true;
            }
            return new Circuit(design, nets, netOfCell, ended, parts(netOf));
        }

        private List<Part> parts(int[] netOf) {
            List<Part> parts = new ArrayList<>();
            for (int cell = 0; cell < plate.cells(); cell++) {
                Mark mark = design.at(cell);
                if (mark == null || mark.kind().metal() || stacked(cell, mark.facing().opposite())) {
                    continue;
                }
                List<Integer> cells = new ArrayList<>(List.of(cell));
                while (stacked(cells.get(cells.size() - 1), mark.facing())) {
                    cells.add(plate.beside(cells.get(cells.size() - 1), mark.facing()));
                }
                int last = cells.get(cells.size() - 1);
                int aux = mark.is(MarkKind.GAP) ? net(netOf, cell, PortRole.CONTROL) : net(netOf, cell, PortRole.OTHER);
                parts.add(new Part(parts.size(), mark.kind(), List.copyOf(cells), mark.facing(), mark.value(), mark.flag(),
                        mark.spell(), net(netOf, cell, PortRole.IN), net(netOf, last, PortRole.OUT), aux));
            }
            return parts;
        }

        /** Whether the cell that way is the same battery as this one. */
        private boolean stacked(int cell, Facing way) {
            Mark mark = design.at(cell);
            int next = plate.beside(cell, way);
            Mark beside = design.at(next);
            return mark.is(MarkKind.CAPACITOR) && mark.value() > 0 && beside != null && beside.is(MarkKind.CAPACITOR)
                    && beside.value() == mark.value() && beside.facing() == mark.facing();
        }

        private int net(int[] netOf, int cell, PortRole role) {
            Facing side = design.at(cell).side(role);
            return side != null && design.joined(cell, side) ? netOf[find(node(cell, side))] : -1;
        }

        private static int node(int cell, Facing way) {
            return cell * 4 + way.ordinal();
        }

        private int find(int node) {
            int root = node;
            while (parent[root] != root) {
                root = parent[root];
            }
            while (parent[node] != root) {
                int next = parent[node];
                parent[node] = root;
                node = next;
            }
            return root;
        }

        private void union(int a, int b) {
            int first = find(a);
            int second = find(b);
            parent[Math.max(first, second)] = Math.min(first, second);
        }
    }
}
