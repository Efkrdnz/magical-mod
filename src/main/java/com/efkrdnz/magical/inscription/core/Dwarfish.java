package com.efkrdnz.magical.inscription.core;

import java.util.Map;

/**
 * Dwarf-ish, by Gorilla of Destiny: every letter is lines between two bars, so letters that share bars
 * are one piece of metal and a word carries the line it is written on. The digits and the dash are ours.
 *
 * <p>A line is four numbers, {@code x0 y0 x1 y1}, in a cell one by one with y down. The bars run
 * {@link #TOP} to {@link #BOTTOM} at x 0 and 1.
 */
public final class Dwarfish {
    public static final float TOP = 0.14F;
    public static final float BOTTOM = 0.86F;
    private static final float MID = 0.5F;

    private static final Map<Character, float[][]> LETTERS = Map.ofEntries(
            letter('A', mm(), bb()),
            letter('B', tb(), tm()),
            letter('C', bt(), bm()),
            letter('D', tt(), bm()),
            letter('E', tt(), mm()),
            letter('F', tt(), mt(), bt()),
            letter('G', tb(), bt(), bb()),
            letter('H', tm(), mm(), bb()),
            letter('I', mm()),
            letter('J', at(0.44F, 0.44F), at(0.58F, 0.58F)),
            letter('K', mt(), mb()),
            letter('L', tt(), tb()),
            letter('M', tb(), bt(), tt(), bb()),
            letter('N', tb(), mt()),
            letter('O', tt(), tb(), bb()),
            letter('P', mm(), mt()),
            letter('Q', tb(), bt(), mb()),
            letter('R', tm(), mm(), mb()),
            letter('S', tm(), mb()),
            letter('T', tt()),
            letter('U', bb()),
            letter('V', tm(), mt()),
            letter('W', mm(), at(0.68F, 0.68F), bb()),
            letter('X', tb(), bt()),
            letter('Y', tm(), bt()),
            letter('Z', tt(), bt(), bb()),
            letter('0', tt(), bb(), mm()),
            letter('1', tt(), at(0.32F, 0.32F)),
            letter('2', tt(), at(0.32F, 0.32F), mm()),
            letter('3', tt(), at(0.32F, 0.32F), mm(), at(0.68F, 0.68F)),
            letter('4', tm(), bm()),
            letter('5', tm(), bm(), tt()),
            letter('6', tm(), bm(), bb()),
            letter('7', tm(), bm(), mm()),
            letter('8', mt(), mb(), mm()),
            letter('9', mt(), mb(), tt()),
            letter('-', at(0.32F, 0.32F), at(0.68F, 0.68F)));

    private Dwarfish() {
    }

    /** The lines between the bars; the bars themselves are the cell's edges. */
    public static float[][] lines(char letter) {
        return LETTERS.get((char) clean(letter));
    }

    public static boolean has(char letter) {
        return LETTERS.containsKey(Character.toUpperCase(letter));
    }

    /** The letter as it is written: upper case, and a dash for what there is no letter for. */
    public static int clean(char letter) {
        char upper = Character.toUpperCase(letter);
        return LETTERS.containsKey(upper) ? upper : '-';
    }

    public static Iterable<Character> all() {
        return LETTERS.keySet();
    }

    private static Map.Entry<Character, float[][]> letter(char letter, float[]... lines) {
        return Map.entry(letter, lines);
    }

    private static float[] at(float left, float right) {
        return new float[] {0.0F, left, 1.0F, right};
    }

    private static float[] tt() {
        return at(TOP, TOP);
    }

    private static float[] tm() {
        return at(TOP, MID);
    }

    private static float[] tb() {
        return at(TOP, BOTTOM);
    }

    private static float[] mt() {
        return at(MID, TOP);
    }

    private static float[] mm() {
        return at(MID, MID);
    }

    private static float[] mb() {
        return at(MID, BOTTOM);
    }

    private static float[] bt() {
        return at(BOTTOM, TOP);
    }

    private static float[] bm() {
        return at(BOTTOM, MID);
    }

    private static float[] bb() {
        return at(BOTTOM, BOTTOM);
    }
}
