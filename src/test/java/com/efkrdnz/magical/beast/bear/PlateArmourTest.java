package com.efkrdnz.magical.beast.bear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.PlateArmour.Event;
import com.efkrdnz.magical.beast.bear.PlateArmour.Zone;
import org.junit.jupiter.api.Test;

class PlateArmourTest {
    private static final double EPS = 1e-9;

    private static PlateArmour.Outcome body(PlateArmour a, Zone z, BeastRank r, double amount, long now) {
        return a.hit(z, r, amount, false, false, false, false, now, 0);
    }

    private static PlateArmour.Outcome spell(PlateArmour a, Zone z, BeastRank r, double amount, long now) {
        return a.hit(z, r, amount, true, false, false, false, now, 0);
    }

    @Test
    void aHitLandsOnTheZoneItCameFrom() {
        assertEquals(Zone.HEAD, PlateArmour.zone(0, 0, false));
        assertEquals(Zone.HEAD, PlateArmour.zone(59, 10, false));
        assertEquals(Zone.LEFT, PlateArmour.zone(60, 0, false));
        assertEquals(Zone.RIGHT, PlateArmour.zone(-90, 0, false));
        assertEquals(Zone.BACK, PlateArmour.zone(120, 0, false));
        assertEquals(Zone.BACK, PlateArmour.zone(-170, 0, false));
        assertEquals(Zone.BACK, PlateArmour.zone(0, 60, false), "from steeply above");
        assertEquals(Zone.BELLY, PlateArmour.zone(10, 0, true), "rearing bares the belly");
        assertEquals(Zone.LEFT, PlateArmour.zone(90 + 360, 0, false));
    }

    @Test
    void theRankSaysWhichSidesArePlated() {
        assertTrue(PlateArmour.covers(Zone.BACK, BeastRank.FERAL));
        assertFalse(PlateArmour.covers(Zone.LEFT, BeastRank.FERAL));
        assertTrue(PlateArmour.covers(Zone.RIGHT, BeastRank.DIRE));
        assertFalse(PlateArmour.covers(Zone.HEAD, BeastRank.DIRE));
        assertTrue(PlateArmour.covers(Zone.HEAD, BeastRank.ELDER));
        assertFalse(PlateArmour.covers(Zone.BELLY, BeastRank.ANCIENT));
        assertTrue(PlateArmour.covers(Zone.BELLY, BeastRank.APEX), "the Apex is sealed all round");
        // A Feral's sides and front are just bear.
        PlateArmour a = new PlateArmour();
        assertEquals(Event.BARE, body(a, Zone.LEFT, BeastRank.FERAL, 3, 0).event());
        assertEquals(1.0, body(a, Zone.HEAD, BeastRank.FERAL, 3, 0).factor(), EPS);
    }

    @Test
    void magicDoesNothingToTheBackAndABlowGoesThroughAtHalf() {
        PlateArmour a = new PlateArmour();
        PlateArmour.Outcome stopped = spell(a, Zone.BACK, BeastRank.FERAL, 40, 0);
        assertEquals(Event.STOPPED, stopped.event());
        assertEquals(0.0, stopped.factor(), EPS);
        PlateArmour.Outcome blow = body(a, Zone.BACK, BeastRank.FERAL, 4, 1);
        assertEquals(Event.GLANCED, blow.event());
        assertEquals(0.5, blow.factor(), EPS);
        // Magic never cracks the back, however heavy.
        for (int i = 0; i < 10; i++) {
            spell(a, Zone.BACK, BeastRank.FERAL, 100, 100 + i * 20);
        }
        assertEquals(0, a.cracks(Zone.BACK));
        assertFalse(a.broken(Zone.BACK));
    }

    @Test
    void theApexAnswersOnlyToTheApex() {
        PlateArmour a = new PlateArmour();
        PlateArmour.Outcome o = a.hit(Zone.BACK, BeastRank.APEX, 50, true, true, false, false, 0, 100);
        assertEquals(Event.PIERCED, o.event());
        assertEquals(1.0, o.factor(), EPS);
        assertEquals(0.0, a.stored(), EPS, "an apex spell is not kept");
    }

    @Test
    void sideHitsBounceUntilThreeHeavyBlowsCrackAPlateOff() {
        PlateArmour a = new PlateArmour();
        BeastRank dire = BeastRank.DIRE;
        PlateArmour.Outcome light = body(a, Zone.LEFT, dire, 5.9, 0);
        assertEquals(Event.BOUNCED, light.event());
        assertEquals(0.0, light.factor(), EPS);
        assertEquals(Event.BOUNCED, spell(a, Zone.LEFT, dire, 5, 0).event(), "light magic bounces too");
        assertEquals(Event.CRACKED, body(a, Zone.LEFT, dire, 6, 0).event());
        assertEquals(Event.GLANCED, body(a, Zone.LEFT, dire, 9, 5).event(), "two blows inside the gap are one");
        assertEquals(Event.CRACKED, spell(a, Zone.LEFT, dire, 9, 20).event(), "heavy magic counts on a flank");
        PlateArmour.Outcome third = body(a, Zone.LEFT, dire, 9, 40);
        assertEquals(Event.BROKE, third.event());
        assertEquals(0.5, third.factor(), EPS);
        assertTrue(a.broken(Zone.LEFT));
        assertEquals(Event.BARE, body(a, Zone.LEFT, dire, 2, 41).event());
        assertTrue(a.plated(Zone.RIGHT, dire), "the other flank is untouched");
    }

    @Test
    void heatThenChillShattersAPlateAndTheColdGoesThroughWhole() {
        PlateArmour a = new PlateArmour();
        BeastRank elder = BeastRank.ELDER;
        PlateArmour.Outcome heat = a.hit(Zone.BACK, elder, 10, true, false, true, false, 0, 0);
        assertTrue(heat.heated());
        assertEquals(0.0, heat.factor(), EPS);
        assertTrue(a.hot(Zone.BACK, 50));
        PlateArmour.Outcome cold = a.hit(Zone.BACK, elder, 10, true, false, false, true, 99, 0);
        assertEquals(Event.SHATTERED, cold.event());
        assertEquals(1.0, cold.factor(), EPS);
        assertTrue(a.broken(Zone.BACK));
        // Too late: the plate has cooled.
        PlateArmour b = new PlateArmour();
        b.hit(Zone.HEAD, elder, 10, false, false, true, false, 0, 0);
        assertFalse(b.hot(Zone.HEAD, PlateArmour.HOT_TICKS));
        assertEquals(Event.BOUNCED, b.hit(Zone.HEAD, elder, 3, true, false, false, true, PlateArmour.HOT_TICKS, 0).event());
        // Cold first, then heat: nothing.
        PlateArmour c = new PlateArmour();
        c.hit(Zone.HEAD, elder, 3, true, false, false, true, 0, 0);
        assertFalse(c.broken(Zone.HEAD));
    }

    @Test
    void fromTheAncientTheBackKeepsWhatItStopsUpToItsCap() {
        PlateArmour a = new PlateArmour();
        double cap = IroncladRules.storeCap(BeastRank.ANCIENT);
        PlateArmour.Outcome kept = a.hit(Zone.BACK, BeastRank.ANCIENT, 30, true, false, false, false, 0, cap);
        assertEquals(Event.STORED, kept.event());
        assertEquals(30.0, a.stored(), EPS);
        a.hit(Zone.BACK, BeastRank.ANCIENT, 60, true, false, false, false, 1, cap);
        assertEquals(cap, a.stored(), EPS);
        assertEquals(Event.STOPPED, a.hit(Zone.BACK, BeastRank.ANCIENT, 10, true, false, false, false, 2, cap).event());
        assertEquals(cap, a.release(), EPS);
        assertEquals(0.0, a.stored(), EPS);
    }

    @Test
    void fromTheElderABrokenPlateLeftAloneGrowsBack() {
        PlateArmour dire = new PlateArmour();
        dire.breakOff(Zone.LEFT, 0);
        assertFalse(dire.regrow(BeastRank.DIRE, 10_000));
        assertTrue(dire.broken(Zone.LEFT));

        PlateArmour elder = new PlateArmour();
        elder.breakOff(Zone.HEAD, 0);
        assertFalse(elder.regrow(BeastRank.ELDER, PlateArmour.REGROW_TICKS - 1));
        // A hit on the bare zone starts the clock again.
        elder.hit(Zone.HEAD, BeastRank.ELDER, 3, false, false, false, false, 150, 0);
        assertFalse(elder.regrow(BeastRank.ELDER, PlateArmour.REGROW_TICKS + 10));
        assertTrue(elder.regrow(BeastRank.ELDER, 150 + PlateArmour.REGROW_TICKS));
        assertTrue(elder.plated(Zone.HEAD, BeastRank.ELDER));
        assertEquals(0, elder.cracks(Zone.HEAD));
    }

    @Test
    void aThrownPlateLeavesItsZoneBare() {
        PlateArmour a = new PlateArmour();
        a.setAway(Zone.BACK, true);
        assertEquals(Event.BARE, a.hit(Zone.BACK, BeastRank.APEX, 40, true, false, false, false, 0, 100).event());
        a.setAway(Zone.BACK, false);
        assertEquals(Event.STORED, a.hit(Zone.BACK, BeastRank.APEX, 40, true, false, false, false, 0, 100).event());
    }

    @Test
    void theWireCarriesEveryZone() {
        PlateArmour a = new PlateArmour();
        a.hit(Zone.LEFT, BeastRank.APEX, 8, false, false, false, false, 0, 0);
        a.hit(Zone.LEFT, BeastRank.APEX, 8, false, false, false, false, 20, 0);
        a.breakOff(Zone.HEAD, 20);
        a.setAway(Zone.BACK, true);
        a.hit(Zone.BELLY, BeastRank.APEX, 2, false, false, true, false, 30, 0);
        int packed = a.pack(40);
        assertEquals(2, PlateArmour.cracks(packed, Zone.LEFT));
        assertTrue(PlateArmour.broken(packed, Zone.HEAD));
        assertTrue(PlateArmour.away(packed, Zone.BACK));
        assertTrue(PlateArmour.hot(packed, Zone.BELLY));
        assertFalse(PlateArmour.hot(packed, Zone.LEFT));
        assertFalse(PlateArmour.shows(packed, Zone.HEAD, BeastRank.APEX));
        assertTrue(PlateArmour.shows(packed, Zone.RIGHT, BeastRank.APEX));
        assertFalse(PlateArmour.shows(packed, Zone.RIGHT, BeastRank.FERAL));
        // The gauge: dim whole, bright with two cracks.
        assertEquals(0.2, PlateArmour.glow(packed, Zone.RIGHT), EPS);
        assertEquals(1.0, PlateArmour.glow(packed, Zone.LEFT), EPS);
        assertTrue(PlateArmour.failing(packed, Zone.LEFT));
        assertFalse(PlateArmour.failing(packed, Zone.RIGHT));
    }

    @Test
    void theSaveKeepsCracksAndBreaks() {
        PlateArmour a = new PlateArmour();
        a.hit(Zone.RIGHT, BeastRank.DIRE, 8, false, false, false, false, 0, 0);
        a.breakOff(Zone.BACK, 0);
        PlateArmour b = new PlateArmour();
        b.loadState(a.saveState(), 500);
        assertEquals(1, b.cracks(Zone.RIGHT));
        assertTrue(b.broken(Zone.BACK));
        assertFalse(b.regrow(BeastRank.ELDER, 500 + PlateArmour.REGROW_TICKS - 1));
    }
}
