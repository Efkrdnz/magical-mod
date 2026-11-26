package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class GenesisNeedlesTest {
    private static final GenesisShape SPIRE = GenesisShape.of("spire", 48.0D, 300.0D, 600, 0.7D);
    private static final MovingGround.Heights GROUND = (x, z) -> 70;

    private static List<GenesisNeedles.Needle> stabs(GenesisNeedles field) {
        return field.needles().stream().filter(GenesisNeedles.Needle::stab).toList();
    }

    @Test
    void aCrowdSharesOneNeedleAndALoneBodyGetsItsOwn() {
        List<double[]> bodies = List.of(new double[] {20.0D, 0.0D}, new double[] {22.0D, 1.5D}, new double[] {21.0D, -2.0D},
                new double[] {-30.0D, 12.0D});
        GenesisNeedles field = GenesisNeedles.of(SPIRE, 48.0D, bodies, List.of());
        List<GenesisNeedles.Needle> stabs = stabs(field);
        assertEquals(2, stabs.size(), "one for the crowd, one for the loner");
        GenesisNeedles.Needle crowd = stabs.get(0);
        for (int i = 0; i < 3; i++) {
            double[] b = bodies.get(i);
            assertTrue(Math.hypot(b[0] - crowd.x(), b[1] - crowd.z()) <= crowd.radius() + 0.8D, "the shared needle takes every body in the crowd");
        }
        assertTrue(crowd.radius() > stabs.get(1).radius(), "and is wider for it");
        for (GenesisNeedles.Needle stab : stabs) {
            assertEquals(GenesisNeedles.STAB_AT, stab.start(), "the stabs come first");
        }
    }

    @Test
    void theFieldKeepsAGapBetweenEveryNeedle() {
        GenesisNeedles field = GenesisNeedles.of(SPIRE, 48.0D, List.of(), List.of());
        List<GenesisNeedles.Needle> all = field.needles();
        assertTrue(all.size() >= 20, "a field of needles: " + all.size());
        for (int i = 0; i < all.size(); i++) {
            GenesisNeedles.Needle a = all.get(i);
            assertTrue(Math.hypot(a.x(), a.z()) >= SPIRE.radius() + a.radius() + GenesisNeedles.GAP - 1.0E-9, "clear of the great spire");
            assertTrue(Math.hypot(a.x(), a.z()) <= field.field(), "inside the field");
            for (int j = i + 1; j < all.size(); j++) {
                GenesisNeedles.Needle b = all.get(j);
                assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) >= a.radius() + b.radius() + GenesisNeedles.GAP - 1.0E-9, "open ground between");
            }
            assertTrue(a.end() + 1 <= field.length(), "every needle is up before the law ends");
        }
    }

    @Test
    void nothingGrowsUnderTheCaster() {
        double[] caster = {-25.0D, 6.0D};
        List<double[]> bodies = List.of(new double[] {-24.0D, 7.0D}, new double[] {30.0D, 0.0D});
        GenesisNeedles field = GenesisNeedles.of(SPIRE, 48.0D, bodies, List.<double[]>of(caster));
        for (GenesisNeedles.Needle n : field.needles()) {
            if (!n.stab()) {
                assertTrue(Math.hypot(n.x() - caster[0], n.z() - caster[1]) >= n.radius() + GenesisNeedles.SPARED, "no needle at the caster");
            }
        }
        assertEquals(1, stabs(field).size(), "a body beside the caster is not stabbed through them");
    }

    @Test
    void theSweepFlattensFirstAndTheNeedlesRiseFromTheFlat() {
        GenesisNeedles field = GenesisNeedles.of(SPIRE, 48.0D, List.<double[]>of(new double[] {20.0D, 4.0D}), List.of());
        PrimordialEdits plan = field.plan(GROUND, (x, z) -> 74, 0, 65, 0, 3_000_000);
        int cut = 0;
        int rock = 0;
        for (int i = 0; i < plan.size(); i++) {
            long cell = plan.cellAt(i);
            int code = PrimordialCell.arg(plan.payloadAt(i));
            int y = BlockPos.getY(cell);
            double d = Math.hypot(BlockPos.getX(cell) + 0.5D, BlockPos.getZ(cell) + 0.5D);
            if (code == GenesisShape.CUT) {
                cut++;
                assertTrue(y >= 65 && y < 70, "the ground is cut down to the aim's height and no further");
                assertTrue(plan.dueAt(i) < GenesisNeedles.STAB_AT, "the sweep is done before the first stab");
            } else if (code <= GenesisShape.BLACKSTONE) {
                rock++;
                assertTrue(plan.dueAt(i) >= GenesisNeedles.STAB_AT, "no needle before the sweep has passed");
                if (d < field.field() - 2.0D) {
                    assertTrue(y >= 59, "the needles stand on the swept ground");
                }
            }
        }
        assertTrue(cut > 20_000, "the field is swept: " + cut);
        assertTrue(rock > 20_000, "and full of needles: " + rock);
        for (int i = 1; i < plan.size(); i++) {
            assertTrue(plan.dueAt(i) >= plan.dueAt(i - 1), "the plan is in time order");
        }
        assertEquals(70, field.swept(70, 65, field.extent() + 1.0D, 0.0D), "the ground past the sweep is untouched");
        assertEquals(65, field.swept(70, 65, 10.0D, 0.0D), "inside it is the aim's height");
    }

    @Test
    void aNeedleTapersToAPointAndRisesFastAtItsFoot() {
        GenesisNeedles.Needle n = new GenesisNeedles.Needle(0.5D, 0.5D, 4.0D, 40, 30, 16, 0.0D, 0.0D, false);
        assertTrue(n.section(0) > n.radius(), "the foot flares into the ground");
        assertTrue(n.section(10) < n.radius(), "then tapers");
        assertTrue(n.section(39) < 0.3D, "to a point at the tip");
        GenesisNeedles.Needle bent = new GenesisNeedles.Needle(0.5D, 0.5D, 4.0D, 40, 30, 16, 6.0D, 0.0D, false);
        assertEquals(0.5D, bent.centreX(0), 1.0E-9, "the foot stands straight");
        assertTrue(bent.centreX(39) > 6.0D, "the tip leans its full lean");
        assertTrue(bent.centreX(10) - bent.centreX(0) < 0.5D, "the bend is in the upper reach");
        assertTrue(n.due(19) - n.start() < n.rise() / 2, "the first half is up in under half the time");
        assertEquals(n.end(), n.due(39), "the tip arrives at the end");
    }
}
