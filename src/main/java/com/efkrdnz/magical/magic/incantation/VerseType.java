package com.efkrdnz.magical.magic.incantation;

/**
 * Noita's eight action types under our names, in Noita's order (OTHER is CONTROL). Three things the
 * type decides, all ported: which cards make a press "have produced a body" (what spends every
 * card's use), which cards an Impose walks over, and which cards make a payload worth a Latch.
 */
public enum VerseType {
    PROJECTILE,
    STATIC,
    MODIFIER,
    MULTICAST,
    MATERIAL,
    CONTROL,
    UTILITY,
    PASSIVE;

    /** {@code got_projectiles}: a press that played one of these spends the uses of every card in hand. */
    public boolean spawnsBodies() {
        return this == PROJECTILE || this == STATIC || this == MATERIAL;
    }

    /** A card of this type spends its use even on a press that produced no body. */
    public boolean spendsUseAlone() {
        return this == CONTROL || this == UTILITY;
    }

    /** What an Impose scans over on its way to a target. */
    public boolean imposeScans() {
        return this == MODIFIER || this == PASSIVE || this == CONTROL || this == MULTICAST;
    }

    /** A colour per type, so a deck reads before a name is read: the Grimoire grid and the verse item's tooltip. */
    public int color() {
        return switch (this) {
            case PROJECTILE -> 0x5FD4FF;
            case STATIC -> 0x7FE0A8;
            case MODIFIER -> 0xF7D774;
            case MULTICAST -> 0xB48AFF;
            case MATERIAL -> 0xC8A878;
            case CONTROL -> 0xFF9E6B;
            case UTILITY -> 0x9FE7E7;
            case PASSIVE -> 0xD0D0D0;
        };
    }

    /** What makes a payload worth spawning a Latch for, and what an Impose may target. */
    public boolean payloadWorthy() {
        return this == PROJECTILE || this == STATIC || this == MATERIAL || this == UTILITY;
    }
}
