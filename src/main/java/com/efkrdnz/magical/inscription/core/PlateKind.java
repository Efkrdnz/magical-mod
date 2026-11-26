package com.efkrdnz.magical.inscription.core;

import java.util.Locale;

/** The grid an item gives an engraver, and its outline. */
public enum PlateKind {
    BLADE(26, 5, Carry.HAND),
    HEAD(15, 9, Carry.HAND),
    SHAFT(24, 5, Carry.HAND),
    BOSS(13, 13, Carry.HAND),
    HELM(13, 7, Carry.WORN),
    CHEST(17, 11, Carry.WORN),
    LEGS(11, 13, Carry.WORN),
    BOOTS(13, 7, Carry.WORN),
    SHELL(11, 9, Carry.SHELL),
    SLAB(15, 15, Carry.SLAB),
    CHARM(9, 9, Carry.CHARM),
    CORE(13, 13, Carry.MACHINE);

    private final int width;
    private final int height;
    private final Carry carry;

    PlateKind(int width, int height, Carry carry) {
        this.width = width;
        this.height = height;
        this.carry = carry;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int cells() {
        return width * height;
    }

    public Carry carry() {
        return carry;
    }

    /** A thing nobody has to be holding: only verses can be cast from it. */
    public boolean loose() {
        return carry == Carry.SHELL || carry == Carry.SLAB || carry == Carry.MACHINE;
    }

    /** Whether this cell is on the item at all. */
    public boolean has(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return false;
        }
        return switch (this) {
            case BLADE -> Math.abs(y - 2) <= width - 1 - x;
            case SHAFT, SLAB -> true;
            case HEAD -> cornerDistance(x, y) >= 2;
            case SHELL, HELM -> cornerDistance(x, y) >= (this == HELM && y > height / 2 ? 0 : 2);
            case CHARM, CORE -> cornerDistance(x, y) >= 3;
            case BOSS -> sq(x - 6) + sq(y - 6) <= 42;
            case CHEST -> !(y < 2 && x >= 6 && x <= 10);
            case LEGS -> !(x == 5 && y >= 5);
            case BOOTS -> !(x >= 5 && x <= 7 && y < 4);
        };
    }

    public int cell(int x, int y) {
        return y * width + x;
    }

    public int x(int cell) {
        return cell % width;
    }

    public int y(int cell) {
        return cell / width;
    }

    /** The cell one step that way, or -1 off the plate. */
    public int beside(int cell, Facing way) {
        int x = x(cell) + way.dx();
        int y = y(cell) + way.dy();
        return has(x, y) ? cell(x, y) : -1;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PlateKind byKey(String key) {
        for (PlateKind kind : values()) {
            if (kind.key().equals(key)) {
                return kind;
            }
        }
        return null;
    }

    private int cornerDistance(int x, int y) {
        return Math.min(x, width - 1 - x) + Math.min(y, height - 1 - y);
    }

    private static int sq(int v) {
        return v * v;
    }
}
