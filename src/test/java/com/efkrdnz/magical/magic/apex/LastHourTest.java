package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LastHourTest {
    private static double wrap(double a) {
        double w = a % (Math.PI * 2.0D);
        if (w > Math.PI) w -= Math.PI * 2.0D;
        if (w < -Math.PI) w += Math.PI * 2.0D;
        return w;
    }

    @Test
    void aSectorIsCentredOnItsNumeral() {
        for (double theta0 : new double[] {0.0D, 1.3D, -2.0D}) {
            for (int k = 0; k < 12; k++) {
                double a = theta0 + k * LastHour.SECTOR;
                assertEquals(k, LastHour.sectorOf(Math.cos(a) * 40.0D, Math.sin(a) * 40.0D, theta0), "k " + k + " theta0 " + theta0);
            }
        }
    }

    @Test
    void theNumeralsRunClockwiseFromAbove() {
        // +x toward +z is clockwise seen from above: a turn that way advances one sector
        double theta0 = 0.4D;
        double a = theta0 + LastHour.SECTOR;
        assertEquals(1, LastHour.sectorOf(Math.cos(a) * 30.0D, Math.sin(a) * 30.0D, theta0));
        a = theta0 - LastHour.SECTOR;
        assertEquals(11, LastHour.sectorOf(Math.cos(a) * 30.0D, Math.sin(a) * 30.0D, theta0));
    }

    @Test
    void threeTurnsEachFasterThenTheTolling() {
        LastHour.Times t = LastHour.times(1.0D);
        assertEquals(240, t.turnTicks()[0]);
        assertEquals(160, t.turnTicks()[1]);
        assertEquals(100, t.turnTicks()[2]);
        assertEquals(40, t.turnStart()[0]);
        assertEquals(540, t.tollFrom());
        assertEquals(570, t.stroke());
        assertEquals(620, t.total());
        assertEquals(620, t.timeline().total());
        for (double tempo : new double[] {0.6D, 1.6D}) {
            LastHour.Times tt = LastHour.times(tempo);
            assertEquals(LastHour.TOLLING, tt.stroke() - tt.tollFrom(), "the tolling is never hurried");
        }
    }

    @Test
    void everySectorEruptsOncePerTurnInOrderWithTheHandOnItsNumeral() {
        for (double tempo : new double[] {0.6D, 1.0D, 1.6D}) {
            LastHour.Times t = LastHour.times(tempo);
            double theta0 = 0.9D;
            int last = -1;
            int count = 0;
            for (int n = 0; n < 3; n++) {
                for (int j = 0; j < 12; j++) {
                    int at = LastHour.eruptionTick(t, n, j);
                    assertTrue(at > last, "strictly increasing");
                    last = at;
                    assertEquals(j, LastHour.eruptionAt(t, at));
                    double hand = LastHour.minuteAngle(theta0, t, at);
                    double centre = theta0 + j * LastHour.SECTOR;
                    assertTrue(Math.abs(wrap(hand - centre)) <= LastHour.SECTOR * 0.5D, "the hand stands on " + j);
                    count++;
                }
            }
            assertEquals(36, count);
            int seen = 0;
            for (int tick = 0; tick < t.total(); tick++) {
                if (LastHour.eruptionAt(t, tick) >= 0) {
                    seen++;
                    assertTrue(tick >= t.turnStart()[0] && tick < t.tollFrom());
                }
            }
            assertEquals(36, seen, "no eruption outside the turns, none twice");
        }
    }

    @Test
    void theHourHandCreepsOneSectorATurn() {
        LastHour.Times t = LastHour.times(1.0D);
        double theta0 = -0.7D;
        for (int n = 0; n < 3; n++) {
            int end = t.turnStart()[n] + t.turnTicks()[n];
            double hand = LastHour.hourAngle(theta0, t, end);
            assertEquals(n + 1, LastHour.sectorOf(Math.cos(hand) * 50.0D, Math.sin(hand) * 50.0D, theta0));
        }
        assertEquals(3, LastHour.strokeSafe());
    }

    @Test
    void theStrokeSparesOnlyTheHourSectorOutsideTheHub() {
        for (int s = 0; s < 12; s++) {
            assertEquals(s != 3, LastHour.strokeStrikes(s, false));
            assertTrue(LastHour.strokeStrikes(s, true), "the hub is never safe at the stroke");
        }
    }

    @Test
    void theSectorJustStruckAndTheOneArmed() {
        LastHour.Times t = LastHour.times(1.0D);
        int first = LastHour.eruptionTick(t, 0, 0);
        assertEquals(-1, LastHour.lastStruck(t, first - 1));
        assertEquals(0, LastHour.armedSector(t, first - 1));
        assertEquals(0, LastHour.lastStruck(t, first));
        assertEquals(1, LastHour.armedSector(t, first + 1));
        assertEquals(11, LastHour.lastStruck(t, t.turnStart()[1]));
        assertEquals(-1, LastHour.armedSector(t, t.tollFrom() - 1));
        assertEquals(-1, LastHour.lastStruck(t, t.tollFrom()));
    }

    @Test
    void theDialLinesAreTheRimTheHubAndTheSpokes() {
        double theta0 = 0.0D;
        assertTrue(LastHour.onDialLine(100, 0, 100.0D, 8.0D, theta0), "the rim");
        assertTrue(LastHour.onDialLine(0, 8, 100.0D, 8.0D, theta0), "the hub circle");
        double spoke = LastHour.SECTOR * 0.5D;
        assertTrue(LastHour.onDialLine((int) Math.round(Math.cos(spoke) * 50), (int) Math.round(Math.sin(spoke) * 50), 100.0D, 8.0D, theta0), "a spoke");
        assertFalse(LastHour.onDialLine(50, 0, 100.0D, 8.0D, theta0), "a numeral's centre line is open ground");
        assertFalse(LastHour.onDialLine(0, 0, 100.0D, 8.0D, theta0), "the middle of the hub");
        assertFalse(LastHour.onDialLine(110, 0, 100.0D, 8.0D, theta0));
    }

    @Test
    void numbersAtTheBaseDamage() {
        assertEquals(12.0D, LastHour.eruption(400.0D), 1.0E-9);
        assertEquals(100.0D, LastHour.stroke(400.0D), 1.0E-9);
        assertEquals(8.0D, LastHour.hub(100.0D), 1.0E-9);
        assertEquals(5.0D, LastHour.hub(50.0D), 1.0E-9);
    }
}
