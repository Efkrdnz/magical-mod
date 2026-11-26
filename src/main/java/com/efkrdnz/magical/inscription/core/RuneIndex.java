package com.efkrdnz.magical.inscription.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every forge rune a plate can carry, numbered: a {@link MarkKind#RUNE} mark's value is its place here.
 * The grades, the elements (the drawn ones and the compounds the forge fuses from a pair), the forms, the
 * tempers, the modifiers and the operators, as the Runeforge names them.
 *
 * <p>Append only. A plate saved with a number keeps meaning the same rune, so a rune is never removed,
 * reordered or inserted here; a new one goes at the end. Share text names a rune by its id, never its
 * number. {@code RuneIndexTest} holds this list to the forge's own glyph library and element table.
 */
public final class RuneIndex {
    /** What a rune is, which is what it does on a plate. */
    public enum Kind {
        /** The hilt: the source a rune line starts from. */
        GRADE,
        ELEMENT,
        TEMPER,
        FORM,
        MODIFIER,
        OPERATOR
    }

    private static final List<String> IDS = List.of(
            // grades
            "crude", "fine", "high", "master", "mythic", "divine",
            // elements, drawn
            "fire", "frost", "storm", "void", "radiant", "venom", "terra", "gale", "dark", "blood",
            // elements, fused
            "black_flame", "explosion", "rime_gale", "plasma", "magma", "hailstorm", "eclipse", "blight",
            "verdigris", "corruption", "martyr", "clot",
            // forms
            "slash", "cleave", "thrust", "spin", "slam", "wave", "rising", "flurry", "lunge", "reap", "hook", "plunge",
            // tempers
            "keen", "heavy", "swift", "rush", "heft", "coil", "split",
            // modifiers
            "pierce", "reach", "haste", "echo", "seeking", "leech", "binding", "brand", "shatter", "guard", "chorus",
            "tithe", "carry",
            // operators
            "fork", "trigger", "fuse", "wake");

    private static final int GRADES = 6;
    private static final int ELEMENTS = GRADES + 22;
    private static final int FORMS = ELEMENTS + 12;
    private static final int TEMPERS = FORMS + 7;
    private static final int MODIFIERS = TEMPERS + 13;

    private static final Map<String, Integer> BY_ID = new HashMap<>();

    static {
        for (int i = 0; i < IDS.size(); i++) {
            BY_ID.put(IDS.get(i), i);
        }
        if (IDS.size() != MarkKind.RUNE.most() + 1) {
            // Every value a rune mark can hold must name a rune, and every rune must have a value.
            throw new IllegalStateException("RuneIndex holds " + IDS.size() + " runes and a rune mark "
                    + (MarkKind.RUNE.most() + 1) + " values: raise MarkKind.RUNE's most with the list");
        }
    }

    private RuneIndex() {
    }

    public static int size() {
        return IDS.size();
    }

    /** The rune's number, or -1 for an id that is not a rune. */
    public static int of(String id) {
        Integer index = BY_ID.get(id);
        return index == null ? -1 : index;
    }

    /** The rune's id, or null for a number that is no rune. */
    public static String id(int index) {
        return index >= 0 && index < IDS.size() ? IDS.get(index) : null;
    }

    /** What the rune is, or null for a number that is no rune. */
    public static Kind kind(int index) {
        if (index < 0 || index >= IDS.size()) {
            return null;
        }
        if (index < GRADES) {
            return Kind.GRADE;
        }
        if (index < ELEMENTS) {
            return Kind.ELEMENT;
        }
        if (index < FORMS) {
            return Kind.FORM;
        }
        if (index < TEMPERS) {
            return Kind.TEMPER;
        }
        return index < MODIFIERS ? Kind.MODIFIER : Kind.OPERATOR;
    }

    public static Kind kind(String id) {
        return kind(of(id));
    }

    /** Whether this mark is the hilt of a rune line. */
    public static boolean isHilt(Mark mark) {
        return mark != null && mark.is(MarkKind.RUNE) && kind(mark.value()) == Kind.GRADE;
    }

    /** A rune mark of this id facing that way, or null for an id that is not a rune. */
    public static Mark mark(String id, Facing facing) {
        int index = of(id);
        return index < 0 ? null : Mark.of(MarkKind.RUNE, facing, index);
    }
}
