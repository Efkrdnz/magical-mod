package com.efkrdnz.magical.client;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import java.util.ArrayList;
import java.util.List;

/**
 * Geometry for the Manipulate Space rule selector: three scrolling lists floating over the world.
 *
 * <p>Deliberately plain, and it took two goes to get there. The first version had panel gradients,
 * corner ticks, a preset strip, per-column hues, rails, scrollbars, a bridged index bar and a
 * physics formula; the second dropped all of that onto a flat plate and was still a box with
 * furniture in it. There is no plate now and no frame of any kind - the world is dimmed and the
 * words are simply on it. Nor is there a line summarising the choice, because the three selected
 * rows sit on one line and already are that summary.
 *
 * <p>It lives outside the overlay so it can be checked without a render context, the way
 * {@code CodexLayout} and {@code BloodShapeLayout} are. {@code SpaceManipulationLayoutTest} sweeps
 * every screen size the game can hand us and asserts nothing drawn lands on anything else.
 *
 * <p>The arithmetic worth testing is the window. The three lists are different lengths: twelve
 * categories, five targets, and an operation list that is three entries for Velocity and six for
 * Gravity. Two obvious answers are both wrong. Wrapping every list into a seven-row window shows
 * {@code Uniform / Stop / Clear / Uniform / Stop / Clear} for Velocity, which reads as six choices
 * when there are three. Centring a short list on the selected row instead pushes its tail off the
 * end of the plate - a five-entry list in a five-row window can only ever show three of its
 * entries, and the rest are unreachable-looking.
 *
 * <p>So a list gets a window of {@link #visibleRows} rows - as many as it has, up to as many as
 * fit - placed by {@link #windowTop} so its middle row is the selected row. Then {@link #entryAt}
 * rotates the list through that window. Because the window is never wider than the list a rotation
 * cannot repeat, and because it is never narrower where the list fits, nothing is hidden.
 *
 * <p>All coordinates are block-local unless a method says otherwise: add {@link #panel}'s x and y.
 */
public final class SpaceManipulationLayout {

    /** The three columns, in the order they are drawn and focused. */
    public static final int COL_RULE = 0;
    public static final int COL_OPERATION = 1;
    public static final int COL_TARGET = 2;
    public static final int COL_COUNT = 3;

    /** Scrim left either side of the plate before the columns start narrowing. */
    public static final int SCREEN_MARGIN = 6;
    public static final int PAD = 8;
    public static final int COL_GAP = 8;

    /**
     * The widest a column gets, and the reason it is this number rather than a rounder one:
     * "Attract to Boundary" is the longest operation label in {@code en_us.json} at about 102px,
     * and a column has to hold it whole. The width only falls below this on a screen too small to
     * do anything else.
     */
    public static final int COL_W_MAX = 124;
    public static final int COL_W_MIN = 92;

    /** Inset from a row's edge to its text. */
    public static final int TEXT_INSET = 5;

    public static final int ROW_H = 14;
    public static final int ROW_STRIDE = 14;

    public static final int ROWS_TALL = 7;
    public static final int ROWS_SHORT = 5;
    /** Below this GUI height the window drops to five rows so the block still fits. */
    public static final int ROWS_TALL_MIN_HEIGHT = 250;

    public static final int LINE_H = 9;

    /** The width of the mark that points at the focused column's selected row. */
    public static final int CARET_W = 2;
    public static final int CARET_H = 8;
    public static final int CARET_GAP = 5;

    public static final int HEAD_Y = 0;
    /** The mark that slides between headings to say which column is being turned. */
    public static final int HEAD_RULE_Y = 12;
    public static final int HEAD_RULE_H = 1;
    public static final int LIST_Y = 20;
    public static final int HINT_GAP = 15;

    /**
     * The most a selected label may grow.
     *
     * <p>Growing the chosen word is what makes a column read as a reel rather than a list, and it
     * is the whole of the effect - there is no other size on screen. It is capped by
     * {@link #selectedScale} rather than fixed, because a fixed one-and-a-third would push
     * "Attract to Boundary" into the column beside it while leaving "Mass" with room to spare.
     */
    public static final float SELECTED_SCALE_MAX = 1.35F;
    /** How long the focus mark takes to travel from one heading to the next. */
    public static final float FOCUS_SLIDE_TICKS = 4.0F;

    private SpaceManipulationLayout() {}

    // ---- the frame ------------------------------------------------------------------------------

    /** How many rows the window shows at this GUI height. */
    public static int rows(int guiHeight) {
        return guiHeight >= ROWS_TALL_MIN_HEIGHT ? ROWS_TALL : ROWS_SHORT;
    }

    /** The row the selection always sits on: the middle one, so the eye has a fixed line. */
    public static int indexRow(int guiHeight) {
        return rows(guiHeight) / 2;
    }

    public static int columnWidth(int guiWidth) {
        int free = guiWidth - 2 * SCREEN_MARGIN - 2 * PAD - (COL_COUNT - 1) * COL_GAP;
        return clamp(free / COL_COUNT, COL_W_MIN, COL_W_MAX);
    }

    public static int panelWidth(int guiWidth) {
        return COL_COUNT * columnWidth(guiWidth) + (COL_COUNT - 1) * COL_GAP + 2 * PAD;
    }

    public static int listHeight(int guiHeight) {
        return rows(guiHeight) * ROW_STRIDE;
    }

    public static int hintY(int guiHeight) {
        return LIST_Y + listHeight(guiHeight) + HINT_GAP;
    }

    public static int panelHeight(int guiHeight) {
        return hintY(guiHeight) + LINE_H;
    }

    /** The block the whole thing occupies, centred. Nothing paints it; it only places the text. */
    public static Rect panel(int guiWidth, int guiHeight) {
        int w = panelWidth(guiWidth);
        int h = panelHeight(guiHeight);
        return new Rect("panel", Math.max(0, (guiWidth - w) / 2), Math.max(0, (guiHeight - h) / 2), w, h);
    }

    // ---- block-local rectangles -----------------------------------------------------------------

    public static int columnX(int guiWidth, int column) {
        return PAD + column * (columnWidth(guiWidth) + COL_GAP);
    }

    public static Rect heading(int guiWidth, int column) {
        return new Rect("heading" + column, columnX(guiWidth, column), HEAD_Y, columnWidth(guiWidth), LINE_H);
    }

    /** The whole strip a column's rows may occupy. */
    public static Rect list(int guiWidth, int guiHeight, int column) {
        return new Rect("list" + column, columnX(guiWidth, column), LIST_Y,
                columnWidth(guiWidth), listHeight(guiHeight));
    }

    /** How wide a label may be drawn before it must be clipped. */
    public static int textWidth(int guiWidth) {
        return columnWidth(guiWidth) - 2 * TEXT_INSET;
    }

    /**
     * One row of a column's window, by its position in the window rather than by its entry.
     *
     * <p>{@code visibleRow} may sit outside the window: the overlay draws one extra row above and
     * below so a glide has something to slide in from, and clips to {@link #window} to hide them.
     * That is why this does no bounds check.
     */
    public static Rect row(int guiWidth, int guiHeight, int column, int visibleRow) {
        return new Rect("row" + column + "." + visibleRow, columnX(guiWidth, column),
                LIST_Y + visibleRow * ROW_STRIDE, columnWidth(guiWidth), ROW_H);
    }

    /** The lit row: where the selection always sits. */
    public static Rect selection(int guiWidth, int guiHeight, int column) {
        return row(guiWidth, guiHeight, column, indexRow(guiHeight));
    }

    /**
     * How much a selected label grows: as much as it can without reaching out of its own column.
     *
     * <p>A label already as wide as its column does not grow at all, which is correct - it is the
     * longest word in the list and has nowhere to go.
     */
    public static float selectedScale(int labelWidth, int columnWidth) {
        if (labelWidth <= 0) {
            return SELECTED_SCALE_MAX;
        }
        return clamp(columnWidth / (float) labelWidth, 1.0F, SELECTED_SCALE_MAX);
    }

    /** Where the focus mark sits when it has arrived at a column, in block-local coordinates. */
    public static Rect headingRule(int guiWidth, int column, int markWidth) {
        Rect head = heading(guiWidth, column);
        int width = Math.min(markWidth, head.w());
        return new Rect("headrule" + column, head.x() + (head.w() - width) / 2, HEAD_RULE_Y, width, HEAD_RULE_H);
    }

    public static Rect hint(int guiWidth, int guiHeight) {
        return new Rect("hint", PAD, hintY(guiHeight), panelWidth(guiWidth) - 2 * PAD, LINE_H);
    }

    /** Everything drawn, for the overlap and containment sweep. */
    public static List<Rect> panelRects(int guiWidth, int guiHeight) {
        List<Rect> rects = new ArrayList<>();
        for (int column = 0; column < COL_COUNT; column++) {
            rects.add(heading(guiWidth, column));
            rects.add(list(guiWidth, guiHeight, column));
        }
        rects.add(hint(guiWidth, guiHeight));
        return rects;
    }

    // ---- the window -----------------------------------------------------------------------------

    /** How many rows a list of this length occupies: as many as it has, up to as many as fit. */
    public static int visibleRows(int size, int rows) {
        return Math.min(rows, Math.max(1, size));
    }

    /**
     * The first window row that list occupies, chosen so its middle row is the selected row.
     *
     * <p>An even-length list cannot be symmetric about a single row, so it sits one row high in its
     * strip rather than dead centre. That is a row of empty space, not a misalignment: the
     * selection still lands on the same line as the other columns, which is the thing that has to
     * be true.
     */
    public static int windowTop(int guiHeight, int visible) {
        return indexRow(guiHeight) - visible / 2;
    }

    /**
     * Which entry is drawn on a window row: the list rotated so {@code selected} sits on the index
     * row.
     *
     * <p>Valid for any row, including the one above the window and the one below it, because the
     * glide draws those and lets the scissor hide them. Confining the rotation to the window is
     * {@link #window}'s job, not this one's.
     *
     * @return the entry index, or -1 for an empty list
     */
    public static int entryAt(int size, int selected, int indexRow, int visibleRow) {
        return size <= 0 ? -1 : Math.floorMod(selected + (visibleRow - indexRow), size);
    }

    /**
     * The strip a list may paint in.
     *
     * <p>The overlay scissors to this rather than to the whole column, which is what stops the
     * extra row drawn for the glide from showing at rest: for a list that exactly fills its window
     * that extra row is a second copy of an entry already on screen, and just outside this rect is
     * the only place it can go.
     */
    public static Rect window(int guiWidth, int guiHeight, int column, int size) {
        int visible = visibleRows(size, rows(guiHeight));
        int top = windowTop(guiHeight, visible);
        return new Rect("window" + column, columnX(guiWidth, column),
                LIST_Y + top * ROW_STRIDE, columnWidth(guiWidth), visible * ROW_STRIDE);
    }

    /**
     * How far the window is slid, in pixels, part way through a move.
     *
     * <p>The rows are drawn where they have landed and shifted by this, so a move reads as the
     * column turning rather than as the labels being swapped. {@code steps} is signed: the
     * direction the selection moved.
     *
     * <p>The sign is the one thing here that is easy to get backwards, so: after moving by
     * {@code steps}, the entry now drawn on row {@code v} used to be drawn on row {@code v + steps}
     * - further down the window for a forward move. So the glide starts a positive {@code steps} a
     * whole stride <em>lower</em> and rises into place, which is why this is {@code +steps}.
     */
    public static float slideOffset(int steps, float ticksSinceMove, float glideTicks) {
        if (steps == 0 || glideTicks <= 0.0F) {
            return 0.0F;
        }
        float t = clamp(ticksSinceMove / glideTicks, 0.0F, 1.0F);
        return steps * ROW_STRIDE * (1.0F - ease(t));
    }

    /**
     * Fast out of the gate, a little past the mark, then back onto it.
     *
     * <p>A plain ease lands the column exactly on the row and reads as a cut; the small overshoot
     * is what makes a scroll feel like it was answered rather than merely obeyed. Standard
     * ease-out-back: at {@code t = 0} the two terms cancel to zero, at {@code t = 1} they vanish,
     * and around three quarters of the way it passes about a tenth of a row beyond the target.
     */
    public static float ease(float t) {
        float k = clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + (OVERSHOOT + 1.0F) * k * k * k + OVERSHOOT * k * k;
    }

    private static final float OVERSHOOT = 2.4F;

    /** The same curve without the overshoot, for anything that must not pass its target. */
    public static float easeOut(float t) {
        float k = 1.0F - clamp(t, 0.0F, 1.0F);
        return 1.0F - k * k * k;
    }

    /**
     * How lit a row is, from how far its drawn centre is off the selected line.
     *
     * <p>Keyed to the drawn y rather than to the row's index on purpose: a row index is a whole
     * number and does not change while the window slides, so a ramp built on it holds a row at one
     * brightness for the whole glide and then snaps it to the next. Off the y, the ramp is
     * continuous and the column fades as it turns.
     *
     * @return 0..1, one on the selected line
     */
    public static float rowFalloff(float rowCentreY, float indexCentreY, float halfSpan) {
        if (halfSpan <= 0.0F) {
            return 1.0F;
        }
        float u = Math.abs(rowCentreY - indexCentreY) / halfSpan;
        return clamp(1.0F - u * u, 0.0F, 1.0F);
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
