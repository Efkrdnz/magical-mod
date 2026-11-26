package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The Great Puppet's figure and how its strings hold it. */
class GiantTest {
    private static GiantPose.Frame standing(int cut) {
        return new GiantPose.Frame(200.0D, 1.0D, 0.0D, 0.0D, GiantPose.Action.NONE, 0.0D, Vec3.ZERO, cut);
    }

    @Test
    void tooLittleGroundRaisesNothingAndEnoughRaisesTheTallest() {
        assertNull(GiantPlan.of(GiantPlan.LEAST - 1));
        assertNotNull(GiantPlan.of(GiantPlan.LEAST));
        GolemPlan most = GiantPlan.of(GiantPlan.MOST);
        assertEquals(GiantPlan.TALLEST, most.height());
        assertTrue(most.cells().size() <= GiantPlan.MOST);
        assertTrue(GiantPlan.blocks(GiantPlan.TALLEST) <= GiantPlan.MOST, "the tallest does not fit in the most");
    }

    @Test
    void itNeverTakesMoreThanItWasGivenAndGrowsWithIt() {
        int last = 0;
        for (int blocks = GiantPlan.LEAST; blocks <= GiantPlan.MOST; blocks += 37) {
            GolemPlan plan = GiantPlan.of(blocks);
            assertTrue(plan.cells().size() <= blocks, blocks + " blocks made " + plan.cells().size());
            assertTrue(plan.height() >= last, "a giant of more blocks is shorter");
            last = plan.height();
        }
    }

    @Test
    void eightStringsOrTheHeadAndTrunkBringItDown() {
        assertFalse(GiantPose.fallen(0));
        assertFalse(GiantPose.fallen(0b1111_1100));
        assertTrue(GiantPose.fallen(0xFF0));
        assertTrue(GiantPose.fallen(0b11));
        assertFalse(GiantPose.fallen(0b01));
    }

    @Test
    void everyStringCutLeavesOneFewer() {
        GolemPlan plan = GiantPlan.of(GiantPlan.MOST);
        Map<Part, GiantPose.Box> boxes = GiantPose.boxes(plan);
        for (int n = 0; n <= GiantPose.THREADS; n++) {
            int cut = (1 << n) - 1;
            GiantPose.Frame frame = standing(cut);
            assertEquals(GiantPose.THREADS - n, GiantPose.of(boxes, frame).threads(boxes, frame, plan.height()).size());
        }
        for (Part part : Part.values()) {
            assertFalse(GiantPose.hangs(part, 0));
            assertTrue(GiantPose.hangs(part, (1 << GiantPose.THREADS) - 1));
        }
    }

    @Test
    void itsStringsRunFromTheSkyDownToIt() {
        GolemPlan plan = GiantPlan.of(GiantPlan.MOST);
        Map<Part, GiantPose.Box> boxes = GiantPose.boxes(plan);
        GiantPose.Frame frame = standing(0);
        for (GiantPose.Thread thread : GiantPose.of(boxes, frame).threads(boxes, frame, plan.height())) {
            assertTrue(thread.top().y > plan.height(), "a string hangs from under the figure's head");
            assertTrue(thread.top().y > thread.bottom().y);
        }
    }

    @Test
    void aTurnTurnsWhatItIsAskedToAndKeepsLengths() {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 ahead = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 v = new Vec3(0.3D, 2.0D, -0.7D);
        assertEquals(0.0D, GiantPose.turned(up, ahead, up).distanceTo(ahead), 1.0E-9D);
        assertEquals(v.length(), GiantPose.turned(up, ahead, v).length(), 1.0E-9D);
        assertEquals(0.0D, GiantPose.turned(up, up, v).distanceTo(v), 1.0E-9D);
        Vec3 down = new Vec3(0.0D, -1.0D, 0.0D);
        assertEquals(0.0D, GiantPose.turned(up, down, up).distanceTo(down), 1.0E-9D);
    }

    @Test
    void itsOwnFrameAndTheWorldAreOneAnother() {
        Vec3 at = new Vec3(10.0D, 64.0D, -3.0D);
        Vec3 local = new Vec3(2.0D, 5.0D, 7.0D);
        for (float yaw = -180.0F; yaw <= 180.0F; yaw += 45.0F) {
            Vec3 world = GiantPose.world(local, at, yaw);
            assertEquals(0.0D, GiantPose.local(world, at, yaw).distanceTo(local), 1.0E-6D);
        }
    }
}
