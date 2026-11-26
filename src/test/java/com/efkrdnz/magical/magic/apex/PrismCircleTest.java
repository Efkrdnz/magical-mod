package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PrismCircleTest {
    @Test
    void circlesOffsetTwoHuesAndBandsTravelOppositeWays() {
        assertEquals(PrismCircle.HUES[0], PrismCircle.colourAt(0, 0, 0, 0));
        assertEquals(PrismCircle.HUES[2], PrismCircle.colourAt(1, 0, 0, 0));
        assertEquals(PrismCircle.HUES[1], PrismCircle.colourAt(0, 0, 0, 8));
        assertEquals(PrismCircle.HUES[0], PrismCircle.colourAt(0, 1, 0, 8));
    }
}
