package com.efkrdnz.magical.magic.apex;

/** Travelling six-colour bands on Final Judgement's nine circles. */
public final class PrismCircle {
    public static final int[] HUES = {0xFFD76A, 0xFF7A8A, 0xB58CFF, 0x6FC8FF, 0x7DF0C8, 0xFFFFFF};
    public static final int[] SECTORS = {12, 8, 6};

    private PrismCircle() {}

    public static int colourAt(int circle, int band, int sector, int time) {
        int direction = (band & 1) == 0 ? 1 : -1;
        int travelling = Math.floorDiv(time, 8) * direction;
        int palette = Math.floorMod(sector + travelling + circle * 2 + band, HUES.length);
        return HUES[palette];
    }
}
