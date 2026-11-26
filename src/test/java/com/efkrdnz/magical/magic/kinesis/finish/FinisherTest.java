package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** Which finisher a body gets, by its shape and the hands there are. */
class FinisherTest {
    static final Anatomy ZOMBIE = Anatomy.measured(new AABB(-0.5, 0, -0.25, 0.5, 2, 0.9), new AABB(-0.25, 0.75, -0.25, 0.25, 2, 0.25),
            new AABB(-0.25, 0.75, -0.125, 0.25, 1.5, 0.125), new AABB(-0.25, 1.5, -0.25, 0.25, 2, 0.25));
    static final Anatomy SPIDER = Anatomy.measured(new AABB(-1, 0, -1, 1, 0.8, 0.8), new AABB(-0.31, 0.3, -0.95, 0.31, 0.8, 0.7),
            new AABB(-0.31, 0.3, -0.95, 0.31, 0.8, -0.2), new AABB(-0.25, 0.3, 0.2, 0.25, 0.8, 0.7));
    static final Anatomy CHICK = Anatomy.measured(new AABB(-0.2, 0, -0.2, 0.2, 0.7, 0.2), new AABB(-0.2, 0.2, -0.2, 0.2, 0.7, 0.2),
            new AABB(-0.2, 0.2, -0.2, 0.2, 0.5, 0.2), new AABB(-0.1, 0.45, 0.1, 0.1, 0.7, 0.3));
    static final Anatomy SLIME = Anatomy.box(1.0, 1.0);
    static final Anatomy GOLEM = Anatomy.measured(new AABB(-0.85, 0, -0.4, 0.85, 2.7, 0.4), new AABB(-0.56, 1.0, -0.4, 0.56, 2.7, 0.4),
            new AABB(-0.56, 1.45, -0.34, 0.56, 2.2, 0.34), new AABB(-0.25, 2.1, -0.1, 0.25, 2.7, 0.4));

    @Test
    void shapesAreRead() {
        assertEquals(Build.TALL, ZOMBIE.build());
        assertEquals(Build.LONG, SPIDER.build());
        assertTrue(CHICK.isSmall());
        assertFalse(ZOMBIE.isSmall());
    }

    @Test
    void aThrustImpalesOneAndSkewersARowAndSometimesSheathes() {
        assertEquals(List.of(Finisher.SHEATHE, Finisher.IMPALE), Finisher.suiting(Grip.POINT, ZOMBIE));
        assertEquals(List.of(Finisher.SHEATHE, Finisher.IMPALE), Finisher.suiting(Grip.POINT, SPIDER));
        assertTrue(Finisher.SKEWER.suits(Grip.POINT, List.of(ZOMBIE, SPIDER, CHICK)));
        assertFalse(Finisher.IMPALE.suits(Grip.POINT, List.of(ZOMBIE, SPIDER)));
        assertFalse(Finisher.SKEWER.suits(Grip.POINT, List.of(ZOMBIE)));
        for (Grip grip : new Grip[] {Grip.EDGE, Grip.EDGES, Grip.HOST, Grip.ONE, Grip.BOTH, Grip.FLAT}) {
            assertFalse(Finisher.IMPALE.suits(grip, ZOMBIE), grip.name());
            assertFalse(Finisher.SKEWER.suits(grip, List.of(ZOMBIE, SPIDER)), grip.name());
        }
        // Two in three on the point, a third a Sheathe; and the last one is no bar, or the two would take turns.
        for (List<Anatomy> bodies : List.of(List.of(ZOMBIE), List.of(ZOMBIE, SPIDER))) {
            Finisher point = bodies.size() == 1 ? Finisher.IMPALE : Finisher.SKEWER;
            int onPoint = 0;
            for (int seed = 0; seed < 300; seed++) {
                Finisher picked = Finisher.pick(Grip.POINT, bodies, seed, point);
                assertTrue(picked == point || picked == Finisher.SHEATHE, picked.name());
                onPoint += picked == point ? 1 : 0;
            }
            assertEquals(200, onPoint);
        }
        assertEquals(Finisher.SKEWER, Finisher.pick(Grip.POINT, List.of(ZOMBIE, SPIDER), Finisher.SKEWER.asking(), null));
    }

    @Test
    void aHeadThatIsTheWholeBodyIsNoHead() {
        AABB all = new AABB(-0.5, 0, -0.5, 0.5, 1, 0.5);
        assertNull(Anatomy.measured(all, all, null, all).head());
    }

    @Test
    void aFlatHeadAndNothingElseStillHasATrunk() {
        AABB card = new AABB(-0.25, 1, 0, 0.25, 1.5, 0);
        assertTrue(Anatomy.measured(card, card, null, card).torso() != null);
    }

    @Test
    void aMansAndASpidersDeaths() {
        assertEquals(List.of(Finisher.RIP, Finisher.FLICK, Finisher.SQUEEZE, Finisher.WRING, Finisher.DRAW, Finisher.POP, Finisher.SPLIT, Finisher.SNAP, Finisher.MASH),
                Finisher.suiting(Grip.BOTH, ZOMBIE));
        assertEquals(List.of(Finisher.RIP, Finisher.FLICK, Finisher.PULL, Finisher.POP, Finisher.SNAP, Finisher.MASH), Finisher.suiting(Grip.BOTH, SPIDER));
        assertEquals(List.of(Finisher.SQUEEZE, Finisher.POP, Finisher.MASH), Finisher.suiting(Grip.ONE, ZOMBIE));
        assertEquals(List.of(Finisher.SQUEEZE, Finisher.PINCH, Finisher.POP, Finisher.MASH), Finisher.suiting(Grip.ONE, CHICK));
    }

    @Test
    void whatASwordKillsDiesOfSwords() {
        assertEquals(List.of(Finisher.SHEATHE), Finisher.suiting(Grip.EDGE, ZOMBIE));
        assertEquals(List.of(Finisher.SHEATHE, Finisher.QUARTER), Finisher.suiting(Grip.EDGES, SLIME));
        assertEquals(List.of(Finisher.HEDGEHOG), Finisher.suiting(Grip.HOST, SPIDER));
        for (int seed = 0; seed < 40; seed++) {
            assertEquals(Finisher.SHEATHE, Finisher.pick(Grip.EDGES, List.of(ZOMBIE, SPIDER), seed, Finisher.SHEATHE));
            assertEquals(Finisher.HEDGEHOG, Finisher.pick(Grip.HOST, List.of(ZOMBIE, SPIDER, CHICK), seed, null));
            for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH, Grip.FLAT}) {
                assertFalse(Finisher.pick(grip, List.of(ZOMBIE), seed, null).isSteel());
                assertFalse(grip == Grip.FLAT ? false : Finisher.pick(grip, List.of(ZOMBIE, SLIME), seed, null).isSteel());
            }
        }
    }

    @Test
    void whatHasNoHeadIsFlickedOrMashed() {
        for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH}) {
            assertEquals(List.of(Finisher.TOSS, Finisher.MASH), Finisher.suiting(grip, SLIME));
        }
        assertEquals(List.of(Finisher.FLATTEN), Finisher.suiting(Grip.FLAT, SLIME));
    }

    @Test
    void aFistGoesThroughWhatHasTheChestForIt() {
        assertTrue(Finisher.suiting(Grip.BOTH, GOLEM).contains(Finisher.PIERCE));
        assertTrue(Finisher.suiting(Grip.ONE, GOLEM).contains(Finisher.PIERCE));
        assertFalse(Finisher.suiting(Grip.BOTH, ZOMBIE).contains(Finisher.PIERCE));
        assertFalse(Finisher.suiting(Grip.BOTH, SPIDER).contains(Finisher.PIERCE));
        int pierced = 0;
        for (int seed = 0; seed < 120; seed++) {
            pierced += Finisher.pick(Grip.BOTH, List.of(GOLEM), seed, null) == Finisher.PIERCE ? 1 : 0;
        }
        assertTrue(pierced > 20, "what it is for is to have it oftener than the rest: " + pierced);
    }

    @Test
    void twoAreSmashedTogetherAndMoreAreMashed() {
        List<Anatomy> two = List.of(ZOMBIE, SPIDER);
        List<Anatomy> five = List.of(ZOMBIE, ZOMBIE, SPIDER, SLIME, CHICK);
        assertEquals(Set.of(Finisher.CLASH, Finisher.KNOCK, Finisher.STACK, Finisher.WHIRL, Finisher.REND, Finisher.MASH), had(Grip.BOTH, two));
        assertEquals(Set.of(Finisher.MASH, Finisher.REND, Finisher.WHIRL, Finisher.CLUB), had(Grip.BOTH, five));
        assertEquals(Set.of(Finisher.CLICK, Finisher.MASH, Finisher.WHIRL), had(Grip.ONE, five));
        assertFalse(had(Grip.BOTH, List.of(ZOMBIE, SLIME)).contains(Finisher.KNOCK), "a slime has no head to knock");
        assertTrue(had(Grip.BOTH, List.of(ZOMBIE, ZOMBIE, ZOMBIE)).contains(Finisher.STACK));
        assertEquals(Finisher.CLICK, Finisher.pick(Grip.BOTH, five, Finisher.CLICK.asking(), null));
        assertNotEquals(Finisher.WRING, Finisher.pick(Grip.BOTH, five, Finisher.WRING.asking(), null));
    }

    private static int scrambled(int seed) {
        return new java.util.Random(seed * 7919L).nextInt() & Integer.MAX_VALUE;
    }

    private static Set<Finisher> had(Grip grip, List<Anatomy> bodies) {
        Set<Finisher> had = new HashSet<>();
        Finisher last = null;
        for (int seed = 0; seed < 400; seed++) {
            Finisher now = Finisher.pick(grip, bodies, scrambled(seed), last);
            assertTrue(now.suits(grip, bodies), now + " of " + bodies.size());
            assertNotEquals(last, now);
            had.add(now);
            last = now;
        }
        return had;
    }

    @Test
    void theSameOneIsNotHadTwiceRunningWhereThereIsAnother() {
        Finisher last = null;
        Set<Finisher> had = new HashSet<>();
        for (int seed = 0; seed < 200; seed++) {
            Finisher now = Finisher.pick(Grip.BOTH, List.of(ZOMBIE), scrambled(seed), last);
            assertNotEquals(last, now);
            had.add(now);
            last = now;
        }
        assertEquals(9, had.size());
        assertEquals(Finisher.MASH, Finisher.pick(Grip.BOTH, List.of(SLIME), 3, Finisher.TOSS));
        assertEquals(Finisher.FLATTEN, Finisher.pick(Grip.FLAT, List.of(SLIME), 3, Finisher.FLATTEN));
    }

    @Test
    void oneMayBeAskedForWhereItSuits() {
        assertEquals(Finisher.WRING, Finisher.pick(Grip.BOTH, List.of(ZOMBIE), Finisher.WRING.asking(), Finisher.WRING));
        assertTrue(Finisher.suiting(Grip.BOTH, SPIDER).contains(Finisher.pick(Grip.BOTH, List.of(SPIDER), Finisher.WRING.asking(), null)));
    }
}
