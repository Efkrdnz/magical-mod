package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class StrandCurveTest {
    private static double along(Vec3[] at) {
        double all = 0.0D;
        for (int i = 1; i < at.length; i++) {
            all += at[i].distanceTo(at[i - 1]);
        }
        return all;
    }

    @Test
    void aLooseOneIsAsLongAsItIs() {
        Vec3 from = new Vec3(0.0D, 3.0D, 0.0D);
        Vec3 to = new Vec3(10.0D, 3.0D, 2.0D);
        double span = from.distanceTo(to);
        for (double slack : new double[] {1.02D, 1.1D, 1.3D}) {
            Vec3[] at = StrandCurve.hung(from, to, span * slack, 33);
            assertEquals(span * slack, along(at), span * 0.03D, "slack " + slack);
            assertTrue(at[16].y < 3.0D, "it does not hang");
        }
        Vec3[] fold = StrandCurve.hung(from, from.add(0.5D, 0.0D, 0.0D), 8.0D, 33);
        assertEquals(-1.0D, fold[16].y, 0.1D, "one that is nearly all slack hangs half of itself down");
    }

    @Test
    void aTightOneIsStraightAndBothEndsAreWhereTheyAre() {
        Vec3 from = new Vec3(1.0D, 2.0D, 3.0D);
        Vec3 to = new Vec3(4.0D, 9.0D, -3.0D);
        Vec3[] at = StrandCurve.hung(from, to, 2.0D, 9);
        assertEquals(from.distanceTo(to), along(at), 1.0E-9D);
        Vec3[] loose = StrandCurve.hung(from, to, 20.0D, 9);
        assertEquals(0.0D, loose[0].distanceTo(from), 1.0E-9D);
        assertEquals(0.0D, loose[8].distanceTo(to), 1.0E-9D);
        Vec3[] plumb = StrandCurve.hung(from, from.add(0.0D, -4.0D, 0.0D), 6.0D, 9);
        assertTrue(along(plumb) > 5.0D, "one that runs straight down has its slack somewhere");
    }

    @Test
    void aPluckDiesAndNeverMovesAnEnd() {
        assertEquals(0.0D, StrandCurve.plucked(0.0D, 3.0D, 1.0D), 1.0E-9D);
        assertEquals(0.0D, StrandCurve.plucked(1.0D, 3.0D, 1.0D), 1.0E-9D);
        double first = 0.0D;
        double later = 0.0D;
        for (double u = 0.0D; u <= 1.0D; u += 0.05D) {
            first = Math.max(first, Math.abs(StrandCurve.plucked(u, 1.0D, 1.0D)));
            later = Math.max(later, Math.abs(StrandCurve.plucked(u, 30.0D, 1.0D)));
        }
        assertTrue(first > 0.4D && later < 0.02D);
        assertEquals(0.0D, StrandCurve.plucked(0.5D, -1.0D, 1.0D));
    }

    @Test
    void aCutEndIsDrawnBackToWhatItIsOn() {
        Vec3 from = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 to = new Vec3(0.0D, 1.0D, 8.0D);
        assertEquals(8.0D, StrandCurve.curled(from, to, 0.0D, 17)[16].distanceTo(from), 0.6D);
        assertTrue(StrandCurve.curled(from, to, 0.9D, 17)[16].distanceTo(from) < 0.7D);
        assertEquals(0.0D, StrandCurve.curled(from, to, 0.5D, 17)[0].distanceTo(from), 1.0E-9D);
    }
}
