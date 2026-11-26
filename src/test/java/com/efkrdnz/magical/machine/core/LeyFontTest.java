package com.efkrdnz.magical.machine.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LeyFontTest {
    @Test
    void theOpenNightSkyTriplesIt() {
        assertEquals(LeyFont.BASE, LeyFont.drawn(false, true, false));
        assertEquals(LeyFont.BASE, LeyFont.drawn(true, false, false), "a roof at night draws the day's");
        assertEquals(LeyFont.BASE * LeyFont.NIGHT_SKY, LeyFont.drawn(true, true, false));
    }

    @Test
    void twoFontsNearEachOtherDrawNothing() {
        assertEquals(0, LeyFont.drawn(true, true, true));
        assertEquals(0, LeyFont.drawn(false, false, true));
    }
}
