package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Limb;
import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A body that comes apart with no hand on it, alone or with others. */
class TornTest {
    static final Anatomy MAN = FinisherTest.ZOMBIE.with(List.of(
            new Limb(new Vec3(0.3, 1.4, 0), new Vec3(0.375, 1.1, 0), 0.25), new Limb(new Vec3(-0.3, 1.4, 0), new Vec3(-0.375, 1.1, 0), 0.25),
            new Limb(new Vec3(0.12, 0.75, 0), new Vec3(0.12, 0.375, 0), 0.25), new Limb(new Vec3(-0.12, 0.75, 0), new Vec3(-0.12, 0.375, 0), 0.25)));
    static final Anatomy BEAST = FinisherTest.SPIDER.with(List.of(
            new Limb(new Vec3(0.25, 0.5, 0.3), new Vec3(0.6, 0.3, 0.4), 0.12), new Limb(new Vec3(-0.25, 0.5, 0.3), new Vec3(-0.6, 0.3, 0.4), 0.12),
            new Limb(new Vec3(0.25, 0.5, -0.1), new Vec3(0.6, 0.3, -0.2), 0.12), new Limb(new Vec3(-0.25, 0.5, -0.1), new Vec3(-0.6, 0.3, -0.2), 0.12)));
    private static final Vec3 HOME = new Vec3(-0.8D, 1.0D, -2.0D);

    private static FinishShow show(Finisher finisher, Anatomy body, Grip grip, boolean isGroup) {
        Anatomy staged = Staging.of(finisher, body).placed(body);
        return new FinishShow(finisher, staged, grip, isGroup ? Among.of(0, List.of(staged, staged), List.of(new FinishPlace.Spot(-25.0F, 3.5F), new FinishPlace.Spot(25.0F, 3.5F))) : Among.ALONE);
    }

    @Test
    void aBodyNeedsLimbsToBeTornByItself() {
        assertTrue(Finisher.suiting(Grip.BOTH, MAN).containsAll(List.of(Finisher.REND, Finisher.CLICK)));
        assertTrue(Finisher.suiting(Grip.ONE, MAN).contains(Finisher.CLICK));
        assertFalse(Finisher.suiting(Grip.ONE, MAN).contains(Finisher.REND), "two palms are two hands");
        for (Anatomy body : new Anatomy[] {FinisherTest.ZOMBIE, FinisherTest.SLIME}) {
            assertFalse(Finisher.suiting(Grip.BOTH, body).contains(Finisher.REND));
            assertFalse(Finisher.suiting(Grip.BOTH, body).contains(Finisher.CLICK));
        }
    }


    @Test
    void itIsLiftedAndSpreadBeforeAnythingComesOff() {
        FinishShow show = show(Finisher.REND, MAN, Grip.BOTH, false);
        Vec3 chest = new Vec3(0.0D, 1.1D, 0.0D);
        Vec3 hand = new Vec3(0.375D, 0.75D, 0.0D);
        int limb = show.body().limbs().get(0).joint().x > 0.0D ? 0 : 1;
        assertEquals(0.0D, show.bend(chest, chest, false, -1, 0.0D).distanceTo(chest), 1.0E-9D);
        double before = Grip.BOTH.climax() - 0.01D;
        assertTrue(show.bend(chest, chest, false, -1, before).y > chest.y + 0.4D, "it has not left the ground");
        Vec3 spread = show.bend(hand, hand, false, limb, before);
        assertTrue(spread.x > 0.7D && spread.y > 1.4D, "its arm is not out to the side: " + spread);
        Vec3 shoulder = show.body().limbs().get(limb).joint();
        Vec3 pulled = show.bend(shoulder, shoulder, false, limb, before).subtract(show.bend(shoulder, shoulder, false, -1, before));
        assertTrue(pulled.length() < 0.15D, "it has come off too soon: " + pulled);
    }

    @Test
    void oneLimbAfterAnotherAndTheHeadLast() {
        FinishShow show = show(Finisher.REND, MAN, Grip.BOTH, false);
        assertEquals(6, show.pieces());
        double last = Grip.BOTH.climax() - 0.1D;
        for (int piece : new int[] {2, 3, 4, 5, 1}) {
            assertTrue(show.popped(piece) > last, "piece " + piece);
            assertTrue(show.released(piece) > show.popped(piece));
            last = show.popped(piece);
        }
        assertTrue(show.released(0) > last && show.released(0) <= Grip.BOTH.climax() + 10.0D && show.leave() >= show.released(1));
        assertEquals(0, show.piece(Vec3.ZERO, false, -1));
        assertEquals(1, show.piece(Vec3.ZERO, true, -1));
        assertEquals(4, show.piece(Vec3.ZERO, false, 2));
    }

    @Test
    void aPieceGoesOnAsItIsThrown() {
        for (Finisher finisher : new Finisher[] {Finisher.REND, Finisher.CLICK}) {
            FinishShow show = show(finisher, BEAST, Grip.BOTH, false);
            for (int piece = 1; piece < show.pieces(); piece++) {
                Vec3 way = show.way(piece, show.popped(piece));
                assertEquals(1.0D, way.length(), 1.0E-6D);
                assertTrue(way.z > -0.7D, "piece " + piece + " is thrown at whoever is watching: " + way);
                double at = show.popped(piece) + 0.5D;
                Vec3 speed = show.wound(piece, at + 1.0D).subtract(show.wound(piece, at));
                assertEquals(show.thrown(piece, at).length(), speed.dot(way), 0.03D, finisher + " " + piece);
            }
        }
    }

    @Test
    void aSnapDoesItAllAtOnce() {
        FinishShow show = show(Finisher.CLICK, MAN, Grip.ONE, false);
        for (int piece = 1; piece < show.pieces(); piece++) {
            assertEquals(Grip.ONE.climax(), show.popped(piece), 1.0E-9D);
            assertEquals(Grip.ONE.climax(), show.released(piece), 1.0E-9D);
        }
        assertTrue(show.released(0) > Grip.ONE.climax() && show.released(0) <= Grip.ONE.total());
        Vec3 shoulder = show.body().limbs().get(0).joint();
        double before = Grip.ONE.climax() - 0.01D;
        assertTrue(show.bend(shoulder, shoulder, false, 0, before).distanceTo(show.bend(shoulder, shoulder, false, -1, before)) < 0.03D);
        Hand hand = show.hand(true, true, before, HOME, 0.6D);
        assertNotNull(hand);
        assertTrue(hand.at().distanceTo(HOME) < 1.2D, "the hand that snaps is the wielder's, and nowhere near it: " + hand);
        assertTrue(hand.at().y > HOME.y + 0.2D);
        Hand left = show(Finisher.CLICK, MAN, Grip.ONE, false).hand(false, true, before, new Vec3(-HOME.x, HOME.y, HOME.z), 0.6D);
        assertEquals(hand.at().x, -left.at().x, 1.0E-6D);
        assertNull(show(Finisher.CLICK, MAN, Grip.BOTH, false).hand(false, false, before, HOME, 0.6D));
    }

    @Test
    void thePalmsAreOnEitherSideAndTouchNothing() {
        for (Anatomy body : new Anatomy[] {MAN, BEAST}) {
            FinishShow show = show(Finisher.REND, body, Grip.BOTH, false);
            double t = Grip.BOTH.climax() - 0.01D;
            Hand right = show.hand(true, false, t, HOME, 0.6D);
            Hand left = show.hand(false, false, t, HOME, 0.6D);
            assertTrue(right.at().x < 0.0D && left.at().x > 0.0D);
            assertTrue(right.palm().x > 0.8D && left.palm().x < -0.8D, "the palms are not to it");
            assertEquals(Fingers.curl(0.0F).middle(), right.joints().middle(), 0.3F, "the palms are not open");
            List<Limb> limbs = show.body().limbs();
            for (int i = 0; i < limbs.size(); i++) {
                Vec3 end = limbs.get(i).joint().lerp(limbs.get(i).middle(), 2.0D);
                Vec3 bent = show.bend(end, end, false, i, t);
                assertTrue(bent.distanceTo(right.at()) > right.size() * 0.25D && bent.distanceTo(left.at()) > left.size() * 0.25D, "a limb is in a palm");
                assertTrue(bent.x > right.at().x && bent.x < left.at().x, "a limb reaches past a palm");
            }
        }
    }

    @Test
    void overSeveralThePalmsAreRaisedBeforeTheWielder() {
        FinishShow show = show(Finisher.REND, MAN, Grip.BOTH, true);
        Vec3 home = new Vec3(0.8D, 1.0D, -2.0D);
        Hand left = show.hand(false, false, 20.0D, home, 0.5D);
        Hand right = show.hand(true, false, 20.0D, new Vec3(-home.x, home.y, home.z), 0.5D);
        assertTrue(left.at().distanceTo(home) < 1.3D && left.at().y > home.y + 0.3D && left.palm().z > 0.8D, "not a raised palm: " + left);
        assertEquals(left.at().x, -right.at().x, 1.0E-6D);
        assertTrue(show.isRemote());
        assertFalse(show(Finisher.REND, MAN, Grip.BOTH, false).isRemote());
    }

    @Test
    void oneThatIsWhirledGoesFasterAndFasterAndItsLimbsFlyOff() {
        for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH}) {
            FinishShow show = show(Finisher.WHIRL, MAN, grip, false);
            Vec3 hand = show.body().limbs().get(0).joint();
            double early = moved(show, hand, grip.climax() * 0.5D);
            double late = moved(show, hand, grip.climax() - 1.1D);
            assertTrue(late > early * 1.3D && late > 0.1D, "it does not whirl: " + early + " then " + late);
            for (int piece = 1; piece < show.pieces(); piece++) {
                assertTrue(show.popped(piece) >= grip.climax() && show.released(piece) <= grip.total());
                assertTrue(show.thrown(piece, show.popped(piece)).length() > 0.15D, "piece " + piece + " is let fall");
            }
            assertTrue(show.isRemote() && show.released(0) < grip.total());
        }
    }

    private static double moved(FinishShow show, Vec3 point, double t) {
        return show.bend(point, point, false, -1, t + 1.0D).distanceTo(show.bend(point, point, false, -1, t));
    }

    @Test
    void whatHasNothingToComeOffGoesToBits() {
        FinishShow show = show(Finisher.REND, FinisherTest.SLIME, Grip.BOTH, true);
        assertTrue(FinisherTest.SLIME.isBare());
        assertEquals(Grip.BOTH.climax(), show.released(0), 1.0E-9D);
        Vec3 top = new Vec3(0.0D, 1.0D, 0.0D);
        assertTrue(show.bend(top, top, false, -1, Grip.BOTH.climax()).y > 1.2D);
        assertTrue(Double.isFinite(show.wound(1, 20.0D).lengthSqr()));
    }

    @Test
    void aHeadThatIsTheWholeBodyIsItsTrunk() {
        FinishShow show = show(Finisher.REND, FinisherTest.SLIME.with(MAN.limbs()), Grip.BOTH, true);
        assertEquals(0, show.piece(Vec3.ZERO, true, -1));
        assertEquals(2, show.piece(Vec3.ZERO, false, 0));
    }

    @Test
    void aLongBodyIsFacedToBeTorn() {
        Anatomy staged = Staging.of(Finisher.REND, BEAST).placed(BEAST);
        assertTrue(staged.head().getCenter().z < staged.torso().getCenter().z, "it looks away");
        assertEquals(BEAST.limbs().size(), staged.limbs().size());
    }
}
