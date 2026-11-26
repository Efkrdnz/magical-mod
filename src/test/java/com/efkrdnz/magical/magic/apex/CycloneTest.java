package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The storm in numbers: what each tuning stat reaches, and what it must never reach. */
class CycloneTest {

    @Test
    void theChargeFallsAsSpeedRisesAndIsClamped() {
        assertEquals(Cyclone.BASE_CHARGE, Cyclone.chargeTicks(0));
        assertTrue(Cyclone.chargeTicks(3) < Cyclone.chargeTicks(0));
        assertTrue(Cyclone.chargeTicks(-3) > Cyclone.chargeTicks(0));
        assertEquals(Cyclone.chargeTicks(40), Cyclone.chargeTicks(80), "the tempo ceiling clamps the charge");
        assertEquals(Math.round(Cyclone.BASE_CHARGE / ApexScale.TEMPO_CEILING), Cyclone.chargeTicks(80));
    }

    @Test
    void spinScalesWithTempoAndNothingElse() {
        assertEquals(Cyclone.W0, Cyclone.spin(0), 1.0E-9D);
        assertEquals(Cyclone.W0 * ApexScale.tempo(2), Cyclone.spin(2), 1.0E-9D);
        assertTrue(Cyclone.spin(3) > Cyclone.spin(0));
    }

    @Test
    void theZoneReadsPowerAndTheDrawnFunnelDoesNot() {
        assertEquals(1.0D, Cyclone.zoneScale(1.0D), 1.0E-9D);
        assertTrue(Cyclone.zoneScale(2.0D) > Cyclone.zoneScale(1.0D));
        assertEquals(ApexScale.RADIUS_CEILING, Cyclone.zoneScale(100.0D), 1.0E-9D);
        // the drawn radius takes no tuning at all, so it is the same at every Power
        for (double h = 0.0D; h <= 300.0D; h += 25.0D) {
            double r = Cyclone.radiusAt(h, 300.0D);
            assertTrue(r >= Cyclone.FOOT_R && r <= Cyclone.CROWN_R, "radius at " + h + " is " + r);
        }
        assertEquals(Cyclone.FOOT_R, Cyclone.radiusAt(0.0D, 300.0D), 1.0E-9D);
        assertEquals(Cyclone.CROWN_R, Cyclone.radiusAt(300.0D, 300.0D), 1.0E-9D);
    }

    @Test
    void theTopReachesTheSkyLimit() {
        assertEquals(312, Cyclone.top(320));
        assertEquals(312 - Cyclone.TOP_MARGIN, Cyclone.top(312));
    }

    @Test
    void theSegmentCountMatchesTheHeight() {
        assertEquals(1, Cyclone.segments(1.0D));
        assertEquals(1, Cyclone.segments(Cyclone.SEGMENT));
        assertEquals(2, Cyclone.segments(Cyclone.SEGMENT + 1.0D));
        assertEquals(52, Cyclone.segments(312.0D));
        // every section turns on its own, the lower ones faster
        double low = Cyclone.segmentAngle(0, 50, 100.0D, Cyclone.W0) - Cyclone.segmentAngle(0, 50, 0.0D, Cyclone.W0);
        double high = Cyclone.segmentAngle(49, 50, 100.0D, Cyclone.W0) - Cyclone.segmentAngle(49, 50, 0.0D, Cyclone.W0);
        assertTrue(low > high);
    }

    @Test
    void debrisLandsBetweenTwentyFourAndNinetySixOut() {
        for (int seed = -500; seed < 500; seed += 7) {
            for (float h0 = 0.0F; h0 <= 200.0F; h0 += 40.0F) {
                Cyclone.Debris d = new Cyclone.Debris(1, 100, seed, (float) Cyclone.radiusAt(h0, 300.0D), h0);
                Cyclone.Landing l = Cyclone.landing(d, Cyclone.W0);
                double out = Math.sqrt(l.x() * l.x() + l.z() * l.z());
                assertTrue(out >= Cyclone.LAND_MIN - 1.0E-6D && out <= Cyclone.LAND_MAX + 1.0E-6D, "lands " + out + " out, seed " + seed);
                assertTrue(l.tick() > d.birth() + Cyclone.climbTicks(d), "lands after it climbs");
                double[] at = Cyclone.debrisPos(d, l.tick(), Cyclone.W0);
                assertTrue(at[1] <= 0.5D, "and is at the ground when it lands, y " + at[1]);
            }
        }
    }

    @Test
    void thePullLiftsOnlyToTheThrowBand() {
        double[] low = Cyclone.pull(4.0D, 2.0D, 0.0D, 1.0D);
        assertTrue(low[1] > 0.0D, "a body low in the eye is lifted");
        double[] high = Cyclone.pull(4.0D, Cyclone.THROW_HIGH + 4.0D, 0.0D, 1.0D);
        assertTrue(high[1] < 0.0D, "and one above the band is let down");
        double[] out = Cyclone.pull(Cyclone.PULL_R + 1.0D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.0D, out[0] * out[0] + out[1] * out[1] + out[2] * out[2], 1.0E-12D, "nothing past the pull");
        double[] in = Cyclone.pull(20.0D, 0.0D, 0.0D, 1.0D);
        assertTrue(in[0] < 0.0D, "drawn toward the axis");
        double[] fling = Cyclone.fling(3.0D, 4.0D);
        assertEquals(Cyclone.FLING, Math.sqrt(fling[0] * fling[0] + fling[2] * fling[2]), 1.0E-9D);
    }
}
