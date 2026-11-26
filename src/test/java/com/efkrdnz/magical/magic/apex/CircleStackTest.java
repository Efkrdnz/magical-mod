package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class CircleStackTest {
    private static final double EPS = 1.0E-6D;

    @Test
    void theAxisIsVertical() {
        CircleStack stack = new CircleStack(new Vec3(4, 64, 8), 367, 100);
        assertEquals(new Vec3(0, 1, 0), stack.axis());
        assertEquals(0.0D, stack.distanceToAxis(new Vec3(4, 200, 8)), EPS);
    }

    @Test
    void theFiveSealsHangUnderTheTopAndShrinkDownward() {
        CircleStack stack = new CircleStack(new Vec3(4, 64, 8), 367, 100);
        assertEquals(5, CircleStack.SEAL_DROP.length);
        assertEquals(5, CircleStack.SEAL_RADIUS.length);
        assertEquals(367.0D, stack.sealCentre(0).y, EPS);
        assertEquals(303.0D, stack.sealCentre(4).y, EPS);
        assertEquals(100.0D, stack.sealRadius(0), EPS);
        assertEquals(18.0D, stack.sealRadius(4), EPS);
        for (int i = 1; i < 5; i++) {
            assertTrue(stack.sealRadius(i) < stack.sealRadius(i - 1));
        }
    }

    @Test
    void theCapsuleRunsFromUnderTheAnchorToTheTop() {
        CircleStack stack = new CircleStack(new Vec3(0, 64, 0), 367, 100);
        assertTrue(stack.capsuleContains(new Vec3(9.9D, 65, 0), 10, 24));
        assertFalse(stack.capsuleContains(new Vec3(10.1D, 65, 0), 10, 24));
        assertTrue(stack.capsuleContains(new Vec3(0, 40, 0), 10, 24));
        assertFalse(stack.capsuleContains(new Vec3(0, 39, 0), 10, 24));
        assertFalse(stack.capsuleContains(new Vec3(0, 368, 0), 10, 24));
    }
}
