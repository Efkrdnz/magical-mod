package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.PlateKind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One press of the mouse on the plate, until it is let go: what it will have done is always
 * {@link #preview}, made afresh from the design it began on, so letting go is one edit and giving up is
 * none. Pure.
 */
public final class PlateStroke {
    /** As long as a battery gets. */
    public static final int LONGEST_BATTERY = 6;

    public enum Kind { LAY, CONDUIT, BATTERY, SCRAPE, SELECT, MOVE, PAN }

    private final Kind kind;
    private final Design base;
    private final Mark mark;
    private final int start;
    private final List<Integer> path = new ArrayList<>();
    private int column;
    private int row;

    public PlateStroke(Kind kind, Design base, Mark mark, int start) {
        this.kind = kind;
        this.base = base;
        this.mark = mark;
        this.start = start;
        if (start >= 0) {
            column = base.plate().x(start);
            row = base.plate().y(start);
            path.add(start);
        }
    }

    public Kind kind() {
        return kind;
    }

    public int start() {
        return start;
    }

    /** How far it has been dragged, in cells. */
    public int dx() {
        return start < 0 ? 0 : column - base.plate().x(start);
    }

    public int dy() {
        return start < 0 ? 0 : row - base.plate().y(start);
    }

    /** Where the pointer is now, in cells, whether or not there is one there. */
    public void drag(int toColumn, int toRow) {
        PlateKind plate = base.plate();
        while (column != toColumn || row != toRow) {
            boolean across = Math.abs(toColumn - column) >= Math.abs(toRow - row);
            column += across ? Integer.signum(toColumn - column) : 0;
            row += across ? 0 : Integer.signum(toRow - row);
            if (plate.has(column, row)) {
                visit(plate.cell(column, row));
            }
        }
    }

    private void visit(int cell) {
        if (path.size() >= 2 && path.get(path.size() - 2) == cell) {
            path.remove(path.size() - 1);
        } else if (path.isEmpty() || path.get(path.size() - 1) != cell) {
            path.add(cell);
        }
    }

    public Design preview() {
        return switch (kind) {
            case LAY -> start < 0 ? base : base.put(start, aimed());
            case CONDUIT -> base.run(path);
            case BATTERY -> start < 0 ? base : battery();
            case SCRAPE -> base.without(path);
            case SELECT, MOVE, PAN -> base;
        };
    }

    /** Dragged out of its cell, a mark faces the way it was dragged. */
    public Mark aimed() {
        Facing way = way();
        return way == null || mark == null ? mark : mark.facing(way);
    }

    private Facing way() {
        if (dx() == 0 && dy() == 0) {
            return null;
        }
        if (Math.abs(dx()) >= Math.abs(dy())) {
            return dx() > 0 ? Facing.EAST : Facing.WEST;
        }
        return dy() > 0 ? Facing.SOUTH : Facing.NORTH;
    }

    private Design battery() {
        Facing way = way();
        if (way == null) {
            return base.put(start, mark);
        }
        Design next = base;
        int cell = start;
        int length = Math.min(LONGEST_BATTERY, Math.max(Math.abs(dx()), Math.abs(dy())) + 1);
        for (int i = 0; i < length && cell >= 0; i++) {
            next = next.put(cell, mark.facing(way));
            cell = base.plate().beside(cell, way);
        }
        return next;
    }

    /** Every cell in the box from where it began to where it is. */
    public Set<Integer> box() {
        Set<Integer> cells = new HashSet<>();
        PlateKind plate = base.plate();
        if (start < 0) {
            return cells;
        }
        int x0 = plate.x(start);
        int y0 = plate.y(start);
        for (int y = Math.min(y0, row); y <= Math.max(y0, row); y++) {
            for (int x = Math.min(x0, column); x <= Math.max(x0, column); x++) {
                if (plate.has(x, y)) {
                    cells.add(plate.cell(x, y));
                }
            }
        }
        return cells;
    }
}
