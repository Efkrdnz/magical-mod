package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EditsTest {
    private static Drawing marked(int cell) {
        Design design = Design.empty(PlateKind.SLAB).put(PlateKind.SLAB.cell(7, 7) + cell, Mark.of(MarkKind.END, Facing.EAST, 0));
        return Drawing.blank(PlateKind.SLAB).with(design);
    }

    @Test
    void backAndForthAgain() {
        Edits edits = Edits.of(Drawing.blank(PlateKind.SLAB)).then(marked(0)).then(marked(1));
        assertEquals(marked(0), edits.undo().now());
        assertEquals(marked(1), edits.undo().redo().now());
        assertEquals(Drawing.blank(PlateKind.SLAB), edits.undo().undo().now());
        assertFalse(edits.undo().undo().canUndo());
    }

    @Test
    void anEditAfterGoingBackForgetsWhatWasAhead() {
        Edits edits = Edits.of(marked(0)).then(marked(1)).undo().then(marked(2));
        assertFalse(edits.canRedo());
        assertEquals(marked(0), edits.undo().now());
    }

    @Test
    void nothingChangedIsNoEdit() {
        Edits edits = Edits.of(marked(0));
        assertSame(edits, edits.then(marked(0)));
    }

    @Test
    void onlySoManyAreKept() {
        Edits edits = Edits.of(Drawing.blank(PlateKind.SLAB));
        for (int i = 0; i < 100; i++) {
            edits = edits.then(Drawing.blank(PlateKind.SLAB).named("n" + i));
        }
        int back = 0;
        while (edits.canUndo()) {
            edits = edits.undo();
            back++;
        }
        assertTrue(back <= 64 && back > 32, back + " kept");
    }
}
