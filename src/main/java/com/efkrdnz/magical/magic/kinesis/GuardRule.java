package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.magic.Apex;

/**
 * What the Guard stance does about a thing coming at its wielder, and what it costs the hands. Powers
 * and rungs are code tiers; a power under zero is a forbidden layer. Pure; {@code GuardRuleTest} pins it.
 */
public final class GuardRule {
    /** The layer nothing answers. */
    private static final int AUTHORITY_LAYER = 6;

    /** An answer: how many hands it takes and what becomes of them. Sent by ordinal: add at the end. */
    public enum Answer {
        NONE(0, 0, false),
        /** A projectile, in one palm. */
        CATCH(1, 40, false),
        /** Weak magic, flicked aside. */
        FLICK(1, 80, false),
        /** The wielder's own tier: one hand stops it and is broken. */
        BLOCK(1, 400, true),
        /** A tier above, or forbidden magic: both hands, and both are broken. */
        BRACE(2, 800, true);

        private static final Answer[] VALUES = values();

        private final int hands;
        private final int ticks;
        private final boolean breaks;

        Answer(int hands, int ticks, boolean breaks) {
            this.hands = hands;
            this.ticks = ticks;
            this.breaks = breaks;
        }

        public int hands() {
            return hands;
        }

        /** How long the hands are out of service for it. */
        public int ticks() {
            return ticks;
        }

        public boolean breaks() {
            return breaks;
        }

        public static Answer byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
        }
    }

    private GuardRule() {}

    /** What a wielder of {@code rung}, reaching {@code forbiddenReach} layers down, has for magic of this power. */
    public static Answer magic(int power, int rung, int forbiddenReach) {
        if (power < 0) {
            int depth = -power;
            return depth < AUTHORITY_LAYER && depth <= forbiddenReach ? Answer.BRACE : Answer.NONE;
        }
        if (power >= Apex.APEX_TIER && rung < Apex.APEX_TIER) {
            return Answer.NONE;
        }
        if (power < rung) {
            return Answer.FLICK;
        }
        if (power == rung) {
            return Answer.BLOCK;
        }
        return power == rung + 1 ? Answer.BRACE : Answer.NONE;
    }

    /** The mana of an answer, off the price of the Guard skill. */
    public static int mana(int price, int power, Answer answer) {
        return Math.max(0, price) * (Math.abs(power) + 1) * answer.hands();
    }

    /** How long the hands are out of service, with the clock of the Guard skill tuned by {@code share}. */
    public static int ticks(Answer answer, double share) {
        return (int) Math.max(1L, Math.round(answer.ticks() * Math.max(0.1D, share)));
    }
}
