package com.efkrdnz.magical.magic;

/**
 * A caster that stands above the spells it casts.
 *
 * <p>{@link Apex} adds {@link #castBoost()} to the tier of any non-negative skill this caster
 * throws, for the two apex questions only: does it go through a raised ward, and does it need an
 * apex answer. Nothing else reads it - not the depth rule, not Gluttony's reward, not the codex.
 */
public interface ApexCaster {

    /** Tiers added to a spell this caster casts; zero for a caster that is only as strong as its book. */
    int castBoost();
}
