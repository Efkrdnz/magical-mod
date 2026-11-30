package com.efkrdnz.magical.client.renderer.space;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleChange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The grid's laws ride on the domain's vertices, and its clock wraps without a jump. */
class SubspaceGridTest {

    @Test
    @DisplayName("twelve laws and the floor fit on a vertex and come back out exactly")
    void everyLawSurvivesTheVertex() {
        assertEquals(12, SpaceRuleCategory.values().length, "a thirteenth category needs bits the vertex does not have");
        java.util.Random random = new java.util.Random(7);
        for (int trial = 0; trial < 500; trial++) {
            int[] codes = new int[12];
            for (int k = 0; k < 12; k++) {
                codes[k] = random.nextInt(SubspaceGrid.CODES);
            }
            int foot = random.nextInt(SubspaceGrid.FOOT_LEVELS);
            SubspaceGrid.Packed packed = SubspaceGrid.pack(codes, foot);
            assertTrue(packed.rgb() >= 0 && packed.rgb() <= 0xFFFFFF);
            assertTrue(packed.phase() >= 0 && packed.phase() <= 255);
            assertTrue(packed.seed() >= 0 && packed.seed() <= 63);
            assertTrue(packed.mode() >= 0 && packed.mode() <= 3);
            assertArrayEquals(codes, SubspaceGrid.unpack(packed));
            assertEquals(foot, SubspaceGrid.footLevelOf(packed));
        }
    }

    @Test
    @DisplayName("a cleared law and an empty slot are the same thing to the grid")
    void restoreIsNoLaw() {
        assertEquals(SubspaceGrid.NONE, SubspaceGrid.code(-1));
        assertEquals(SubspaceGrid.NONE, SubspaceGrid.code(SpaceRuleChange.RESTORE.id()));
        for (SpaceRuleChange change : SpaceRuleChange.values()) {
            if (change != SpaceRuleChange.RESTORE) {
                int code = SubspaceGrid.code(change.id());
                assertTrue(code > 0 && code < SubspaceGrid.CODES, change + " does not fit in three bits");
            }
        }
    }

    @Test
    @DisplayName("the floor is carried close enough for the haze to stand on it at every radius")
    void theFloorIsCloseEnough() {
        for (double radius = 5.0; radius <= 32.0; radius += 0.5) {
            double depth = SubspaceGrid.FOOTPRINT_DROP / radius;
            double carried = SubspaceGrid.footDepth(SubspaceGrid.footLevel(radius));
            assertTrue(Math.abs(carried - depth) <= SubspaceGrid.FOOT_DEEPEST / (SubspaceGrid.FOOT_LEVELS - 1),
                    "R=" + radius + " carries " + carried + " for " + depth);
        }
    }

    @Test
    @DisplayName("everything that moves turns a whole number of times before the clock wraps")
    void theWrapIsSeamless() {
        assertEquals(0, SubspaceGrid.TIME_WRAP % SubspaceGrid.FLOW_PERIOD);
        assertEquals(0, SubspaceGrid.TIME_WRAP % SubspaceGrid.PULSE_PERIOD);
        assertEquals(0, SubspaceGrid.TIME_WRAP % SubspaceGrid.JITTER_PERIOD);
        assertEquals(0, (SubspaceGrid.TIME_WRAP / SubspaceGrid.JITTER_PERIOD) % SubspaceGrid.JITTER_FRAMES);
        // Rates are halves and two of them multiply; a quarter of a cycle count is still whole.
        assertEquals(0, (SubspaceGrid.TIME_WRAP / SubspaceGrid.FLOW_PERIOD) % 4);
        assertEquals(0, (SubspaceGrid.TIME_WRAP / SubspaceGrid.PULSE_PERIOD) % 2);
    }
}
