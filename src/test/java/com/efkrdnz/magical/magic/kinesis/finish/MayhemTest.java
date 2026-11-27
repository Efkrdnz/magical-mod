package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The blows of Mayhem: which a body gets, where the hand is when it lands, and what is left of the body. */
class MayhemTest {
    private static final Vec3 HOME = new Vec3(-0.8D, 1.0D, -2.0D);
    private static final Grip[] RAGES = {Grip.FIST, Grip.CHOP, Grip.SPEAR, Grip.CLAP, Grip.CRUSH};
    private static final Anatomy MAN = TornTest.MAN;
    private static final Anatomy GOLEM = FinisherTest.GOLEM.with(TornTest.MAN.limbs());

    /** As Mayhem sets a body: where it stood, here facing its wielder. */
    private static FinishShow show(Finisher finisher, Anatomy body, Grip grip, int hands) {
        return new FinishShow(finisher, Staging.standing(Math.PI, body).placed(body), grip, Among.ALONE, null, hands);
    }

    private static int hands(Grip grip) {
        return grip == Grip.CLAP || grip == Grip.CRUSH ? HandPair.BOTH : HandPair.RIGHT;
    }

    @Test
    void aPunchTakesTheHeadPutsAFistThroughWhatIsBroadAndBitesWhatIsNot() {
        assertEquals(List.of(Finisher.KNOCKOFF, Finisher.BLOWOUT), Finisher.suiting(Grip.FIST, FinisherTest.ZOMBIE));
        assertEquals(List.of(Finisher.KNOCKOFF, Finisher.BORE), Finisher.suiting(Grip.FIST, FinisherTest.GOLEM));
        assertEquals(List.of(Finisher.BLOWOUT), Finisher.suiting(Grip.FIST, FinisherTest.SLIME));
        assertEquals(List.of(Finisher.CHOP), Finisher.suiting(Grip.CHOP, FinisherTest.ZOMBIE));
        assertEquals(List.of(Finisher.BLOWOUT), Finisher.suiting(Grip.CHOP, FinisherTest.SLIME), "a chop has no neck to go through");
        assertEquals(List.of(Finisher.SPEAR), Finisher.suiting(Grip.SPEAR, FinisherTest.CHICK));
        assertEquals(List.of(Finisher.CLAP), Finisher.suiting(Grip.CLAP, FinisherTest.SPIDER));
        assertEquals(List.of(Finisher.CLAP, Finisher.CRUSH), Finisher.suiting(Grip.CRUSH, FinisherTest.ZOMBIE));
    }

    @Test
    void mayhemIsOnlyMayhemsAndNothingElseIs() {
        List<List<Anatomy>> groups = List.of(List.of(FinisherTest.ZOMBIE), List.of(FinisherTest.GOLEM, FinisherTest.SLIME),
                List.of(FinisherTest.ZOMBIE, FinisherTest.SPIDER, FinisherTest.CHICK));
        for (int seed = 0; seed < 60; seed++) {
            for (List<Anatomy> bodies : groups) {
                for (Grip grip : RAGES) {
                    assertTrue(Finisher.pick(grip, bodies, seed, null).isMayhem(), grip + " " + seed);
                }
                for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH, Grip.EDGE, Grip.HOST}) {
                    assertFalse(Finisher.pick(grip, bodies, seed, null).isMayhem(), grip + " " + seed);
                }
            }
        }
        for (Finisher finisher : Finisher.values()) {
            assertEquals(finisher.isMayhem(), finisher.mayhemGrip() != null, finisher.name());
            if (finisher.isMayhem()) {
                assertTrue(finisher.mayhemGrip().isMayhem() && finisher.mayhemGrip().standsThere());
            }
        }
    }

    @Test
    void everyBlowIsOverAlmostAsSoonAsItLands() {
        for (Grip grip : RAGES) {
            assertTrue(grip.climax() <= 7, grip + " waits too long");
            assertTrue(grip.total() <= 44, grip + " lasts too long");
        }
    }

    @Test
    void everyHandOfEveryBlowIsARealPlaceAndTheRightOneIsThere() {
        for (Anatomy body : new Anatomy[] {MAN, FinisherTest.SPIDER, FinisherTest.CHICK, FinisherTest.SLIME, GOLEM, TornTest.BEAST}) {
            for (Grip grip : RAGES) {
                for (Finisher finisher : Finisher.suiting(grip, body)) {
                    for (int dealt : grip == Grip.CLAP || grip == Grip.CRUSH ? new int[] {HandPair.BOTH} : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
                        FinishShow show = show(finisher, body, grip, dealt);
                        boolean any = false;
                        for (double t = 0.0D; t <= grip.total(); t += 0.5D) {
                            for (boolean right : new boolean[] {true, false}) {
                                if ((dealt & (right ? HandPair.RIGHT : HandPair.LEFT)) == 0) {
                                    continue;
                                }
                                Hand hand = show.hand(right, dealt != HandPair.BOTH, t, HOME, 0.6D);
                                if (hand == null) {
                                    continue;
                                }
                                any = true;
                                assertTrue(Double.isFinite(hand.at().lengthSqr()) && hand.size() > 0.2D && hand.size() < 6.0D, finisher + " at " + t + ": " + hand);
                                assertTrue(hand.palm().lengthSqr() > 0.9D && Math.abs(hand.palm().normalize().dot(hand.fingers().normalize())) < 0.9D,
                                        finisher + " has its fingers where its palm is");
                            }
                        }
                        assertTrue(any, finisher + " has no hand, dealt by " + dealt);
                        assertTrue(show.leave() < grip.climax() + 12.0D, finisher + " keeps its hands");
                    }
                }
            }
        }
    }

    @Test
    void aChopGoesThroughTheNeckAndTheHeadGoesOnTheWayTheHandWent() {
        for (int dealt : new int[] {HandPair.RIGHT, HandPair.LEFT}) {
            FinishShow show = show(Finisher.CHOP, MAN, Grip.CHOP, dealt);
            int way = dealt == HandPair.RIGHT ? 1 : -1;
            Hand hand = show.hand(dealt == HandPair.RIGHT, true, Grip.CHOP.climax(), HOME, 0.6D);
            assertNotNull(hand);
            assertTrue(hand.at().distanceTo(show.neck()) < hand.size() * 0.5D, "the edge is not at the neck: " + hand.at());
            Hand before = show.hand(dealt == HandPair.RIGHT, true, Grip.CHOP.climax() - 1.0D, HOME, 0.6D);
            assertTrue((hand.at().x - before.at().x) * way > 0.0D, "it is not going the way it cuts");
            assertEquals(1, show.piece(show.body().head().getCenter(), true, -1));
            assertEquals(0, show.piece(show.body().torso().getCenter(), false, -1));
            assertTrue(show.loosed(1).x * way > 0.3D, "the head does not go the way of the hand");
            assertEquals(Grip.CHOP.climax(), show.released(1), 1.0E-9D);
            assertTrue(show.released(0) > show.released(1), "the body stands a moment");
            assertNull(show.hand(dealt != HandPair.RIGHT, true, Grip.CHOP.climax(), HOME, 0.6D), "the other hand has no part in it");
        }
    }

    @Test
    void aFistAnInchFromTheFaceKnocksTheHeadClean() {
        FinishShow show = show(Finisher.KNOCKOFF, MAN, Grip.FIST, HandPair.RIGHT);
        AABB head = show.body().head();
        Hand waiting = show.hand(true, true, 2.0D, HOME, 0.6D);
        Hand landed = show.hand(true, true, Grip.FIST.climax(), HOME, 0.6D);
        double knuckles = landed.at().z + landed.size() * 0.36D;
        assertEquals(head.minZ, knuckles, 0.02D, "it lands on the face");
        assertTrue(landed.at().z - waiting.at().z < 0.3D, "it was more than an inch away");
        assertTrue(landed.at().z > waiting.at().z, "it does not go in");
        assertTrue(show.loosed(1).z > 0.6D, "the head is not knocked away from the wielder");
    }

    @Test
    void aBiteTakesTheHeadAndTheChestAndLeavesTheLegsAndTheHands() {
        FinishShow show = show(Finisher.BLOWOUT, MAN, Grip.FIST, HandPair.RIGHT);
        Anatomy body = show.body();
        AABB head = body.head();
        AABB torso = body.torso();
        for (Vec3 corner : new Vec3[] {new Vec3(head.minX, head.maxY, head.minZ), new Vec3(head.maxX, head.maxY, head.maxZ), head.getCenter()}) {
            assertEquals(1, show.piece(corner, true, -1), "the head is left at " + corner);
        }
        assertEquals(1, show.piece(new Vec3(torso.getCenter().x, torso.maxY - 0.05D, torso.getCenter().z), false, -1), "the top of the chest is left");
        assertEquals(0, show.piece(new Vec3(torso.getCenter().x, torso.minY + 0.05D, torso.getCenter().z), false, -1), "nothing of the trunk is left");
        for (Anatomy.Limb leg : body.limbs().subList(2, 4)) {
            assertEquals(0, show.piece(leg.middle(), false, 2), "a leg went");
        }
        for (Anatomy.Limb arm : body.limbs().subList(0, 2)) {
            Vec3 hand = arm.joint().add(arm.middle().subtract(arm.joint()).scale(1.9D));
            assertEquals(0, show.piece(hand, false, 0), "a hand went, at " + hand);
        }
        assertTrue(show.craterRadius() > 0.3D);
        assertTrue(show.loosed(1).z > 0.3D, "what was bitten off goes the way of the fist");
    }

    @Test
    void aBiteOfSomethingLongGoesThroughItsBack() {
        FinishShow show = show(Finisher.BLOWOUT, FinisherTest.SPIDER, Grip.FIST, HandPair.RIGHT);
        assertTrue(show.craterRadius() > 0.15D && show.craterRadius() < 0.6D);
        assertEquals(1, show.piece(show.crater(), false, -1));
    }

    @Test
    void fourFingersGoThroughAndCarryItUp() {
        FinishShow show = show(Finisher.SPEAR, MAN, Grip.SPEAR, HandPair.RIGHT);
        AABB torso = show.body().torso();
        Hand drawn = show.hand(true, true, 1.5D, HOME, 0.6D);
        Hand through = show.hand(true, true, Grip.SPEAR.climax() + 0.5D, HOME, 0.6D);
        assertTrue(drawn.at().z < torso.minZ, "it is not drawn back");
        assertTrue(through.at().z + through.size() * 0.5D > torso.maxZ, "the fingers are not out of the back");
        assertEquals(1, show.piece(show.hole(), false, -1));
        assertEquals(0, show.piece(show.hole(), true, -1));
        Vec3 chest = torso.getCenter();
        assertTrue(show.bend(chest, chest, false, -1, Grip.SPEAR.climax() + 4.0D).y > chest.y + 0.1D, "it is not carried up");
        Hand carrying = show.hand(true, true, Grip.SPEAR.climax() + 4.0D, HOME, 0.6D);
        assertTrue(carrying.at().y > through.at().y, "the hand does not lift it");
        assertTrue(show.loosed(0).z > 0.2D, "it is not thrown off");
    }

    @Test
    void twoPalmsMeetWhereItWas() {
        FinishShow show = show(Finisher.CLAP, MAN, Grip.CLAP, HandPair.BOTH);
        Hand right = show.hand(true, false, Grip.CLAP.climax(), HOME, 0.6D);
        Hand left = show.hand(false, false, Grip.CLAP.climax(), HOME, 0.6D);
        Hand open = show.hand(true, false, 2.0D, HOME, 0.6D);
        assertTrue(Math.abs(right.at().x - left.at().x) < 0.25D, "they do not meet");
        assertTrue(Math.abs(open.at().x - show.body().whole().getCenter().x) > show.body().whole().getXsize() * 0.5D, "they were not apart");
        assertTrue(right.palm().x > 0.9D && left.palm().x < -0.9D, "they do not face one another");
        Vec3 side = new Vec3(show.body().whole().maxX, 1.2D, 0.0D);
        assertTrue(show.bend(side, side, false, -1, Grip.CLAP.climax()).x < side.x * 0.3D, "it is not between them");
    }

    @Test
    void twoFistsPressItIntoTheGround() {
        FinishShow show = show(Finisher.CRUSH, MAN, Grip.CRUSH, HandPair.BOTH);
        Vec3 crown = new Vec3(0.0D, show.body().whole().maxY, 0.0D);
        assertEquals(crown.y, show.bend(crown, crown, true, -1, 2.0D).y, 1.0E-9D, "it is pressed before the fists are there");
        assertTrue(show.bend(crown, crown, true, -1, Grip.CRUSH.climax() + 2.0D).y < crown.y * 0.12D, "it is not flat");
        Hand up = show.hand(true, false, 2.0D, HOME, 0.6D);
        Hand down = show.hand(true, false, Grip.CRUSH.climax(), HOME, 0.6D);
        assertTrue(up.at().y > crown.y && down.at().y < crown.y * 0.5D, "the fists do not come down");
        assertTrue(show.released(0) > Grip.CRUSH.climax() + 20.0D, "it is gone before it is seen flat");
    }

    @Test
    void theFistThroughSomethingBroadIsAPunchAtAPunchesSpeed() {
        FinishShow show = show(Finisher.BORE, GOLEM, Grip.FIST, HandPair.LEFT);
        assertEquals(1, show.piece(show.hole(), false, -1));
        Hand fist = show.hand(false, true, Grip.FIST.climax() + 1.0D, HOME, 0.6D);
        assertNotNull(fist, "a left hand alone is the fist");
        assertTrue(fist.at().z > show.body().torso().getCenter().z, "it is not through");
        assertTrue(show.released(0) < Grip.FIST.climax() + 8.0D);
    }
}
