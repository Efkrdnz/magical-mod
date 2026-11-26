package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class DesignTest {
    private static final PlateKind PLATE = PlateKind.SLAB;

    private static int cell(int x, int y) {
        return PLATE.cell(x, y);
    }

    @Test
    void aLineJoinsAlongTheWayItWasDrawn() {
        Design design = Design.empty(PLATE)
                .run(List.of(cell(0, 0), cell(1, 0), cell(2, 0)))
                .run(List.of(cell(0, 1), cell(1, 1), cell(2, 1)));
        assertEquals(Facing.EAST.bit() | Facing.WEST.bit(), design.at(1, 0).value());
        assertEquals(Facing.EAST.bit(), design.at(0, 0).value());
        assertFalse(design.joined(cell(1, 0), Facing.SOUTH), "two lines lie side by side");
    }

    @Test
    void aClickJoinsEverythingRoundIt() {
        Design design = Design.empty(PLATE)
                .run(List.of(cell(0, 0), cell(1, 0), cell(2, 0)))
                .join(cell(1, 1));
        assertTrue(design.joined(cell(1, 0), Facing.SOUTH));
        assertEquals(Facing.NORTH.bit(), design.at(1, 1).value());
    }

    @Test
    void aPartIsReachedForByTheConduitsRoundIt() {
        Design design = Design.empty(PLATE)
                .run(List.of(cell(0, 0), cell(1, 0)))
                .put(cell(2, 0), Mark.of(MarkKind.RESISTOR, Facing.EAST, 1));
        assertTrue(design.joined(cell(1, 0), Facing.EAST));
        Design side = Design.empty(PLATE)
                .run(List.of(cell(2, 1), cell(2, 2)))
                .put(cell(2, 0), Mark.of(MarkKind.RESISTOR, Facing.EAST, 1));
        assertFalse(side.joined(cell(2, 1), Facing.NORTH), "a resistor has no side");
    }

    @Test
    void scrapingCutsTheArmsThatReachedForIt() {
        Design design = Design.empty(PLATE).run(List.of(cell(0, 0), cell(1, 0), cell(2, 0))).scrape(cell(2, 0));
        assertNull(design.at(2, 0));
        assertEquals(Facing.WEST.bit(), design.at(1, 0).value());
    }

    @Test
    void aLineGoesThroughAPartWithoutTouchingIt() {
        Design design = Design.empty(PLATE).put(cell(1, 0), Mark.of(MarkKind.RESISTOR, Facing.EAST, 4))
                .run(List.of(cell(0, 0), cell(1, 0), cell(2, 0)));
        assertEquals(MarkKind.RESISTOR, design.at(1, 0).kind());
        assertTrue(design.joined(cell(0, 0), Facing.EAST));
        assertTrue(design.joined(cell(2, 0), Facing.WEST));
    }

    @Test
    void everyEditIsANewDesign() {
        Design before = Design.empty(PLATE);
        before.put(0, Mark.letter('A'));
        assertTrue(before.isEmpty());
    }

    @Test
    void nothingIsCutOffThePlate() {
        for (PlateKind plate : PlateKind.values()) {
            Design design = Design.empty(plate);
            int cells = 0;
            for (int cell = -3; cell < plate.cells() + 3; cell++) {
                design = design.put(cell, Mark.of(MarkKind.END, Facing.EAST, 0));
            }
            for (int cell = 0; cell < plate.cells(); cell++) {
                boolean on = plate.has(plate.x(cell), plate.y(cell));
                assertEquals(on, design.at(cell) != null, plate + " " + cell);
                cells += on ? 1 : 0;
            }
            assertTrue(cells >= 50, plate + " is worth cutting");
            Mark[] loose = new Mark[plate.cells()];
            java.util.Arrays.fill(loose, Mark.letter('X'));
            assertEquals(cells, Design.of(plate, loose).cut());
        }
    }

    @Test
    void marksAreRepaired() {
        assertEquals(9, Mark.of(MarkKind.RESISTOR, Facing.EAST, 4000).value());
        assertEquals(1, Mark.of(MarkKind.RESISTOR, null, -4).value());
        assertEquals('-', Mark.letter('é').value());
        assertEquals('B', Mark.letter('b').value());
        assertEquals(Spell.NONE, Mark.of(MarkKind.CASTER, Facing.EAST, 1).spell());
        assertNull(new Mark(MarkKind.END, Facing.EAST, 0, true, Spell.skill("magical:wildfire")).spell());
    }

    @Test
    void everyPartHasAWayInOrOutWhicheverWayItFaces() {
        for (MarkKind kind : MarkKind.values()) {
            for (Facing facing : Facing.values()) {
                Mark mark = Mark.of(kind, facing, kind == MarkKind.CONDUIT ? 15 : kind.least());
                int ports = 0;
                for (Facing way : Facing.values()) {
                    ports += mark.role(way) == PortRole.NONE ? 0 : 1;
                }
                assertTrue(ports >= 1, kind + " " + facing);
            }
        }
    }

    @Test
    void theWheelGoesRoundAndEveryValueIsReached() {
        for (MarkKind kind : MarkKind.values()) {
            if (kind == MarkKind.CONDUIT || kind == MarkKind.LETTER || kind == MarkKind.RUNE) {
                continue; // a rune's value is which rune it is: the wheel leaves it alone
            }
            Mark mark = Mark.of(kind, Facing.EAST, kind.least());
            Mark turned = mark;
            for (int i = 0; i <= kind.most() - kind.least(); i++) {
                turned = turned.wheel(1);
            }
            assertEquals(mark, turned, kind.key());
            assertEquals(kind.most(), mark.wheel(-1).value(), kind.key());
        }
    }
}
