package com.efkrdnz.magical.beast;

import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.physics.SpellNature;

import java.util.EnumSet;
import java.util.Set;

/**
 * What a beast is made of and what undoes it, in the vocabulary the Space laws already use: a set of
 * {@link SpellNature}s, plus schools where natures cannot say it (Soul, Dark, Spatial). Pure.
 *
 * <p>A hit of several natures is averaged over them, as the Space laws average. Each nature the
 * element names is cut by the rank's resistance, each one the weakness names is {@link
 * BeastRank#WEAKNESS}, the rest pass whole. MYTHIC answers to schools only: a mythic hit is resisted
 * only by a beast whose element names its school. A hit with no nature at all (a bite, a sword) is
 * untouched.
 */
public record BeastElement(int natures, Set<MagicSchool> schools, int weakNatures, Set<MagicSchool> weakSchools) {

    public BeastElement {
        schools = schools.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(schools));
        weakSchools = weakSchools.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(weakSchools));
    }

    public static BeastElement of(int natures, int weakNatures) {
        return new BeastElement(natures, Set.of(), weakNatures, Set.of());
    }

    /**
     * The share of a hit this beast takes at a rank.
     *
     * @param incoming the hit's nature mask (0: none known)
     * @param school   the hit's school, or null
     */
    public double factor(BeastRank rank, int incoming, MagicSchool school) {
        if (incoming == 0) {
            return 1.0;
        }
        double sum = 0;
        int count = 0;
        for (SpellNature nature : SpellNature.values()) {
            if (!nature.in(incoming)) {
                continue;
            }
            count++;
            sum += nature == SpellNature.MYTHIC ? bySchool(rank, school) : byNature(rank, nature);
        }
        return sum / count;
    }

    private double byNature(BeastRank rank, SpellNature nature) {
        if (nature.in(natures)) {
            return 1.0 - rank.resist();
        }
        return nature.in(weakNatures) ? BeastRank.WEAKNESS : 1.0;
    }

    private double bySchool(BeastRank rank, MagicSchool school) {
        if (school != null && schools.contains(school)) {
            return 1.0 - rank.resist();
        }
        return school != null && weakSchools.contains(school) ? BeastRank.WEAKNESS : 1.0;
    }

    /** True if a hit of this mask lands for nothing at this rank: the apex is immune to its element. */
    public boolean immune(BeastRank rank, int incoming, MagicSchool school) {
        return factor(rank, incoming, school) <= 0.0;
    }
}
