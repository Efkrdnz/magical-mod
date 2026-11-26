package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * The drawn beam is the volume that hits. {@code FinalJudgementRenderer} draws a prism of
 * {@link FinalJudgement#PRISM_SIDES} sides from the top to the anchor with its vertices at the core
 * radius; a vertex just inside must be inside {@link CircleStack#capsuleContains} and one just outside
 * must not, at every height and radius. And the top stands over the world, so the beam falls from
 * above anything that can be built.
 */
class FinalJudgementSilhouetteTest {
    private static final double EPS = 1.0E-3D;

    @Test
    void everyPrismVertexSitsOnTheCapsuleThatHits() {
        for (double radius : new double[] {60.0D, 100.0D, 150.0D}) {
            for (int tick : new int[] {70, 170, 270}) {
                Vec3 anchor = new Vec3(3.5D, 64.0D, -7.5D);
                CircleStack stack = new CircleStack(anchor, FinalJudgement.top(319), radius);
                double core = FinalJudgement.coreRadius(radius, FinalJudgement.DEFAULT, tick);
                for (double height = 0.0D; anchor.y + height <= stack.top(); height += 20.0D) {
                    for (int side = 0; side < FinalJudgement.PRISM_SIDES; side++) {
                        double angle = Math.PI * 2.0D * side / FinalJudgement.PRISM_SIDES;
                        Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                        Vec3 centre = anchor.add(0.0D, height, 0.0D);
                        assertTrue(stack.capsuleContains(centre.add(out.scale(core - EPS)), core, FinalJudgement.CORE_BELOW),
                                "a drawn vertex is outside the core at " + height);
                        assertFalse(stack.capsuleContains(centre.add(out.scale(core + EPS)), core, FinalJudgement.CORE_BELOW),
                                "the core hits past the drawn prism at " + height);
                    }
                }
            }
        }
    }

    @Test
    void theTopStandsOverTheHighestBlock() {
        for (int maxY : new int[] {127, 255, 319}) {
            assertTrue(FinalJudgement.top(maxY) >= maxY, "the beam starts under the build limit at " + maxY);
        }
    }
}
