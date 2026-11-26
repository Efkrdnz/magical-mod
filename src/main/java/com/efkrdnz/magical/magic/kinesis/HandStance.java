package com.efkrdnz.magical.magic.kinesis;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What the two hands do while they stand ready beside their wielder. Saved by name, sent by ordinal,
 * so the order is the order of the wheel.
 */
public enum HandStance {
    /** A button is a blow by the hand on its side ({@link HandCombo}), with nothing in the main hand. */
    BRAWL(0),
    /** They answer what comes at the wielder ({@link GuardRule}). */
    GUARD(2),
    /** Raised, and left alone: empty hands are Repulse, Stillness and Ascension. */
    SKY(2),
    /** Hands of Space: a button is a punch that leaves a crack in the air. */
    REND(HandBond.RUNG, HandBond.SPACE),
    /** Hands of Soul: a button goes into a body and holds what comes out of it. */
    REAP(HandBond.RUNG, HandBond.SOUL),
    /** Hands of Sound: a button is a snap, kept down a song, and both are a clap. */
    RESOUND(HandBond.RUNG, HandBond.SOUND),
    /** With the Sword Summoner line: a button is a swing of the sword in that hand. */
    SWORDHAND(0, HandBond.STEEL),
    /** Hands of Mind: a finger throws a string, and five of them a fan. */
    PUPPETEER(HandBond.RUNG, HandBond.MIND);

    private static final HandStance[] VALUES = values();

    private final int firstRung;
    private final HandBond bond;

    HandStance(int firstRung) {
        this(firstRung, null);
    }

    HandStance(int firstRung, HandBond bond) {
        this.firstRung = firstRung;
        this.bond = bond;
    }

    /** The mouse buttons are its hands', with nothing in the wielder's own. */
    public boolean strikes() {
        return this == BRAWL || this == REND || this == REAP || this == RESOUND || this == SWORDHAND || this == PUPPETEER;
    }

    public int firstRung() {
        return firstRung;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isKnown(HandBonds bonds) {
        return bonds.rung() >= firstRung && (bond == null || bonds.has(bond));
    }

    /** The stances a wielder has, in wheel order. */
    public static List<HandStance> known(HandBonds bonds) {
        return Arrays.stream(VALUES).filter(stance -> stance.isKnown(bonds)).toList();
    }

    /** The saved choice if this wielder has it, else the one that asks nothing of its wielder, else the first. */
    public static HandStance pick(String saved, HandBonds bonds) {
        List<HandStance> known = known(bonds);
        for (HandStance stance : known) {
            if (stance.name().equals(saved)) {
                return stance;
            }
        }
        return known.contains(GUARD) ? GUARD : known.isEmpty() ? null : known.get(0);
    }

    /** Null for anything a client should not have sent. */
    public static HandStance byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }
}
