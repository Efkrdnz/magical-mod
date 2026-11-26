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
    /** Run through, lifted on the blade, and the sword turned in it until it bursts. */
    IMPALE(Grip.POINT, End.BURST),
    /** A row of them run through, packed down the blade together, and all of them burst at the turn of it. */
    SKEWER(Grip.POINT, End.BURST);

    /**
     * What is left: a head and a body, two halves, bits, all of it to come apart later, pulp, a body without
     * its head, all of it limp, limbs, one lump of all of them, something flat, a body with a hole in it, what swords have cut.
     */
    public enum End { HEAD, HALVES, BURST, WHOLE, PULP, POP, LIMP, LIMBS, LUMP, FLAT, HOLE, SLICES }

    private static final Finisher[] VALUES = values();
    private static final int LIMBS = 2;
    private static final int STACKED = 4;
    /** Blocks across a chest, and up it, for a fist to go through. */
    private static final double BROAD = 0.85D;
    private static final double DEEP = 0.6D;
    private static final double ALL_CHEST = 1.4D;
    /** Of one that is the finisher for what it is, how many chances it has for another's one. */
    private static final int FAVOURED = 3;
    /** Of a thrust, how many chances the point has against a Sheathe's one. */
    private static final int POINTED = 2;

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
        return this == SHEATHE || this == QUARTER || this == HEDGEHOG || this == SEVER || this == UNSTRUNG || this == DICE
                || this == IMPALE || this == SKEWER;
    }

    private boolean suitsSteel(Grip hands, int count) {
        return switch (this) {
            case SHEATHE -> hands == Grip.EDGE || hands == Grip.EDGES || hands == Grip.POINT;
            case IMPALE -> hands == Grip.POINT && count == 1;
            case SKEWER -> hands == Grip.POINT && count > 1;
            case QUARTER -> hands == Grip.EDGES && count == 1;
            case HEDGEHOG -> hands == Grip.HOST;
            case SEVER -> hands == Grip.WIRE && count == 1;
            case UNSTRUNG -> hands == Grip.STRUNG && count == 1;
            case DICE -> hands == Grip.WEB && count == 1;
            default -> false;
        };
    }

    public boolean suits(Grip hands, Anatomy body) {
        if (hands.isSteel() || hands == Grip.POINT || isSteel()) {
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
            case CLASH, KNOCK, STACK, CLUB, FLATTEN, SHEATHE, QUARTER, HEDGEHOG, SEVER, UNSTRUNG, DICE, IMPALE, SKEWER -> false;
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
        if (hands.isSteel() || hands == Grip.POINT || isSteel()) {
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
            case SKEWER -> 3;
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
            case CLASH, PIERCE -> FAVOURED;
            case IMPALE, SKEWER -> POINTED;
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
        // Of a thrust there are two to choose from, and never the last one would only be taking turns.
        List<Finisher> others = hands == Grip.POINT ? chances : chances.stream().filter(finisher -> finisher != last).toList();
        List<Finisher> from = others.isEmpty() ? chances : others;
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
