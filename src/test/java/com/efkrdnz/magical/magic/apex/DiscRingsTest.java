package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DiscRingsTest {
    @Test
    void everyColumnOfTheDiscOnceNearestFirst() {
        DiscRings rings = DiscRings.of(100);
        int expected = 0;
        for (int x = -100; x <= 100; x++) for (int z = -100; z <= 100; z++) if (x * x + z * z <= 10000) expected++;
        assertEquals(expected, rings.size());
        assertTrue(expected > 31000 && expected < 31600, "about 31k columns: " + expected);
        Set<Long> seen = new HashSet<>();
        int last = -1;
        for (int i = 0; i < rings.size(); i++) {
            int d2 = rings.dx(i) * rings.dx(i) + rings.dz(i) * rings.dz(i);
            assertTrue(d2 >= last, "out of ring order at " + i);
            last = d2;
            assertTrue(seen.add((long) rings.dx(i) * 1000L + rings.dz(i)), "a column twice");
        }
        assertEquals(0, rings.dx(0));
        assertEquals(0, rings.dz(0));
    }

    @Test
    void indexAtFindsTheFirstColumnAtOrPastADistance() {
        DiscRings rings = DiscRings.of(20);
        for (double r : new double[] {0.0D, 0.5D, 1.0D, 3.5D, 7.0D, 19.9D, 20.0D}) {
            int i = rings.indexAt(r);
            for (int j = 0; j < i; j++) {
                assertTrue(Math.hypot(rings.dx(j), rings.dz(j)) < r, "before " + r + " at " + j);
            }
            if (i < rings.size()) {
                assertTrue(Math.hypot(rings.dx(i), rings.dz(i)) >= r, "at " + r);
            }
        }
        assertEquals(rings.size(), rings.indexAt(21.0D));
    }

    @Test
    void radiiAreCachedAndClamped() {
        assertSame(DiscRings.of(40), DiscRings.of(40));
        assertEquals(DiscRings.MAX_RADIUS, DiscRings.of(5000).radius());
        assertEquals(1, DiscRings.of(-3).size());
    }
}
