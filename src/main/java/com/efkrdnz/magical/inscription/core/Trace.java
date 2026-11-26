package com.efkrdnz.magical.inscription.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Reads a circuit backwards: from a line to everything that makes it live. */
final class Trace {
    private static final int LONGEST = 10;
    private static final int PATIENCE = 2000;
    static final int MOST_WAYS = 6;

    /** One way a slot can take to a caster: when, from which battery, how long it waits and how far it is held. */
    record SlotWay(Part battery, Expr when, int waits, int turns) {
    }

    private final Circuit circuit;
    private final boolean[] asking;
    private final boolean[] draining;
    private int patience = PATIENCE;

    Trace(Circuit circuit) {
        this.circuit = circuit;
        this.asking = new boolean[circuit.nets()];
        this.draining = new boolean[circuit.nets()];
    }

    /** When this net is live. */
    Expr live(int net) {
        patience = PATIENCE;
        Expr all = net(net);
        return all.size() > LONGEST ? Expr.UNKNOWN : all;
    }

    private Expr net(int net) {
        if (net < 0) {
            return Expr.NEVER;
        }
        if (asking[net] || patience-- <= 0) {
            return Expr.UNKNOWN;
        }
        asking[net] = true;
        Expr any = Expr.NEVER;
        for (Part part : circuit.parts()) {
            any = part.out() == net ? Expr.or(any, through(part)) : any;
            any = part.kind() == MarkKind.JUNCTION && part.aux() == net ? Expr.or(any, round(part)) : any;
        }
        asking[net] = false;
        return any;
    }

    private Expr through(Part part) {
        return switch (part.kind()) {
            case SOURCE -> Expr.ALWAYS;
            case CONTACT -> Expr.and(on(part), net(part.in()));
            case RESISTOR -> Expr.after(net(part.in()), part.value());
            case INDUCTOR -> Expr.linger(net(part.in()), part.value() * part.value());
            case CAPACITOR -> part.value() > 0 ? Expr.NEVER : Expr.linger(Expr.after(net(part.in()), 2), 2);
            case JUNCTION -> net(part.in());
            case GAP -> Expr.and(net(part.aux()), net(part.in()));
            case CASTER -> new Expr.Fired(part.first());
            case RUNE -> rune(part);
            default -> Expr.NEVER;
        };
    }

    /**
     * A forge rune: the hilt is a source, any other rune passes charge on, and an event rune passes it on
     * the strike that sets it off. A strike's moments are told as the holder's own triggers - a landing is
     * a strike, the end of a strike follows its swing - so the reading has words for them.
     */
    private Expr rune(Part part) {
        RuneIndex.Kind kind = RuneIndex.kind(part.value());
        if (kind == RuneIndex.Kind.GRADE) {
            return Expr.ALWAYS;
        }
        if (kind == null) {
            return Expr.NEVER;
        }
        return circuit.event(part) ? Expr.and(event(part), net(part.in())) : net(part.in());
    }

    /** When an event rune's strike comes due, as the holder's triggers. */
    static Expr event(Part rune) {
        RuneProgram.Event event = RuneProgram.Event.of(RuneIndex.id(rune.value()));
        if (event == null) {
            return Expr.NEVER;
        }
        return switch (event) {
            case IMPACT -> new Expr.On(Trigger.STRIKE, false);
            case TIMER -> Expr.after(new Expr.On(Trigger.SWING, false), 1);
            case EXPIRY -> new Expr.On(Trigger.SWING, false);
        };
    }

    private Expr round(Part junction) {
        return Expr.and(net(junction.in()), Expr.not(drains(junction.out())));
    }

    static Expr on(Part contact) {
        return new Expr.On(contact.trigger(), contact.flag());
    }

    private Expr drains(int net) {
        if (net < 0) {
            return Expr.NEVER;
        }
        if (draining[net]) {
            return Expr.NEVER;
        }
        if (patience-- <= 0) {
            return Expr.UNKNOWN;
        }
        draining[net] = true;
        Expr any = Expr.NEVER;
        for (Part part : circuit.fedBy(net)) {
            any = Expr.or(any, switch (part.kind()) {
                case EXHAUST -> Expr.ALWAYS;
                case CASTER, CAPACITOR -> part.value() == 0 ? Expr.UNKNOWN : Expr.NEVER;
                case CONTACT -> Expr.and(on(part), drains(part.out()));
                case RESISTOR, INDUCTOR -> drains(part.out());
                case GAP -> Expr.and(net(part.aux()), drains(part.out()));
                case JUNCTION -> Expr.or(drains(part.out()), drains(part.aux()));
                case RUNE -> circuit.event(part) ? Expr.and(event(part), drains(part.out())) : drains(part.out());
                default -> Expr.NEVER;
            });
        }
        draining[net] = false;
        return any;
    }

    /** Every way a slot can come to this caster, or null when there are too many to tell. */
    List<SlotWay> slotWays(Part caster) {
        patience = PATIENCE;
        List<SlotWay> ways = new ArrayList<>();
        boolean told = back(caster.in(), Expr.ALWAYS, 0, 0, new boolean[circuit.nets()], ways);
        return told ? ways : null;
    }

    private boolean back(int net, Expr when, int waits, int turns, boolean[] passed, List<SlotWay> ways) {
        if (net < 0 || passed[net] || when.equals(Expr.NEVER)) {
            return true;
        }
        if (patience-- <= 0 || ways.size() > MOST_WAYS) {
            return false;
        }
        passed[net] = true;
        boolean told = true;
        for (Part part : circuit.parts()) {
            if (part.out() == net) {
                told &= switch (part.kind()) {
                    case CAPACITOR -> arrive(part, when, waits, turns, ways);
                    case CONTACT -> back(part.in(), Expr.and(on(part), when), waits, turns, passed, ways);
                    case GAP -> back(part.in(), Expr.and(net(part.aux()), when), waits, turns, passed, ways);
                    case RESISTOR -> back(part.in(), when, waits + part.value(), turns, passed, ways);
                    case INDUCTOR -> back(part.in(), when, waits, Math.max(turns, part.value()), passed, ways);
                    case JUNCTION -> back(part.in(), when, waits, turns, passed, ways);
                    case RUNE -> circuit.event(part) ? back(part.in(), Expr.and(event(part), when), waits, turns, passed, ways)
                            : back(part.in(), when, waits, turns, passed, ways);
                    default -> true;
                };
            }
            if (part.kind() == MarkKind.JUNCTION && part.aux() == net) {
                told &= back(part.in(), Expr.and(new Expr.Turned(part.first()), when), waits, turns, passed, ways);
            }
        }
        passed[net] = false;
        return told;
    }

    private static boolean arrive(Part battery, Expr when, int waits, int turns, List<SlotWay> ways) {
        if (battery.holdsSlots()) {
            ways.add(new SlotWay(battery, when, waits, turns));
        }
        return ways.size() <= MOST_WAYS;
    }

    /** Every caster and exhaust a slot of this battery could come to, whatever is open or shut. */
    static Set<Part> reach(Circuit circuit, Part battery) {
        Set<Part> reached = new LinkedHashSet<>();
        boolean[] seen = new boolean[circuit.nets()];
        ArrayDeque<Integer> nets = new ArrayDeque<>();
        push(battery.out(), seen, nets);
        while (!nets.isEmpty()) {
            for (Part part : circuit.fedBy(nets.poll())) {
                switch (part.kind()) {
                    case CASTER, EXHAUST -> reached.add(part);
                    case CONTACT, GAP, RESISTOR, INDUCTOR, RUNE -> push(part.out(), seen, nets);
                    case JUNCTION -> {
                        push(part.out(), seen, nets);
                        push(part.aux(), seen, nets);
                    }
                    default -> {
                    }
                }
            }
        }
        return reached;
    }

    private static void push(int net, boolean[] seen, ArrayDeque<Integer> nets) {
        if (net >= 0 && !seen[net]) {
            seen[net] = true;
            nets.add(net);
        }
    }
}
