package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A line of Elv-ish along one edge of a plate: decoration, which carries nothing. It is written in the
 * edge row's empty cells and goes round whatever is cut there, so it can never be mistaken for a mark.
 */
public record Flourish(String text, Edge edge) {
    public static final int MAX_TEXT = 32;
    public static final Flourish NONE = new Flourish("", Edge.TOP);
    /** A letter's height in cells: the line runs through the middle of the row. */
    public static final float SIZE = 0.42F;

    /** Which edge it runs along. */
    public enum Edge {
        TOP, BOTTOM;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Edge byKey(String key) {
            return "bottom".equals(key) ? BOTTOM : TOP;
        }
    }

    /** One line of a letter, in the cell it lies over: {@code x0 y0 x1 y1} across that cell, y down. */
    public record Line(int cell, float x0, float y0, float x1, float y1) {
    }

    /** What could be laid, and how many letters there was no room for. */
    public record Laid(List<Line> lines, int left) {
    }

    public Flourish {
        text = Elvish.clean(text, MAX_TEXT);
        edge = edge == null ? Edge.TOP : edge;
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }

    public Flourish text(String next) {
        return new Flourish(next, edge);
    }

    public Flourish edge(Edge next) {
        return new Flourish(text, next);
    }

    /** The edge cell of each column, or -1 where the column has none. */
    static int[] edgeRow(PlateKind plate, Edge edge) {
        int[] rows = new int[plate.width()];
        for (int x = 0; x < plate.width(); x++) {
            rows[x] = -1;
            for (int i = 0; i < plate.height() && rows[x] < 0; i++) {
                int y = edge == Edge.TOP ? i : plate.height() - 1 - i;
                rows[x] = plate.has(x, y) ? y : -1;
            }
        }
        return rows;
    }

    /** Where the letters go on this design: along the edge, in runs of empty cells of one row, left to right. */
    public Laid lay(Design design) {
        if (isEmpty()) {
            return new Laid(List.of(), 0);
        }
        PlateKind plate = design.plate();
        int[] rows = edgeRow(plate, edge);
        List<Line> lines = new ArrayList<>();
        int next = 0;
        int x = 0;
        while (x < plate.width() && next < text.length()) {
            int row = rows[x];
            if (row < 0 || design.at(x, row) != null) {
                x++;
                continue;
            }
            int end = x;
            while (end + 1 < plate.width() && rows[end + 1] == row && design.at(end + 1, row) == null) {
                end++;
            }
            next = run(plate, lines, x, end, row, next);
            x = end + 1;
        }
        int left = 0;
        for (int i = next; i < text.length(); i++) {
            left += text.charAt(i) == ' ' ? 0 : 1;
        }
        return new Laid(List.copyOf(lines), left);
    }

    /** Fills one run with what fits of the text from {@code from}; says where the text has come to. */
    private int run(PlateKind plate, List<Line> lines, int left, int right, int row, int from) {
        float pen = left + 0.12F;
        float end = right + 1 - 0.08F;
        int at = from;
        while (at < text.length() && text.charAt(at) == ' ' && at == from) {
            at++;
        }
        for (; at < text.length(); at++) {
            char letter = text.charAt(at);
            float wide = Elvish.width(letter) * SIZE;
            float drawn = (Elvish.width(letter) - Elvish.GAP) * SIZE;
            if (pen + drawn > end) {
                return at;
            }
            float[][] strokes = Elvish.strokes(letter);
            if (strokes != null) {
                for (float[] stroke : strokes) {
                    for (int i = 0; i + 3 < stroke.length; i += 2) {
                        put(plate, lines, row, pen + stroke[i] * SIZE, 0.5F + stroke[i + 1] * SIZE,
                                pen + stroke[i + 2] * SIZE, 0.5F + stroke[i + 3] * SIZE);
                    }
                }
            }
            pen += wide;
        }
        return at;
    }

    /** A line in plate columns, given to the column its middle is over. */
    private static void put(PlateKind plate, List<Line> lines, int row, float x0, float y0, float x1, float y1) {
        int column = Math.max(0, Math.min(plate.width() - 1, (int) Math.floor((x0 + x1) * 0.5F)));
        lines.add(new Line(plate.cell(column, row), x0 - column, y0, x1 - column, y1));
    }
}
