package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where the web of Cat's Cradle is, which both sides ask. */
class CradleWebTest {
    private static final Vec3 EYE = new Vec3(0.5D, 1.62D, 0.5D);
    private static final Vec3 LEVEL = new Vec3(0.0D, 0.0D, 1.0D);

    @Test
    void itGetsThereAndNeverGoesBack() {
        assertEquals(0.0D, CradleWeb.along(0.0D), 1.0E-9D);
        assertEquals(CradleWeb.REACH, CradleWeb.along(CradleWeb.TICKS), 1.0E-9D);
        assertEquals(CradleWeb.REACH, CradleWeb.along(CradleWeb.TICKS + 5.0D), 1.0E-9D);
        for (double t = 0.0D; t < CradleWeb.TICKS; t += 0.25D) {
            assertTrue(CradleWeb.along(t + 0.25D) >= CradleWeb.along(t));
        }
    }

    @Test
    void itOpensToItsWholeSize() {
        CradleWeb web = CradleWeb.of(EYE, LEVEL);
        CradleWeb.Strand across = web.line(0, CradleWeb.TICKS);
        CradleWeb.Strand down = web.line(CradleWeb.LINES, CradleWeb.TICKS);
        assertEquals(CradleWeb.WIDTH, across.a().distanceTo(across.b()), 1.0E-9D);
        assertEquals(CradleWeb.HEIGHT, down.a().distanceTo(down.b()), 1.0E-9D);
        assertTrue(across.isAcross());
        assertTrue(!down.isAcross());
        assertTrue(web.line(0, 0.0D).a().distanceTo(web.line(0, 0.0D).b()) < CradleWeb.WIDTH * 0.5D, "it is open as it leaves the hands");
    }

    @Test
    void itsLowestLineGoesJustOverTheGroundAtTheFeet() {
        CradleWeb web = CradleWeb.of(EYE, LEVEL);
        double lowest = Double.MAX_VALUE;
        for (int line = 0; line < CradleWeb.LINES * 2; line++) {
            CradleWeb.Strand strand = web.line(line, CradleWeb.TICKS);
            lowest = Math.min(lowest, Math.min(strand.a().y, strand.b().y));
        }
        assertTrue(lowest > 0.0D && lowest < 0.5D, "its lowest line is at " + lowest);
    }

    @Test
    void itsPointsRunFromEndToEndOfALine() {
        CradleWeb web = CradleWeb.of(EYE, new Vec3(0.3D, -0.2D, 0.9D));
        for (int line = 0; line < CradleWeb.LINES * 2; line++) {
            CradleWeb.Strand strand = web.line(line, 4.0D);
            assertEquals(0.0D, web.point(line, 0, 4.0D).distanceTo(strand.a()), 1.0E-9D);
            assertEquals(0.0D, web.point(line, CradleWeb.POINTS - 1, 4.0D).distanceTo(strand.b()), 1.0E-9D);
            assertEquals(0.0D, strand.b().subtract(strand.a()).dot(web.forward()), 1.0E-9D, "a line leans along the way");
        }
    }
}
