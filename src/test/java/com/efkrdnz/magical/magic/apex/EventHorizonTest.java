package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Event Horizon at scale: R 100 at no Size points, the bite grows a crater twenty wide, the strip runs
 * out to R in 120 ticks at tempo 1 and thins and shallows from the crater's rim, the cap and the
 * Implosion follow R.
 */
class EventHorizonTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theTimelineIsLensingFallAndSettle() {
        assertEquals(250, EventHorizon.TIMELINE.total());
        assertEquals(70, EventHorizon.LENSING_END);
        assertEquals(230, EventHorizon.IMPLOSION);
    }

    @Test
    void sizeMovesTheReachAndTheCapFollowsItsArea() {
        assertEquals(100.0D, EventHorizon.radius(1.0D), EPS);
        assertEquals(150.0D, EventHorizon.RADIUS_MAX, EPS);
        assertEquals(150.0D, EventHorizon.radius(4.0D), EPS, "never past half again");
        assertEquals(60.0D, EventHorizon.radius(0.1D), EPS, "never under six tenths");
        assertEquals(14000, EventHorizon.editCap(100.0D));
        assertEquals(5040, EventHorizon.editCap(60.0D));
        assertEquals(20000, EventHorizon.editCap(150.0D), "the ceiling, not 31500");
    }

    @Test
    void tempoScalesThePullAndItsSquareRootTheTopSpeed() {
        assertEquals(0.08D, EventHorizon.pull(1.0D), EPS);
        assertEquals(0.128D, EventHorizon.pull(1.6D), EPS);
        assertEquals(1.6D, EventHorizon.topSpeed(1.0D), EPS);
        assertEquals(1.6D * Math.sqrt(1.6D), EventHorizon.topSpeed(1.6D), EPS);
    }

    @Test
    void theBiteGrowsASixthOfABlockATickAndHoldsAtTheCratersWidth() {
        assertEquals(0.0D, EventHorizon.appetite(0), EPS);
        assertEquals(0.0D, EventHorizon.appetite(70), EPS);
        assertEquals(10.0D / 6.0D, EventHorizon.appetite(80), EPS);
        assertEquals(10.0D, EventHorizon.appetite(130), EPS);
        assertEquals(20.0D, EventHorizon.appetite(190), EPS);
        assertEquals(20.0D, EventHorizon.appetite(229), EPS);
        assertEquals(190, EventHorizon.appetiteReached());
        assertEquals(10, EventHorizon.BITE_BELOW, "the deepest the crater reaches under the core");
    }

    @Test
    void theStripReachesTheRimInAHundredAndTwentyTicksAtTempoOne() {
        assertEquals(0.0D, EventHorizon.front(100.0D, 1.0D, 70), EPS);
        assertEquals(50.0D, EventHorizon.front(100.0D, 1.0D, 130), EPS);
        assertEquals(100.0D, EventHorizon.front(100.0D, 1.0D, 190), EPS);
        assertEquals(100.0D, EventHorizon.front(100.0D, 1.0D, 229), EPS, "and stands there");
        assertEquals(80.0D, EventHorizon.front(100.0D, 1.6D, 130), EPS, "a faster tempo runs it out sooner");
        assertEquals(75.0D, EventHorizon.front(150.0D, 1.0D, 130), EPS, "the front is a share of R a tick");
    }

    @Test
    void theStripThinsAndShallowsTowardTheRim() {
        assertEquals(4, EventHorizon.stripDepth(0.0D));
        assertEquals(3, EventHorizon.stripDepth(0.125D), "three at 0.3 R round a crater of 0.2 R");
        assertEquals(2, EventHorizon.stripDepth(0.3D));
        assertEquals(1, EventHorizon.stripDepth(0.5D));
        assertEquals(1, EventHorizon.stripDepth(0.95D));
        assertEquals(0, EventHorizon.stripDepth(1.0D));
        assertEquals((int) EventHorizon.CRATER_RIM, EventHorizon.stripDepth(0.0D), "the strip meets the crater's rim at its depth");
        assertEquals(0.75D, EventHorizon.stripChance(0.0D), EPS);
        assertEquals(0.75D * Math.pow(0.5D, 2.4D), EventHorizon.stripChance(0.5D), EPS);
        assertEquals(0.0D, EventHorizon.stripChance(1.0D), EPS);
        assertEquals(5, EventHorizon.gougeDepth(0.0D), "a gouge cuts a layer under the strip");
        assertEquals(2, EventHorizon.gougeDepth(0.7D));
        assertTrue(EventHorizon.GOUGE_DEPTH_MAX < EventHorizon.STRIP_EDITS, "a column has room for its deepest gouge and a leaf");
        assertTrue(EventHorizon.gouges(0.79D) && !EventHorizon.gouges(0.8D));
        assertEquals(1.0D, EventHorizon.foliageChance(0.0D), EPS);
        assertEquals(Math.pow(0.5D, 0.6D), EventHorizon.foliageChance(0.5D), EPS);
        assertEquals(0.0D, EventHorizon.foliageChance(1.2D), EPS);
        for (double r = 0.0D; r < 1.0D; r += 0.05D) {
            assertTrue(EventHorizon.foliageChance(r) >= EventHorizon.stripChance(r), "leaves go before the ground at " + r);
        }
    }

    @Test
    void theCoreAndTheImplosionAreSharesOfD() {
        assertEquals(182.0D, EventHorizon.corePin(520.0D), EPS);
        assertEquals(15.6D, EventHorizon.coreTick(520.0D), EPS);
        assertEquals(312.0D, EventHorizon.implosion(520.0D, 0, 14000), EPS);
        assertEquals(1.25D, EventHorizon.implosionScale(3500, 14000), EPS);
        assertEquals(1.5D, EventHorizon.implosionScale(7000, 14000), EPS, "the bonus is whole by half the cap");
        assertEquals(468.0D, EventHorizon.implosion(520.0D, 14000, 14000), EPS);
        assertEquals(1.5D, EventHorizon.implosionScale(2520, 5040), EPS, "a narrower well fills its bonus on less");
        assertEquals(24.0D, EventHorizon.implosionRadius(100.0D), EPS);
        assertEquals(36.0D, EventHorizon.implosionRadius(150.0D), EPS);
    }

    @Test
    void theImplosionThrowsStraightOutAndALittleUp() {
        double[] v = EventHorizon.throwVelocity(3.0D, 0.0D, 4.0D);
        assertEquals(0.96D, v[0], EPS);
        assertEquals(EventHorizon.THROW_LIFT, v[1], EPS);
        assertEquals(1.28D, v[2], EPS);
        assertEquals(EventHorizon.THROW_SPEED, EventHorizon.throwVelocity(0.0D, 0.0D, 0.0D)[1], EPS);
    }

    @Test
    void theStripStartsAtTheCratersRimRoundACoreThatBit() {
        assertEquals(0.2D, EventHorizon.stripFrom(true, 100.0D), EPS);
        assertEquals(0.5D, EventHorizon.stripFrom(true, 40.0D), EPS);
        assertEquals(0.0D, EventHorizon.stripFrom(false, 100.0D), EPS, "an airborne core strips from itself");
        assertEquals(0.0D, EventHorizon.across(0.2D, 0.2D), EPS);
        assertEquals(0.5D, EventHorizon.across(0.6D, 0.2D), EPS);
        assertEquals(1.0D, EventHorizon.across(1.0D, 0.2D), EPS);
        assertEquals(0.0D, EventHorizon.across(0.1D, 0.2D), EPS, "inside the rim is the start");
        assertEquals(0.55D, EventHorizon.across(0.55D, 0.0D), EPS);
    }

    @Test
    void theCraterIsABowlFourDeepAtItsRimAndSevenUnderTheCore() {
        int ground = -EventHorizon.CORE_OVER_GROUND;
        assertEquals(0.0D, EventHorizon.biteReach(0, 0, 0), EPS);
        // under the core: the top of the ground and six more, not seven
        assertTrue(EventHorizon.biteReach(0, ground - 6, 0) <= EventHorizon.CRATER_RADIUS + EPS);
        assertTrue(EventHorizon.biteReach(0, ground - 7, 0) > EventHorizon.CRATER_RADIUS);
        // at the rim: four layers, not five
        assertTrue(EventHorizon.biteReach(20, ground - 3, 0) <= EventHorizon.CRATER_RADIUS + EPS);
        assertTrue(EventHorizon.biteReach(20, ground - 4, 0) > EventHorizon.CRATER_RADIUS);
        assertTrue(EventHorizon.biteReach(21, ground, 0) > EventHorizon.CRATER_RADIUS, "nothing past the rim");
        // half way out: four plus three quarters of three, so six layers
        assertTrue(EventHorizon.biteReach(10, ground - 5, 0) <= EventHorizon.CRATER_RADIUS + EPS);
        assertTrue(EventHorizon.biteReach(10, ground - 6, 0) > EventHorizon.CRATER_RADIUS);
        assertEquals(20.0D, EventHorizon.biteReach(0, 20, 0), EPS, "over the core it is the plain distance");
        assertEquals(15.0D, EventHorizon.biteReach(9, -1, 12), EPS, "between the core and the ground it is the distance across");
    }

    @Test
    void theBiteTakesTheWholeCraterInTheOrderItGrows() {
        int[] cells = EventHorizon.biteCells();
        float[] reaches = EventHorizon.biteReaches();
        assertEquals(cells.length, reaches.length * 3);
        assertEquals(0, cells[0]);
        assertEquals(0, cells[1]);
        assertEquals(0, cells[2]);
        java.util.Set<Long> seen = new java.util.HashSet<>();
        float last = -1.0F;
        for (int i = 0; i < reaches.length; i++) {
            assertTrue(reaches[i] >= last, "in the order it grows, at " + i);
            assertTrue(reaches[i] <= EventHorizon.CRATER_RADIUS + 1.0E-4F, "inside the crater");
            assertEquals((float) EventHorizon.biteReach(cells[i * 3], cells[i * 3 + 1], cells[i * 3 + 2]), reaches[i], 1.0F / 4096.0F);
            assertTrue(seen.add(((cells[i * 3] + 64L) * 256L + cells[i * 3 + 1] + 64L) * 256L + cells[i * 3 + 2] + 64L), "no cell twice");
            last = reaches[i];
        }
        int whole = 0;
        int ground = 0;
        for (int x = -21; x <= 21; x++) {
            for (int y = -12; y <= 21; y++) {
                for (int z = -21; z <= 21; z++) {
                    if (EventHorizon.biteReach(x, y, z) <= EventHorizon.CRATER_RADIUS) {
                        whole++;
                        if (y <= -EventHorizon.CORE_OVER_GROUND) {
                            ground++;
                        }
                    }
                }
            }
        }
        assertEquals(whole, reaches.length, "every cell of the crater, and no other");
        // a bowl of radius 20, four deep at the rim and seven at the middle holds pi 400 (4 + 3/2) = 6912,
        // less the part of a layer each column's floored depth leaves standing
        assertTrue(ground > 5800 && ground < 6912, "the crater holds " + ground + " blocks of ground");
    }
}
