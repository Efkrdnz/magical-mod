package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What is wrong with a design. Most of it is only said: being wrong on purpose is how traps are made.
 * What is refused is what the item cannot carry and what the engraver does not have.
 */
public final class Review {
    private static final String KEY = "inscription.magical.review.";

    public record Problem(int cell, boolean refused, Phrase phrase) {
    }

    /** What the engraver can put in a caster. */
    public interface Book {
        /** Why this spell cannot be cut, as a lang key, or null when it can. */
        String refusal(Spell spell, int level, PlateKind plate);

        /** Anything at all: what a draft is reviewed with. */
        Book OPEN = (spell, level, plate) -> null;
    }

    private Review() {
    }

    /** @param material what the item can carry, or null for a draft */
    public static List<Problem> of(Circuit circuit, MaterialRow material, Book book) {
        List<Problem> problems = refusals(circuit, material, book);
        warnings(circuit, problems);
        return problems;
    }

    /** Only what is refused: all a server has to know. */
    public static List<Problem> refusals(Circuit circuit, MaterialRow material, Book book) {
        List<Problem> problems = new ArrayList<>();
        caps(circuit, problems);
        if (material != null) {
            material(circuit, material, problems);
        }
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.CASTER && !part.spell().isEmpty()) {
                String refusal = book.refusal(part.spell(), part.value(), circuit.design().plate());
                if (refusal != null) {
                    problems.add(new Problem(part.first(), true, Phrase.of(refusal, SlotLevels.numeral(part.value()))));
                }
            }
        }
        return problems;
    }

    public static boolean refuses(List<Problem> problems) {
        return problems.stream().anyMatch(Problem::refused);
    }

    private static void caps(Circuit circuit, List<Problem> problems) {
        Design design = circuit.design();
        if (design.cut() > Design.MAX_CELLS) {
            problems.add(refuse(-1, "too_much", design.cut(), Design.MAX_CELLS));
        }
        if (design.parts() > Design.MAX_PARTS) {
            problems.add(refuse(-1, "too_many_parts", design.parts(), Design.MAX_PARTS));
        }
        if (circuit.nets() > Design.MAX_NETS) {
            problems.add(refuse(-1, "too_many_lines", circuit.nets(), Design.MAX_NETS));
        }
    }

    /** Whether a design is within the caps every plate has. */
    public static boolean withinCaps(Circuit circuit) {
        return circuit.design().cut() <= Design.MAX_CELLS && circuit.design().parts() <= Design.MAX_PARTS
                && circuit.nets() <= Design.MAX_NETS;
    }

    private static void material(Circuit circuit, MaterialRow material, List<Problem> problems) {
        int casters = 0;
        for (Part part : circuit.parts()) {
            boolean levelled = part.holdsSlots() || part.kind() == MarkKind.CASTER;
            if (levelled && part.value() > material.level()) {
                problems.add(refuse(part.first(), "level_too_high", SlotLevels.numeral(part.value()),
                        SlotLevels.numeral(material.level())));
            }
            casters += part.kind() == MarkKind.CASTER ? 1 : 0;
        }
        if (circuit.slots(0) > material.slots()) {
            problems.add(refuse(-1, "too_many_slots", circuit.slots(0), material.slots()));
        }
        if (casters > material.casters()) {
            problems.add(refuse(-1, "too_many_casters", casters, material.casters()));
        }
    }

    private static void warnings(Circuit circuit, List<Problem> problems) {
        Trace trace = new Trace(circuit);
        boolean[] reached = new boolean[circuit.parts().size()];
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                battery(circuit, part, reached, problems);
            }
        }
        for (Part part : circuit.parts()) {
            switch (part.kind()) {
                case CASTER -> caster(circuit, trace, part, reached, problems);
                case GAP -> gap(circuit, trace, part, problems);
                case CONTACT -> {
                    if (!part.trigger().worksOn(circuit.design().plate().carry())) {
                        problems.add(warn(part.first(), "no_such_contact", Phrase.of("inscription.magical.trigger." + part.trigger().key())));
                    }
                }
                default -> {
                }
            }
            if (part.in() >= 0 && part.out() >= 0 && !driven(circuit, part.in()) && driven(circuit, part.out(), part)
                    && !circuit.ended(part.in())) {
                problems.add(warn(part.first(), "backwards", Phrase.of("inscription.magical.mark." + part.kind().key())));
            }
        }
        links(circuit.design(), problems);
        deadEnds(circuit, problems);
    }

    private static void battery(Circuit circuit, Part battery, boolean[] reached, List<Problem> problems) {
        boolean caster = false;
        String level = SlotLevels.numeral(battery.value());
        for (Part part : Trace.reach(circuit, battery)) {
            reached[part.index()] = true;
            caster |= part.kind() == MarkKind.CASTER;
            if (part.kind() == MarkKind.EXHAUST) {
                problems.add(warn(part.first(), "slot_in_exhaust", level));
            } else if (part.value() < battery.value()) {
                problems.add(warn(part.first(), "slot_too_high", level, SlotLevels.numeral(part.value())));
            } else if (part.value() > battery.value()) {
                problems.add(warn(part.first(), "slot_too_low", level, SlotLevels.numeral(part.value())));
            }
        }
        if (!caster) {
            problems.add(warn(battery.first(), "no_way", level));
        }
        if (!circuit.ended(battery.in())) {
            problems.add(warn(battery.first(), "not_closed_in", level));
        }
    }

    private static void caster(Circuit circuit, Trace trace, Part caster, boolean[] reached, List<Problem> problems) {
        if (caster.spell().isEmpty()) {
            problems.add(warn(caster.first(), "no_spell"));
        }
        if (caster.value() == 0 && trace.live(caster.in()).equals(Expr.NEVER)) {
            problems.add(warn(caster.first(), "no_cantrip"));
        }
        if (caster.value() > 0 && !reached[caster.index()]) {
            problems.add(warn(caster.first(), "no_battery"));
        }
        if (caster.value() > 0 && !circuit.ended(caster.out())) {
            problems.add(warn(caster.first(), "not_closed_out"));
        }
        if (caster.spell().kind() == Spell.Kind.SKILL && circuit.design().plate().loose()) {
            problems.add(warn(caster.first(), "skill_in_loose"));
        }
    }

    private static void gap(Circuit circuit, Trace trace, Part gap, List<Problem> problems) {
        if (trace.live(gap.aux()).equals(Expr.NEVER)) {
            problems.add(warn(gap.first(), "no_control"));
        }
    }

    private static boolean driven(Circuit circuit, int net) {
        return driven(circuit, net, null);
    }

    private static boolean driven(Circuit circuit, int net, Part butFor) {
        for (Part part : circuit.parts()) {
            boolean out = part.out() == net || part.kind() == MarkKind.JUNCTION && part.aux() == net;
            if (part != butFor && out) {
                return true;
            }
        }
        return false;
    }

    private static void links(Design design, List<Problem> problems) {
        List<Integer> links = design.cellsOf(MarkKind.LINK);
        for (int cell : links) {
            long same = links.stream().filter(other -> design.at(other).value() == design.at(cell).value()).count();
            if (same == 1) {
                problems.add(warn(cell, "lone_link", design.at(cell).value()));
            }
        }
    }

    /** A part whose out touches metal that comes to nothing: not a part, not an End, not a word. */
    private static void deadEnds(Circuit circuit, List<Problem> problems) {
        boolean[] useful = new boolean[circuit.nets()];
        for (Part part : circuit.parts()) {
            if (part.in() >= 0) {
                useful[part.in()] = true;
            }
            if (part.kind() == MarkKind.GAP && part.aux() >= 0) {
                useful[part.aux()] = true;
            }
        }
        for (int cell : circuit.design().cellsOf(MarkKind.LETTER)) {
            useful[circuit.netAt(cell)] = true;
        }
        for (Part part : circuit.parts()) {
            for (int net : new int[] {part.out(), part.kind() == MarkKind.JUNCTION ? part.aux() : -1}) {
                if (net >= 0 && !useful[net] && !circuit.ended(net)) {
                    useful[net] = true;
                    problems.add(warn(part.last(), "goes_nowhere", Phrase.of("inscription.magical.mark." + part.kind().key())));
                }
            }
        }
    }

    private static Problem warn(int cell, String key, Object... args) {
        return new Problem(cell, false, Phrase.of(KEY + key, args));
    }

    private static Problem refuse(int cell, String key, Object... args) {
        return new Problem(cell, true, Phrase.of(KEY + key, args));
    }
}
