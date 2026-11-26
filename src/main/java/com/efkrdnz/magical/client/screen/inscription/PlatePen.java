package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkGlyphs;
import com.efkrdnz.magical.inscription.core.PlateKind;
import java.util.ArrayList;
import java.util.List;

/**
 * The pen: strokes drawn on the plate, in cells, read as a mark when the pen has been lifted a moment. What it
 * reads is shown under the pen before it is laid, and the wheel walks the other things it could be. A drawing
 * of nothing but straight strokes that reads as no mark lays conduit along them.
 */
final class PlatePen {
    /** How long the pen is up before what was drawn is laid. */
    static final int PAUSE = 16;
    /** Under this, a drawing of straight lines is conduit rather than the mark it is nearest. */
    static final float CONDUIT_BELOW = 0.72F;
    private static final float STEP = 0.2F;

    private final List<float[]> strokes = new ArrayList<>();
    private final List<Float> current = new ArrayList<>();
    private int lifted = -1;
    private List<MarkGlyphs.Candidate> read = List.of();
    private int choice;

    boolean pending() {
        return !strokes.isEmpty() || !current.isEmpty();
    }

    boolean drawing() {
        return !current.isEmpty();
    }

    List<float[]> strokes() {
        List<float[]> all = new ArrayList<>(strokes);
        if (!current.isEmpty()) {
            all.add(array(current));
        }
        return all;
    }

    void down(float x, float y) {
        current.clear();
        current.add(x);
        current.add(y);
    }

    void move(float x, float y) {
        if (!current.isEmpty()) {
            current.add(x);
            current.add(y);
        }
    }

    void up(int now) {
        if (current.isEmpty()) {
            return;
        }
        strokes.add(array(current));
        current.clear();
        lifted = now;
        read = MarkGlyphs.read(strokes);
        choice = 0;
    }

    void clear() {
        strokes.clear();
        current.clear();
        read = List.of();
        lifted = -1;
    }

    void wheel(int by) {
        if (!read.isEmpty()) {
            choice = Math.floorMod(choice + by, read.size());
        }
    }

    /** Whether it has been long enough since the pen came up. */
    boolean due(int now) {
        return !strokes.isEmpty() && current.isEmpty() && lifted >= 0 && now - lifted >= PAUSE;
    }

    /** The mark it reads as now, or null when it reads as conduit or nothing. */
    Mark mark() {
        return conduit() || read.isEmpty() ? null : read.get(choice).mark();
    }

    /** How many things it could be, and which of them is shown. */
    int choices() {
        return read.size();
    }

    int choice() {
        return choice;
    }

    /** Whether what is drawn is lines and reads as no mark well enough to be one. */
    boolean conduit() {
        for (float[] stroke : strokes) {
            if (!MarkGlyphs.straight(stroke)) {
                return false;
            }
        }
        return !strokes.isEmpty() && (strokes.size() == 1 || read.isEmpty() || read.get(0).score() < CONDUIT_BELOW);
    }

    /** The cell a mark would go in: under the middle of what was drawn. */
    int cell(PlateKind plate) {
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (float[] stroke : strokes) {
            for (int i = 0; i + 1 < stroke.length; i += 2) {
                left = Math.min(left, stroke[i]);
                right = Math.max(right, stroke[i]);
                top = Math.min(top, stroke[i + 1]);
                bottom = Math.max(bottom, stroke[i + 1]);
            }
        }
        int x = (int) Math.floor((left + right) * 0.5F);
        int y = (int) Math.floor((top + bottom) * 0.5F);
        return strokes.isEmpty() || !plate.has(x, y) ? -1 : plate.cell(x, y);
    }

    /** The design with what was drawn laid in it, or null when it lays nothing. */
    Design laid(Design design) {
        if (conduit()) {
            Design out = design;
            for (float[] stroke : strokes) {
                out = conduit(out, stroke);
            }
            return out == design ? null : out;
        }
        Mark mark = mark();
        int at = cell(design.plate());
        return mark == null || at < 0 ? null : design.put(at, mark);
    }

    /**
     * Conduit along a line: every cell it crosses, joined to the next, gone through where a part already is,
     * the same as a line dragged with the conduit in hand.
     */
    static Design conduit(Design design, float[] stroke) {
        PlateKind plate = design.plate();
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i + 3 < stroke.length; i += 2) {
            float length = (float) Math.hypot(stroke[i + 2] - stroke[i], stroke[i + 3] - stroke[i + 1]);
            int steps = Math.max(1, (int) Math.ceil(length / STEP));
            for (int s = 0; s <= steps; s++) {
                float t = s / (float) steps;
                step(cells, (int) Math.floor(stroke[i] + (stroke[i + 2] - stroke[i]) * t), (int) Math.floor(stroke[i + 1] + (stroke[i + 3] - stroke[i + 1]) * t));
            }
        }
        List<Integer> path = new ArrayList<>();
        for (int[] cell : cells) {
            if (plate.has(cell[0], cell[1])) {
                path.add(plate.cell(cell[0], cell[1]));
            }
        }
        return design.run(path);
    }

    /** One more cell on the way, going round a corner rather than across it. */
    private static void step(List<int[]> cells, int x, int y) {
        int[] last = cells.isEmpty() ? null : cells.get(cells.size() - 1);
        if (last != null && last[0] == x && last[1] == y) {
            return;
        }
        if (last != null && last[0] != x && last[1] != y) {
            cells.add(new int[] {x, last[1]});
        }
        cells.add(new int[] {x, y});
    }

    private static float[] array(List<Float> points) {
        float[] out = new float[points.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = points.get(i);
        }
        return out;
    }
}
