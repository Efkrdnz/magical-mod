package com.efkrdnz.magical.magic.kinesis;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What the two mouse buttons do while a Telekinesis hand holds something: the wheel picks one of
 * these. The left button is what it does to each thing held, the right one what it does between them
 * or with them. Saved by name, sent by ordinal, so the order is the order of the wheel.
 */
public enum KinesisHold {
    CAST("telekinesis_launch", "telekinesis_whirl", Needs.ANYTHING, Needs.ANYTHING),
    WRING("telekinesis_shake", "telekinesis_pour", Needs.A_BODY, Needs.A_BODY),
    CRUSH("telekinesis_clench", "telekinesis_clap", Needs.ANYTHING, Needs.ANYTHING),
    DRAIN("telekinesis_drink_life", "telekinesis_drink_mana", Needs.A_BODY, Needs.A_BODY),
    RAM("telekinesis_knock", "telekinesis_batter", Needs.TWO, Needs.ANYTHING),
    /** The hands of Space: away into it, and somewhere else. */
    REND(HandBond.SPACE, "rend_stow", "rend_fold", Needs.ANYTHING, Needs.ANYTHING),
    /** The hands of Soul: a soul into the ground held, and one for another. */
    REAP(HandBond.SOUL, "reap_animate", "reap_exchange", Needs.ANYTHING, Needs.ANYTHING),
    /** The hands of Sound: all of its kind ring with it, and it comes apart. */
    RESOUND(HandBond.SOUND, "resound_fork", "resound_shatter", Needs.ANYTHING, Needs.ANYTHING),
    /** The hands of a Sword Summoner: a sword out of what is held, and every sword into it. */
    SWORDHAND(HandBond.STEEL, "swordhand_draw", "swordhand_pincushion", Needs.ANYTHING, Needs.ANYTHING),
    /** The hands of Mind: what is held strung up overhead, and tied to something else. */
    PUPPET(HandBond.MIND, "puppet_hang", "puppet_knot", Needs.ANYTHING, Needs.ANYTHING);

    /** What a power has to have in the hand. */
    private enum Needs { ANYTHING, A_BODY, TWO }

    private static final KinesisHold[] VALUES = values();

    private final HandBond bond;
    private final String left;
    private final String right;
    private final Needs leftNeeds;
    private final Needs rightNeeds;

    KinesisHold(String left, String right, Needs leftNeeds, Needs rightNeeds) {
        this(null, left, right, leftNeeds, rightNeeds);
    }

    KinesisHold(HandBond bond, String left, String right, Needs leftNeeds, Needs rightNeeds) {
        this.bond = bond;
        this.left = left;
        this.right = right;
        this.leftNeeds = leftNeeds;
        this.rightNeeds = rightNeeds;
    }

    /** The id path of the hidden skill behind one button. */
    public String power(boolean rightButton) {
        return rightButton ? right : left;
    }

    /** The rung that first has this button's power. */
    public int firstRung(boolean rightButton) {
        return bond != null ? bond.part(power(rightButton)).rung() : KinesisLadder.firstRungOf(power(rightButton));
    }

    /** Whether this button does anything for this wielder. */
    public boolean has(boolean rightButton, HandBonds bonds) {
        return bond == null ? bonds.rung() >= firstRung(rightButton) : bonds.has(power(rightButton));
    }

    public boolean isKnown(HandBonds bonds) {
        return has(false, bonds);
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether this button can act on a hand of so many living bodies, with or without ground in it. */
    public boolean worksOn(boolean rightButton, int bodies, boolean mass) {
        return switch (rightButton ? rightNeeds : leftNeeds) {
            case ANYTHING -> true;
            case A_BODY -> bodies > 0;
            case TWO -> bodies > 0 && bodies + (mass ? 1 : 0) > 1;
        };
    }

    /** The Holds a wielder has, in wheel order. */
    public static List<KinesisHold> known(HandBonds bonds) {
        return Arrays.stream(VALUES).filter(hold -> hold.isKnown(bonds)).toList();
    }

    /** {@code by} steps round the wheel of this wielder. */
    public static KinesisHold step(KinesisHold from, int by, HandBonds bonds) {
        List<KinesisHold> known = known(bonds);
        int at = Math.max(0, known.indexOf(from));
        return known.get(Math.floorMod(at + by, known.size()));
    }

    /** The saved choice if this wielder has it, else what the rung had before there was a choice. */
    public static KinesisHold pick(String saved, HandBonds bonds) {
        for (KinesisHold hold : VALUES) {
            if (hold.name().equals(saved) && hold.isKnown(bonds)) {
                return hold;
            }
        }
        return bonds.rung() >= CRUSH.firstRung(false) ? CRUSH : CAST;
    }

    /** Null for anything a client should not have sent. */
    public static KinesisHold byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }
}
