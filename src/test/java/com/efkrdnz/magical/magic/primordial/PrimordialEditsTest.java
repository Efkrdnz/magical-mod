package com.efkrdnz.magical.magic.primordial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PrimordialEditsTest {
    @Test
    void cellsComeOutInDueOrderAndStableAmongEquals() {
        PrimordialEdits edits = PrimordialEdits.builder()
                .add(1L, 5, 0).add(2L, 1, 0).add(3L, 5, 0).add(4L, 0, 0).add(5L, 1, 0).build();
        long[] order = new long[edits.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = edits.cellAt(i);
        }
        assertArrayEquals(new long[] {4L, 2L, 5L, 1L, 3L}, order);
    }

    @Test
    void onlyDueCellsAreAppliedAndTheRestWait() {
        PrimordialEdits edits = PrimordialEdits.builder().add(1L, 0, 0).add(2L, 3, 0).add(3L, 7, 0).build();
        List<Long> written = new ArrayList<>();
        assertEquals(1, edits.apply(2, (cell, payload) -> written.add(cell), () -> 0L, Long.MAX_VALUE));
        assertEquals(3, edits.nextDue());
        assertEquals(1, edits.apply(6, (cell, payload) -> written.add(cell), () -> 0L, Long.MAX_VALUE));
        assertEquals(List.of(1L, 2L), written);
        assertFalse(edits.done());
    }

    @Test
    void anExhaustedBudgetStopsWithoutReorderingAndResumesWhereItStopped() {
        PrimordialEdits.Builder builder = PrimordialEdits.builder();
        for (int i = 0; i < 200; i++) {
            builder.add(i, i / 10, 0);
        }
        PrimordialEdits edits = builder.build();
        List<Long> written = new ArrayList<>();
        // The clock reads past the deadline from the first look: one stride is taken, no more.
        int first = edits.apply(100, (cell, payload) -> written.add(cell), () -> 10L, 5L);
        assertTrue(first > 0 && first < 200);
        edits.apply(100, (cell, payload) -> written.add(cell), () -> 0L, Long.MAX_VALUE);
        assertEquals(200, written.size());
        for (int i = 0; i < 200; i++) {
            assertEquals(i, written.get(i));
        }
        assertTrue(edits.done());
    }

    @Test
    void finishingWritesOnlyTheKeptCellsWhateverTheirDueTickAndEndsThePlan() {
        PrimordialEdits edits = PrimordialEdits.builder().add(1L, 0, 7).add(2L, 50, 1).add(3L, 90, 7).add(4L, 900, 1).build();
        List<Long> written = new ArrayList<>();
        edits.apply(0, (cell, payload) -> written.add(cell), () -> 0L, Long.MAX_VALUE);
        assertEquals(1, edits.finish((cell, payload) -> written.add(cell), payload -> payload == 7));
        assertEquals(List.of(1L, 3L), written, "the cell already applied is not written twice; the dropped ones never are");
        assertTrue(edits.done());
    }

    @Test
    void theCapKeepsTheEarliestCells() {
        PrimordialEdits edits = PrimordialEdits.builder().cap(2).add(1L, 9, 0).add(2L, 1, 0).add(3L, 4, 0).build();
        assertEquals(2, edits.size());
        assertEquals(2L, edits.cellAt(0));
        assertEquals(3L, edits.cellAt(1));
    }

    @Test
    void cellPayloadsCarryTheirOperationAndArgument() {
        int cell = PrimordialCell.of(PrimordialCell.PLACE, 12345);
        assertEquals(PrimordialCell.PLACE, PrimordialCell.op(cell));
        assertEquals(12345, PrimordialCell.arg(cell));
        assertEquals(PrimordialCell.ERASE, PrimordialCell.op(PrimordialCell.erase()));
    }
}
