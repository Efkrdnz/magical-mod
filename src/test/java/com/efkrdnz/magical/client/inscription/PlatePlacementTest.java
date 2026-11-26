package com.efkrdnz.magical.client.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.inscription.core.PlateKind;
import org.junit.jupiter.api.Test;

class PlatePlacementTest {
    private static final int SIZE = 16;

    /** A sword: a blade three pixels thick from the lower left to the upper right, and a guard across it. */
    private static boolean[] sword() {
        boolean[] drawn = new boolean[SIZE * SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int off = -1; off <= 1; off++) {
                set(drawn, i + off, SIZE - 1 - i);
            }
        }
        for (int off = -3; off <= 3; off++) {
            set(drawn, 4 + off, 11 + off);
        }
        return drawn;
    }

    /** A curved limb with a string a pixel wide across its ends. */
    private static boolean[] bow() {
        boolean[] drawn = new boolean[SIZE * SIZE];
        for (int i = 1; i < SIZE - 1; i++) {
            set(drawn, i, SIZE - 1 - i);
            int bulge = Math.round(3.5F - Math.abs(i - 7.5F) * 0.5F);
            for (int off = 0; off < 2; off++) {
                set(drawn, i - bulge - off, SIZE - 1 - i - bulge);
            }
        }
        return drawn;
    }

    private static void set(boolean[] drawn, int x, int y) {
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            drawn[y * SIZE + x] = true;
        }
    }

    @Test
    void aBladeRunsFromAboveTheGuardToThePoint() {
        PlatePlacement laid = PlatePlacement.on(PlateKind.BLADE, sword(), SIZE, SIZE);
        assertNotNull(laid);
        int first = PlateKind.BLADE.cell(0, 2);
        int last = PlateKind.BLADE.cell(25, 2);
        assertTrue(laid.x(first, 0.5F, 0.5F) > 0.28F, "it begins on the grip");
        assertTrue(laid.y(first, 0.5F, 0.5F) < 0.72F);
        assertTrue(laid.x(last, 0.5F, 0.5F) > 0.88F, "it stops short of the point");
        assertTrue(laid.y(last, 0.5F, 0.5F) < 0.12F);
    }

    @Test
    void itsMiddleRowIsOnTheBladeAllTheWay() {
        PlatePlacement laid = PlatePlacement.on(PlateKind.BLADE, sword(), SIZE, SIZE);
        for (int x = 0; x < PlateKind.BLADE.width(); x++) {
            assertTrue(laid.on(PlateKind.BLADE.cell(x, 2)), "column " + x + " is off the blade");
        }
    }

    @Test
    void nothingIsOnTheItemWhereThePictureIsNot() {
        boolean[] sword = sword();
        PlatePlacement laid = PlatePlacement.on(PlateKind.BLADE, sword, SIZE, SIZE);
        Picture picture = new Picture(sword, SIZE, SIZE);
        for (int at = 0; at < PlateKind.BLADE.cells(); at++) {
            assertEquals(picture.at(laid.x(at, 0.5F, 0.5F), laid.y(at, 0.5F, 0.5F)), laid.on(at));
        }
    }

    @Test
    void theRowsOfABladeAreThatWayUp() {
        PlatePlacement laid = PlatePlacement.on(PlateKind.BLADE, sword(), SIZE, SIZE);
        int at = PlateKind.BLADE.cell(12, 2);
        assertTrue(laid.y(at, 0.5F, 1.0F) > laid.y(at, 0.5F, 0.0F), "a cell's foot is under its head");
        assertTrue(laid.x(at, 1.0F, 0.5F) > laid.x(at, 0.0F, 0.5F), "and it reads from the hand outward");
    }

    @Test
    void aShaftFollowsTheLimbAndNotTheString() {
        boolean[] bow = bow();
        PlatePlacement laid = PlatePlacement.on(PlateKind.SHAFT, bow, SIZE, SIZE);
        int at = PlateKind.SHAFT.cell(12, 2);
        assertTrue(laid.on(at), "the middle of the limb is nowhere");
        assertTrue(laid.x(at, 0.5F, 0.5F) + laid.y(at, 0.5F, 0.5F) < 0.85F, "it lies along the string");
    }

    @Test
    void aHeadLiesSquareOnTheFarEnd() {
        boolean[] axe = new boolean[SIZE * SIZE];
        for (int i = 0; i < 12; i++) {
            set(axe, i + 1, SIZE - 2 - i);
        }
        for (int x = 6; x < 13; x++) {
            for (int y = 1; y < 7; y++) {
                set(axe, x, y);
            }
        }
        PlatePlacement laid = PlatePlacement.on(PlateKind.HEAD, axe, SIZE, SIZE);
        int middle = PlateKind.HEAD.cell(7, 4);
        assertTrue(laid.on(middle));
        assertTrue(laid.x(middle, 0.5F, 0.5F) > 0.45F && laid.y(middle, 0.5F, 0.5F) < 0.45F);
        assertTrue(laid.count() > PlateKind.HEAD.cells() / 3, "only " + laid.count() + " of it is on the head");
    }

    @Test
    void aPictureOfNothingWearsNothing() {
        assertNull(PlatePlacement.on(PlateKind.BLADE, new boolean[SIZE * SIZE], SIZE, SIZE));
        assertNotNull(PlatePlacement.on(PlateKind.SLAB, sword(), SIZE, SIZE));
    }
}
