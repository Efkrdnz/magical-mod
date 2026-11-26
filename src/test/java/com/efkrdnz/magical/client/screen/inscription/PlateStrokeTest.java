package com.efkrdnz.magical.client.screen.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.inscription.core.Trigger;
import org.junit.jupiter.api.Test;

class PlateStrokeTest {
    private static final PlateKind PLATE = PlateKind.SLAB;
    private static final Design EMPTY = Design.empty(PLATE);

    private static int cell(int x, int y) {
        return PLATE.cell(x, y);
    }

    @Test
    void aDraggedConduitIsALineThatMayDoubleBack() {
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.CONDUIT, EMPTY, Mark.conduit(0), cell(5, 7));
        stroke.drag(9, 7);
        stroke.drag(8, 7);
        Design design = stroke.preview();
        assertEquals(Facing.EAST.bit() | Facing.WEST.bit(), design.at(7, 7).value());
        assertEquals(Facing.WEST.bit(), design.at(8, 7).value());
        assertNull(design.at(9, 7));
    }

    @Test
    void aQuickDragLeavesNoHoles() {
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.CONDUIT, EMPTY, Mark.conduit(0), cell(4, 5));
        stroke.drag(9, 8);
        assertEquals(9, stroke.preview().cut());
    }

    @Test
    void aMarkFacesTheWayItWasDragged() {
        Mark resistor = Mark.of(MarkKind.RESISTOR, Facing.EAST, 2);
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.LAY, EMPTY, resistor, cell(7, 7));
        assertEquals(Facing.EAST, stroke.preview().at(7, 7).facing());
        stroke.drag(7, 4);
        assertEquals(Facing.NORTH, stroke.preview().at(7, 7).facing());
        assertEquals(1, stroke.preview().cut());
    }

    @Test
    void aDraggedCapacitorIsOneBatteryAndNoLongerThanABatteryGets() {
        Mark capacitor = Mark.of(MarkKind.CAPACITOR, Facing.EAST, 2);
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.BATTERY, EMPTY, capacitor, cell(7, 3));
        stroke.drag(7, 6);
        Circuit circuit = Circuit.compile(stroke.preview());
        assertEquals(1, circuit.parts().size());
        assertEquals(4, circuit.parts().get(0).slots());
        stroke.drag(7, 13);
        assertEquals(PlateStroke.LONGEST_BATTERY, stroke.preview().cut());
    }

    @Test
    void aScrapeTakesEverythingItCrosses() {
        Design line = EMPTY;
        for (int x = 4; x < 10; x++) {
            line = line.put(cell(x, 7), Mark.of(MarkKind.END, Facing.EAST, 0));
        }
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.SCRAPE, line, null, cell(5, 7));
        stroke.drag(8, 7);
        assertEquals(2, stroke.preview().cut());
    }

    @Test
    void aBoxIsEveryCellOfThePlateInIt() {
        PlateStroke stroke = new PlateStroke(PlateStroke.Kind.SELECT, EMPTY, null, cell(8, 8));
        stroke.drag(6, 7);
        assertEquals(6, stroke.box().size());
        assertSame(EMPTY, stroke.preview());
    }

    // ------------------------------------------------------------------ the test run and the chisel

    @Test
    void aTestRunCastsWhatIsPressedAndStartsOverWhole() {
        TableRun run = new TableRun(Preset.SPARK_EDGE.drawing().design());
        run.press(Trigger.SWING);
        for (int i = 0; i < 6; i++) {
            run.step();
        }
        assertEquals(1, run.seen().stream().filter(seen -> seen.event().type() == StepEvent.Type.CAST).count());
        run.reset();
        assertEquals(0, run.steps());
        assertEquals(0, run.seen().size());
    }

    @Test
    void aHeldContactStaysHeldAndATapIsOver() {
        TableRun run = new TableRun(Preset.SPARK_EDGE.drawing().design());
        run.press(Trigger.SWING);
        assertEquals(true, run.held(Trigger.SWING));
        run.step();
        assertEquals(false, run.held(Trigger.SWING));
        run.press(Trigger.SWITCH);
        run.step();
        assertEquals(true, run.held(Trigger.SWITCH));
    }

    @Test
    void cuttingIsFourTicksAMarkAndNeverMoreThanEighty() {
        Chisel small = new Chisel(Drawing.blank(PLATE).with(EMPTY.put(cell(7, 7), Mark.of(MarkKind.END, Facing.EAST, 0))));
        for (int i = 0; i < Chisel.TICKS_A_MARK; i++) {
            assertEquals(false, small.done());
            small.tick();
        }
        assertEquals(true, small.done());
        assertEquals(1.0F, small.cut(0.5F));
        Chisel big = new Chisel(Preset.SLOW_FRUIT.drawing());
        for (int i = 0; i < Chisel.MOST_TICKS; i++) {
            big.tick();
        }
        assertEquals(true, big.done());
    }
}
