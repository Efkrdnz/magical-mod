package com.efkrdnz.magical.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The Manipulate Space selector laid out on paper, the way the codex and the shape editor are.
 *
 * <p>The overlap half is the cheap version of a screenshot. The window half is the part that could
 * not be found by reading a diff, and it has already earned its keep: the first version of this
 * layout centred a short list on the index row, which reads perfectly well until the list is as
 * long as the window. A five-entry target list in a five-row window could only ever show three of
 * its entries. {@code everyEntryOfAShortListIsReachable} is that failure, kept.
 */
class SpaceManipulationLayoutTest {

    /** Every GUI size the game can hand the overlay, from vanilla's floor upward. */
    private static final int[][] SIZES = {
        {320, 240}, {427, 240}, {432, 243}, {480, 270}, {560, 315}, {640, 360}, {854, 480}, {960, 540},
    };

    private static String describe(Rect r) {
        return "[" + r.x() + "," + r.y() + " .. " + r.right() + "," + r.bottom() + "]";
    }

    @Test
    void nothingDrawnOverlapsAnythingElse() {
        for (int[] size : SIZES) {
            List<Rect> rects = SpaceManipulationLayout.panelRects(size[0], size[1]);
            for (int i = 0; i < rects.size(); i++) {
                for (int j = i + 1; j < rects.size(); j++) {
                    Rect a = rects.get(i);
                    Rect b = rects.get(j);
                    assertTrue(!a.overlaps(b), a.name() + " overlaps " + b.name() + " at "
                            + size[0] + "x" + size[1] + ": " + describe(a) + " vs " + describe(b));
                }
            }
        }
    }

    @Test
    void theBlockHoldsEverythingDrawnInIt() {
        for (int[] size : SIZES) {
            Rect block = new Rect("block", 0, 0,
                    SpaceManipulationLayout.panelWidth(size[0]), SpaceManipulationLayout.panelHeight(size[1]));
            for (Rect rect : SpaceManipulationLayout.panelRects(size[0], size[1])) {
                assertTrue(block.contains(rect), rect.name() + " escapes the block at "
                        + size[0] + "x" + size[1] + ": " + describe(rect) + " outside " + describe(block));
            }
        }
    }

    @Test
    void theScreenHoldsTheBlock() {
        for (int[] size : SIZES) {
            Rect screen = new Rect("screen", 0, 0, size[0], size[1]);
            Rect block = SpaceManipulationLayout.panel(size[0], size[1]);
            assertTrue(screen.contains(block), "the block escapes a " + size[0] + "x" + size[1]
                    + " screen: " + describe(block) + " outside " + describe(screen));
        }
    }

    /** A row has to be able to hold the longest label the game will put in it. */
    @Test
    void theWidestColumnHoldsTheLongestOperationLabel() {
        // "Attract to Boundary", the longest string in space.magical.operation.*, measures about
        // 102px in the default font. Measuring it needs the game, so the budget is pinned instead:
        // if someone narrows a column, this says so before a screenshot does.
        assertTrue(SpaceManipulationLayout.textWidth(480) >= 104,
                "a full-width column only has " + SpaceManipulationLayout.textWidth(480)
                        + "px of text, which clips the longest operation label");
        assertTrue(SpaceManipulationLayout.textWidth(320) >= 80,
                "even the narrowest column should hold an ordinary label");
    }

    /** Every list length the game actually produces, plus the degenerate ends. */
    private static final int[] LIST_SIZES = {1, 2, 3, 4, 5, 6, 12};

    @Test
    void theSelectionAlwaysSitsOnTheIndexRow() {
        for (int[] size : SIZES) {
            int index = SpaceManipulationLayout.indexRow(size[1]);
            for (int listSize : LIST_SIZES) {
                for (int selected = 0; selected < listSize; selected++) {
                    assertEquals(selected, SpaceManipulationLayout.entryAt(listSize, selected, index, index),
                            "the index row of a " + listSize + "-entry list at " + size[0] + "x" + size[1]
                                    + " is not the selection");
                }
            }
        }
    }

    /**
     * The window a list gets sits inside the rows its strip has. Without this, a window placed to
     * put the selection on the index row can hang off the end of the strip and take entries with
     * it.
     */
    @Test
    void everyWindowSitsInsideItsStrip() {
        for (int[] size : SIZES) {
            int rows = SpaceManipulationLayout.rows(size[1]);
            for (int listSize : LIST_SIZES) {
                int visible = SpaceManipulationLayout.visibleRows(listSize, rows);
                int top = SpaceManipulationLayout.windowTop(size[1], visible);
                assertTrue(top >= 0, "a " + listSize + "-entry window starts above its strip at row " + top);
                assertTrue(top + visible <= rows, "a " + listSize + "-entry window runs "
                        + (top + visible - rows) + " rows past the bottom of a " + rows + "-row strip");
                Rect strip = SpaceManipulationLayout.list(size[0], size[1], SpaceManipulationLayout.COL_RULE);
                Rect window = SpaceManipulationLayout.window(size[0], size[1], SpaceManipulationLayout.COL_RULE, listSize);
                assertTrue(strip.contains(window), "the window escapes its strip at " + size[0] + "x" + size[1]
                        + ": " + describe(window) + " outside " + describe(strip));
            }
        }
    }

    /**
     * Scrolling a short list all the way round shows every entry. This is the regression: centring
     * a five-entry list on the index row of a five-row window left entries three and four off the
     * bottom of the strip at every selection, so they were never drawn at all.
     */
    @Test
    void everyEntryOfAShortListIsReachable() {
        for (int[] size : SIZES) {
            int rows = SpaceManipulationLayout.rows(size[1]);
            int index = SpaceManipulationLayout.indexRow(size[1]);
            for (int listSize : LIST_SIZES) {
                int visible = SpaceManipulationLayout.visibleRows(listSize, rows);
                int top = SpaceManipulationLayout.windowTop(size[1], visible);
                Set<Integer> drawn = new HashSet<>();
                for (int selected = 0; selected < listSize; selected++) {
                    for (int visibleRow = top; visibleRow < top + visible; visibleRow++) {
                        drawn.add(SpaceManipulationLayout.entryAt(listSize, selected, index, visibleRow));
                    }
                }
                assertEquals(listSize, drawn.size(), "a " + listSize + "-entry list at "
                        + size[0] + "x" + size[1] + " only ever draws " + drawn.size() + " of its entries");
            }
        }
    }

    /**
     * No window ever shows the same entry twice. A window is never wider than its list, so a
     * rotation cannot come round; this is the assertion that says so for every length at once.
     */
    @Test
    void noWindowEverPrintsAnEntryTwice() {
        for (int[] size : SIZES) {
            int rows = SpaceManipulationLayout.rows(size[1]);
            int index = SpaceManipulationLayout.indexRow(size[1]);
            for (int listSize : LIST_SIZES) {
                int visible = SpaceManipulationLayout.visibleRows(listSize, rows);
                int top = SpaceManipulationLayout.windowTop(size[1], visible);
                for (int selected = 0; selected < listSize; selected++) {
                    Set<Integer> seen = new HashSet<>();
                    for (int visibleRow = top; visibleRow < top + visible; visibleRow++) {
                        int entry = SpaceManipulationLayout.entryAt(listSize, selected, index, visibleRow);
                        assertTrue(entry >= 0 && entry < listSize, "a window left a hole at row " + visibleRow);
                        assertTrue(seen.add(entry), "entry " + entry + " of a " + listSize
                                + "-entry list appears twice in one window at selection " + selected);
                    }
                    assertEquals(visible, seen.size(), "a " + listSize + "-entry list should fill all "
                            + visible + " of its window rows");
                }
            }
        }
    }

    /** A list that fits is shown whole, so nobody scrolls a list they can already see. */
    @Test
    void aListThatFitsIsShownWhole() {
        int rows = SpaceManipulationLayout.ROWS_TALL;
        for (int listSize = 1; listSize <= rows; listSize++) {
            assertEquals(listSize, SpaceManipulationLayout.visibleRows(listSize, rows),
                    "a " + listSize + "-entry list fits in " + rows + " rows and should be shown whole");
        }
        assertEquals(rows, SpaceManipulationLayout.visibleRows(SpaceRuleCategory.values().length, rows),
                "a list longer than the window should fill it exactly");
    }

    /** A list longer than the window wraps, and still never repeats inside one window. */
    @Test
    void aLongListWrapsWithoutRepeatingInsideTheWindow() {
        int rows = SpaceManipulationLayout.ROWS_TALL;
        int index = rows / 2;
        int listSize = SpaceRuleCategory.values().length;
        for (int selected = 0; selected < listSize; selected++) {
            Set<Integer> seen = new HashSet<>();
            for (int visibleRow = 0; visibleRow < rows; visibleRow++) {
                int entry = SpaceManipulationLayout.entryAt(listSize, selected, index, visibleRow);
                assertTrue(entry >= 0 && entry < listSize, "a wrapped window left a hole at row " + visibleRow);
                assertTrue(seen.add(entry), "entry " + entry + " appears twice in one window at selection " + selected);
            }
        }
    }

    /** Both ends of the wrap are continuous: the row above the first entry is the last one. */
    @Test
    void theWrapIsContinuousAtBothEnds() {
        int rows = SpaceManipulationLayout.ROWS_TALL;
        int listSize = SpaceRuleCategory.values().length;
        int index = rows / 2;
        assertEquals(listSize - 1, SpaceManipulationLayout.entryAt(listSize, 0, index, index - 1),
                "the row above the first category is not the last one");
        assertEquals(0, SpaceManipulationLayout.entryAt(listSize, listSize - 1, index, index + 1),
                "the row below the last category is not the first one");
    }

    /**
     * The glide starts a whole stride away and lands on zero, in the direction the selection moved.
     *
     * <p>The sign is the whole point: get it backwards and the column visibly runs the wrong way,
     * which looks like a physics bug rather than the sign error it is.
     */
    @Test
    void theGlideStartsAStrideAwayAndLandsOnZero() {
        float glide = 3.5F;
        for (int steps : new int[] {-1, 1}) {
            float start = SpaceManipulationLayout.slideOffset(steps, 0.0F, glide);
            assertEquals(steps * SpaceManipulationLayout.ROW_STRIDE, start, 0.001F,
                    "a move of " + steps + " should start one stride out");
            assertEquals(0.0F, SpaceManipulationLayout.slideOffset(steps, glide, glide), 0.001F,
                    "a move of " + steps + " should land on zero");
            assertEquals(0.0F, SpaceManipulationLayout.slideOffset(steps, glide * 4.0F, glide), 0.001F,
                    "a settled column should stay settled");
            float mid = Math.abs(SpaceManipulationLayout.slideOffset(steps, glide * 0.5F, glide));
            assertTrue(mid > 0.0F && mid < SpaceManipulationLayout.ROW_STRIDE,
                    "half way through, a move of " + steps + " should be part way home, not " + mid);
        }
        assertEquals(0.0F, SpaceManipulationLayout.slideOffset(0, 0.0F, glide), 0.001F, "a still column must not move");
        assertEquals(0.0F, SpaceManipulationLayout.slideOffset(1, 0.0F, 0.0F), 0.001F,
                "reduced motion must not glide at all");
    }

    /**
     * A grown label never reaches out of its own column.
     *
     * <p>This is the assertion the whole effect rests on. The chosen word is the only thing drawn
     * at another size, and it is grown by a ratio rather than a fixed factor precisely so that
     * "Attract to Boundary" - already almost as wide as its column - barely grows while "Mass"
     * grows all it is allowed. A fixed factor would put the long one through its neighbour.
     */
    @Test
    void aGrownLabelNeverReachesOutOfItsColumn() {
        for (int[] size : SIZES) {
            int columnWidth = SpaceManipulationLayout.columnWidth(size[0]);
            for (int labelWidth = 1; labelWidth <= SpaceManipulationLayout.textWidth(size[0]); labelWidth++) {
                float scale = SpaceManipulationLayout.selectedScale(labelWidth, columnWidth);
                assertTrue(scale >= 1.0F, "a chosen word must never shrink: " + scale);
                assertTrue(scale <= SpaceManipulationLayout.SELECTED_SCALE_MAX,
                        "a chosen word grew past the cap: " + scale);
                assertTrue(labelWidth * scale <= columnWidth + 0.001F,
                        "a " + labelWidth + "px label grown by " + scale + " is "
                                + (labelWidth * scale) + "px, past its " + columnWidth + "px column");
            }
        }
    }

    /** The widest label grows least, and one already filling its column does not grow at all. */
    @Test
    void theLongestLabelIsTheOneThatGrowsLeast() {
        int columnWidth = SpaceManipulationLayout.columnWidth(480);
        assertEquals(1.0F, SpaceManipulationLayout.selectedScale(columnWidth, columnWidth), 0.001F,
                "a label already as wide as its column has nowhere to grow");
        assertEquals(1.0F, SpaceManipulationLayout.selectedScale(columnWidth * 2, columnWidth), 0.001F,
                "an over-wide label must not be shrunk to fit");
        assertEquals(SpaceManipulationLayout.SELECTED_SCALE_MAX,
                SpaceManipulationLayout.selectedScale(10, columnWidth), 0.001F,
                "a short label should grow to the cap");
        float longLabel = SpaceManipulationLayout.selectedScale(102, columnWidth);
        float shortLabel = SpaceManipulationLayout.selectedScale(40, columnWidth);
        assertTrue(longLabel < shortLabel,
                "the longer label should grow less: " + longLabel + " vs " + shortLabel);
    }

    /**
     * The glide passes its target and comes back. A curve that merely arrives reads as a cut, so
     * the overshoot is the feature - but it has to end exactly on the row, or the column rests
     * crooked.
     */
    @Test
    void theGlideOvershootsAndStillLandsExactly() {
        assertEquals(0.0F, SpaceManipulationLayout.ease(0.0F), 0.001F, "the glide must start at its origin");
        assertEquals(1.0F, SpaceManipulationLayout.ease(1.0F), 0.001F, "the glide must land exactly");
        float peak = 0.0F;
        for (int step = 0; step <= 100; step++) {
            peak = Math.max(peak, SpaceManipulationLayout.ease(step / 100.0F));
        }
        assertTrue(peak > 1.0F, "the glide never overshoots, so it will read as a cut: peak " + peak);
        assertTrue(peak < 1.25F, "the glide overshoots so far it will read as a bounce: peak " + peak);
    }

    /**
     * The focus mark uses the curve without the overshoot, because it travels between two headings
     * and overshooting would carry it off the one it is arriving at.
     */
    @Test
    void theFocusMarkTravelsWithoutOvershooting() {
        assertEquals(0.0F, SpaceManipulationLayout.easeOut(0.0F), 0.001F);
        assertEquals(1.0F, SpaceManipulationLayout.easeOut(1.0F), 0.001F);
        for (int step = 0; step <= 100; step++) {
            float v = SpaceManipulationLayout.easeOut(step / 100.0F);
            assertTrue(v >= 0.0F && v <= 1.0F, "the focus mark left its track at t=" + (step / 100.0F) + ": " + v);
        }
        assertEquals(1.0F, SpaceManipulationLayout.easeOut(4.0F), 0.001F, "a settled mark stays put");
    }

    /** The mark sits under its heading and inside its column, whichever column has the focus. */
    @Test
    void theFocusMarkStaysInsideTheColumnItMarks() {
        for (int[] size : SIZES) {
            for (int column = 0; column < SpaceManipulationLayout.COL_COUNT; column++) {
                Rect head = SpaceManipulationLayout.heading(size[0], column);
                for (int markWidth : new int[] {10, 40, 400}) {
                    Rect mark = SpaceManipulationLayout.headingRule(size[0], column, markWidth);
                    assertTrue(mark.x() >= head.x() && mark.right() <= head.right(),
                            "the focus mark escapes its heading at " + size[0] + "x" + size[1]
                                    + ": " + describe(mark) + " outside " + describe(head));
                    assertTrue(mark.y() > head.bottom(), "the focus mark should sit below its heading");
                    assertTrue(mark.bottom() <= SpaceManipulationLayout.LIST_Y,
                            "the focus mark should sit above the list");
                }
            }
        }
    }

    /** The falloff is one on the index line, drops away from it, and never goes negative. */
    @Test
    void theFalloffPeaksOnTheIndexLineAndNeverGoesNegative() {
        float halfSpan = SpaceManipulationLayout.ROWS_TALL * SpaceManipulationLayout.ROW_STRIDE / 2.0F;
        assertEquals(1.0F, SpaceManipulationLayout.rowFalloff(100.0F, 100.0F, halfSpan), 0.001F);
        float near = SpaceManipulationLayout.rowFalloff(100.0F + SpaceManipulationLayout.ROW_STRIDE, 100.0F, halfSpan);
        float far = SpaceManipulationLayout.rowFalloff(100.0F + 3 * SpaceManipulationLayout.ROW_STRIDE, 100.0F, halfSpan);
        assertTrue(near > far, "a nearer row should be brighter than a further one: " + near + " vs " + far);
        assertTrue(far >= 0.0F, "the falloff went negative: " + far);
        assertEquals(0.0F, SpaceManipulationLayout.rowFalloff(100.0F + 4 * halfSpan, 100.0F, halfSpan), 0.001F,
                "a row far outside the window should be fully faded, not negative");
    }
}
