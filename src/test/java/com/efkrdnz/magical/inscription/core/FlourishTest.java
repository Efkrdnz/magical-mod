package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlourishTest {
    private static int row(PlateKind plate, int cell) {
        return cell / plate.width();
    }

    @Test
    void itRunsAlongTheEdgeItIsGiven() {
        Design design = Design.empty(PlateKind.BLADE);
        for (Flourish.Edge edge : Flourish.Edge.values()) {
            int[] rows = Flourish.edgeRow(PlateKind.BLADE, edge);
            Flourish.Laid laid = new Flourish("KEEP THE STORM", edge).lay(design);
            assertFalse(laid.lines().isEmpty());
            assertEquals(0, laid.left());
            for (Flourish.Line line : laid.lines()) {
                int column = line.cell() % PlateKind.BLADE.width();
                assertEquals(rows[column], row(PlateKind.BLADE, line.cell()), "a letter off the " + edge.key() + " edge");
            }
        }
    }

    @Test
    void itNeverWritesOverWhatIsCut() {
        Design design = Preset.BANKED_EDGE.drawing().design();
        Flourish.Laid laid = new Flourish("WRITTEN ALL ALONG THE EDGE", Flourish.Edge.BOTTOM).lay(design);
        for (Flourish.Line line : laid.lines()) {
            assertNull(design.at(line.cell()), "a letter over a mark in cell " + line.cell());
        }
    }

    @Test
    void whatHasNoRoomIsCounted() {
        Flourish.Laid laid = new Flourish("THIS IS FAR TOO LONG FOR A CHARM", Flourish.Edge.TOP).lay(Design.empty(PlateKind.CHARM));
        assertTrue(laid.left() > 0);
        assertTrue(new Flourish("", Flourish.Edge.TOP).lay(Design.empty(PlateKind.BLADE)).lines().isEmpty());
    }

    @Test
    void itIsWrittenIntoTheShareTextAndReadBack() {
        Drawing drawing = Preset.BANKED_EDGE.drawing();
        assertEquals("KEEP THE STORM", drawing.flourish().text());
        Drawing back = DesignText.read(DesignText.write(drawing)).drawing();
        assertEquals(drawing.flourish(), back.flourish());
        Drawing bottom = drawing.written(drawing.flourish().edge(Flourish.Edge.BOTTOM));
        assertEquals(Flourish.Edge.BOTTOM, DesignText.read(DesignText.write(bottom)).drawing().flourish().edge());
    }

    @Test
    void itConductsNothing() {
        Drawing drawing = Preset.BANKED_EDGE.drawing();
        assertEquals(Circuit.compile(drawing.design()).parts().size(),
                Circuit.compile(drawing.written(Flourish.NONE).design()).parts().size());
    }
}
