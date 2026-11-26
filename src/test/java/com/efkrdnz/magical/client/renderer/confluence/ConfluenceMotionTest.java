package com.efkrdnz.magical.client.renderer.confluence;

import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.BINARY_SEPARATION;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.CORE_RADIUS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.END_RADIUS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.LANES;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.MERGED_RADIUS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.MERGE_AT;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.ORB_RADIUS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.PERIOD;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.REACH;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.SHELL_REACH;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.SHELL_TICKS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.START_RADIUS;
import static com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.SWELL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.Emission;
import com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.Lane;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ConfluenceMotionTest {
    @Test
    void aFallStartsOutsideAndEndsInsideTheHeart() {
        assertEquals(START_RADIUS, ConfluenceMotion.fallRadius(0.0F), 1.0E-5F);
        assertEquals(END_RADIUS, ConfluenceMotion.fallRadius(1.0F), 1.0E-5F);
        assertTrue(END_RADIUS < CORE_RADIUS, "a landed orb must be inside the heart, not on it");
    }

    @Test
    void aPairClosesToNothingAtTheMergeAndTheOneOrbHoldsBothVolumes() {
        assertEquals(BINARY_SEPARATION, ConfluenceMotion.separation(0.0F), 1.0E-5F);
        assertEquals(0.0F, ConfluenceMotion.separation(MERGE_AT), 1.0E-5F);
        assertEquals(0.0F, ConfluenceMotion.separation(0.9F), 1.0E-5F);
        assertEquals(2.0F * ORB_RADIUS * ORB_RADIUS * ORB_RADIUS, MERGED_RADIUS * MERGED_RADIUS * MERGED_RADIUS, 1.0E-6F);
    }

    @Test
    void everyPlaneIsOrthonormal() {
        for (int lane = 0; lane < LANES; lane++) {
            for (int cycle = -3; cycle < 40; cycle++) {
                Lane l = ConfluenceMotion.laneAt(lane, cycle, 0.5F);
                assertEquals(1.0F, l.axis().length(), 1.0E-4F);
                assertEquals(1.0F, l.e1().length(), 1.0E-4F);
                assertEquals(1.0F, l.e2().length(), 1.0E-4F);
                assertEquals(0.0F, l.axis().dot(l.e1()), 1.0E-4F);
                assertEquals(0.0F, l.e1().dot(l.e2()), 1.0E-4F);
            }
        }
    }

    @Test
    void nothingLeavesTheReachAndNothingJumpsWithinACycle() {
        for (int lane = 0; lane < LANES; lane++) {
            Vector3f[] last = new Vector3f[2];
            int lastCycle = Integer.MIN_VALUE;
            for (float t = 0.0F; t < 2000.0F; t += 0.25F) {
                Lane l = ConfluenceMotion.lane(lane, t);
                for (int which = 0; which < 2; which++) {
                    Vector3f p = ConfluenceMotion.orb(l, l.progress(), which);
                    assertTrue(p.length() + l.orbRadius() * 2.4F <= REACH + 1.0E-4F, "an orb outside the culling box");
                    if (l.cycle() == lastCycle) {
                        assertTrue(p.distance(last[which]) < 0.25F, "an orb jumped at tick " + t);
                    }
                    last[which] = p;
                }
                lastCycle = l.cycle();
            }
        }
    }

    @Test
    void theLanesLandApartSoEachEmissionIsItsOwn() {
        for (int a = 0; a < LANES; a++) {
            for (int b = a + 1; b < LANES; b++) {
                float d = Math.abs(ConfluenceMotion.offset(a) - ConfluenceMotion.offset(b)) % PERIOD;
                assertTrue(Math.min(d, PERIOD - d) >= 12.0F, "lanes " + a + " and " + b + " land within 12 ticks of each other");
            }
        }
    }

    @Test
    void theHeartGivesBackEveryLandingSoItStaysTheSameSize() {
        float most = 0.0F;
        float least = Float.MAX_VALUE;
        for (float t = 0.0F; t < 2000.0F; t += 0.25F) {
            float s = ConfluenceMotion.swell(t);
            most = Math.max(most, s);
            least = Math.min(least, s);
        }
        assertTrue(most < SWELL * 1.2F, "landings stacked: the heart grew to " + most);
        assertTrue(least < SWELL * 0.1F, "the heart never settled back: " + least);
    }

    @Test
    void anEmissionBeginsAsItsOrbLandsAndRunsOut() {
        float landing = ConfluenceMotion.offset(2) + 7.0F * PERIOD;
        Emission e = ConfluenceMotion.emission(2, landing + 0.01F);
        assertNotNull(e);
        assertEquals(0.0F, e.age(), 0.05F);
        assertEquals(1.0F, e.axis().length(), 1.0E-4F);
        assertEquals(CORE_RADIUS, ConfluenceMotion.shellRadius(0.0F), 1.0E-5F);
        assertEquals(SHELL_REACH, ConfluenceMotion.shellRadius(SHELL_TICKS), 1.0E-5F);
        assertNull(ConfluenceMotion.emission(2, landing + SHELL_TICKS + 1.0F));
    }
}
