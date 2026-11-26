package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Everything cut into one plate. Immutable: every edit is a new design. A conduit's arm always has
 * something at the other end of it, because every edit is tidied before it is handed back.
 */
public final class Design {
    public static final int MAX_PARTS = 64;
    public static final int MAX_NETS = 64;
    public static final int MAX_CELLS = 160;

    private final PlateKind plate;
    private final Mark[] marks;

    private Design(PlateKind plate, Mark[] marks) {
        this.plate = plate;
        this.marks = marks;
    }

    public static Design empty(PlateKind plate) {
        return new Design(plate, new Mark[plate.cells()]);
    }

    /** A design from loose marks: what is off the plate is dropped, and what is left is tidied. */
    public static Design of(PlateKind plate, Mark[] marks) {
        Mark[] kept = new Mark[plate.cells()];
        for (int cell = 0; cell < Math.min(kept.length, marks.length); cell++) {
            kept[cell] = plate.has(plate.x(cell), plate.y(cell)) ? marks[cell] : null;
        }
        return new Design(plate, tidied(plate, kept));
    }

    public PlateKind plate() {
        return plate;
    }

    public Mark at(int cell) {
        return cell >= 0 && cell < marks.length ? marks[cell] : null;
    }

    public Mark at(int x, int y) {
        return plate.has(x, y) ? marks[plate.cell(x, y)] : null;
    }

    public boolean isEmpty() {
        return cut() == 0;
    }

    /** Cells with anything in them. */
    public int cut() {
        int cut = 0;
        for (Mark mark : marks) {
            cut += mark == null ? 0 : 1;
        }
        return cut;
    }

    /** Every mark that is not plain metal. */
    public int parts() {
        int parts = 0;
        for (Mark mark : marks) {
            parts += mark == null || mark.kind().metal() ? 0 : 1;
        }
        return parts;
    }

    public List<Integer> cellsOf(MarkKind kind) {
        List<Integer> cells = new ArrayList<>();
        for (int cell = 0; cell < marks.length; cell++) {
            if (marks[cell] != null && marks[cell].is(kind)) {
                cells.add(cell);
            }
        }
        return cells;
    }

    /** Whether what is in {@code cell} touches what is beside it that way. */
    public boolean joined(int cell, Facing way) {
        Mark mark = at(cell);
        int next = plate.beside(cell, way);
        if (mark == null || next < 0 || marks[next] == null) {
            return false;
        }
        return mark.role(way) != PortRole.NONE && marks[next].role(way.opposite()) != PortRole.NONE;
    }

    /** The same design without some of its cells: what a scorched item still is. */
    public Design without(Iterable<Integer> cells) {
        Mark[] next = marks.clone();
        for (int cell : cells) {
            if (cell >= 0 && cell < next.length) {
                next[cell] = null;
            }
        }
        return new Design(plate, tidied(plate, next));
    }

    // ------------------------------------------------------------------ edits

    /** Lays one mark. Conduits round it reach for every side of it that has a use. */
    public Design put(int cell, Mark mark) {
        if (cell < 0 || cell >= marks.length || mark == null || !plate.has(plate.x(cell), plate.y(cell))) {
            return this;
        }
        Mark[] next = marks.clone();
        next[cell] = mark;
        if (mark.is(MarkKind.CONDUIT)) {
            return new Design(plate, tidied(plate, next));
        }
        for (Facing way : Facing.values()) {
            int beside = plate.beside(cell, way);
            if (beside >= 0 && next[beside] != null && next[beside].is(MarkKind.CONDUIT) && mark.role(way) != PortRole.NONE) {
                next[beside] = Mark.conduit(next[beside].value() | way.opposite().bit());
            }
        }
        return new Design(plate, tidied(plate, next));
    }

    public Design scrape(int cell) {
        return at(cell) == null ? this : without(List.of(cell));
    }

    /** A conduit clicked into one cell: it reaches for everything round it that will have it. */
    public Design join(int cell) {
        if (cell < 0 || cell >= marks.length || !plate.has(plate.x(cell), plate.y(cell))) {
            return this;
        }
        if (marks[cell] != null && !marks[cell].is(MarkKind.CONDUIT)) {
            return this;
        }
        Mark[] next = marks.clone();
        int arms = 0;
        for (Facing way : Facing.values()) {
            int beside = plate.beside(cell, way);
            if (beside < 0 || next[beside] == null) {
                continue;
            }
            if (next[beside].is(MarkKind.CONDUIT)) {
                next[beside] = Mark.conduit(next[beside].value() | way.opposite().bit());
                arms |= way.bit();
            } else if (next[beside].role(way.opposite()) != PortRole.NONE) {
                arms |= way.bit();
            }
        }
        next[cell] = Mark.conduit(arms);
        return new Design(plate, tidied(plate, next));
    }

    /**
     * A conduit dragged through these cells, one beside the other. It joins along the way it was drawn
     * and nowhere else, so two lines can lie side by side. Cells that already have a part are gone
     * through: the line reaches into the side it comes to, and out of the side it leaves by.
     */
    public Design run(List<Integer> path) {
        if (path.size() < 2) {
            return path.isEmpty() ? this : join(path.get(0));
        }
        Mark[] next = marks.clone();
        for (int cell : path) {
            if (cell >= 0 && cell < next.length && next[cell] == null && plate.has(plate.x(cell), plate.y(cell))) {
                next[cell] = Mark.conduit(0);
            }
        }
        for (int i = 0; i + 1 < path.size(); i++) {
            for (Facing way : Facing.values()) {
                if (plate.beside(path.get(i), way) == path.get(i + 1)) {
                    arm(next, path.get(i), way);
                    arm(next, path.get(i + 1), way.opposite());
                }
            }
        }
        return new Design(plate, tidied(plate, next));
    }

    private static void arm(Mark[] marks, int cell, Facing way) {
        if (cell >= 0 && cell < marks.length && marks[cell] != null && marks[cell].is(MarkKind.CONDUIT)) {
            marks[cell] = Mark.conduit(marks[cell].value() | way.bit());
        }
    }

    /** Arms with nothing at the other end are cut off. */
    private static Mark[] tidied(PlateKind plate, Mark[] marks) {
        Mark[] tidy = marks.clone();
        for (int cell = 0; cell < marks.length; cell++) {
            if (marks[cell] == null || !marks[cell].is(MarkKind.CONDUIT)) {
                continue;
            }
            int arms = 0;
            for (Facing way : Facing.values()) {
                int beside = plate.beside(cell, way);
                if (beside >= 0 && marks[beside] != null && (marks[cell].value() & way.bit()) != 0
                        && marks[beside].role(way.opposite()) != PortRole.NONE) {
                    arms |= way.bit();
                }
            }
            tidy[cell] = Mark.conduit(arms);
        }
        return tidy;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Design design && design.plate == plate && Arrays.equals(design.marks, marks);
    }

    @Override
    public int hashCode() {
        return 31 * plate.hashCode() + Arrays.hashCode(marks);
    }
}
