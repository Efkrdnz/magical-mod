package com.efkrdnz.magical.inscription.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reads a plate's forge runes back into the chain the Runeforge would have drawn, as the circuit stands now.
 *
 * <p>One rule: <b>a rune is active while charge from the hilt reaches it, and it belongs to the nearest form
 * behind it.</b> Following the line out from the hilt (the grade rune), a modifier after a form is that
 * form's, a form after a form is the next step of the combo, an operator between two forms works on them as
 * the forge reads it, an element after a form is the core that form burns with (the first, if two reach it),
 * an element with no form behind it is the blade's, which every form without one of its own burns with, and
 * a temper is the weapon's wherever it stands. What the charge does not reach does nothing.
 *
 * <p>The walk is taken at the moment of a swing and asks the circuit only what its parts let through: a rune
 * always passes charge, a contact while it is closed (by the triggers now, and its normally-closed flag), a
 * gap while its control is live, and anything with a clock of its own (a resistor, an inductor, a capacitor,
 * a caster, a junction's other way) while the engine's last step left its way out live. So a rune line
 * answers a held condition in the same tick, and a timed part on it in its own time.
 *
 * <p>The chain comes back in the forge's draw order (each form's modifiers before it), so the forge's own
 * compiler turns it into what the weapon fires, and a freshly forged plate ({@link RuneLayout}) reads back as
 * exactly what was drawn.
 */
public final class RuneProgram {
    /** When an event rune passes charge: as the forge's own triggers come due on a strike. */
    public enum Event {
        /** The strike opens up its first body. */
        IMPACT,
        /** {@link #FUSE_TICKS} after the strike is thrown, wherever it is. */
        TIMER,
        /** The strike's life ends, hit or miss. */
        EXPIRY;

        /** As the forge's own fuse burns: {@code Payload.BASE_TIMER_TICKS}. */
        public static final int FUSE_TICKS = 8;

        /**
         * How long a run of {@code fuses} fuse runes joined end to end burns: as the forge's own stacked fuse,
         * twice as fast for each fuse past the first, down to a single tick (8, 4, 2, 1).
         */
        public static int fuseTicks(int fuses) {
            int ticks = FUSE_TICKS;
            for (int i = 1; i < fuses; i++) {
                ticks = Math.max(1, ticks / 2);
            }
            return ticks;
        }

        public static Event of(String operator) {
            return switch (operator) {
                case "trigger" -> IMPACT;
                case "fuse" -> TIMER;
                case "wake" -> EXPIRY;
                default -> null;
            };
        }
    }

    /**
     * An event rune the line reaches: on {@code event} of the strike of form {@code step} (the step's place
     * among the forms the line reaches, in the order it reaches them), part {@code part} passes charge,
     * {@code ticks} after the strike is thrown for a fuse ({@link Event#fuseTicks}) and 0 otherwise.
     */
    public record Output(int step, Event event, int part, int ticks) {
        /** An output as one rune of its kind alone strikes it: a lone fuse burns {@link Event#FUSE_TICKS}. */
        public Output(int step, Event event, int part) {
            this(step, event, part, event == Event.TIMER ? Event.FUSE_TICKS : 0);
        }
    }

    /**
     * What a plate's runes say now.
     *
     * @param grade    the hilt's grade, or null when the plate has no hilt
     * @param elements the elements the charge reaches with no form behind them (the blade's), in the order it
     *                 reaches them; a form's own element is in {@code program}, before the form
     * @param tempers  the tempers the charge reaches, in that order
     * @param program  forms, modifiers and operators in the forge's draw order
     * @param unbound  modifiers the charge reaches with no form behind them, and second elements on a form that
     *                 has one, which do nothing
     * @param outputs  the event runes the charge reaches, each bound to the form behind it
     */
    public record Reading(String grade, List<String> elements, List<String> tempers, List<String> program,
                          List<String> unbound, List<Output> outputs) {
        public Reading {
            elements = List.copyOf(elements);
            tempers = List.copyOf(tempers);
            program = List.copyOf(program);
            unbound = List.copyOf(unbound);
            outputs = List.copyOf(outputs);
        }

        /**
         * The blade's element: the first the charge reaches with no form behind it, or, where none does, the
         * first a form burns with of its own. Empty when the charge reaches no element at all.
         */
        public Optional<String> element() {
            if (!elements.isEmpty()) {
                return Optional.of(elements.get(0));
            }
            for (String id : program) {
                if (RuneIndex.kind(id) == RuneIndex.Kind.ELEMENT) {
                    return Optional.of(id);
                }
            }
            return Optional.empty();
        }

        public Optional<String> temper() {
            return tempers.isEmpty() ? Optional.empty() : Optional.of(tempers.get(0));
        }

        /** Whether a form is reached: with none, the swing is a plain one. */
        public boolean hasForm() {
            for (String id : program) {
                if (RuneIndex.kind(id) == RuneIndex.Kind.FORM) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * The context the line carries on: the form behind it, the operators waiting for the next form, and the run
     * of fuse runes it has just come through end to end, if it has (null once anything else is between).
     */
    private record Context(int owner, List<String> ops, FuseRun fuses) {
        private Context(int owner, List<String> ops) {
            this(owner, ops, null);
        }

        private Context unfused() {
            return fuses == null ? this : new Context(owner, ops, null);
        }
    }

    /** Fuse runes joined end to end, which burn together as one stacked fuse. */
    private static final class FuseRun {
        private int count;
    }

    private record Visit(Part part, Context context) {
    }

    private static final class Step {
        private final List<String> ops;
        private final String form;
        private final List<String> mods = new ArrayList<>();
        private String element;

        private Step(List<String> ops, String form) {
            this.ops = List.copyOf(ops);
            this.form = form;
        }
    }

    private RuneProgram() {
    }

    /** As the plate reads with every contact as it is when nothing is happening, and nothing timed yet live. */
    public static Reading at(Circuit circuit) {
        return read(circuit, CircuitState.fresh(circuit), 0);
    }

    /**
     * @param state  the engine's last step, for the parts with clocks of their own
     * @param closed the bits of every trigger that is true now
     */
    public static Reading read(Circuit circuit, CircuitState state, int closed) {
        Part hilt = null;
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.RUNE && RuneIndex.kind(part.value()) == RuneIndex.Kind.GRADE) {
                hilt = part;
                break;
            }
        }
        if (hilt == null) {
            return new Reading(null, List.of(), List.of(), List.of(), List.of(), List.of());
        }
        int shut = closed | momentary(state);
        List<Step> steps = new ArrayList<>();
        List<String> elements = new ArrayList<>();
        List<String> tempers = new ArrayList<>();
        List<String> unbound = new ArrayList<>();
        List<Output> outputs = new ArrayList<>();
        List<FuseRun> runs = new ArrayList<>();
        boolean[] seen = new boolean[circuit.parts().size()];
        ArrayDeque<Visit> open = new ArrayDeque<>();
        seen[hilt.index()] = true;
        reach(circuit, hilt.out(), new Context(-1, List.of()), seen, open);
        while (!open.isEmpty()) {
            Visit visit = open.poll();
            Part part = visit.part();
            Context context = visit.context();
            if (part.kind() == MarkKind.RUNE) {
                String id = RuneIndex.id(part.value());
                RuneIndex.Kind kind = RuneIndex.kind(part.value());
                if (kind == null || kind == RuneIndex.Kind.GRADE) {
                    continue; // nothing, or a second hilt: neither passes the line on
                }
                if (!(kind == RuneIndex.Kind.OPERATOR && circuit.event(part))) {
                    context = context.unfused();
                }
                switch (kind) {
                    case FORM -> {
                        steps.add(new Step(context.ops(), id));
                        context = new Context(steps.size() - 1, List.of());
                    }
                    case MODIFIER -> {
                        if (context.owner() >= 0) {
                            steps.get(context.owner()).mods.add(id);
                        } else {
                            unbound.add(id);
                        }
                    }
                    case OPERATOR -> {
                        if (circuit.event(part)) {
                            // Not an operator on forms: a way out of the strike and into the circuit.
                            Event event = Event.of(id);
                            FuseRun run = null;
                            if (event == Event.TIMER) {
                                // A fuse straight after a fuse is the same fuse stacked.
                                run = context.fuses() != null ? context.fuses() : new FuseRun();
                                run.count++;
                            }
                            if (context.owner() >= 0) {
                                outputs.add(new Output(context.owner(), event, part.index()));
                                runs.add(run);
                            }
                            context = new Context(context.owner(), context.ops(), run);
                            break;
                        }
                        List<String> ops = new ArrayList<>(context.ops());
                        ops.add(id);
                        context = new Context(context.owner(), ops);
                    }
                    case ELEMENT -> {
                        if (context.owner() < 0) {
                            elements.add(id);
                        } else if (steps.get(context.owner()).element == null) {
                            steps.get(context.owner()).element = id;
                        } else {
                            unbound.add(id); // a second core on one form burns with nothing
                        }
                    }
                    case TEMPER -> tempers.add(id);
                    default -> {
                    }
                }
                reach(circuit, part.out(), context, seen, open);
                continue;
            }
            // A part between two fuses keeps them two fuses.
            context = context.unfused();
            if (passes(part, state, shut)) {
                reach(circuit, part.out(), context, seen, open);
            }
            if (part.kind() == MarkKind.JUNCTION && state.live(part.aux())) {
                reach(circuit, part.aux(), context, seen, open);
            }
        }
        List<String> program = new ArrayList<>();
        for (Step step : steps) {
            program.addAll(step.ops);
            if (step.element != null) {
                program.add(step.element);
            }
            program.addAll(step.mods);
            program.add(step.form);
        }
        List<Output> timed = new ArrayList<>(outputs.size());
        for (int i = 0; i < outputs.size(); i++) {
            Output output = outputs.get(i);
            FuseRun run = runs.get(i);
            timed.add(run == null ? output
                    : new Output(output.step(), output.event(), output.part(), Event.fuseTicks(run.count)));
        }
        return new Reading(RuneIndex.id(hilt.value()), elements, tempers, program, unbound, timed);
    }

    /**
     * Which parts are event runes: a trigger, fuse or wake from which no form can be reached whichever way
     * the contacts stand. Between two forms such a rune is the forge's operator; after the last form on its
     * way it has nothing to work on but the circuit, and passes charge for a moment when its form's strike
     * comes due.
     */
    static boolean[] eventRunes(Circuit circuit) {
        boolean[] events = new boolean[circuit.parts().size()];
        for (Part part : circuit.parts()) {
            if (part.kind() != MarkKind.RUNE || RuneIndex.kind(part.value()) != RuneIndex.Kind.OPERATOR
                    || Event.of(RuneIndex.id(part.value())) == null) {
                continue;
            }
            boolean[] seen = new boolean[circuit.parts().size()];
            ArrayDeque<Part> open = new ArrayDeque<>();
            seen[part.index()] = true;
            open.add(part);
            boolean form = false;
            while (!open.isEmpty() && !form) {
                Part at = open.poll();
                for (int net : new int[] {at.out(), at.kind() == MarkKind.JUNCTION ? at.aux() : -1}) {
                    for (Part next : circuit.fedBy(net)) {
                        if (seen[next.index()]) {
                            continue;
                        }
                        seen[next.index()] = true;
                        if (next.kind() == MarkKind.RUNE && RuneIndex.kind(next.value()) == RuneIndex.Kind.FORM) {
                            form = true;
                        } else if (next.kind() != MarkKind.SOURCE && next.kind() != MarkKind.EXHAUST) {
                            open.add(next);
                        }
                    }
                }
            }
            events[part.index()] = !form;
        }
        return events;
    }

    /**
     * For each form of a program, in order, the place of the press it fires on as the forge compiles it, or
     * -1 for a form that is the payload of another. As {@code ForgeChainCompiler.compile} groups them: a fork
     * holds a press open for two to four forms, and a trigger makes the form after the next a payload.
     */
    public static int[] topLevelSteps(List<String> program) {
        List<Integer> places = new ArrayList<>();
        List<Integer> group = new ArrayList<>();
        int steps = 0;
        int width = 1;
        boolean trigger = false;
        boolean carrier = false;
        for (String id : program) {
            RuneIndex.Kind kind = RuneIndex.kind(id);
            if (kind == RuneIndex.Kind.OPERATOR) {
                if ("fork".equals(id)) {
                    width = Math.min(4, Math.max(2, width + 1));
                } else if (Event.of(id) != null) {
                    trigger = true;
                }
            } else if (kind == RuneIndex.Kind.FORM) {
                group.add(places.size());
                places.add(-1);
                if (group.size() < width) {
                    continue;
                }
                if (carrier) {
                    carrier = false; // this group is the payload of the press before it
                } else {
                    for (int form : group) {
                        places.set(form, steps);
                    }
                    steps++;
                    if (trigger) {
                        carrier = true;
                        trigger = false;
                    }
                }
                group.clear();
                width = 1;
            }
        }
        for (int form : group) {
            places.set(form, steps);
        }
        int[] out = new int[places.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = places.get(i);
        }
        return out;
    }

    /** The modifiers on the line with no form behind them whichever way its contacts stand. */
    public static List<String> unboundAnyway(Circuit circuit) {
        return read(circuit, CircuitState.fresh(circuit), ~0).unbound();
    }

    /**
     * Which parts a hilt's charge could ever reach, with every contact shut and every clock run out: what is
     * not on the line does nothing whatever happens.
     */
    public static boolean[] onTheLine(Circuit circuit) {
        boolean[] seen = new boolean[circuit.parts().size()];
        ArrayDeque<Part> open = new ArrayDeque<>();
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.RUNE && RuneIndex.kind(part.value()) == RuneIndex.Kind.GRADE) {
                seen[part.index()] = true;
                open.add(part);
            }
        }
        while (!open.isEmpty()) {
            Part part = open.poll();
            if (part.kind() == MarkKind.SOURCE || part.kind() == MarkKind.EXHAUST
                    || part.kind() == MarkKind.RUNE && RuneIndex.kind(part.value()) == null) {
                continue;
            }
            for (int net : new int[] {part.out(), part.kind() == MarkKind.JUNCTION ? part.aux() : -1}) {
                for (Part next : circuit.fedBy(net)) {
                    if (!seen[next.index()]) {
                        seen[next.index()] = true;
                        open.add(next);
                    }
                }
            }
        }
        return seen;
    }

    private static void reach(Circuit circuit, int net, Context context, boolean[] seen, ArrayDeque<Visit> open) {
        for (Part next : circuit.fedBy(net)) {
            if (!seen[next.index()]) {
                seen[next.index()] = true;
                open.add(new Visit(next, context));
            }
        }
    }

    /** Whether charge goes on through a part that is not a rune. */
    private static boolean passes(Part part, CircuitState state, int shut) {
        return switch (part.kind()) {
            case CONTACT -> ((shut & part.trigger().bit()) != 0) != part.flag();
            case GAP -> state.live(part.aux());
            case JUNCTION -> true;
            case SOURCE, EXHAUST -> false;
            default -> state.live(part.out());
        };
    }

    /** The momentary triggers the engine is still holding closed. */
    private static int momentary(CircuitState state) {
        int bits = 0;
        for (Trigger trigger : Trigger.values()) {
            if (trigger.momentary() && trigger.ordinal() < state.moment.length && state.moment[trigger.ordinal()] > 0) {
                bits |= trigger.bit();
            }
        }
        return bits;
    }
}
