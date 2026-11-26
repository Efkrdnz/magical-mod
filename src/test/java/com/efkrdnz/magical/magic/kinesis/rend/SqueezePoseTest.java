package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SqueezePoseTest {
    @Test
    void theHandsComeOutStayAndGoHome() {
        assertEquals(1.0D, SqueezePose.of(0.0F, 0.0F, true, 1.0D, -1).home(), 1.0E-9D);
        assertEquals(0.0D, SqueezePose.of(6.0F, 6.0F, true, 1.0D, -1).home(), 1.0E-9D);
        assertEquals(0.0D, SqueezePose.of(60.0F, 2.0F, true, 1.0D, -1).home(), 1.0E-9D, "another notch keeps them there");
        assertEquals(1.0D, SqueezePose.of(40.0F, SqueezePose.TICKS, true, 1.0D, -1).home(), 1.0E-9D);
    }

    @Test
    void theyAreMirroredAndNeverMeet() {
        for (float t = 0.0F; t < SqueezePose.TICKS; t += 0.5F) {
            for (double open = 0.0D; open <= 1.0D; open += 0.25D) {
                for (int way : new int[] {-1, 1}) {
                    SqueezePose right = SqueezePose.of(t, t, true, open, way);
                    SqueezePose left = SqueezePose.of(t, t, false, open, way);
                    assertEquals(right.at().x, -left.at().x, 1.0E-9D);
                    assertEquals(right.palm().x, -left.palm().x, 1.0E-9D);
                    assertTrue(right.at().x > 0.3D, "they cross at " + t);
                    assertTrue(right.at().z > 1.2D, "on the lens");
                }
            }
        }
    }

    @Test
    void aSmallerDomainBringsThemTogetherAndANotchGives() {
        assertTrue(SqueezePose.of(9.0F, 9.0F, true, 0.2D, -1).at().x < SqueezePose.of(9.0F, 9.0F, true, 0.9D, -1).at().x);
        assertTrue(SqueezePose.of(9.0F, 3.0F, true, 0.5D, -1).at().x < SqueezePose.of(9.0F, 10.0F, true, 0.5D, -1).at().x, "in");
        assertTrue(SqueezePose.of(9.0F, 3.0F, true, 0.5D, 1).at().x > SqueezePose.of(9.0F, 10.0F, true, 0.5D, 1).at().x, "out");
    }
}
