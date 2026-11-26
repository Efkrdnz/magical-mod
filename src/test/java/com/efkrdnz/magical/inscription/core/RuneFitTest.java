package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A shared design laid on a forged weapon: never a rune the weapon was not forged with, never one lost. */
class RuneFitTest {
    private static final PlateKind BLADE = PlateKind.BLADE;
    private static final Map<String, Integer> FORGED = Map.of("high", 1, "fire", 1, "slash", 1, "reach", 2);

    private static Mark rune(String id) {
        return RuneIndex.mark(id, Facing.EAST);
    }

    private static Design line(Mark... marks) {
        Mark[] cells = new Mark[BLADE.cells()];
        for (int x = 0; x < marks.length; x++) {
            cells[BLADE.cell(x, 2)] = marks[x];
        }
        return Design.of(BLADE, cells);
    }

    private static Map<String, Integer> runes(Design design) {
        Map<String, Integer> counts = new HashMap<>();
        for (int cell : design.cellsOf(MarkKind.RUNE)) {
            counts.merge(RuneIndex.id(design.at(cell).value()), 1, Integer::sum);
        }
        return counts;
    }

    @Test
    void aDesignOfExactlyItsRunesIsLaidAsItIs() {
        Design incoming = line(rune("high"), rune("fire"), rune("slash"), rune("reach"), rune("reach"), Mark.of(MarkKind.END, Facing.EAST, 0));
        RuneFit fit = RuneFit.of(incoming, FORGED, null);
        assertFalse(fit.changed());
        assertEquals(incoming, fit.design());
    }

    @Test
    void aRuneTheWeaponWasNotForgedWithIsLeftOut() {
        Design incoming = line(rune("high"), rune("frost"), rune("slash"), rune("pierce"), Mark.of(MarkKind.END, Facing.EAST, 0));
        RuneFit fit = RuneFit.of(incoming, FORGED, null);
        assertEquals(List.of("frost", "pierce"), fit.leftOut());
        assertEquals(FORGED, runes(fit.design()), "and the weapon still has every rune it was forged with");
        assertTrue(fit.laidAside().containsAll(List.of("fire", "reach", "reach")), fit.laidAside().toString());
        assertTrue(fit.lost().isEmpty());
    }

    @Test
    void aRuneTheDesignDoesNotPlaceIsLaidWhereTheWeaponHadIt() {
        Design current = RuneLayout.lay(BLADE, "high", Optional.of("fire"), Optional.empty(), List.of("reach", "reach", "slash"));
        Design incoming = Design.empty(BLADE).put(BLADE.cell(0, 0), Mark.of(MarkKind.SOURCE, Facing.EAST, 0));
        RuneFit fit = RuneFit.of(incoming, FORGED, current);
        assertEquals(FORGED, runes(fit.design()));
        for (int cell : current.cellsOf(MarkKind.RUNE)) {
            assertEquals(current.at(cell), fit.design().at(cell), "each in its old cell, cell " + cell);
        }
        assertEquals(Mark.of(MarkKind.SOURCE, Facing.EAST, 0), fit.design().at(0, 0), "and the design's own marks kept");
    }

    @Test
    void anItemThatWasNeverForgedTakesNoRunes() {
        Design incoming = line(rune("high"), rune("fire"), rune("slash"), Mark.of(MarkKind.END, Facing.EAST, 0));
        RuneFit fit = RuneFit.of(incoming, Map.of(), null);
        assertTrue(fit.design().cellsOf(MarkKind.RUNE).isEmpty());
        assertEquals(List.of("high", "fire", "slash"), fit.leftOut());
    }

    @Test
    void aFullPlateSaysWhatItHadNoRoomFor() {
        Mark[] cells = new Mark[PlateKind.CHARM.cells()];
        for (int cell = 0; cell < cells.length; cell++) {
            cells[cell] = Mark.conduit(15);
        }
        Design full = Design.of(PlateKind.CHARM, cells);
        RuneFit fit = RuneFit.of(full, Map.of("high", 1, "fire", 1), null);
        assertEquals(List.of("high", "fire"), fit.lost());
    }

    @Test
    void aCasterBehindARuneLineIsNotSaidToBeStarved() {
        Design design = line(rune("high"), rune("fire"), rune("slash"), Mark.contact(Trigger.SNEAK, false, Facing.EAST),
                Mark.caster(0, Spell.verses("magical:needle"), Facing.EAST), Mark.of(MarkKind.END, Facing.EAST, 0));
        List<Review.Problem> problems = Review.of(Circuit.compile(design), MaterialRow.NETHERITE, Review.Book.OPEN);
        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void aCasterBehindAnEventRuneIsNotSaidToBeStarvedEither() {
        Design design = line(rune("high"), rune("fire"), rune("slash"), rune("trigger"),
                Mark.caster(0, Spell.verses("magical:needle"), Facing.EAST), Mark.of(MarkKind.END, Facing.EAST, 0));
        List<Review.Problem> problems = Review.of(Circuit.compile(design), MaterialRow.NETHERITE, Review.Book.OPEN);
        assertTrue(problems.isEmpty(), problems.toString());
    }
}
