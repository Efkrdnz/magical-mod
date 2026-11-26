package com.efkrdnz.magical.tower.floor.firmament;

import static com.efkrdnz.magical.tower.floor.firmament.Firmament.HEIGHT;
import static com.efkrdnz.magical.tower.floor.firmament.Firmament.MAX_Y;
import static com.efkrdnz.magical.tower.floor.firmament.Firmament.MIN_Y;

import java.util.Arrays;

/**
 * One column of the world as materials, reused for every column of a chunk. {@link #reset} clears
 * only the span that was written, so an empty sky costs nothing.
 */
public final class Column {
    private final Mat[] cells = new Mat[HEIGHT];
    private int lowest = Integer.MAX_VALUE;
    private int highest = Integer.MIN_VALUE;

    public Column() {
        Arrays.fill(cells, Mat.AIR);
    }

    public void reset() {
        if (lowest <= highest) {
            Arrays.fill(cells, lowest - MIN_Y, highest - MIN_Y + 1, Mat.AIR);
        }
        lowest = Integer.MAX_VALUE;
        highest = Integer.MIN_VALUE;
    }

    public void set(int y, Mat mat) {
        if (y < MIN_Y || y > MAX_Y) {
            return;
        }
        cells[y - MIN_Y] = mat;
        lowest = Math.min(lowest, y);
        highest = Math.max(highest, y);
    }

    /** Sets y only if it holds air. */
    public void fillAir(int y, Mat mat) {
        if (get(y) == Mat.AIR) {
            set(y, mat);
        }
    }

    public Mat get(int y) {
        return y < MIN_Y || y > MAX_Y ? Mat.AIR : cells[y - MIN_Y];
    }

    /** The lowest y written since the last reset, or {@code Integer.MAX_VALUE} if none was. */
    public int lowest() {
        return lowest;
    }

    /** The highest y written since the last reset, or {@code Integer.MIN_VALUE} if none was. */
    public int highest() {
        return highest;
    }

    /** The highest y holding anything but air, or {@code MIN_Y - 1} if there is none. */
    public int top() {
        for (int y = highest; y >= lowest && y >= MIN_Y; y--) {
            if (cells[y - MIN_Y] != Mat.AIR) {
                return y;
            }
        }
        return MIN_Y - 1;
    }
}
