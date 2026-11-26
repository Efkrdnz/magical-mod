package com.efkrdnz.magical.magic.kinesis;

/**
 * The two ghost hands of a wielder, shared by everything they do: grabbing, guarding and the gestures
 * of empty hands. Holds only the clocks (in game time); which hands are at work this moment is the
 * caller's to say, as a mask. Pure and immutable; {@code HandPairTest} pins it.
 */
public record HandPair(Hand left, Hand right) {
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int BOTH = LEFT | RIGHT;
    public static final HandPair WHOLE = new HandPair(Hand.WHOLE, Hand.WHOLE);
    /** From this rung (World Lifter) a grab takes both hands when it can. */
    private static final int TWO_HANDED_RUNG = 3;

    public enum State {
        /** At its post. */
        READY,
        /** Holding, or making a gesture: not available, and cannot be broken. */
        BUSY,
        /** Answered something small. It may grab; it does not answer. */
        RESTING,
        /** Shattered. It does nothing until it has formed again. */
        BROKEN
    }

    /** One hand's clock: out of service until a tick, and whether because it was broken. */
    public record Hand(long until, boolean broken) {
        public static final Hand WHOLE = new Hand(0L, false);

        boolean over(long now) {
            return now >= until;
        }

        /** The later of two clocks; a broken hand is not made whole by resting, nor sooner back. */
        Hand with(long until, boolean broken, long now) {
            if (over(now)) {
                return new Hand(until, broken);
            }
            return new Hand(Math.max(this.until, until), this.broken || broken);
        }
    }

    public Hand hand(int side) {
        return side == LEFT ? left : right;
    }

    public State state(int side, int busy, long now) {
        if ((busy & side) != 0) {
            return State.BUSY;
        }
        Hand hand = hand(side);
        if (hand.over(now)) {
            return State.READY;
        }
        return hand.broken() ? State.BROKEN : State.RESTING;
    }

    /** The hands that may answer something. */
    public int ready(int busy, long now) {
        return mask(busy, now, false);
    }

    /** The hands that may take hold of something: resting is no reason not to. */
    public int free(int busy, long now) {
        return mask(busy, now, true);
    }

    private int mask(int busy, long now, boolean resting) {
        int mask = 0;
        for (int side : new int[] {LEFT, RIGHT}) {
            State state = state(side, busy, now);
            if (state == State.READY || resting && state == State.RESTING) {
                mask |= side;
            }
        }
        return mask;
    }

    public HandPair rest(int hands, long now, int ticks) {
        return with(hands, now, ticks, false);
    }

    public HandPair shatter(int hands, long now, int ticks) {
        return with(hands, now, ticks, true);
    }

    private HandPair with(int hands, long now, int ticks, boolean broken) {
        long until = now + Math.max(0, ticks);
        return new HandPair((hands & LEFT) == 0 ? left : left.with(until, broken, now),
                (hands & RIGHT) == 0 ? right : right.with(until, broken, now));
    }

    /** Nothing is left to wait for. */
    public boolean whole(long now) {
        return left.over(now) && right.over(now);
    }

    // ---- who does what ----

    /** Which of the {@code free} hands a grab takes: both from Tier 4, else the right one, else the left; 0 for none. */
    public static int grab(int free, int rung) {
        if (rung >= TWO_HANDED_RUNG && free == BOTH) {
            return BOTH;
        }
        return (free & RIGHT) != 0 ? RIGHT : free & LEFT;
    }

    /** Which of the {@code ready} hands answer, {@code hands} of them, the one on the side it comes from first; 0 for not enough. */
    public static int answering(int ready, int hands, boolean fromRight) {
        if (hands >= 2) {
            return ready == BOTH ? BOTH : 0;
        }
        int near = fromRight ? RIGHT : LEFT;
        return hands < 1 ? 0 : (ready & near) != 0 ? near : ready;
    }

    /** How much a wielder carries who has only one hand to do it with: half, and never nothing. */
    public static int carried(int whole, boolean oneHanded) {
        return oneHanded ? Math.max(1, whole / 2) : whole;
    }
}
