package com.efkrdnz.magical.inscription.core;

/** What an item can carry. */
public enum MaterialRow {
    PLAIN(1, 3, 1),
    STONE(1, 4, 1),
    IRON(2, 6, 2),
    GOLD(3, 6, 3),
    DIAMOND(4, 8, 3),
    NETHERITE(5, 10, 4),
    SHELL(3, 3, 2),
    SLAB(4, 6, 3),
    CHARM(3, 6, 2),
    CORE(4, 8, 3);

    private final int level;
    private final int slots;
    private final int casters;

    MaterialRow(int level, int slots, int casters) {
        this.level = level;
        this.slots = slots;
        this.casters = casters;
    }

    public int level() {
        return level;
    }

    public int slots() {
        return slots;
    }

    public int casters() {
        return casters;
    }
}
