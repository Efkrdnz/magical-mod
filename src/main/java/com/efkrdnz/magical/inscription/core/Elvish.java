package com.efkrdnz.magical.inscription.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Elv-ish, by Gorilla of Destiny: every letter starts on a centre line and goes up from it, stays flat on
 * it or goes down from it. It conducts nothing; it is what an engraver writes along an edge to say whose a
 * thing is. Traced from the creator's own card, in our hand.
 *
 * <p>A letter is polylines of {@code x y} pairs, the centre line at y 0, up negative, about one unit tall
 * each way; {@link #width} is how far the next letter starts.
 */
public final class Elvish {
    /** What may be written: the letters, a space, and the five marks the card has. */
    public static final String KNOWN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ .,!?'";
    public static final float SPACE = 0.55F;
    public static final float GAP = 0.18F;
    /** How far up or down a letter reaches at most. */
    public static final float REACH = 1.25F;

    private static final float[][] NOTHING = new float[0][];
    private static final Map<Character, float[][]> LETTERS = new HashMap<>();
    private static final Map<Character, float[][]> SMOOTH = new HashMap<>();

    static {
        put('A', l(0, 0, .22F, .02F, .45F, -.2F, .95F, -.9F));
        put('B', l(0, .05F, .3F, 0, .6F, .1F, .85F, 0, .95F, -.3F, .85F, -.6F, .6F, -.65F, .45F, -.45F, .6F, -.3F));
        put('C', l(0, 0, .35F, .02F, .65F, -.15F, .85F, -.5F, .75F, -.85F, .5F, -.8F, .45F, -.55F, .6F, -.4F), l(.95F, -.35F, 1.45F, -1.0F));
        put('D', l(0, .05F, .3F, 0, .65F, .1F, .9F, -.1F, .8F, -.5F, .5F, -.55F, .45F, -.3F), l(.7F, .25F, .95F, -.05F, 1.35F, -.1F));
        put('E', l(0, 0, .2F, .05F, .75F, -.6F), l(.75F, -.35F, 1.0F, -.75F));
        put('F', l(0, 0, .35F, -.1F, .6F, -.2F, .85F, -.1F, .9F, .2F, .7F, .35F, .5F, .25F));
        put('G', l(0, 0, .25F, 0, .6F, -.2F, 1.05F, -.8F), l(.75F, .15F, .95F, -.1F), l(1.6F, -.15F, 1.2F, -.1F, 1.1F, .15F, 1.3F, .3F, 1.45F, .15F, 1.35F, 0));
        put('H', l(0, 0, .35F, -.2F, .7F, -.3F, .95F, -.05F, .85F, .2F, .6F, .3F, .7F, .1F), l(1.15F, -.05F, 1.2F, .05F), l(1.45F, .2F, 1.6F, -.1F));
        put('I', l(0, .1F, .15F, 0, .35F, -.4F, .6F, -1.0F), l(.6F, -.15F, .8F, -.55F));
        put('J', l(0, 0, .3F, 0, .55F, .15F, .85F, .1F, .95F, -.25F, .75F, -.5F, .5F, -.4F, .6F, -.2F), l(1.15F, -.15F, 1.2F, -.05F));
        put('K', l(0, 0, .4F, .05F, .75F, -.05F, 1.25F, -.6F), l(.75F, -.05F, .75F, -.4F, .5F, -.45F, .5F, -.25F));
        put('L', l(0, -.1F, .25F, -.25F, .5F, 0, .85F, .35F), l(.55F, -.35F, .8F, -.05F));
        put('M', l(0, 0, .2F, .1F, .75F, -.6F), l(.85F, -.15F, .9F, -.05F), l(.9F, .25F, 1.1F, 0, 1.6F, -.05F));
        put('N', l(0, 0, .4F, -.05F, .9F, 0, 1.0F, .35F, .7F, .45F, .55F, .25F), l(.35F, .25F, .75F, -.5F));
        put('O', l(0, 0, .45F, -.1F, .75F, .05F, .7F, .3F, .45F, .35F, .4F, .15F), l(.95F, -.2F, 1.15F, 0));
        put('P', l(0, 0, .3F, -.02F, .75F, -.7F), l(.5F, 0, 1.05F, -.75F), l(1.0F, -.05F, 1.05F, .05F));
        put('Q', l(0, 0, .4F, -.05F, .75F, .05F, .75F, .4F, .5F, .45F, .4F, .25F), l(.95F, -.1F, 1.05F, .15F), l(1.15F, -.15F, 1.25F, .1F));
        put('R', l(0, 0, .5F, -.1F, .95F, 0), l(.45F, -.02F, .65F, .4F), l(.7F, -.05F, .95F, .35F), l(.95F, -.2F, 1.15F, .05F));
        put('S', l(0, 0, .2F, .05F, .6F, -.55F), l(1.5F, -.15F, 1.1F, -.3F, .8F, -.2F, .75F, .1F, 1.0F, .25F, 1.2F, .05F, 1.0F, -.15F));
        put('T', l(0, 0, .35F, .05F, .7F, -.15F, .75F, -.5F, .5F, -.55F, .4F, -.35F), l(.6F, 0, .95F, -.55F), l(1.0F, -.3F, 1.2F, -.6F));
        put('U', l(0, 0, .5F, -.05F, .95F, 0, 1.1F, .3F, .85F, .5F, .7F, .3F), l(.45F, .05F, .55F, .25F), l(1.05F, -.3F, 1.3F, -.05F));
        put('V', l(0, -.25F, .25F, 0, .7F, .15F, 1.2F, .1F), l(.35F, -.3F, .5F, -.1F), l(.65F, -.35F, .85F, -.15F, 1.05F, -.35F));
        put('W', l(0, 0, .4F, .05F, .7F, -.05F, .75F, -.4F, .5F, -.45F), l(.85F, -.2F, 1.0F, -.5F), l(1.65F, -.05F, 1.2F, -.05F, 1.05F, .15F, 1.25F, .3F, 1.35F, .1F));
        put('X', l(0, 0, .55F, -.75F), l(0, 0, .35F, -.1F, .6F, .05F, .9F, 0, 1.0F, -.3F, .75F, -.4F, .65F, -.2F), l(1.15F, 0, 1.2F, .25F),
                l(1.2F, .55F, 1.4F, .1F, 1.7F, -.2F, 2.0F, -.15F));
        put('Y', l(0, 0, .35F, -.05F, .55F, .15F, .8F, .15F, .9F, -.15F, .7F, -.5F, .6F, -.25F));
        put('Z', l(0, 0, .35F, -.05F, .6F, .15F, .9F, .1F, .95F, -.2F, .75F, -.3F), l(.95F, -.45F, 1.15F, -.2F),
                l(1.8F, -.05F, 1.4F, -.05F, 1.25F, .15F, 1.45F, .25F, 1.6F, .1F));
        put('.', l(0, 0, .45F, 0));
        put(',', l(0, 0, .2F, -.12F, .4F, .05F, .6F, -.12F, .8F, 0));
        put('!', l(.25F, -.7F, .25F, -.05F), l(0, 0, .5F, 0));
        put('?', l(.25F, -.7F, .25F, -.1F), l(0, .15F, .25F, 0, .5F, .15F));
        put('\'', l(0, .1F, .2F, -.12F, .4F, .1F));
    }

    private Elvish() {
    }

    /** The letter's lines as they were traced, or none at all for a space or something that is not written. */
    public static float[][] lines(char letter) {
        return LETTERS.getOrDefault(Character.toUpperCase(letter), NOTHING);
    }

    /** The same lines with their corners rounded off as a pen would: what is drawn. */
    public static float[][] strokes(char letter) {
        return SMOOTH.getOrDefault(Character.toUpperCase(letter), NOTHING);
    }

    /** Corner cutting, twice: a line of three points or more becomes a curve through the same places. */
    static float[] smooth(float[] line) {
        float[] out = line;
        for (int pass = 0; pass < 2 && out.length >= 6; pass++) {
            int points = out.length / 2;
            float[] next = new float[(points - 1) * 4];
            for (int i = 0; i < points - 1; i++) {
                float x0 = out[i * 2];
                float y0 = out[i * 2 + 1];
                float x1 = out[i * 2 + 2];
                float y1 = out[i * 2 + 3];
                next[i * 4] = i == 0 ? x0 : 0.75F * x0 + 0.25F * x1;
                next[i * 4 + 1] = i == 0 ? y0 : 0.75F * y0 + 0.25F * y1;
                next[i * 4 + 2] = i == points - 2 ? x1 : 0.25F * x0 + 0.75F * x1;
                next[i * 4 + 3] = i == points - 2 ? y1 : 0.25F * y0 + 0.75F * y1;
            }
            out = next;
        }
        return out;
    }

    public static boolean has(char letter) {
        return letter == ' ' || LETTERS.containsKey(Character.toUpperCase(letter));
    }

    /** How far along the line the next letter starts after this one, gap included. */
    public static float width(char letter) {
        float[][] lines = lines(letter);
        if (lines == null) {
            return SPACE;
        }
        float right = 0.0F;
        for (float[] line : lines) {
            for (int i = 0; i < line.length; i += 2) {
                right = Math.max(right, line[i]);
            }
        }
        return right + GAP;
    }

    /** What can be written of this: upper case, unknowns gone, no doubled or outer spaces. */
    public static String clean(String text, int most) {
        StringBuilder kept = new StringBuilder();
        for (int i = 0; text != null && i < text.length() && kept.length() < most; i++) {
            char c = Character.toUpperCase(text.charAt(i));
            if (KNOWN.indexOf(c) >= 0 && !(c == ' ' && (kept.isEmpty() || kept.charAt(kept.length() - 1) == ' '))) {
                kept.append(c);
            }
        }
        return kept.toString().strip();
    }

    public static Iterable<Character> all() {
        return LETTERS.keySet();
    }

    private static void put(char letter, float[]... lines) {
        LETTERS.put(letter, lines);
        float[][] smooth = new float[lines.length][];
        for (int i = 0; i < lines.length; i++) {
            smooth[i] = smooth(lines[i]);
        }
        SMOOTH.put(letter, smooth);
    }

    private static float[] l(float... points) {
        return points;
    }
}
