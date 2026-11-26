package com.efkrdnz.magical.inscription.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * One item's circuit at work. What is in its batteries is the {@link Charge}'s to say and is asked every
 * step, so a pour and a step never disagree. A slot is spent when it arrives and not when it leaves: put
 * away on its way, it is still there.
 */
public final class Run {
    /** A step of it: what happened, what is in the item now, and whether anything anybody could see changed. */
    public record Outcome(List<StepEvent> events, Charge charge, boolean changed) {
    }

    private final Circuit circuit;
    private final int contacts;
    private CircuitState state;
    private CircuitState settled;
    private int last;

    public Run(Circuit circuit) {
        this.circuit = circuit;
        this.state = CircuitState.fresh(circuit);
        this.contacts = contacts(circuit);
    }

    /** The bits of every trigger a circuit has a contact for. */
    public static int contacts(Circuit circuit) {
        int mask = 0;
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.CONTACT) {
                mask |= part.trigger().bit();
            }
        }
        return mask;
    }

    public Circuit circuit() {
        return circuit;
    }

    public CircuitState state() {
        return state;
    }

    /** The bits of every trigger it has a contact for. */
    public int contacts() {
        return contacts;
    }

    public boolean has(Trigger trigger) {
        return (contacts & trigger.bit()) != 0;
    }

    /** Dead again, as when it has just been picked up. Whether there was anything to lose. */
    public boolean still() {
        boolean was = state.litNets() != 0L || !state.moving().isEmpty();
        state = CircuitState.fresh(circuit);
        settled = null;
        return was;
    }

    /** An event rune's strike came due: it passes charge for a moment. */
    public void kick(int part) {
        if (part >= 0 && part < circuit.parts().size()) {
            state = state.withPulse(part, Engine.PULSE_STEPS);
            settled = null;
        }
    }

    /** How long this caster waits before it fires again, in steps. */
    public void rest(int part, int steps) {
        state = state.withRest(part, steps);
        settled = null;
    }

    /** @param mute the casters that cannot fire: nothing leaves for them and nothing is spent on them */
    public Outcome step(Charge charge, int triggers, Predicate<Part> mute) {
        int now = triggers & contacts;
        Predicate<Part> once = once(mute);
        CircuitState before = filled(state, charge, once);
        if (settled != null && now == last && settled.same(before)) {
            return new Outcome(List.of(), charge, false);
        }
        Engine.Result result = Engine.step(circuit, before, now);
        CircuitState after = result.state();
        boolean changed = after.litNets() != state.litNets() || !result.events().isEmpty();
        Charge left = charge;
        for (CircuitState.Moving slot : before.moving()) {
            if (slot.age() + 1 >= slot.way().steps()) {
                left = left.spent(circuit.parts().get(slot.battery()));
            }
        }
        for (StepEvent event : result.events()) {
            if (event.type() == StepEvent.Type.BURST) {
                left = left.burst(circuit.parts().get(event.part()).first());
            }
        }
        settled = filled(after, left, once).same(before) ? before : null;
        last = now;
        state = after;
        return new Outcome(result.events(), left, changed);
    }

    /** Asked at most once a caster a step: what it looks for in the world is not free. */
    private static Predicate<Part> once(Predicate<Part> mute) {
        Map<Integer, Boolean> asked = new HashMap<>();
        return part -> asked.computeIfAbsent(part.index(), index -> mute.test(part));
    }

    private CircuitState filled(CircuitState from, Charge charge, Predicate<Part> mute) {
        CircuitState next = from;
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                int full = Math.max(0, charge.full(part) - onTheWay(from, part));
                next = full == next.full(part.index()) ? next : next.withFull(part.index(), full);
            } else if (part.kind() == MarkKind.CASTER && next.rest(part.index()) < 2 && mute.test(part)) {
                next = next.withRest(part.index(), 2);
            }
        }
        return next;
    }

    private static int onTheWay(CircuitState state, Part battery) {
        int count = 0;
        for (CircuitState.Moving slot : state.moving()) {
            count += slot.battery() == battery.index() ? 1 : 0;
        }
        return count;
    }
}
