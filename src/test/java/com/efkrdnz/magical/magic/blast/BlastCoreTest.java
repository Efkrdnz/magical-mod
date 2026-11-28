package com.efkrdnz.magical.magic.blast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicAttribute;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The four axes of a blast are independent, and each of them is held to what it says. */
class BlastCoreTest {
    /** Stone everywhere at or below y 0, air above, bedrock at y -20. */
    private static final BlastCrater.Ground FLAT_STONE = (x, y, z) -> y < -20 ? Float.POSITIVE_INFINITY : y <= 0 ? 6.0F : -1.0F;
    private static final BlastCrater.Ground FLAT_DIRT = (x, y, z) -> y <= 0 ? 0.5F : -1.0F;

    @Test
    void everyAttributeHasANatureAndALook() {
        assertTrue(BlastNature.complete());
        assertTrue(BlastLook.complete());
        Set<Integer> flames = new HashSet<>();
        for (MagicAttribute attribute : MagicAttribute.values()) {
            flames.add(BlastLook.of(attribute).flame());
            BlastNature nature = BlastNature.of(attribute);
            assertEquals(nature.implodes(), nature.chargeTicks() > 0, attribute + ": an implosion and a charge go together");
        }
        assertEquals(MagicAttribute.values().length, flames.size(), "two attributes burn the same colour");
    }

    @Test
    void theSpecClampsWhatItIsGivenAndKeepsTheAxesApart() {
        BlastSpec wild = new BlastSpec(null, Float.NaN, 900.0F, -3.0F, Float.NaN);
        assertEquals(MagicAttribute.ARCANE, wild.attribute());
        assertEquals(0.0F, wild.power());
        assertEquals(BlastSpec.MAX_RADIUS, wild.radius());
        assertEquals(0.0F, wild.destruction());
        assertEquals(BlastSpec.MAX_VISUAL, wild.visualSize(), "a missing visual size follows the radius, clamped");
        BlastSpec spec = new BlastSpec(MagicAttribute.FIRE, 10.0F, 3.0F, 6.0F, 9.0F).withVisualSize(1.5F);
        assertEquals(3.0F, spec.radius());
        assertEquals(6.0F, spec.destruction());
        assertEquals(1.5F, spec.visualSize());
    }

    @Test
    void noDestructionBreaksNothing() {
        assertTrue(BlastCrater.plan(0.5, 0.5, 0.5, 0.0F, 1, FLAT_DIRT).isEmpty());
        assertEquals(0.0F, BlastCrater.reach(0.0F));
    }

    @Test
    void moreDestructionDigsMoreAndStoneStandsBetterThanDirt() {
        int weak = BlastCrater.plan(0.5, 1.0, 0.5, 2.0F, 7, FLAT_STONE).size();
        int strong = BlastCrater.plan(0.5, 1.0, 0.5, 8.0F, 7, FLAT_STONE).size();
        int dirt = BlastCrater.plan(0.5, 1.0, 0.5, 2.0F, 7, FLAT_DIRT).size();
        assertTrue(strong > weak, "destruction 8 dug " + strong + ", 2 dug " + weak);
        assertTrue(dirt > weak, "dirt " + dirt + " should give way more than stone " + weak);
    }

    @Test
    void aCraterNeverPassesWhatCannotBreakNorItsReachAndIsTheSameEveryTime() {
        float destruction = BlastSpec.MAX_DESTRUCTION;
        List<BlastCrater.Cell> cells = BlastCrater.plan(0.5, 1.0, 0.5, destruction, 3, FLAT_DIRT);
        float reach = BlastCrater.reach(destruction);
        for (BlastCrater.Cell cell : cells) {
            double dx = cell.x() + 0.5 - 0.5;
            double dy = cell.y() + 0.5 - 1.0;
            double dz = cell.z() + 0.5 - 0.5;
            assertTrue(Math.sqrt(dx * dx + dy * dy + dz * dz) <= reach + 1.0, "a cell beyond the crater's reach");
            assertTrue(cell.y() <= 0, "air is not broken");
        }
        List<BlastCrater.Cell> bedrocked = BlastCrater.plan(0.5, 1.0, 0.5, destruction, 3,
                (x, y, z) -> y < -2 ? Float.POSITIVE_INFINITY : y <= 0 ? 0.5F : -1.0F);
        assertTrue(bedrocked.stream().allMatch(c -> c.y() >= -2), "a ray went through bedrock");
        assertEquals(cells, BlastCrater.plan(0.5, 1.0, 0.5, destruction, 3, FLAT_DIRT));
        assertTrue(BlastCrater.reach(destruction) <= BlastCrater.MAX_REACH);
    }

    @Test
    void neighbouringRaysAgreeSoTheCraterIsABowlNotAFanOfSlits() {
        // Two directions a ray's width apart never differ by more than a sliver of the range.
        double step = 0.05;
        for (int seed : new int[] {1, 42, -9}) {
            for (double a = 0.0; a < Math.PI * 2.0; a += 0.3) {
                float here = BlastCrater.lobe(seed, Math.cos(a), 0.0, Math.sin(a));
                float next = BlastCrater.lobe(seed, Math.cos(a + step), 0.0, Math.sin(a + step));
                assertTrue(Math.abs(here - next) < 0.12F, "the lobe jumps between neighbouring rays: " + here + " -> " + next);
                assertTrue(here >= 0.0F && here <= 1.0F);
            }
        }
        // A thin soft crust over unbreakable rock: nothing runs out along it past the bowl.
        BlastCrater.Ground crust = (x, y, z) -> y < 0 ? Float.POSITIVE_INFINITY : y == 0 ? 0.5F : -1.0F;
        float destruction = 8.0F;
        for (BlastCrater.Cell cell : BlastCrater.plan(0.5, 1.5, 0.5, destruction, 5, crust)) {
            double flat = Math.hypot(cell.x(), cell.z());
            assertTrue(flat <= BlastCrater.bowl(destruction) * 1.2 + 1.0, "a slit ran out along the crust to " + flat);
        }
    }

    @Test
    void aCraterIsEatenNearestFirst() {
        List<BlastCrater.Cell> cells = BlastCrater.plan(0.5, 1.0, 0.5, 6.0F, 11, FLAT_DIRT);
        double last = -1.0;
        for (BlastCrater.Cell cell : cells) {
            double d = Math.pow(cell.x(), 2) + Math.pow(cell.y() + 0.5 - 1.0, 2) + Math.pow(cell.z(), 2);
            assertTrue(d >= last - 1.0E-9);
            last = d;
        }
    }

    @Test
    void damageFallsToNothingAtTheRadiusAndCoverNeverTakesItAll() {
        assertEquals(20.0F, BlastFalloff.damage(20.0F, 0.0, 6.0F, 1.0F), 1.0E-4F);
        assertEquals(0.0F, BlastFalloff.damage(20.0F, 6.0, 6.0F, 1.0F));
        assertTrue(BlastFalloff.damage(20.0F, 2.0, 6.0F, 1.0F) > BlastFalloff.damage(20.0F, 4.0, 6.0F, 1.0F));
        float hidden = BlastFalloff.damage(20.0F, 0.0, 6.0F, 0.0F);
        assertEquals(20.0F * (1.0F - BlastFalloff.COVER_SHARE), hidden, 1.0E-4F);
        assertEquals(0.0F, BlastFalloff.throwSpeed(1.0F, 1.0, 6.0F, 1.0F, 1.0F), "full knockback resistance throws nothing");
        assertTrue(BlastFalloff.throwSpeed(1.7F, 1.0, 6.0F, 1.0F, 0.0F) > BlastFalloff.throwSpeed(1.0F, 1.0, 6.0F, 1.0F, 0.0F));
    }

    @Test
    void theTimelineRunsInOrderAndBigBlastsRunSlower() {
        BlastTimeline small = new BlastTimeline(1.0F, 0);
        BlastTimeline big = new BlastTimeline(12.0F, 0);
        assertTrue(big.lifeTicks() > small.lifeTicks());
        assertTrue(big.expandTicks() > small.expandTicks());
        for (BlastTimeline t : List.of(small, big)) {
            assertEquals(1.0F, t.flash(0.0F));
            assertEquals(0.0F, t.flash(t.flashTicks() + 0.1F));
            assertTrue(t.fireballRadius(t.expandTicks()) > t.fireballRadius(0.0F));
            assertTrue(t.heat(10.0F) < t.heat(0.0F));
            assertEquals(0.0F, t.smoke(t.lifeTicks()), 1.0E-4F);
            assertTrue(t.smoke(t.lifeTicks() * 0.3F) > 0.0F);
            assertEquals(0.0F, t.shockFade(t.shockTicks() + 1.0F));
            // Nothing drawn leaves the culling box.
            float reach = t.reach();
            for (float age = 0.0F; age <= t.lifeTicks(); age += 0.5F) {
                assertTrue(t.fireballRadius(age) * 1.3F * 1.2F <= reach, "the fireball's halo outgrew the culling box at " + age);
                assertTrue(t.shockRadius(age) * 1.08F <= reach, "the shock outran the culling box at " + age);
                assertTrue(t.groundRadius(age) <= reach, "the ground ring outran the culling box at " + age);
            }
        }
        BlastTimeline charged = new BlastTimeline(3.0F, 16);
        assertEquals(0.0F, charged.charge(-16.0F));
        assertEquals(1.0F, charged.charge(0.0F));
        assertEquals(16 + charged.lifeTicks(), charged.totalTicks());
    }

    @Test
    void theShapeStaysInsideTheFireballItDraws() {
        for (int seed : new int[] {0, 1, -77, 123456}) {
            for (int i = 0; i < BlastShape.LOBES; i++) {
                BlastShape.Piece lobe = BlastShape.lobe(seed, i);
                double out = Math.sqrt(lobe.x() * lobe.x() + lobe.y() * lobe.y() + lobe.z() * lobe.z());
                assertTrue(out + lobe.size() <= 1.3, "lobe " + i + " sticks out of the fireball");
            }
            for (int r = 0; r < BlastShape.RAYS; r++) {
                float[] d = BlastShape.ray(seed, r);
                assertEquals(1.0, Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), 1.0E-4);
            }
        }
        assertFalse(BlastShape.lobe(5, 1).equals(BlastShape.lobe(6, 1)), "the seed shapes the fireball");
    }
}
