package com.efkrdnz.magical.magic.kinesis;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What a stance's two buttons do, for the stances that do more than one thing: sneak and scroll walks
 * through them ({@link #step}). Rend's are the separate things the hands of Space can open - a crack, the
 * storage, the pocket room, a gate, the Rift - and the squeeze of a subspace's wall; Reap's are pulling a
 * soul, leaving the body and siphoning one. Saved by name per stance, sent by ordinal. Pure, pinned by
 * {@code StanceModeTest}.
 */
public enum StanceMode {
    /** A button is a punch that leaves a crack in the air; a third blow on one shatters it. */
    CRACK(HandStance.REND),
    /** A button tears a slit onto the wielder's storage. */
    STORAGE(HandStance.REND),
    /** A button tears a door into the wielder's pocket room. */
    POCKET(HandStance.REND),
    /** A button kept down pulls a gate wide; scroll while pulling picks where it leads. */
    GATE(HandStance.REND),
    /** Left steps into the Rift or pulls what is looked at in after the wielder; right steps out. */
    RIFT(HandStance.REND),
    /** Scroll, inside a subspace of the wielder's own, moves its wall. */
    SQUEEZE(HandStance.REND),
    /** A button goes into a body and holds its soul out of it. */
    PULL(HandStance.REAP),
    /** A button leaves the body behind as a spirit, and brings the spirit home. */
    SPIRIT(HandStance.REAP),
    /** A button kept down on a body drinks from it: left its life, right its mana. */
    SIPHON(HandStance.REAP);

    private static final StanceMode[] VALUES = values();

    private final HandStance stance;

    StanceMode(HandStance stance) {
        this.stance = stance;
    }

    public HandStance stance() {
        return stance;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The modes of a stance, in the order sneak and scroll walks them; none for a stance of one. */
    public static List<StanceMode> of(HandStance stance) {
        return Arrays.stream(VALUES).filter(mode -> mode.stance == stance).toList();
    }

    /** Whether this stance has more than one thing on its buttons. */
    public static boolean hasModes(HandStance stance) {
        return !of(stance).isEmpty();
    }

    /** The saved mode of this stance if it is one of its, else its first; null for a stance of one. */
    public static StanceMode pick(HandStance stance, String saved) {
        List<StanceMode> modes = of(stance);
        if (modes.isEmpty()) {
            return null;
        }
        for (StanceMode mode : modes) {
            if (mode.name().equals(saved)) {
                return mode;
            }
        }
        return modes.get(0);
    }

    /** The mode {@code by} steps from {@code from} in this stance, round the end and back. */
    public static StanceMode step(HandStance stance, StanceMode from, int by) {
        List<StanceMode> modes = of(stance);
        if (modes.isEmpty()) {
            return null;
        }
        int at = Math.max(0, modes.indexOf(from));
        return modes.get(Math.floorMod(at + by, modes.size()));
    }

    /** Null for anything a client should not have sent. */
    public static StanceMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }
}
