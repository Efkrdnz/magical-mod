package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewTest {
    private static List<String> found(Design design) {
        return found(design, MaterialRow.NETHERITE, Review.Book.OPEN);
    }

    private static List<String> found(Design design, MaterialRow material, Review.Book book) {
        return Review.of(Circuit.compile(design), material, book).stream()
                .map(problem -> (problem.refused() ? "!" : "") + problem.phrase().key().substring(problem.phrase().key().lastIndexOf('.') + 1))
                .toList();
    }

    private static void finds(String key, String[] rows, Object... parts) {
        List<String> found = found(Rig.draw(rows, parts));
        assertTrue(found.contains(key), key + " is not among " + found);
    }

    private static Rig.Turn casts(int level) {
        return mark -> mark.value(level).spell(Spell.verses("magical:needle"));
    }

    @Test
    void aGoodOneHasNothingWrongWithIt() {
        assertEquals(List.of(), found(Rig.draw(Rig.rows("o=c=/=*=o"), 2, 0, Rig.value(1), 4, 0, Rig.on(Trigger.SWITCH), 6, 0, casts(1))));
    }

    @Test
    void eachWarning() {
        finds("no_way", Rig.rows("o=c=o"), 2, 0, Rig.value(1));
        finds("not_closed_in", Rig.rows(" =c=*=o"), 2, 0, Rig.value(1), 4, 0, casts(1));
        finds("not_closed_out", Rig.rows("o=c=*= "), 2, 0, Rig.value(1), 4, 0, casts(1));
        finds("slot_too_high", Rig.rows("o=c=*=o"), 2, 0, Rig.value(3), 4, 0, casts(1));
        finds("slot_too_low", Rig.rows("o=c=*=o"), 2, 0, Rig.value(1), 4, 0, casts(3));
        finds("slot_in_exhaust", Rig.rows("o=c=<"), 2, 0, Rig.value(1));
        finds("no_control", Rig.rows("o=c=|=*=o"), 2, 0, Rig.value(1), 6, 0, casts(1));
        finds("no_spell", Rig.rows(">=*=o"));
        finds("no_cantrip", Rig.rows("==*=o"), 2, 0, casts(0));
        finds("no_battery", Rig.rows(">=*=o"), 2, 0, casts(2));
        finds("lone_link", Rig.rows(">=@"));
        finds("no_such_contact", Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.SWING));
        finds("goes_nowhere", Rig.rows(">==="));
        finds("backwards", Rig.rows("==r=┬=<", "    │  ", "    ^  ".replace('^', '>')), 2, 0, Rig.value(1), 4, 2, Rig.facing(Facing.NORTH));
        finds("skill_in_loose", Rig.rows(">=*=o"), 2, 0, (Rig.Turn) mark -> mark.spell(Spell.skill("magical:wildfire")));
    }

    @Test
    void whatTheMaterialCannotCarryIsRefused() {
        Design design = Rig.draw(Rig.rows("o=cccc=*=o"), 2, 0, Rig.value(2), 3, 0, Rig.value(2), 4, 0, Rig.value(2), 5, 0, Rig.value(2), 7, 0, casts(2));
        assertEquals(List.of(), found(design, MaterialRow.IRON, Review.Book.OPEN));
        assertTrue(found(design, MaterialRow.PLAIN, Review.Book.OPEN).containsAll(List.of("!level_too_high", "!too_many_slots")));
        Design two = Rig.draw(Rig.rows(">=*=o", "", ">=*=o"), 2, 0, casts(0), 2, 2, casts(0));
        assertTrue(found(two, MaterialRow.PLAIN, Review.Book.OPEN).contains("!too_many_casters"));
        assertFalse(found(two, MaterialRow.IRON, Review.Book.OPEN).contains("!too_many_casters"));
        assertFalse(found(design, null, Review.Book.OPEN).contains("!level_too_high"), "a draft is of nothing");
    }

    @Test
    void theCapsAreRefused() {
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = Mark.of(MarkKind.RESISTOR, Facing.EAST, 1);
        }
        assertTrue(found(Design.of(plate, marks)).containsAll(List.of("!too_much", "!too_many_parts", "!too_many_lines")));
    }

    @Test
    void whatTheEngraverDoesNotHaveIsRefused() {
        Design design = Rig.draw(Rig.rows(">=*=o"), 2, 0, casts(0));
        assertEquals(List.of("!no_copy"), found(design, MaterialRow.IRON, (spell, level, plate) -> "inscription.magical.review.no_copy"));
        Design none = Rig.draw(Rig.rows(">=*=o"));
        assertEquals(List.of("no_spell"), found(none, MaterialRow.IRON, (spell, level, plate) -> "x.no_copy"), "nothing is not asked about");
    }
}
