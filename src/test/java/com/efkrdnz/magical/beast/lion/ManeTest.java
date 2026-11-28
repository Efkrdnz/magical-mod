package com.efkrdnz.magical.beast.lion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ManeTest {
    private static final double EPS = 1e-9;

    @Test
    void aCollarAQuarter() {
        assertEquals(0, Mane.level(0));
        assertEquals(0, Mane.level(3.9));
        assertEquals(1, Mane.level(4));
        assertEquals(2, Mane.level(8));
        assertEquals(3, Mane.level(12));
        assertEquals(3, Mane.level(99));
    }

    @Test
    void aRoarSpendsItAndASpentManeCannotRoar() {
        Mane mane = new Mane(Mane.MAX);
        assertTrue(mane.roar(0));
        assertEquals(8.0, mane.value(), EPS);
        assertFalse(mane.canRoar(10), "not straight after a roar");
        assertTrue(mane.roar(Mane.ROAR_LOCK));
        assertTrue(mane.roar(2L * Mane.ROAR_LOCK));
        assertEquals(0.0, mane.value(), EPS);
        assertTrue(mane.spent());
        assertFalse(mane.roar(10L * Mane.ROAR_LOCK), "a spent mane cannot roar");
    }

    @Test
    void burningFeedsItAndItGrowsBackWhileDry() {
        Mane mane = new Mane(0);
        mane.feed(Mane.BURN_GAIN);
        mane.feed(Mane.ANSWER_GAIN);
        assertEquals(4.0, mane.value(), EPS);
        for (int i = 0; i < Mane.REGROW_TICKS; i++) {
            mane.tick();
        }
        assertEquals(5.0, mane.value(), EPS);
        mane.feed(100);
        assertEquals(Mane.MAX, mane.value(), EPS);
    }

    @Test
    void gettingWetHalvesItOnceAndStopsItGrowing() {
        Mane mane = new Mane(12);
        assertTrue(mane.wet(true));
        assertEquals(6.0, mane.value(), EPS);
        assertFalse(mane.wet(true), "staying wet is not a second douse");
        assertEquals(6.0, mane.value(), EPS);
        for (int i = 0; i < 3 * Mane.REGROW_TICKS; i++) {
            mane.tick();
        }
        assertEquals(6.0, mane.value(), EPS);
        mane.wet(false);
        mane.douse();
        assertEquals(3.0, mane.value(), EPS);
    }

    @Test
    void theSunRoarSpendsAll() {
        Mane mane = new Mane(9);
        assertEquals(9.0, mane.spendAll(0), EPS);
        assertEquals(0.0, mane.value(), EPS);
    }

    @Test
    void itsFireIsHalfBareAndAQuarterOverFull() {
        assertEquals(0.5, Mane.fireScale(0), EPS);
        assertEquals(1.25, Mane.fireScale(Mane.MAX), EPS);
        assertEquals(0.875, Mane.fireScale(6), EPS);
    }

    @Test
    void aRushSpendsOnlyWhatTheManeHas() {
        Mane mane = new Mane(3.0);
        assertTrue(mane.spend(2.0));
        assertEquals(1.0, mane.value(), 1e-9);
        assertFalse(mane.spend(2.0));
        assertEquals(1.0, mane.value(), 1e-9);
    }
}
