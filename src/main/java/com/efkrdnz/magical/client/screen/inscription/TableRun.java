package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.CircuitState;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.inscription.core.Trigger;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A design tried on the table: the real engine on a copy of it with every slot full. Nothing is cast.
 * Pure, and it knows nothing of where it is drawn.
 */
public final class TableRun {
    public static final float[] SPEEDS = {0.25F, 0.5F, 1.0F};
    /** How long a thing that happened is still to be seen, in steps. */
    public static final int SEEN = 8;

    /** Something that happened, and how long ago. */
    public record Seen(StepEvent event, int cell, int step) {
    }

    private Circuit circuit;
    private CircuitState state;
    private final Set<Trigger> held = EnumSet.of(Trigger.PIN, Trigger.HELD);
    private int tapped;
    private boolean running;
    private int speed = 2;
    private float owed;
    private int steps;
    private List<Seen> seen = List.of();

    public TableRun(Design design) {
        load(design);
    }

    /** Starts over with this design. What is held stays held. */
    public void load(Design design) {
        circuit = Circuit.compile(design);
        reset();
        if (!Review.withinCaps(circuit)) {
            running = false;
        }
    }

    public void reset() {
        state = CircuitState.charged(circuit);
        steps = 0;
        owed = 0.0F;
        tapped = 0;
        seen = List.of();
    }

    public Circuit circuit() {
        return circuit;
    }

    public CircuitState state() {
        return state;
    }

    public boolean running() {
        return running;
    }

    /** A design past the caps is not run: it is not one the engine is made for. */
    public boolean canRun() {
        return Review.withinCaps(circuit);
    }

    public void toggle() {
        running = !running && canRun();
    }

    public float speed() {
        return SPEEDS[speed];
    }

    public void nextSpeed(int by) {
        speed = Math.floorMod(speed + by, SPEEDS.length);
    }

    /** Whether the run has been anywhere yet. */
    public boolean started() {
        return steps > 0;
    }

    public int steps() {
        return steps;
    }

    /** How far into the step that is being run, for what moves between steps. */
    public float fraction() {
        return Math.min(1.0F, owed);
    }

    public List<Seen> seen() {
        return seen;
    }

    /** Every trigger the design has a contact for, in the order they are offered. */
    public List<Trigger> contacts() {
        Set<Trigger> used = EnumSet.noneOf(Trigger.class);
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.CONTACT) {
                used.add(part.trigger());
            }
        }
        return List.copyOf(used);
    }

    public boolean held(Trigger trigger) {
        return trigger.momentary() ? (tapped & trigger.bit()) != 0 : held.contains(trigger);
    }

    /** Pressed: a momentary one is tapped, any other is held until it is pressed again. */
    public void press(Trigger trigger) {
        if (trigger.momentary()) {
            tapped |= trigger.bit();
        } else if (!held.remove(trigger)) {
            held.add(trigger);
        }
    }

    /** Whether charge would go over this contact now. */
    public boolean shut(Part contact) {
        return held(contact.trigger()) != contact.flag();
    }

    public void tick() {
        if (!running) {
            return;
        }
        owed += speed() / Engine.TICKS_A_STEP;
        while (owed >= 1.0F) {
            owed -= 1.0F;
            step();
        }
    }

    /** One step, whether it is running or not. */
    public void step() {
        if (!canRun()) {
            return;
        }
        int triggers = tapped;
        for (Trigger trigger : held) {
            triggers |= trigger.bit();
        }
        Engine.Result result = Engine.step(circuit, state, triggers);
        tapped = 0;
        state = result.state();
        steps++;
        List<Seen> next = new ArrayList<>();
        for (Seen old : seen) {
            if (steps - old.step() < SEEN) {
                next.add(old);
            }
        }
        for (StepEvent event : result.events()) {
            next.add(new Seen(event, circuit.parts().get(event.part()).first(), steps));
        }
        seen = List.copyOf(next);
    }
}
