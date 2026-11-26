package com.efkrdnz.magical.inscription.core;

/** Level 0 is a cantrip, I to V are slots. One number is both what a slot costs to fill and what it pays for. */
public final class SlotLevels {
    public static final int MAX = 5;

    private static final int[] MANA = {8, 24, 50, 90, 160, 260};
    private static final String[] NUMERALS = {"0", "I", "II", "III", "IV", "V"};

    private SlotLevels() {
    }

    public static int mana(int level) {
        return MANA[clamp(level)];
    }

    public static String numeral(int level) {
        return NUMERALS[clamp(level)];
    }

    /** The lowest level whose purse covers this much mana, or -1 when none does. */
    public static int forMana(int mana) {
        for (int level = 0; level <= MAX; level++) {
            if (MANA[level] >= mana) {
                return level;
            }
        }
        return -1;
    }

    public static int clamp(int level) {
        return Math.max(0, Math.min(MAX, level));
    }
}
