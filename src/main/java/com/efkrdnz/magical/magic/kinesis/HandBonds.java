package com.efkrdnz.magical.magic.kinesis;

import java.util.Arrays;
import java.util.List;

/**
 * What one wielder has that the hands answer to. Pure; {@code HandBondTest} pins it.
 *
 * @param rung      of Telekinesis, 0 to 4; -1 for none
 * @param authority null for none, and for one the hands do not answer to
 * @param sword     the rung of the Sword Summoner line, 0 to 3; -1 for none
 */
public record HandBonds(int rung, HandBond authority, int sword) {
    public static HandBonds of(int rung) {
        return new HandBonds(rung, null, -1);
    }

    public static HandBonds of(int rung, HandBond authority) {
        return new HandBonds(rung, authority, -1);
    }

    /** How far the other half of this one has come; -1 without it. */
    public int level(HandBond bond) {
        return bond == HandBond.STEEL ? sword : bond == authority ? 0 : -1;
    }

    /** Whether anything of it is this wielder's. */
    public boolean has(HandBond bond) {
        return bond.parts().stream().anyMatch(part -> has(bond, part));
    }

    /** Whether this skill is, of any bond. */
    public boolean has(String skill) {
        return Arrays.stream(HandBond.values()).anyMatch(bond -> bond.parts().stream().anyMatch(part -> part.skill().equals(skill) && has(bond, part)));
    }

    private boolean has(HandBond bond, HandBond.Part part) {
        return rung >= part.rung() && level(bond) >= part.level();
    }

    /** Paths of every hidden skill that is this wielder's, in the order of the bonds. */
    public List<String> skills() {
        return Arrays.stream(HandBond.values())
                .flatMap(bond -> bond.parts().stream().filter(part -> has(bond, part))).map(HandBond.Part::skill).toList();
    }
}
