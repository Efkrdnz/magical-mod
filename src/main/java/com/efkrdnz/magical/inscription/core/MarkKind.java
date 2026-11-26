package com.efkrdnz.magical.inscription.core;

import java.util.Locale;

/**
 * The marks of Arcane Engineering, by Gorilla of Destiny. The order is the palette's; saves keep the
 * name. A battery is not among them: it is capacitors cut end to end. {@link #RUNE} is
 * ours, not the book's: a forge rune laid on the plate.
 */
public enum MarkKind {
    CONDUIT('-', true, 0, 15),
    END('o', true, 0, 0),
    CAPACITOR('c', false, 0, 5),
    RESISTOR('r', false, 1, 9),
    INDUCTOR('i', false, 1, 3),
    SOURCE('>', false, 0, 0),
    EXHAUST('<', false, 0, 0),
    JUNCTION('+', false, 0, 3),
    LINK('@', true, 1, 9),
    CASTER('*', false, 0, 5),
    GAP('|', false, 0, 1),
    CONTACT('/', false, 0, Trigger.values().length - 1),
    LETTER('A', true, 0, 127),
    /**
     * A forge rune laid on the plate by the Runeforge, its value a place in {@link RuneIndex}. A grade is the
     * hilt, a source; every other rune passes charge on as a contact always closed does. Never in the palette:
     * only the forge makes one. Its most is the last place in {@link RuneIndex}, so every value is a rune:
     * a rune appended there raises it.
     */
    RUNE('#', false, 0, 63);

    private final char symbol;
    private final boolean metal;
    private final int least;
    private final int most;

    MarkKind(char symbol, boolean metal, int least, int most) {
        this.symbol = symbol;
        this.metal = metal;
        this.least = least;
        this.most = most;
    }

    /** How the share text writes it. Conduits and letters write themselves. */
    public char symbol() {
        return symbol;
    }

    /** Only metal: charge is in all of it at once, and it is not a part. */
    public boolean metal() {
        return metal;
    }

    public int least() {
        return least;
    }

    public int most() {
        return most;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MarkKind byKey(String key) {
        for (MarkKind kind : values()) {
            if (kind.key().equals(key)) {
                return kind;
            }
        }
        return null;
    }

    public static MarkKind bySymbol(char symbol) {
        for (MarkKind kind : values()) {
            if (kind != CONDUIT && kind != LETTER && kind.symbol == symbol) {
                return kind;
            }
        }
        return null;
    }
}
