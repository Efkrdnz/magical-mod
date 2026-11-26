package com.efkrdnz.magical.inscription.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draconic, after Gorilla of Destiny: one word to a ring. The ring is cut into as many even segments as
 * the word has letters, a double line marks where it starts and single lines part the letters, and each
 * letter sits in a circle that fits its segment. The structure is theirs; all 26 symbols are ours, each
 * one line and one arc.
 *
 * <p>Everything is polylines of {@code x y} pairs round a ring of radius 1 at the origin, y down, read
 * clockwise from the top.
 */
public final class Draconic {
    public static final int MAX_LETTERS = 12;
    /** How long a cast's ring hangs in the air, and how far it turns while it does. */
    public static final int LIFE = 14;
    public static final float TURN = 60.0F;
    private static final int ARC_STEPS = 8;
    private static final int RING_STEPS = 72;

    /**
     * Each letter, A to Z: its line (radial, a slant either way, across, the outer half, the inner half) and
     * its arc (a bowl out, a bowl in, left, right, an S, a small ring).
     */
    private static final String[] LETTERS = {"|U", "|R", "\\L", "|D", "-L", "'R", "/O", "-S", "|O", ",D", "/R", ",L", "-U", "\\S", "-O", "'O", ",O", "/U", "|S", "'U", "'D", "/D", "-D", "/S", "'L", "\\U"};

    private Draconic() {
    }

    /** The word as it is written: letters only, upper case, no more than will fit. */
    public static String word(String text) {
        StringBuilder kept = new StringBuilder();
        for (int i = 0; text != null && i < text.length() && kept.length() < MAX_LETTERS; i++) {
            char c = Character.toUpperCase(text.charAt(i));
            if (c >= 'A' && c <= 'Z') {
                kept.append(c);
            }
        }
        return kept.toString();
    }

    /** What a spell or skill id is called in Draconic: the last part of its path. */
    public static String wordOf(String id) {
        String path = id == null ? "" : id.substring(id.indexOf(':') + 1);
        return word(path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT));
    }

    /** One letter alone in a circle of radius 1: its line and its arc. */
    public static List<float[]> symbol(char letter) {
        int index = Character.toUpperCase(letter) - 'A';
        if (index < 0 || index >= 26) {
            return List.of();
        }
        List<float[]> out = new ArrayList<>();
        out.add(line(LETTERS[index].charAt(0)));
        arcs(LETTERS[index].charAt(1), out);
        return out;
    }

    private static float[] line(char kind) {
        return switch (kind) {
            case '|' -> new float[] {0, -0.8F, 0, 0.8F};
            case '/' -> new float[] {-0.55F, 0.55F, 0.55F, -0.55F};
            case '\\' -> new float[] {-0.55F, -0.55F, 0.55F, 0.55F};
            case '-' -> new float[] {-0.8F, 0, 0.8F, 0};
            case '\'' -> new float[] {0, -0.15F, 0, -0.85F};
            default -> new float[] {0, 0.15F, 0, 0.85F};
        };
    }

    /** Angles in degrees, 0 along +x and 90 along +y (down, which on the ring is inward). */
    private static void arcs(char kind, List<float[]> out) {
        switch (kind) {
            case 'U' -> out.add(arc(0, 0, 0.55F, 200, 340));
            case 'D' -> out.add(arc(0, 0, 0.55F, 20, 160));
            case 'L' -> out.add(arc(0, 0, 0.55F, 110, 250));
            case 'R' -> out.add(arc(0, 0, 0.55F, -70, 70));
            case 'S' -> {
                out.add(arc(0, -0.28F, 0.28F, 90, 270));
                out.add(arc(0, 0.28F, 0.28F, -90, 90));
            }
            default -> out.add(arc(0, 0, 0.3F, 0, 360));
        }
    }

    private static float[] arc(float cx, float cy, float r, float from, float to) {
        int steps = Math.max(2, Math.round(Math.abs(to - from) / 360.0F * ARC_STEPS * 3));
        float[] points = new float[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(from + (to - from) * i / steps);
            points[i * 2] = cx + (float) Math.cos(a) * r;
            points[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        return points;
    }

    /** The radius of the circle a letter sits in when the ring has this many. */
    public static float letterRadius(int letters) {
        return letters <= 1 ? 0.3F : Math.min(0.3F, (float) Math.sin(Math.PI / letters) * 0.62F);
    }

    /** The whole ring for a word: the ring, its start, the partings, every letter in its circle. */
    public static List<float[]> ring(String word) {
        String letters = word(word);
        List<float[]> out = new ArrayList<>();
        if (letters.isEmpty()) {
            return out;
        }
        out.add(arc(0, 0, 1.0F, 0, 360, RING_STEPS));
        int n = letters.length();
        float segment = 360.0F / n;
        out.add(radial(-1.8F, 0.86F, 1.14F));
        out.add(radial(1.8F, 0.86F, 1.14F));
        for (int i = 1; i < n; i++) {
            out.add(radial(i * segment, 0.9F, 1.1F));
        }
        float small = letterRadius(n);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians((i + 0.5F) * segment);
            float cx = (float) Math.sin(a);
            float cy = (float) -Math.cos(a);
            out.add(arc(cx, cy, small, 0, 360, ARC_STEPS * 2));
            for (float[] line : symbol(letters.charAt(i))) {
                out.add(placed(line, cx, cy, (float) a, small * 0.72F));
            }
        }
        return out;
    }

    private static float[] arc(float cx, float cy, float r, float from, float to, int steps) {
        float[] points = new float[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(from + (to - from) * i / steps);
            points[i * 2] = cx + (float) Math.cos(a) * r;
            points[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        return points;
    }

    /** A line across the ring at this many degrees clockwise from the top. */
    private static float[] radial(float degrees, float from, float to) {
        double a = Math.toRadians(degrees);
        float x = (float) Math.sin(a);
        float y = (float) -Math.cos(a);
        return new float[] {x * from, y * from, x * to, y * to};
    }

    /** A letter's line turned so its x runs along the ring clockwise and its up points out of it. */
    private static float[] placed(float[] line, float cx, float cy, float a, float scale) {
        float tx = (float) Math.cos(a);
        float ty = (float) Math.sin(a);
        float ox = (float) Math.sin(a);
        float oy = (float) -Math.cos(a);
        float[] out = new float[line.length];
        for (int i = 0; i < line.length; i += 2) {
            float u = line[i] * scale;
            float up = -line[i + 1] * scale;
            out[i] = cx + tx * u + ox * up;
            out[i + 1] = cy + ty * u + oy * up;
        }
        return out;
    }
}
