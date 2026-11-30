package com.efkrdnz.magical.magic.kinesis.rend;

import java.util.Objects;

/**
 * The Rift: a plane laid over the world, which the hands of Space tear a way into. Everything in it is
 * of one rift - its wielder's - and the world is of none. What is in a rift and what is not cannot touch
 * each other: no blow, shot or spell crosses between them, and nothing hunts across. Whoever is in a rift
 * sees the whole world; the world does not see them. Pure: a plane is any token, null for the world, and
 * {@code RiftRulesTest} pins every rule.
 */
public final class RiftRules {

    /** Mana to step in, to pull a body in after, and to stay, a second. */
    public static final int ENTER = 30;
    public static final int PULL = 15;
    public static final int UPKEEP = 2;
    /** Ticks between two steps in, so stepping in and out is no wall against everything. */
    public static final int COOLDOWN = 100;
    /** How far a body is pulled in from, and how near the look it must be. */
    public static final double REACH = 24.0D;
    public static final double AIM = 0.22D;
    /** How long a pulled body stays in before the world takes it back; a player, less. */
    public static final int PULLED_TICKS = 400;
    public static final int PULLED_PLAYER_TICKS = 100;
    /** How many bodies one rift holds besides its wielder. */
    public static final int MOST_PULLED = 6;

    private RiftRules() {}

    /** Whether a body of one plane and a body of another may hurt or hunt each other. */
    public static boolean touch(Object one, Object other) {
        return Objects.equals(one, other);
    }

    /** Whether a viewer of one plane is shown a body of another: the world is seen from a rift, a rift is not seen from the world or another rift. */
    public static boolean seen(Object viewer, Object body) {
        return body == null || body.equals(viewer);
    }

    /** How long a pulled body stays in. */
    public static int pulledFor(boolean player) {
        return player ? PULLED_PLAYER_TICKS : PULLED_TICKS;
    }

    /** Mana for a cast at a cost scale, never under one. */
    public static int price(int base, float costScale) {
        return Math.max(1, Math.round(base * costScale));
    }
}
