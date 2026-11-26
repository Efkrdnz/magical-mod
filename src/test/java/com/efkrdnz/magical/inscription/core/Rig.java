package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/** A circuit on the bench: draw it, close what you like, let it run, and see what happened. */
final class Rig {
    final Design design;
    final Circuit circuit;
    final List<StepEvent> events = new ArrayList<>();
    CircuitState state;
    private int triggers;

    private Rig(Design design) {
        this.design = design;
        this.circuit = Circuit.compile(design);
        this.state = CircuitState.charged(circuit);
    }

    static Rig of(Design design) {
        return new Rig(design);
    }

    /** Rows on the slab, in the share text's characters; what a part is comes after, by its cell. */
    static Rig of(String[] rows, Object... parts) {
        return new Rig(draw(rows, parts));
    }

    static String[] rows(String... rows) {
        return rows;
    }

    /** {@code parts} is x, y, and a function of the mark there, over and over. */
    static Design draw(String[] rows, Object... parts) {
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        Design drawn = DesignText.read("{\"magical_inscription\":1,\"plate\":\"slab\",\"rows\":[\"" + String.join("\",\"", rows) + "\"]}")
                .drawing().design();
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = drawn.at(cell);
            if (marks[cell] != null && marks[cell].is(MarkKind.CONDUIT)) {
                marks[cell] = Mark.conduit(wanted(rows, plate.x(cell), plate.y(cell)));
            }
        }
        for (int i = 0; i + 2 < parts.length + 0; i += 3) {
            int cell = plate.cell((int) parts[i], (int) parts[i + 1]);
            marks[cell] = ((Turn) parts[i + 2]).of(marks[cell]);
        }
        return Design.of(plate, marks);
    }

    /** The arms the row asked for: parts turned after the reading may want what was tidied away. */
    private static int wanted(String[] rows, int x, int y) {
        char c = rows[y].charAt(x);
        int arms = "·╶╷┌╴─┐┬╵└│├┘┴┤┼".indexOf(c);
        return arms >= 0 ? arms : 15;
    }

    interface Turn {
        Mark of(Mark mark);
    }

    static Turn value(int value) {
        return mark -> mark.value(value);
    }

    static Turn facing(Facing facing) {
        return mark -> mark.facing(facing);
    }

    static Turn both(int value, Facing facing) {
        return mark -> mark.value(value).facing(facing);
    }

    static Turn on(Trigger trigger) {
        return mark -> mark.value(trigger.ordinal());
    }

    static Turn onUnless(Trigger trigger) {
        return mark -> mark.value(trigger.ordinal()).flag(true);
    }

    Rig close(Trigger trigger) {
        triggers |= trigger.bit();
        return this;
    }

    Rig open(Trigger trigger) {
        triggers &= ~trigger.bit();
        return this;
    }

    Rig empty() {
        state = CircuitState.fresh(circuit);
        return this;
    }

    Rig run(int steps) {
        for (int i = 0; i < steps; i++) {
            Engine.Result result = Engine.step(circuit, state, triggers);
            state = result.state();
            events.addAll(result.events());
        }
        return this;
    }

    /** One momentary press and the step it lands in. */
    Rig tap(Trigger trigger) {
        close(trigger).run(1);
        return open(trigger);
    }

    boolean live(int x, int y) {
        return state.live(circuit.netAt(design.plate().cell(x, y)));
    }

    boolean lit(int x, int y) {
        return state.lit(circuit.netAt(design.plate().cell(x, y)));
    }

    Part part(int x, int y) {
        return circuit.partAt(design.plate().cell(x, y));
    }

    int count(StepEvent.Type type) {
        return (int) events.stream().filter(event -> event.type() == type).count();
    }

    /** Runs until this has happened once more, and says in how many steps; -1 if it never does. */
    int until(StepEvent.Type type, int limit) {
        int before = count(type);
        for (int i = 1; i <= limit; i++) {
            run(1);
            if (count(type) > before) {
                return i;
            }
        }
        return -1;
    }
}
