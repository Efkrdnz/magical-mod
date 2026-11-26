package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** What the hands do and what becomes of the body, at the size of whatever they have hold of. */
class FinishShowTest {
    private static final Vec3 HOME = new Vec3(-0.8D, 1.0D, -2.0D);

    private static FinishShow show(Finisher finisher, Anatomy body, Grip grip) {
        return new FinishShow(finisher, staged(finisher, body), grip);
    }

    private static Anatomy staged(Finisher finisher, Anatomy body) {
        return Staging.of(finisher, body).placed(body);
    }

    @Test
    void aSpiderIsHeldSideOnWithItsHeadToTheRight() {
        Anatomy turned = staged(Finisher.RIP, FinisherTest.SPIDER);
        assertTrue(turned.head().getCenter().x < turned.torso().getCenter().x);
        FinishShow show = show(Finisher.RIP, FinisherTest.SPIDER, Grip.BOTH);
        assertTrue(show.pullWay().x < -0.8D, "a spider's head comes off forward, not " + show.pullWay());
        assertTrue(show(Finisher.RIP, FinisherTest.ZOMBIE, Grip.BOTH).pullWay().y > 0.99D);
    }

    @Test
    void everyHandEveryFinisherHasIsARealPlace() {
        for (Anatomy body : new Anatomy[] {FinisherTest.ZOMBIE, FinisherTest.SPIDER, FinisherTest.CHICK, FinisherTest.SLIME, TornTest.MAN, TornTest.BEAST}) {
            for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH}) {
                for (Finisher finisher : Finisher.suiting(grip, body)) {
                    FinishShow show = show(finisher, body, grip);
                    boolean any = false;
                    for (double t = 0.0D; t <= grip.total(); t += 0.5D) {
                        for (boolean right : new boolean[] {true, false}) {
                            Hand hand = show.hand(right, grip == Grip.ONE, t, HOME, 0.6D);
                            if (hand != null) {
                                any = true;
                                assertTrue(Double.isFinite(hand.at().lengthSqr()) && hand.size() > 0.2D && hand.size() < 6.0D, finisher + " at " + t + ": " + hand);
                                assertTrue(hand.palm().lengthSqr() > 0.9D && Math.abs(hand.palm().normalize().dot(hand.fingers().normalize())) < 0.9D,
                                        finisher + " has its fingers where its palm is");
                            }
                        }
                    }
                    assertTrue(any, finisher + " has no hands");
                }
            }
        }
    }

    @Test
    void aHandIsAtHomeBeforeAndAfter() {
        FinishShow show = show(Finisher.RIP, FinisherTest.ZOMBIE, Grip.BOTH);
        assertEquals(0.0D, show.hand(true, false, 0.0D, HOME, 0.6D).at().distanceTo(HOME), 1.0E-6D);
        assertEquals(0.0D, show.hand(true, false, Grip.BOTH.total(), HOME, 0.6D).at().distanceTo(HOME), 1.0E-6D);
        assertNull(show(Finisher.FLATTEN, FinisherTest.ZOMBIE, Grip.FLAT).hand(true, false, 3.0D, HOME, 0.6D));
    }

    @Test
    void thumbAndFingerAreAsFarApartAsTheTemples() {
        Hand hand = show(Finisher.RIP, FinisherTest.ZOMBIE, Grip.BOTH).hand(true, false, 10.0D, HOME, 0.6D);
        Anatomy giant = new Anatomy(grown(FinisherTest.ZOMBIE.whole()), grown(FinisherTest.ZOMBIE.core()), grown(FinisherTest.ZOMBIE.torso()), grown(FinisherTest.ZOMBIE.head()));
        assertEquals(3.0D, show(Finisher.RIP, giant, Grip.BOTH).hand(true, false, 10.0D, HOME, 0.6D).size() / hand.size(), 0.01D);
        assertTrue(hand.at().y > 1.75D, "the pinching hand is over the head, not at " + hand.at());
        assertTrue(hand.at().distanceTo(new Vec3(0.0D, 1.75D, 0.0D)) < hand.size(), "and within reach of it");
    }

    private static AABB grown(AABB box) {
        return new AABB(box.minX * 3, box.minY * 3, box.minZ * 3, box.maxX * 3, box.maxY * 3, box.maxZ * 3);
    }

    @Test
    void aRippedHeadLeavesAndTheBodyStays() {
        FinishShow show = show(Finisher.RIP, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 crown = new Vec3(0.0D, 2.0D, 0.0D);
        Vec3 chest = new Vec3(0.0D, 1.2D, 0.0D);
        assertEquals(0.0D, show.bend(crown, crown, true, 0.0D).distanceTo(crown), 1.0E-6D);
        assertTrue(show.bend(crown, crown, true, Grip.BOTH.climax() + 5.0D).y > 2.4D);
        assertEquals(0.0D, show.bend(chest, chest, false, 30.0D).distanceTo(chest), 1.0E-6D);
        assertEquals(1, show.piece(crown, true));
        assertEquals(0, show.piece(chest, false));
        assertEquals(1.5D, show.neck().y, 1.0E-6D);
    }

    @Test
    void aDrawnBodyLiesOnItsSideAndItsHeadComesOffTheEndOfIt() {
        Anatomy laid = staged(Finisher.DRAW, FinisherTest.ZOMBIE);
        assertTrue(laid.head().getCenter().x < laid.torso().minX && laid.whole().getXsize() > laid.whole().getYsize(), "it is not lying: " + laid.whole());
        assertEquals(1.0D, laid.torso().getCenter().y, 0.2D, "it is not at the height it was held at");
        FinishShow show = show(Finisher.DRAW, FinisherTest.ZOMBIE, Grip.BOTH);
        assertTrue(show.pullWay().x < -0.99D);
        Vec3 crown = new Vec3(laid.head().minX, laid.head().getCenter().y, 0.0D);
        assertTrue(show.bend(crown, crown, true, Grip.BOTH.climax() + 5.0D).x < crown.x - 0.5D);
        Hand pinch = show.hand(true, false, 12.0D, HOME, 0.6D);
        assertTrue(pinch.at().x < laid.head().minX && Math.abs(pinch.fingers().y) > 0.9D, "the pinch is not off the end of it, across the temples: " + pinch);
        assertEquals(0.0D, pinch.at().y - laid.head().getCenter().y, 0.5D);
    }

    @Test
    void layingABodyDownKeepsItsFrontToTheWielder() {
        Staging staging = Staging.of(Finisher.DRAW, FinisherTest.ZOMBIE);
        Vec3 nose = staging.place(new Vec3(0.0D, 1.75D, 0.25D));
        assertTrue(nose.z < -0.2D, "its face is turned from them: " + nose);
        assertEquals(0.0D, staging.upright(staging.place(new Vec3(0.3D, 1.5D, 0.1D)), 1.0D).distanceTo(new Vec3(-0.3D, 1.5D, -0.1D)), 1.0E-9D);
    }

    @Test
    void aPoppedHeadGoesAllAtOnceAndTheBodyHangsThere() {
        FinishShow show = show(Finisher.POP, FinisherTest.ZOMBIE, Grip.ONE);
        Vec3 temple = new Vec3(0.25D, 1.75D, 0.0D);
        assertEquals(0.25D, show.bend(temple, temple, true, Grip.ONE.climax() * 0.6D).x, 0.02D);
        assertTrue(show.bend(temple, temple, true, Grip.ONE.climax() - 0.01D).x < 0.17D);
        assertEquals(1, show.piece(temple, true));
        assertEquals(Grip.ONE.climax(), show.released(1), 1.0E-9D);
        assertTrue(show.released(0) > Grip.ONE.climax() + 4.0D && show.leave() > show.released(0));
        Hand hand = show.hand(true, true, 10.0D, HOME, 0.6D);
        assertTrue(hand.at().y > 1.75D && hand.palm().y < -0.9D, "the hand is not over the head: " + hand);
    }

    @Test
    void aSplitBodyPeelsFromTheHeadDown() {
        FinishShow show = show(Finisher.SPLIT, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 ear = new Vec3(0.25D, 1.75D, 0.0D);
        Vec3 other = new Vec3(-0.25D, 1.75D, 0.0D);
        Vec3 foot = new Vec3(0.12D, 0.0D, 0.0D);
        assertEquals(0.0D, show.bend(ear, ear, true, show.grab()).distanceTo(ear), 1.0E-6D);
        double half = show.grab() + (Grip.BOTH.climax() - show.grab()) * 0.6D;
        assertTrue(show.bend(ear, ear, true, half).x > 0.3D);
        assertEquals(-show.bend(ear, ear, true, half).x, show.bend(other, other, true, half).x, 1.0E-9D);
        assertEquals(0.0D, show.bend(foot, foot, false, half).distanceTo(foot), 1.0E-6D, "the tear has not got to the feet");
        double end = Grip.BOTH.climax() + 6.0D;
        assertTrue(show.bend(foot, foot, false, end).x > foot.x + 0.1D, "the halves have not parted");
        assertEquals(1, show.piece(other, true));
        assertEquals(0, show.piece(ear, true));
        Hand right = show.hand(true, false, half, HOME, 0.6D);
        assertTrue(right.at().x < show.bend(other, other, true, half).x && right.at().distanceTo(show.bend(other, other, true, half)) < right.size() * 0.5D,
                "the hand has not gone with what it holds: " + right);
    }

    @Test
    void theTearIsInOnePieceWhereItHasNotCome() {
        FinishShow show = show(Finisher.SPLIT, FinisherTest.ZOMBIE, Grip.BOTH);
        for (double t = show.grab(); t < Grip.BOTH.climax(); t += 0.5D) {
            for (double y = 0.0D; y < 2.0D; y += 0.02D) {
                Vec3 a = new Vec3(0.2D, y, 0.0D);
                Vec3 b = new Vec3(0.2D, y + 0.02D, 0.0D);
                assertTrue(show.bend(a, a, false, t).distanceTo(show.bend(b, b, false, t)) < 0.06D, "torn across at " + y + ", " + t);
            }
        }
    }

    @Test
    void aSnappedNeckFacesTheOtherWay() {
        FinishShow show = show(Finisher.SNAP, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 nose = new Vec3(0.0D, 1.75D, -0.25D);
        Vec3 chest = new Vec3(0.0D, 1.2D, -0.12D);
        assertTrue(show.bend(nose, nose, true, Grip.BOTH.climax() * 0.6D).z < -0.2D);
        assertTrue(show.bend(nose, nose, true, Grip.BOTH.climax()).z > 0.15D);
        assertEquals(0.0D, show.bend(chest, chest, false, Grip.BOTH.climax()).distanceTo(chest), 1.0E-6D);
        assertEquals(0, show.piece(nose, true));
    }

    @Test
    void aWrungBodyTurnsOppositeWaysAndParts() {
        FinishShow show = show(Finisher.WRING, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 shoulder = new Vec3(0.25D, 1.5D, 0.0D);
        Vec3 foot = new Vec3(0.25D, 0.0D, 0.0D);
        double half = Grip.BOTH.climax() * 0.6D;
        assertTrue(show.bend(shoulder, shoulder, false, half).z * show.bend(foot, foot, false, half).z < 0.0D, "both ends went the same way");
        double end = Grip.BOTH.climax() + 6.0D;
        double gap = show.bend(shoulder, shoulder, false, end).y - show.bend(foot, foot, false, end).y;
        assertTrue(gap > 1.9D, "the halves are " + gap + " apart");
        assertEquals(1, show.piece(shoulder, false));
        assertEquals(0, show.piece(foot, false));
    }

    @Test
    void aSqueezedWaistIsThinnerAndAPinchedChickToo() {
        FinishShow show = show(Finisher.SQUEEZE, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 side = new Vec3(0.25D, 1.125D, 0.0D);
        assertTrue(show.bend(side, side, false, Grip.BOTH.climax()).x < 0.16D);
        FinishShow pinch = show(Finisher.PINCH, FinisherTest.CHICK, Grip.ONE);
        Vec3 wing = new Vec3(0.2D, 0.35D, 0.0D);
        assertTrue(Math.abs(pinch.bend(wing, wing, false, Grip.ONE.climax()).x) < 0.1D);
    }

    @Test
    void aPulledSpiderPartsBetweenItsHalves() {
        FinishShow show = show(Finisher.PULL, FinisherTest.SPIDER, Grip.BOTH);
        Vec3 front = staged(Finisher.PULL, FinisherTest.SPIDER).head().getCenter();
        Vec3 back = staged(Finisher.PULL, FinisherTest.SPIDER).torso().getCenter();
        assertEquals(1, show.piece(front, true));
        assertEquals(0, show.piece(back, false));
        double t = Grip.BOTH.climax() + 5.0D;
        assertTrue(show.bend(back, back, false, t).x - show.bend(front, front, true, t).x > back.x - front.x + 0.5D);
    }

    @Test
    void theOnlyHandMirrors() {
        FinishShow show = show(Finisher.SQUEEZE, FinisherTest.ZOMBIE, Grip.ONE);
        Hand right = show.hand(true, true, 10.0D, HOME, 0.6D);
        Hand left = show.hand(false, true, 10.0D, new Vec3(-HOME.x, HOME.y, HOME.z), 0.6D);
        assertNotNull(left);
        assertEquals(right.at().x, -left.at().x, 1.0E-6D);
        assertNull(show(Finisher.SQUEEZE, FinisherTest.ZOMBIE, Grip.ONE).hand(false, false, 10.0D, HOME, 0.6D));
    }

    @Test
    void aBodyKicksUntilItDies() {
        FinishShow show = show(Finisher.RIP, FinisherTest.ZOMBIE, Grip.BOTH);
        Vec3 hip = new Vec3(0.12D, 0.75D, 0.0D);
        Vec3 foot = new Vec3(0.12D, 0.0D, 0.0D);
        double most = 0.0D;
        for (double t = 0.0D; t < Grip.BOTH.climax(); t += 0.5D) {
            Vec3 kicked = show.kicked(foot, hip, 3, t);
            assertEquals(0.75D, kicked.distanceTo(hip), 1.0E-6D, "a leg does not come off its hip");
            most = Math.max(most, kicked.distanceTo(foot));
        }
        assertTrue(most > 0.2D);
        assertEquals(0.0D, show.kicked(foot, hip, 3, 0.0D).distanceTo(foot), 1.0E-6D);
        assertEquals(0.0D, show.kicked(foot, hip, 3, Grip.BOTH.climax()).distanceTo(foot), 1.0E-6D);
    }

    @Test
    void nothingJumps() {
        for (Finisher finisher : Finisher.suiting(Grip.BOTH, TornTest.MAN)) {
            FinishShow show = show(finisher, TornTest.MAN, Grip.BOTH);
            for (double t = 0.0D; t < Grip.BOTH.total(); t += 0.1D) {
                for (boolean right : new boolean[] {true, false}) {
                    Hand a = show.hand(right, false, t, HOME, 0.6D);
                    Hand b = show.hand(right, false, t + 0.1D, HOME, 0.6D);
                    assertTrue(a == null || a.at().distanceTo(b.at()) < 0.35D, finisher + " jumps at " + t);
                }
            }
        }
    }
}
