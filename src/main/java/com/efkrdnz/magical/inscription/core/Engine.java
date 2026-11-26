package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/**
 * One step of a circuit: two ticks of it. Pure, and without a random number.
 *
 * <p>Every part reads the nets as they were the step before, all at once, so a loop is never a paradox
 * and a NOT fed by itself is a clock.
 */
public final class Engine {
    public static final int TICKS_A_STEP = 2;
    /** Steps of a half second. */
    public static final int STEPS_A_UNIT = 5;
    /** How long a momentary contact stays closed. */
    public static final int MOMENT_STEPS = 4;
    /** A battery's rest between slots: one longer than a moment, so a swing is one slot. */
    public static final int BATTERY_REST = 5;
    public static final int CASTER_REST = 5;
    /** How long a caster that has fired passes charge on. */
    public static final int PULSE_STEPS = 5;
    /** A junction's preferred way is full after ten cantrips, five a step. */
    public static final int JUNCTION_FULL = 2;
    /** A level 0 capacitor is full after ten. */
    public static final int CAPACITOR_FULL = 10;
    /** How fast a slot goes. */
    public static final int CELLS_A_STEP = 4;

    public record Result(CircuitState state, List<StepEvent> events) {
    }

    private Engine() {
    }

    /** @param triggers the bits of every trigger that is true now */
    public static Result step(Circuit circuit, CircuitState before, int triggers) {
        return new Step(circuit, before, triggers).run();
    }

    private static final class Step {
        private final Circuit circuit;
        private final CircuitState before;
        private final int[] clock;
        private final int[] rest;
        private final int[] pulse;
        private final int[] full;
        private final int[] moment;
        private final List<CircuitState.Moving> moving = new ArrayList<>();
        private final List<StepEvent> events = new ArrayList<>();
        private final int closed;
        private long live;
        /** The nets that drain, from nothing upward until nothing more does. */
        private long drains;
        private boolean asked;

        private Step(Circuit circuit, CircuitState before, int triggers) {
            this.circuit = circuit;
            this.before = before;
            this.clock = before.clock.clone();
            this.rest = before.rest.clone();
            this.pulse = before.pulse.clone();
            this.full = before.full.clone();
            this.moment = before.moment.clone();
            this.closed = triggersNow(triggers);
        }

        private int triggersNow(int triggers) {
            int now = triggers;
            for (Trigger trigger : Trigger.values()) {
                if (!trigger.momentary()) {
                    continue;
                }
                int i = trigger.ordinal();
                moment[i] = (triggers & trigger.bit()) != 0 ? MOMENT_STEPS : Math.max(0, moment[i] - 1);
                now = moment[i] > 0 ? now | trigger.bit() : now & ~trigger.bit();
            }
            return now;
        }

        private Result run() {
            for (Part part : circuit.parts()) {
                rest[part.index()] = Math.max(0, rest[part.index()] - 1);
            }
            for (Part part : circuit.parts()) {
                drive(part);
            }
            arrivals();
            departures();
            long lit = live;
            for (CircuitState.Moving slot : moving) {
                lit |= slot.way().nets();
            }
            return new Result(new CircuitState(live, lit, clock, rest, pulse, full, moment, moving), List.copyOf(events));
        }

        // -------------------------------------------------------------- cantrips

        private void drive(Part part) {
            int i = part.index();
            boolean fed = before.live(part.in());
            switch (part.kind()) {
                case SOURCE -> lights(part.out());
                case CONTACT -> lightsIf(fed && closes(part), part.out());
                case RESISTOR -> {
                    clock[i] = fed ? Math.min(clock[i] + 1, part.value() * STEPS_A_UNIT) : 0;
                    lightsIf(clock[i] >= part.value() * STEPS_A_UNIT, part.out());
                }
                case INDUCTOR -> {
                    clock[i] = fed ? part.value() * part.value() * STEPS_A_UNIT + 1 : Math.max(0, clock[i] - 1);
                    lightsIf(clock[i] > 0, part.out());
                }
                case CAPACITOR -> cantripCapacitor(part, fed);
                case JUNCTION -> {
                    lightsIf(fed, part.out());
                    clock[i] = fed && !drains(part.out()) ? Math.min(clock[i] + 1, JUNCTION_FULL) : 0;
                    lightsIf(clock[i] >= JUNCTION_FULL, part.aux());
                }
                case GAP -> lightsIf(fed && before.live(part.aux()), part.out());
                case EXHAUST -> {
                    if (fed && clock[i] == 0) {
                        events.add(StepEvent.of(StepEvent.Type.VENT, part, 0));
                    }
                    clock[i] = fed ? 1 : 0;
                }
                case CASTER -> cantripCaster(part, fed);
                case RUNE -> {
                    if (RuneIndex.kind(part.value()) == RuneIndex.Kind.GRADE) {
                        lights(part.out());
                    } else if (circuit.event(part)) {
                        // Only for the moment its strike came due, and only while the line reaches it.
                        lightsIf(fed && pulse[i] > 0, part.out());
                        pulse[i] = Math.max(0, pulse[i] - 1);
                    } else {
                        lightsIf(fed, part.out());
                    }
                }
                default -> {
                }
            }
        }

        private void cantripCapacitor(Part part, boolean fed) {
            if (part.value() > 0) {
                return;
            }
            int i = part.index();
            clock[i] = fed ? Math.min(clock[i] + 1, CAPACITOR_FULL) : Math.max(0, clock[i] - 1);
            // It has been full since it was last empty: what it has not filled it does not give back.
            pulse[i] = clock[i] >= CAPACITOR_FULL ? 1 : clock[i] == 0 ? 0 : pulse[i];
            lightsIf(pulse[i] > 0, part.out());
        }

        private void cantripCaster(Part part, boolean fed) {
            int i = part.index();
            if (part.value() == 0 && fed && rest[i] == 0) {
                fire(part, 0, -1);
            }
            lightsIf(pulse[i] > 0, part.out());
            pulse[i] = Math.max(0, pulse[i] - 1);
        }

        private void fire(Part part, int turns, int battery) {
            events.add(new StepEvent(StepEvent.Type.CAST, part.index(), part.value(), turns, null, battery));
            rest[part.index()] = CASTER_REST;
            pulse[part.index()] = PULSE_STEPS;
        }

        private boolean closes(Part contact) {
            return ((closed & contact.trigger().bit()) != 0) != contact.flag();
        }

        private void lights(int net) {
            if (net >= 0) {
                live |= 1L << net;
            }
        }

        private void lightsIf(boolean when, int net) {
            if (when) {
                lights(net);
            }
        }

        /** Whether something on this net takes charge away. A loop with no end does not. */
        private boolean drains(int net) {
            if (net < 0) {
                return false;
            }
            if (!asked) {
                asked = true;
                long was;
                do {
                    was = drains;
                    for (Part part : circuit.parts()) {
                        if (part.in() >= 0 && takes(part)) {
                            drains |= 1L << part.in();
                        }
                    }
                } while (was != drains);
            }
            return (drains >>> net & 1L) != 0L;
        }

        private boolean takes(Part part) {
            return switch (part.kind()) {
                case EXHAUST -> true;
                case CASTER -> part.value() == 0 && before.rest[part.index()] <= 1;
                case CAPACITOR -> part.value() == 0 && (before.clock[part.index()] < CAPACITOR_FULL || drains(part.out()));
                case CONTACT -> closes(part) && drains(part.out());
                case RESISTOR, INDUCTOR, RUNE -> drains(part.out());
                case GAP -> before.live(part.aux()) && drains(part.out());
                case JUNCTION -> drains(part.out()) || drains(part.aux());
                default -> false;
            };
        }

        // -------------------------------------------------------------- slots

        private void arrivals() {
            boolean burst = false;
            for (CircuitState.Moving slot : before.moving) {
                CircuitState.Moving aged = slot.aged();
                if (aged.age() < aged.way().steps()) {
                    moving.add(aged);
                    continue;
                }
                Part target = circuit.parts().get(aged.way().target());
                if (target.kind() == MarkKind.EXHAUST || aged.level() > target.value()) {
                    events.add(StepEvent.of(StepEvent.Type.BURST, target, aged.level()));
                    burst = true;
                } else if (aged.level() < target.value()) {
                    events.add(StepEvent.of(StepEvent.Type.FIZZLE, target, aged.level()));
                } else {
                    fire(target, aged.way().turns(), aged.battery());
                }
            }
            if (burst) {
                moving.clear();
                java.util.Arrays.fill(full, 0);
            }
        }

        private void departures() {
            for (Part part : circuit.parts()) {
                int i = part.index();
                if (!part.holdsSlots() || full[i] == 0 || rest[i] > 0 || !circuit.ended(part.in())) {
                    continue;
                }
                Way way = new Routes(circuit, this::open, this::ready).from(part);
                if (way == null) {
                    continue;
                }
                full[i]--;
                rest[i] = BATTERY_REST;
                moving.add(new CircuitState.Moving(i, part.value(), 0, way));
                events.add(new StepEvent(StepEvent.Type.LEFT, i, part.value(), 0, way, i));
            }
        }

        private boolean open(Part part) {
            if (part.kind() == MarkKind.RUNE) {
                return before.pulse[part.index()] > 0;
            }
            return part.kind() == MarkKind.CONTACT ? closes(part) : before.live(part.aux());
        }

        private boolean ready(Part caster) {
            if (rest[caster.index()] > 0) {
                return false;
            }
            for (CircuitState.Moving slot : moving) {
                if (slot.way().target() == caster.index()) {
                    return false;
                }
            }
            return true;
        }
    }
}
