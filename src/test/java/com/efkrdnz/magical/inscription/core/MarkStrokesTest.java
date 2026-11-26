package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MarkStrokesTest {
    private static String print(List<float[]> lines) {
        Set<String> each = new java.util.TreeSet<>();
        for (float[] line : lines) {
            each.add(String.format("%.2f %.2f %.2f %.2f", line[0], line[1], line[2], line[3]));
        }
        return each.toString();
    }

    @Test
    void everyMarkIsDrawnAsNoOtherIs() {
        Set<String> seen = new HashSet<>();
        for (MarkKind kind : MarkKind.values()) {
            for (int value = kind.least(); value <= kind.most(); value++) {
                boolean drawn = kind == MarkKind.INDUCTOR || kind == MarkKind.JUNCTION || kind == MarkKind.GAP || value == kind.least();
                if (kind != MarkKind.LETTER && kind != MarkKind.CONDUIT && drawn) {
                    assertTrue(seen.add(print(MarkStrokes.icon(Mark.of(kind, Facing.EAST, value)))), kind + " " + value);
                }
            }
        }
        assertTrue(seen.add(print(MarkStrokes.icon(Mark.contact(Trigger.BUTTON, true, Facing.EAST)))));
        assertTrue(seen.add(print(MarkStrokes.icon(Mark.conduit(5)))));
    }

    @Test
    void everyFacingIsItsOwnPicture() {
        for (MarkKind kind : MarkKind.values()) {
            if (kind.metal() || kind == MarkKind.CONDUIT) {
                continue;
            }
            Set<String> seen = new HashSet<>();
            for (Facing facing : Facing.values()) {
                seen.add(print(MarkStrokes.icon(Mark.of(kind, facing, kind.least()))));
            }
            assertTrue(seen.size() >= 2, kind + " has " + seen.size());
        }
    }

    @Test
    void everyLineIsInsideItsCell() {
        for (MarkKind kind : MarkKind.values()) {
            for (int value = kind.least(); value <= Math.min(kind.most(), 20); value++) {
                for (Facing facing : Facing.values()) {
                    for (float[] line : MarkStrokes.icon(Mark.of(kind, facing, value))) {
                        for (float at : line) {
                            assertTrue(at >= -1.0E-4F && at <= 1.0001F, kind + " " + value + " " + at);
                        }
                    }
                }
            }
        }
    }

    @Test
    void aLineMeetsTheEdgeWhereAPortIs() {
        for (MarkKind kind : MarkKind.values()) {
            for (Facing facing : Facing.values()) {
                Mark mark = Mark.of(kind, facing, kind.least());
                if (kind == MarkKind.CONDUIT || kind == MarkKind.END || kind == MarkKind.LINK || kind == MarkKind.LETTER) {
                    continue;
                }
                for (Facing way : Facing.values()) {
                    float x = 0.5F + way.dx() * 0.5F;
                    float y = 0.5F + way.dy() * 0.5F;
                    boolean meets = MarkStrokes.icon(mark).stream().anyMatch(line ->
                            near(line[0], x) && near(line[1], y) || near(line[2], x) && near(line[3], y));
                    assertTrue(meets == (mark.role(way) != PortRole.NONE), kind + " " + facing + " " + way);
                }
            }
        }
    }

    @Test
    void aContactShowsWhetherItIsShut() {
        Design design = Design.empty(PlateKind.SLAB).put(0, Mark.contact(Trigger.SWITCH, false, Facing.EAST));
        assertFalse(print(MarkStrokes.of(design, 0, true)).equals(print(MarkStrokes.of(design, 0, false))));
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 1.0E-3F;
    }
}
