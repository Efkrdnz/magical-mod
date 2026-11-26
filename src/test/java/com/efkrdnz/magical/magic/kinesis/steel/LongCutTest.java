package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class LongCutTest {
    private static final Vec3 FEET = new Vec3(0.5D, 64.0D, 0.5D);
    private static final Vec3 LEVEL = new Vec3(0.0D, 0.0D, 1.0D);

    private static AABB body(double x, double y, double z) {
        return new AABB(x - 0.3D, y, z - 0.3D, x + 0.3D, y + 1.8D, z + 0.3D);
    }

    @Test
    void allOfItIsAHundredBlocksAndOneSwordIsForty() {
        assertEquals(100.0D, LongCut.length(1.0D, 12), 1.0E-9);
        assertEquals(45.0D, LongCut.length(1.0D, 1), 1.0E-9);
        assertTrue(LongCut.length(0.0D, 12) < 9.0D);
        assertEquals(1.0D, LongCut.charge(LongCut.FALLS_AT), 1.0E-9);
        assertEquals(0.5D, LongCut.charge(LongCut.FULL / 2), 1.0E-9);
    }

    @Test
    void itHangsOnlyWhenItIsWorthAnswering() {
        assertEquals(LongCut.HANGS, LongCut.of(FEET, LEVEL, 60.0D, 0.5D).hangs());
        assertTrue(LongCut.of(FEET, LEVEL, 10.0D, 0.1D).hangs() < LongCut.HANGS);
    }

    @Test
    void itFallsFromOverheadToWhereItWasLookedAt() {
        LongCut cut = LongCut.of(FEET, new Vec3(0.0D, -0.1D, 1.0D).normalize(), 60.0D, 1.0D);
        assertTrue(cut.angle(0) > Math.PI * 0.5D, "it is not raised");
        assertEquals(cut.dip(), cut.angle(cut.lands()), 1.0E-9);
        for (int t = 0; t < cut.lands(); t++) {
            assertTrue(cut.angle(t + 1) <= cut.angle(t) + 1.0E-9, "it goes back up at " + t);
            assertEquals(0.0D, cut.blade(t).dot(cut.edge(t)), 1.0E-9);
        }
        assertTrue(cut.edge(cut.lands()).y < -0.9D, "it lands on its back");
        assertTrue(LongCut.of(FEET, new Vec3(0.0D, -1.0D, 0.0D), 60.0D, 1.0D).dip() > -0.6D, "it is dug under its wielder");
    }

    @Test
    void whatStandsInItsPlaneIsMetOnceAndWhatStandsBesideItIsNot() {
        LongCut cut = LongCut.of(FEET, LEVEL, 60.0D, 1.0D);
        for (double z : new double[] {3.0D, 10.0D, 40.0D, 55.0D}) {
            int met = 0;
            for (int t = 0; t < cut.lands(); t++) {
                met += cut.meets(body(0.5D, 64.0D, z), t, t + 1) ? 1 : 0;
            }
            assertTrue(met >= 1, "not met at " + z);
        }
        for (int t = 0; t < cut.lands(); t++) {
            assertFalse(cut.meets(body(6.0D, 64.0D, 20.0D), t, t + 1), "beside it");
            assertFalse(cut.meets(body(0.5D, 64.0D, 70.0D), t, t + 1), "past its point");
            assertFalse(cut.meets(body(0.5D, 64.0D, -3.0D), t, t + 1), "behind its wielder");
        }
    }

    @Test
    void whatIsInTheAirIsMetBeforeItLands() {
        LongCut cut = LongCut.of(FEET, LEVEL, 60.0D, 1.0D);
        int first = -1;
        for (int t = 0; t < cut.lands() && first < 0; t++) {
            first = cut.meets(body(0.5D, 90.0D, 20.0D), t, t + 1) ? t : -1;
        }
        assertTrue(first >= cut.hangs() && first < cut.lands() - 1, "met at " + first);
    }

    @Test
    void theCutRunsOutAlongItOnceIntoEveryColumnAndNeverUnderItsWielder() {
        LongCut cut = LongCut.of(FEET, new Vec3(1.0D, 0.0D, 0.7D).normalize(), 100.0D, 1.0D);
        Set<List<Integer>> seen = new HashSet<>();
        double from = 0.0D;
        int all = 0;
        for (int t = cut.lands(); t <= cut.lands() + LongCut.RUNS; t++) {
            double to = cut.cutTo(t + 1);
            for (LongCut.Column column : cut.columns(from, to)) {
                seen.add(List.of(column.x(), column.z()));
                all++;
                assertTrue(column.along() >= LongCut.FROM);
            }
            from = to;
        }
        assertEquals(100.0D, from, 1.0E-6);
        assertTrue(seen.size() > 200 && seen.size() < 420, seen.size() + " columns");
        assertTrue(all - seen.size() < seen.size() / 5, "columns are asked for over and over");
        assertTrue(cut.depth(4.0D) > 6.0D && cut.depth(100.0D) < 2.0D);
        assertEquals(1, LongCut.of(FEET, LEVEL, 10.0D, 0.0D).wide());
        assertEquals(3, cut.wide());
        // All of it, at its deepest with a wall over it here and there, fits what may be cut.
        double volume = seen.stream().mapToDouble(each -> 5.0D).sum();
        assertTrue(volume < LongCut.CAP, "flat ground alone is " + volume);
    }

    @Test
    void theHandsHoldItOneUnderTheOtherAndOutOfTheWay() {
        for (double charge = 0.0D; charge <= 1.0D; charge += 0.25D) {
            for (int t = 0; t < LongCut.FALLS_AT; t++) {
                LongPose pose = LongPose.grown(t, charge);
                assertEquals(1.0D, pose.blade().length(), 1.0E-6);
                assertEquals(0.0D, pose.blade().dot(pose.edge()), 1.0E-6);
                assertTrue(pose.second(1.0D).y < pose.grip().y, "the lower hand is the upper");
                if (t > 12) {
                    assertTrue(pose.grip().x > 0.5D, "it is before the eyes");
                    assertTrue(pose.blade().y > 0.8D, "it is not raised");
                }
            }
        }
    }

    @Test
    void thePictureIsPartedWhenItLandsAndShutAgain() {
        LongCut cut = LongCut.of(Vec3.ZERO, new Vec3(0.0D, 0.0D, 1.0D), 60.0D, 1.0D);
        assertEquals(0.0D, PartedPicture.of(cut, cut.hangs() - 1.0D, 0.0D, false).slide(), 1.0E-9);
        PartedPicture open = PartedPicture.of(cut, cut.lands() + 4.0D, 0.0D, false);
        assertTrue(open.slide() > 0.07D && open.slide() < 0.12D, "it slid " + open.slide());
        assertTrue(open.gap() > 0.0D && open.gap() < open.slide(), "it is drawn apart " + open.gap());
        assertEquals(1.0D, open.seen(), 1.0E-9);
        assertEquals(0.0D, PartedPicture.of(cut, cut.lands() + 4.0D, 30.0D, false).seen(), 1.0E-9);
        assertTrue(PartedPicture.of(cut, cut.lands() + 4.0D, 0.0D, true).slide() < 0.3D * open.slide(), "reduced motion is not");
        assertEquals(0.0D, PartedPicture.of(cut, cut.lands() + LongCut.PARTED + 0.01D, 0.0D, true).slide(), 1.0E-9);
        assertTrue(Math.abs(PartedPicture.of(cut, cut.lands() + LongCut.PARTED - 0.01D, 0.0D, false).slide()) < 0.002D, "it jumps shut");
        LongCut small = LongCut.of(Vec3.ZERO, new Vec3(0.0D, 0.0D, 1.0D), 5.0D, 0.0D);
        assertTrue(PartedPicture.of(small, small.lands() + 4.0D, 0.0D, false).slide() < 0.5D * open.slide(), "a small one parts as much");
    }
}
