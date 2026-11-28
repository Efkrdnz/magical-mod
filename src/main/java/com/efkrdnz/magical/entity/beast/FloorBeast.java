package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.kinesis.Leveled;

/**
 * A floor beast: a real animal with one magical rule, in five ranks (design:
 * docs/superpowers/specs/2026-11-24-floor-beasts-design.md). The rank is its level on the wielder's
 * codex scale, which is what Telekinesis's kill check reads.
 */
public interface FloorBeast extends Leveled {
    BeastRank beastRank();

    BeastElement beastElement();

    /**
     * Whether this hit misses because the beast reacted to it (a dodge, a dive): asked before the
     * element is. Ranks below the Ancient never react.
     */
    default boolean evades(net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    /**
     * What is left of a hit once the beast's own armour has had its say (the Ironclad's plates):
     * asked after {@link #evades} and before the element. 0 turns it away entirely.
     */
    default float armour(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return amount;
    }

    @Override
    default int enemyLevel() {
        return beastRank().number();
    }
}
