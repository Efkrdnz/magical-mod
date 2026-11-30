package com.efkrdnz.magical.boss.lacuna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A shrunk body has to feel like a whole one from inside, or the globe is only small. */
class DiminutionTest {

    private static final double JUMP = 0.42;
    private static final double GRAVITY = 0.08;

    private static Map<String, Double> table(double factor) {
        return Diminution.at(factor).stream().collect(Collectors.toMap(Diminution.Scaled::attribute, Diminution.Scaled::multiplier));
    }

    @Test
    @DisplayName("a shrunk jump takes as long and reaches the same share of the body")
    void aJumpIsSelfSimilar() {
        Diminution.Jump whole = Diminution.jump(JUMP, GRAVITY);
        for (double s : new double[] {0.5, 0.25, 0.125, 0.0625}) {
            Map<String, Double> t = table(s);
            Diminution.Jump shrunk = Diminution.jump(JUMP * t.get("jump_strength"), GRAVITY * t.get("gravity"));
            assertEquals(whole.ticks(), shrunk.ticks(), "the airtime changed at " + s);
            assertEquals(whole.apex() * s, shrunk.apex(), 1.0E-9, "the apex is not the same share of the body at " + s);
            // And with the step at s too, a shrunk body still clears what it can step onto.
            assertTrue(shrunk.apex() > 0.6 * t.get("step_height"), "a shrunk jump clears no step at " + s);
        }
    }

    @Test
    @DisplayName("a fall hurts as much as a fall of the same apparent height")
    void aFallIsJudgedInShrunkBlocks() {
        double s = Diminution.GLOBE;
        Map<String, Double> t = table(s);
        for (double apparent : new double[] {2.0, 3.0, 4.0, 10.0, 23.0}) {
            double whole = Diminution.fallDamage(apparent, 3.0, 1.0);
            double shrunk = Diminution.fallDamage(apparent * s, 3.0 * t.get("safe_fall_distance"), t.get("fall_damage_multiplier"));
            assertEquals(whole, shrunk, 1.0E-9, "a fall of " + apparent + " apparent blocks");
        }
    }

    @Test
    @DisplayName("every block-measured attribute is scaled, and the factor stays drawable")
    void everythingInBlocksIsScaled() {
        Map<String, Double> t = table(0.125);
        for (String attribute : new String[] {"scale", "movement_speed", "jump_strength", "gravity", "step_height",
                "block_interaction_range", "entity_interaction_range", "safe_fall_distance"}) {
            assertEquals(0.125, t.get(attribute), 1.0E-12, attribute);
        }
        assertEquals(8.0, t.get("fall_damage_multiplier"), 1.0E-12);
        assertEquals(Diminution.SMALLEST, Diminution.clamp(0.01));
        assertEquals(Diminution.WHOLE, Diminution.clamp(3.0));
        assertEquals(Diminution.WHOLE, Diminution.clamp(Double.NaN));
        assertTrue(table(1.0).values().stream().allMatch(v -> v == 1.0), "a whole body is changed");
    }
}
