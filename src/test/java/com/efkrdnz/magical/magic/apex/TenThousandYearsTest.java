package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenThousandYearsTest {
    @AfterEach
    void reset() {
        TenThousandYears.testDensity = 0.0D;
        TenThousandYears.testRadius = 0.0D;
    }

    @Test
    void fourWavesAHundredTicksApartAndFortyFourSeconds() {
        TenThousandYears.Times t = TenThousandYears.times(1.0D, 100.0D);
        assertEquals(40, t.launch(0));
        assertEquals(140, t.launch(1));
        assertEquals(240, t.launch(2));
        assertEquals(340, t.launch(3));
        assertEquals(500, t.travel());
        assertEquals(840, t.agesEnd());
        assertEquals(880, t.total());
        assertEquals(880, t.timeline().total());
        assertEquals(-1.0D, t.front(1, 100), 1.0E-9);
        assertEquals(100.0D, t.front(0, 540), 1.0E-9);
        assertEquals(100.0D, t.front(0, 800), 1.0E-9);
    }

    @Test
    void tempoShortensTheGapAndQuickensTheFront() {
        TenThousandYears.Times t = TenThousandYears.times(1.6D, 100.0D);
        assertEquals(63, t.gap());
        assertEquals(TenThousandYears.SPEED_CAP, t.speed(), 1.0E-9);
        assertTrue(t.speed() * 20.0D < 5.6D, "a wave stays slower than a sprint at the top tempo");
        assertEquals(0.24D, TenThousandYears.times(1.2D, 100.0D).speed(), 1.0E-9, "under the cap tempo still quickens the front");
    }

    @Test
    void theAgeIsDenseAtTheHeartAndThinAtTheRim() {
        double last = Double.MAX_VALUE;
        for (int i = 0; i <= 100; i++) {
            double s = i / 100.0D;
            double d = TenThousandYears.density(s);
            assertTrue(d <= last + 1.0E-12, "non-increasing at " + s);
            last = d;
            if (s <= TenThousandYears.HEART) {
                assertTrue(d >= 0.9D);
            }
        }
        assertEquals(TenThousandYears.RIM, TenThousandYears.density(1.0D), 1.0E-12);
    }

    @Test
    void fourWavesStayUnderTheEditCap() {
        DiscRings rings = DiscRings.of(100);
        double sum = 0.0D;
        for (int i = 0; i < rings.size(); i++) {
            sum += TenThousandYears.density(Math.hypot(rings.dx(i), rings.dz(i)) / 100.0D);
        }
        double steps = sum * TenThousandYears.WAVES;
        assertTrue(steps < 19500.0D, "ground steps over four waves: " + steps);
        assertTrue(steps < TenThousandYears.EDIT_CAP);
    }

    @Test
    void aFrontCatchesABodyItHasJustPassed() {
        assertTrue(TenThousandYears.caught(10.5D, 10.0D));
        assertTrue(TenThousandYears.caught(12.0D, 10.0D));
        assertFalse(TenThousandYears.caught(13.0D, 10.0D));
        assertFalse(TenThousandYears.caught(9.0D, 10.0D));
    }

    @Test
    void aWaveHitsHardestAtTheHeart() {
        assertEquals(19.2D, TenThousandYears.waveHit(480.0D, 0.0D), 1.0E-9);
        assertEquals(7.68D, TenThousandYears.waveHit(480.0D, 1.0D), 1.0E-9);
        assertEquals(0.6D, TenThousandYears.MAX_SLICES * TenThousandYears.SLICE, 1.0E-9);
    }

    @Test
    void aTestDensityAgesEverything() {
        TenThousandYears.testDensity = 1.0D;
        for (int dx = -30; dx <= 30; dx += 7) {
            for (int dz = -30; dz <= 30; dz += 5) {
                assertTrue(TenThousandYears.ages(dx, dz, 2, 30.0D, 99L));
            }
        }
    }

    @Test
    void aTestRadiusReplacesTheTunedOne() {
        assertEquals(100.0D, TenThousandYears.castRadius(1.0D), 1.0E-9);
        TenThousandYears.testRadius = 24.0D;
        assertEquals(24.0D, TenThousandYears.castRadius(2.0D), 1.0E-9);
    }
}
