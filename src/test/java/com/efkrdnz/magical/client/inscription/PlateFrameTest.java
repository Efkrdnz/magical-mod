package com.efkrdnz.magical.client.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.inscription.core.PlateKind;
import org.junit.jupiter.api.Test;

/** What is cut faces out of what it is cut into, and reads left to right for whoever looks at it. */
class PlateFrameTest {
    private static final float EXACT = 1.0E-6F;

    private static void faces(PlateFrame frame, float x, float y, float z) {
        assertEquals(x, frame.normalX(), EXACT);
        assertEquals(y, frame.normalY(), EXACT);
        assertEquals(z, frame.normalZ(), EXACT);
    }

    @Test
    void aPictureFacesTheSouthAndWhatIsWornFacesForward() {
        faces(PlateFrame.PICTURE, 0.0F, 0.0F, 1.0F);
        faces(PlateFrame.worn(0.2F), 0.0F, 0.0F, -1.0F);
        assertTrue(PlateFrame.PICTURE.back());
        assertFalse(PlateFrame.worn(0.2F).back(), "nobody sees the inside of their armour");
    }

    @Test
    void aPlateLaidByHandIsCentredAndAsLongAsItsCells() {
        PlatePlacement laid = PlatePlacement.written(PlateKind.BLADE, 0.5F, 3.0F, 4.0F, 0.0F, -1.0F, cell -> true);
        int heel = PlateKind.BLADE.cell(0, 2);
        int point = PlateKind.BLADE.cell(25, 2);
        assertEquals(3.0F, laid.x(heel, 0.5F, 0.5F), EXACT);
        assertEquals(3.0F, laid.x(point, 0.5F, 0.5F), EXACT);
        assertEquals(12.5F, laid.y(heel, 0.5F, 0.5F) - laid.y(point, 0.5F, 0.5F), EXACT);
        assertEquals(4.0F, (laid.y(heel, 0.5F, 0.5F) + laid.y(point, 0.5F, 0.5F)) / 2.0F, EXACT);
    }

    @Test
    void onlyTheCellsItIsAskedForAreOnIt() {
        PlatePlacement laid = PlatePlacement.written(PlateKind.SHAFT, 0.5F, 0.0F, 0.0F, 0.0F, -1.0F, cell -> PlateKind.SHAFT.y(cell) == 2);
        assertEquals(PlateKind.SHAFT.width(), laid.count());
        PlatePlacement whole = PlatePlacement.written(PlateKind.BOSS, 0.5F, 0.0F, 0.0F, 1.0F, 0.0F, cell -> true);
        assertFalse(whole.on(PlateKind.BOSS.cell(0, 0)), "a corner that is off the plate");
    }
}
