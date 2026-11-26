package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DesignTextTest {
    private static Mark any(Random random) {
        MarkKind kind = MarkKind.values()[random.nextInt(MarkKind.values().length)];
        if (kind == MarkKind.LETTER) {
            return Mark.letter("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-".charAt(random.nextInt(37)))
                    .facing(Facing.of(random.nextInt(4)));
        }
        Spell spell = random.nextBoolean() ? Spell.skill("magical:wildfire").with(Spell.At.STRIKER)
                : Spell.verses("magical:needle", "magical:trident").with(Spell.From.FEET);
        return new Mark(kind, Facing.of(random.nextInt(4)), kind.least() + random.nextInt(kind.most() - kind.least() + 1),
                random.nextBoolean(), spell);
    }

    @Test
    void whatIsWrittenIsReadBack() {
        Random random = new Random(7);
        for (PlateKind plate : PlateKind.values()) {
            for (int i = 0; i < 40; i++) {
                Mark[] marks = new Mark[plate.cells()];
                for (int cell = 0; cell < marks.length; cell++) {
                    marks[cell] = random.nextInt(3) == 0 ? null : any(random);
                }
                Drawing drawing = new Drawing(Design.of(plate, marks), "Number " + i, random.nextInt(0x1000000));
                DesignText.Read read = DesignText.read(DesignText.write(drawing));
                assertTrue(read.ok());
                assertEquals(0, read.dropped());
                assertEquals(drawing, read.drawing());
            }
        }
    }

    @Test
    void aFullPlateIsNotTooLongToPaste() {
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        Spell longest = new Spell(Spell.Kind.VERSES, java.util.Collections.nCopies(Spell.MAX_VERSES, "magical:a_verse_with_a_long_name_x"),
                Spell.From.FEET, Spell.At.NEAREST);
        for (int cell = 0; cell < Design.MAX_CELLS; cell++) {
            marks[cell] = cell < 8 ? Mark.caster(5, longest, Facing.NORTH) : cell < Design.MAX_PARTS ? Mark.contact(Trigger.AIRBORNE, true, Facing.NORTH)
                    : Mark.letter('A').facing(Facing.SOUTH);
        }
        Drawing drawing = new Drawing(Design.of(plate, marks), "x".repeat(32), 0);
        assertTrue(DesignText.write(drawing).length() <= DesignText.MAX_CHARS, DesignText.write(drawing).length() + " characters");
    }

    @Test
    void aPasteThatIsNotADesignSaysWhy() {
        assertEquals(DesignText.Problem.EMPTY, DesignText.read("  ").problem());
        assertEquals(DesignText.Problem.EMPTY, DesignText.read(null).problem());
        assertEquals(DesignText.Problem.TOO_LONG, DesignText.read("x".repeat(DesignText.MAX_CHARS + 1)).problem());
        assertEquals(DesignText.Problem.NOT_JSON, DesignText.read("hello").problem());
        assertEquals(DesignText.Problem.NOT_JSON, DesignText.read("[1, 2]").problem());
        assertEquals(DesignText.Problem.NOT_A_DESIGN, DesignText.read("{\"magical_song\": 1}").problem());
        assertEquals(DesignText.Problem.NEWER_VERSION, DesignText.read("{\"magical_inscription\": 2}").problem());
        assertEquals(DesignText.Problem.BAD_PLATE, DesignText.read("{\"magical_inscription\": 1, \"plate\": \"spoon\"}").problem());
        assertEquals(DesignText.Problem.NOT_JSON, DesignText.read("[".repeat(20_000)).problem());
    }

    @Test
    void aForgedOneIsRepairedAndCounted() {
        DesignText.Read read = DesignText.read("""
                {"magical_inscription": 1, "plate": "charm", "light": "nonsense", "name": 4,
                 "rows": ["?   r                         o", 7, ["c"], "    *"],
                 "parts": [{"at": [4, 0], "value": 99999999999999}, {"at": [4, 3], "value": 9, "facing": "up", "spell": {"verses": [1, "", "magical:needle"], "at": "moon"}},
                           {"at": [400, 4]}, {"at": "here"}, 3, {"at": [0, 1], "value": 1}]}
                """);
        assertTrue(read.ok());
        assertTrue(read.dropped() >= 6);
        Design design = read.drawing().design();
        assertEquals(Drawing.LIGHT, read.drawing().light());
        assertTrue(design.at(4, 0).value() >= 1 && design.at(4, 0).value() <= 9);
        assertEquals(5, design.at(4, 3).value());
        assertEquals(List.of("magical:needle"), design.at(4, 3).spell().ids());
        assertEquals(Spell.At.LOOK, design.at(4, 3).spell().at());
        assertEquals(2, design.cut());
    }

    @Test
    void namesAreOneCleanLine() {
        assertEquals("Last Door", Drawing.cleanName("  Last\n Door§ "));
        assertEquals(Drawing.MAX_NAME, Drawing.cleanName("y".repeat(99)).length());
        assertEquals("", Drawing.cleanName(null));
    }

    @Test
    void handWrittenConduitsJoinEverything() {
        Design design = Rig.draw(Rig.rows("=r=", "= =", "==="));
        assertTrue(design.joined(design.plate().cell(0, 0), Facing.SOUTH));
        assertTrue(design.joined(design.plate().cell(0, 0), Facing.EAST));
        assertFalse(design.joined(design.plate().cell(1, 0), Facing.SOUTH));
    }
}
