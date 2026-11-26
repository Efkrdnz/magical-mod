package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What a design does, in sentences. It is right or it is silent: a line that cannot be put in words says
 * that it runs on its own, and the test run says the rest.
 */
public final class Reading {
    private static final String KEY = "inscription.magical.reading.";
    private static final float HALF_SECOND = 0.5F;

    /** One sentence and the cell it is about. */
    public record Line(int cell, Phrase phrase) {
    }

    private Reading() {
    }

    public static List<Line> of(Circuit circuit) {
        List<Line> lines = new ArrayList<>();
        Trace trace = new Trace(circuit);
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.CASTER) {
                lines.addAll(part.value() == 0 ? cantrip(circuit, trace, part) : slots(circuit, trace, part));
            }
        }
        lines.addAll(words(circuit, trace));
        if (lines.isEmpty()) {
            lines.add(new Line(-1, Phrase.of(KEY + (circuit.design().isEmpty() ? "blank" : "nothing"))));
        }
        return lines;
    }

    private static List<Line> cantrip(Circuit circuit, Trace trace, Part caster) {
        Expr when = trace.live(caster.in());
        if (when.equals(Expr.NEVER)) {
            return List.of();
        }
        PlateKind plate = circuit.design().plate();
        Phrase does = cast(caster.spell());
        if (when.equals(Expr.UNKNOWN)) {
            return List.of(new Line(caster.first(), Phrase.of(KEY + "own", does)));
        }
        if (when.equals(Expr.ALWAYS)) {
            return List.of(new Line(caster.first(), Phrase.of(KEY + "cantrip_always", does)));
        }
        return List.of(new Line(caster.first(), Phrase.of(KEY + "cantrip", when.phrase(plate), does)));
    }

    private static List<Line> slots(Circuit circuit, Trace trace, Part caster) {
        List<Trace.SlotWay> ways = trace.slotWays(caster);
        if (ways == null) {
            return List.of(new Line(caster.first(), Phrase.of(KEY + "own", cast(caster.spell()))));
        }
        List<Line> lines = new ArrayList<>();
        for (Trace.SlotWay way : ways) {
            if (circuit.ended(way.battery().in()) && circuit.ended(caster.out()) && !way.when().equals(Expr.NEVER)) {
                lines.add(new Line(caster.first(), slot(circuit, caster, way)));
            }
        }
        return lines;
    }

    private static Phrase slot(Circuit circuit, Part caster, Trace.SlotWay way) {
        Part battery = way.battery();
        Phrase what = Phrase.of(KEY + (battery.slots() == 1 ? "one_slot" : "a_slot"), SlotLevels.numeral(battery.value()),
                battery.slots());
        Phrase does = battery.value() == caster.value() ? cast(caster.spell())
                : Phrase.of(KEY + (battery.value() > caster.value() ? "bursts" : "fizzles"), SlotLevels.numeral(caster.value()));
        Phrase end = Phrase.of(KEY + "end", does);
        if (way.turns() > 0) {
            end = Phrase.of(KEY + "held", does, held(way.turns()));
        }
        if (way.waits() > 0) {
            end = Phrase.of(KEY + "waits", Expr.seconds(way.waits()), end);
        }
        Expr when = way.when();
        if (when.equals(Expr.UNKNOWN) || when.size() > 10) {
            return Phrase.of(KEY + "slot_own", what, end);
        }
        return when.equals(Expr.ALWAYS) ? Phrase.of(KEY + "slot_always", what, end)
                : Phrase.of(KEY + "slot", when.phrase(circuit.design().plate()), what, end);
    }

    /** How many times as long an inductor of this many turns holds a spell. */
    public static float holds(int turns) {
        return 1.0F + turns * turns / 4.0F;
    }

    private static String held(int turns) {
        float times = holds(turns);
        return times == Math.round(times) ? Integer.toString(Math.round(times)) : Float.toString(times);
    }

    private static Phrase cast(Spell spell) {
        if (spell.isEmpty()) {
            return Phrase.of(KEY + "casts_nothing");
        }
        List<Object> names = new ArrayList<>();
        for (String id : spell.ids()) {
            names.add(Phrase.of(nameKey(spell.kind(), id)));
        }
        Phrase all = (Phrase) names.get(0);
        for (int i = 1; i < names.size(); i++) {
            all = Phrase.of(KEY + "list", all, names.get(i));
        }
        Phrase at = Phrase.of("inscription.magical.at." + Spell.key(spell.at()));
        if (spell.kind() == Spell.Kind.SKILL) {
            return Phrase.of(KEY + "casts_skill", all, at);
        }
        return Phrase.of(KEY + "casts", all, Phrase.of("inscription.magical.from." + Spell.key(spell.from())),
                at);
    }

    /** The lang key of what a spell holds. */
    public static String nameKey(Spell.Kind kind, String id) {
        int colon = id.indexOf(':');
        String space = colon < 0 ? "magical" : id.substring(0, colon);
        return (kind == Spell.Kind.SKILL ? "skill." : "verse.") + space + "." + id.substring(colon + 1);
    }

    // ------------------------------------------------------------------ words

    private static List<Line> words(Circuit circuit, Trace trace) {
        List<Line> lines = new ArrayList<>();
        for (Word word : Word.of(circuit.design())) {
            int net = circuit.netAt(word.cell());
            Expr when = trace.live(net);
            boolean carries = carriesSlots(circuit, net);
            if (when.equals(Expr.ALWAYS)) {
                lines.add(new Line(word.cell(), Phrase.of(KEY + "word_always", word.text())));
            } else if (when.equals(Expr.NEVER) && carries) {
                lines.add(new Line(word.cell(), Phrase.of(KEY + "word_slot", word.text())));
            } else if (!when.equals(Expr.NEVER) && !when.equals(Expr.UNKNOWN)) {
                lines.add(new Line(word.cell(), Phrase.of(KEY + "word", word.text(), when.phrase(circuit.design().plate()))));
            }
        }
        return lines;
    }

    private static boolean carriesSlots(Circuit circuit, int net) {
        for (Part part : circuit.fedBy(net)) {
            boolean takes = part.kind() == MarkKind.CASTER || part.kind() == MarkKind.EXHAUST;
            for (Part battery : circuit.parts()) {
                if (takes && battery.holdsSlots() && Trace.reach(circuit, battery).contains(part)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Seconds a resistor of this number waits. */
    public static float waits(int resistance) {
        return resistance * HALF_SECOND;
    }

    /** Letters side by side, read along the way they lie. */
    public record Word(int cell, String text) {
        static final int SHORTEST = 2;

        public static List<Word> of(Design design) {
            List<Word> words = new ArrayList<>();
            PlateKind plate = design.plate();
            for (int cell : design.cellsOf(MarkKind.LETTER)) {
                Facing way = design.at(cell).facing();
                if (joins(design, cell, way.opposite())) {
                    continue;
                }
                StringBuilder text = new StringBuilder();
                int at = cell;
                text.append((char) design.at(at).value());
                while (joins(design, at, way)) {
                    at = plate.beside(at, way);
                    text.append((char) design.at(at).value());
                }
                if (text.length() >= SHORTEST) {
                    words.add(new Word(cell, text.toString()));
                }
            }
            return words;
        }

        private static boolean joins(Design design, int cell, Facing way) {
            Mark beside = design.at(design.plate().beside(cell, way));
            return beside != null && beside.is(MarkKind.LETTER) && beside.facing() == design.at(cell).facing();
        }
    }
}
