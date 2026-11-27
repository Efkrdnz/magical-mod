package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * How a killing blow ends. Which of them a body can have is decided by its shape and by the hands there
 * are, on the client, because a server has no models. Pure; {@code FinisherTest} pins it.
 */
public enum Finisher {
    /** One hand holds the body, the thumb and a finger of the other take the head by the temples and pull it off. */
    RIP(Grip.BOTH, End.HEAD),
    /** One hand holds the body, a finger of the other flicks the head off. */
    FLICK(Grip.BOTH, End.HEAD),
    /** A hand, or two, close until it bursts. */
    SQUEEZE(null, End.BURST),
    /** Two hands turn it opposite ways until it parts at the middle. */
    WRING(Grip.BOTH, End.HALVES),
    /** Front and back of a long body, pulled apart. */
    PULL(Grip.BOTH, End.HALVES),
    /** Something small, between thumb and finger. */
    PINCH(Grip.ONE, End.BURST),
    /** Nothing to take hold of: a finger sends the whole of it away, and it bursts where it lands. */
    TOSS(null, End.WHOLE),
    /** Under a slam. */
    FLATTEN(Grip.FLAT, End.PULP),
    /** Laid over on its side in one hand, and the head drawn out of the end of it between a thumb and a finger. */
    DRAW(Grip.BOTH, End.HEAD),
    /** Hung by the head from a hand that shuts all at once, and then lets the rest of it fall. */
    POP(null, End.POP),
    /** A hand on either side of the head, and peeled in two from there down. */
    SPLIT(Grip.BOTH, End.HALVES),
    /** The head turned a little one way, and then all the way the other. */
    SNAP(Grip.BOTH, End.LIMP),
    /** Two open palms, one to either side and neither of them on it: lifted, spread, and taken apart a limb at a time. */
    REND(Grip.BOTH, End.LIMBS),
    /** Fingers are snapped, and there is nothing holding it together. */
    CLICK(null, End.LIMBS),
    /** Two bodies, one in each hand, smashed together and then crushed into one another. */
    CLASH(Grip.BOTH, End.BURST),
    /** Two bodies hung by their heads, and the heads knocked together until they break. */
    KNOCK(Grip.BOTH, End.POP),
    /** Drawn to one point with no hand on them and kneaded there into a lump. */
    MASH(null, End.LUMP),
    /** Laid on one another and pressed flat. */
    STACK(null, End.FLAT),
    /** Stirred with a finger, round and round until their limbs fly off. */
    WHIRL(null, End.LIMBS),
    /** One of them taken by the legs and swung through the others. */
    CLUB(Grip.BOTH, End.WHOLE),
    /** A fist through the chest of something big, and out of its back. */
    PIERCE(null, End.HOLE),
    /** It stands as it was cut, until the sword is home. */
    SHEATHE(null, End.SLICES),
    /** Two cuts that cross. */
    QUARTER(Grip.EDGES, End.SLICES),
    /** A sword from every side, one after another, and all of them out at once. */
    HEDGEHOG(Grip.HOST, End.BURST),
    /** Where a wire went through it. */
    SEVER(Grip.WIRE, End.SLICES),
    /** Jerked up on its strings, turned over, and its limbs drawn off up them one by one, the head last. */
    UNSTRUNG(Grip.STRUNG, End.LIMBS),
    /** Through a web of wire: two cuts each way at once, and nine pieces. */
    DICE(Grip.WEB, End.SLICES),
    // Mayhem: the blow is the finisher, done where it landed.
    /** The edge of an open hand through the neck, and the head goes on the way the hand did. */
    CHOP(Grip.CHOP, End.HEAD),
    /** A fist an inch from the face, and the head is knocked clean off the body. */
    KNOCKOFF(Grip.FIST, End.HEAD),
    /** A fist through the chest of something big, at a punch's speed. */
    BORE(Grip.FIST, End.HOLE),
    /** A punch too big for what it hits: a round bite out of the top of it, and what is left stands a moment. */
    BLOWOUT(Grip.FIST, End.CRATER),
    /** Four fingers driven through the chest, the body lifted on them and thrown off. */
    SPEAR(Grip.SPEAR, End.HOLE),
    /** Both palms, and nothing between them after. */
    CLAP(null, End.BURST),
    /** Both fists brought down on it, and it is pressed into the ground. */
    CRUSH(Grip.CRUSH, End.PULP);

    /**
     * What is left: a head and a body, two halves, bits, all of it to come apart later, pulp, a body without
     * its head, all of it limp, limbs, one lump of all of them, something flat, a body with a hole in it, what swords have cut,
     * and a body with a round bite gone out of it.
     */
    public enum End { HEAD, HALVES, BURST, WHOLE, PULP, POP, LIMP, LIMBS, LUMP, FLAT, HOLE, SLICES, CRATER }

    private static final Finisher[] VALUES = values();
    private static final int LIMBS = 2;
    private static final int STACKED = 4;
    /** Blocks across a chest, and up it, for a fist to go through. */
    private static final double BROAD = 0.85D;
    private static final double DEEP = 0.6D;
    private static final double ALL_CHEST = 1.4D;
    /** Of one that is the finisher for what it is, how many chances it has for another's one. */
    private static final int FAVOURED = 3;

    private final Grip grip;
    private final End end;

    Finisher(Grip grip, End end) {
        this.grip = grip;
        this.end = end;
    }

    public End end() {
        return end;
    }

    /** Whether the head is pulled off it. */
    public boolean isRip() {
        return this == RIP || this == DRAW;
    }

    /** Whether it is swords that do it, or a wire. */
    public boolean isSteel() {
        return this == SHEATHE || this == QUARTER || this == HEDGEHOG || this == SEVER || this == UNSTRUNG || this == DICE;
    }

    /** Whether it is a blow of Mayhem that does it. */
    public boolean isMayhem() {
        return this == CHOP || this == KNOCKOFF || this == BORE || this == BLOWOUT || this == SPEAR || this == CLAP || this == CRUSH;
    }

    /** The blow of Mayhem it is of, for the debug command; null for one that is of none. */
    public Grip mayhemGrip() {
        return switch (this) {
            case CHOP -> Grip.CHOP;
            case KNOCKOFF, BORE, BLOWOUT -> Grip.FIST;
            case SPEAR -> Grip.SPEAR;
            case CLAP -> Grip.CLAP;
            case CRUSH -> Grip.CRUSH;
            default -> null;
        };
    }

    /**
     * A punch takes the head off what has one, a fist through what is broad, or a bite out of what is not; a chop takes the
     * head, or the bite where there is none; four fingers go through anything; palms clap anything, and fists crush it too.
     */
    private boolean suitsMayhem(Grip hands, Anatomy body, boolean isGroup) {
        return switch (this) {
            case CHOP -> hands == Grip.CHOP && body.hasHead();
            case KNOCKOFF -> hands == Grip.FIST && body.hasHead();
            case BORE -> hands == Grip.FIST && isBroad(body);
            case BLOWOUT -> hands == Grip.FIST && (isGroup || !isBroad(body)) || hands == Grip.CHOP && !body.hasHead();
            case SPEAR -> hands == Grip.SPEAR;
            case CLAP -> hands == Grip.CLAP || hands == Grip.CRUSH;
            case CRUSH -> hands == Grip.CRUSH;
            default -> false;
        };
    }

    private boolean suitsSteel(Grip hands, int count) {
        return switch (this) {
            case SHEATHE -> hands == Grip.EDGE || hands == Grip.EDGES;
            case QUARTER -> hands == Grip.EDGES && count == 1;
            case HEDGEHOG -> hands == Grip.HOST;
            case SEVER -> hands == Grip.WIRE && count == 1;
            case UNSTRUNG -> hands == Grip.STRUNG && count == 1;
            case DICE -> hands == Grip.WEB && count == 1;
            default -> false;
        };
    }

    public boolean suits(Grip hands, Anatomy body) {
        if (hands.isMayhem() || isMayhem()) {
            return hands.isMayhem() && isMayhem() && suitsMayhem(hands, body, false);
        }
        if (hands.isSteel() || isSteel()) {
            return suitsSteel(hands, 1);
        }
        if (hands == Grip.FLAT || this == FLATTEN) {
            return hands == Grip.FLAT && this == FLATTEN;
        }
        if (grip != null && grip != hands) {
            return false;
        }
        return switch (this) {
            case RIP, FLICK, POP, SNAP -> body.hasHead();
            case WRING, DRAW, SPLIT -> body.hasHead() && body.build() == Build.TALL;
            case PULL -> body.hasHead() && body.build() == Build.LONG;
            case SQUEEZE -> body.hasHead() && (hands == Grip.ONE || body.build() == Build.TALL);
            case PINCH -> body.hasHead() && body.isSmall();
            // Only what has nothing else: a body with no head to find is flicked, whatever it is.
            case TOSS -> !body.hasHead();
            case REND, CLICK, WHIRL -> body.hasHead() && body.limbs().size() >= LIMBS;
            case MASH -> true;
            case PIERCE -> isBroad(body);
            case CLASH, KNOCK, STACK, CLUB, FLATTEN, SHEATHE, QUARTER, HEDGEHOG, SEVER, UNSTRUNG, DICE,
                    CHOP, KNOCKOFF, BORE, BLOWOUT, SPEAR, CLAP, CRUSH -> false;
        };
    }

    /** Whether there is chest enough, as it is set before the wielder, for a fist. */
    private static boolean isBroad(Anatomy body) {
        double across = body.build() == Build.TALL ? body.torso().getXsize() : body.torso().getZsize();
        // What is all chest has to be more of one: a middling slime is no giant.
        return across >= (body.hasHead() ? BROAD : ALL_CHEST) && body.torso().getYsize() >= DEEP;
    }

    /** Whether it can be done to all of these at once; a body by itself is asked of its shape. */
    public boolean suits(Grip hands, List<Anatomy> bodies) {
        if (bodies.size() == 1) {
            return suits(hands, bodies.getFirst());
        }
        if (hands.isMayhem() || isMayhem()) {
            return hands.isMayhem() && isMayhem() && bodies.stream().allMatch(body -> suitsMayhem(hands, body, true));
        }
        if (hands.isSteel() || isSteel()) {
            return suitsSteel(hands, bodies.size());
        }
        if (hands == Grip.FLAT || grip != null && grip != hands) {
            return false;
        }
        return switch (this) {
            case CLASH -> bodies.size() == 2;
            case KNOCK -> bodies.size() == 2 && bodies.stream().allMatch(Anatomy::hasHead);
            case CLUB -> bodies.size() > 2;
            case STACK -> bodies.size() <= STACKED;
            case REND, CLICK, MASH, WHIRL -> true;
            default -> false;
        };
    }

    /** How many bodies it is for, for the debug command. */
    public int bodies() {
        return switch (this) {
            case CLASH, KNOCK -> 2;
            case STACK -> STACKED;
            case CLUB -> 5;
            default -> 1;
        };
    }

    private int chances(Grip hands, List<Anatomy> bodies) {
        if (!suits(hands, bodies)) {
            return 0;
        }
        return switch (this) {
            // One hand's work, where there are two.
            case CLICK -> bodies.size() > 1 && hands == Grip.BOTH ? 0 : 1;
            case CLASH, PIERCE, BORE -> FAVOURED;
            case MASH -> bodies.size() > 2 ? FAVOURED : 1;
            default -> 1;
        };
    }

    public static List<Finisher> suiting(Grip hands, Anatomy body) {
        return Arrays.stream(VALUES).filter(finisher -> finisher.suits(hands, body)).toList();
    }

    /** One of those that suit all of these, by {@code seed}, and not the {@code last} one when there is another. */
    public static Finisher pick(Grip hands, List<Anatomy> bodies, int seed, Finisher last) {
        Finisher asked = asked(seed);
        if (asked != null && asked.suits(hands, bodies)) {
            return asked;
        }
        List<Finisher> chances = new ArrayList<>();
        for (Finisher finisher : VALUES) {
            for (int i = finisher.chances(hands, bodies); i > 0; i--) {
                chances.add(finisher);
            }
        }
        List<Finisher> others = chances.stream().filter(finisher -> finisher != last).toList();
        List<Finisher> from = others.isEmpty() ? chances : others;
        if (from.isEmpty()) {
            // Nothing is meant to suit nothing, but a death is never to be without a show for it.
            return hands.isMayhem() ? BLOWOUT : TOSS;
        }
        return from.get(Math.floorMod(seed, from.size()));
    }

    /** A seed that asks for one by name, for the debug command. */
    public int asking() {
        return -1 - ordinal();
    }

    private static Finisher asked(int seed) {
        return seed < 0 && seed >= -VALUES.length ? VALUES[-1 - seed] : null;
    }
}
