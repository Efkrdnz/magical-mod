package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.Slice.Corner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A face cut by a plane, and the outline of what was cut. */
class SliceTest {
    private static final List<Corner> SQUARE = List.of(new Corner(new Vec3(0, 0, 0), 0, 0), new Corner(new Vec3(1, 0, 0), 1, 0),
            new Corner(new Vec3(1, 1, 0), 1, 1), new Corner(new Vec3(0, 1, 0), 0, 1));

    private static double area(List<Corner> polygon) {
        Vec3 all = Vec3.ZERO;
        for (int i = 1; i + 1 < polygon.size(); i++) {
            all = all.add(polygon.get(i).at().subtract(polygon.getFirst().at()).cross(polygon.get(i + 1).at().subtract(polygon.getFirst().at())));
        }
        return all.length() * 0.5D;
    }

    @Test
    void theTwoSidesOfACutAreTheWholeOfIt() {
        for (double angle = 0.0D; angle < 6.2D; angle += 0.37D) {
            Slice cut = Slice.through(new Vec3(0.4D, 0.55D, 0.0D), new Vec3(Math.cos(angle), Math.sin(angle), 0.0D));
            List<Corner> here = cut.keep(SQUARE);
            List<Corner> there = cut.other().keep(SQUARE);
            assertEquals(1.0D, area(here) + area(there), 1.0E-6D);
            for (Corner corner : here) {
                assertTrue(cut.past(corner.at()) > -1.0E-4D);
                assertEquals(corner.at().x, corner.u(), 1.0E-9D, "its picture slid");
                assertEquals(corner.at().y, corner.v(), 1.0E-9D);
            }
        }
    }

    @Test
    void whatIsNotCutIsAllThereOrNotAtAll() {
        Slice far = Slice.through(new Vec3(0.0D, 2.0D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D));
        assertEquals(List.of(), far.keep(SQUARE));
        assertEquals(SQUARE, far.other().keep(SQUARE));
        // One it only touches along an edge is on one side of it.
        Slice edge = Slice.through(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D));
        assertEquals(List.of(), edge.keep(SQUARE));
        assertEquals(1.0D, area(edge.other().keep(SQUARE)), 1.0E-9D);
    }

    @Test
    void theOutlineHasEveryPointAndNoMore() {
        Slice cut = Slice.through(Vec3.ZERO, new Vec3(0.0D, 1.0D, 0.0D));
        List<Vec3> points = new ArrayList<>(List.of(new Vec3(0, 0, 0), new Vec3(1, 0, 1), new Vec3(1, 0, 0), new Vec3(0.5, 0, 0), new Vec3(0, 0, 1), new Vec3(0.4, 0, 0.6), new Vec3(1, 0, 1)));
        List<Vec3> outline = cut.outline(points);
        assertEquals(4, outline.size(), "" + outline);
        assertEquals(1.0D, area(outline.stream().map(point -> new Corner(point, 0, 0)).toList()), 1.0E-9D);
        assertEquals(List.of(), cut.outline(List.of(new Vec3(0, 0, 0), new Vec3(1, 0, 0), new Vec3(2, 0, 0))), "a line is nothing to close");
        assertEquals(List.of(), cut.outline(List.of()));
    }
}
