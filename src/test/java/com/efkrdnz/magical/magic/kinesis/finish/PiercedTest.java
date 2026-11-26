package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A fist through a chest. */
class PiercedTest {
    private static final Vec3 HOME = new Vec3(-0.8D, 1.0D, -2.0D);
    private static final Anatomy GOLEM = FinisherTest.GOLEM.with(TornTest.MAN.limbs());

    private static FinishShow show(Grip grip) {
        return new FinishShow(Finisher.PIERCE, Staging.of(Finisher.PIERCE, GOLEM).placed(GOLEM), grip);
    }

    @Test
    void theHoleIsInTheChestAndNowhereElse() {
        FinishShow show = show(Grip.BOTH);
        AABB chest = show.body().torso();
        assertEquals(1, show.piece(show.hole(), false, -1));
        assertEquals(0, show.piece(show.hole(), true, -1), "a head is never in the way");
        assertEquals(0, show.piece(show.hole(), false, 0), "nor an arm");
        assertEquals(0, show.piece(new Vec3(chest.maxX, show.hole().y, chest.minZ), false, -1));
        assertTrue(show.hole().y + show.holeRadius() < chest.maxY && show.hole().y - show.holeRadius() > chest.minY, "it goes out of the chest");
        assertEquals(chest.getZsize(), show.holeDepth(), 1.0E-9D);
    }

    @Test
    void theFistGoesInAtTheFrontAndOutOfTheBackAndComesOutAgain() {
        for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH}) {
            FinishShow show = show(grip);
            double half = show.holeDepth() * 0.5D;
            assertTrue(in(show, grip, grip.climax() - 3.0D) < -half - 0.2D, "it is not drawn back");
            assertTrue(in(show, grip, grip.climax() + 1.6D) > half, "it is not through");
            assertTrue(in(show, grip, show.released(0) - 0.2D) < -half, "it has not come out");
            Vec3 off = fist(show, grip, grip.climax()).at().subtract(show.hole());
            Vec3 way = show.way(0, grip.climax());
            assertTrue(way.z > 0.4D && way.x > 0.4D, "its chest is not turned to the fist, from the wielder's right: " + way);
            assertEquals(0.0D, off.subtract(way.scale(off.dot(way))).length(), 1.0E-6D, "it is not at the hole");
            assertEquals(1.0D, show.way(0, show.released(0)).z, 1.0E-3D, "it is not turned back to be seen through");
            assertEquals(grip.climax(), show.released(1), 1.0E-9D);
            assertTrue(show.released(0) > grip.climax() + 3.0D && show.released(0) <= grip.total());
        }
    }

    /** How far into it the fist is, from the middle. */
    private static double in(FinishShow show, Grip grip, double t) {
        return fist(show, grip, t).at().subtract(show.hole()).dot(show.way(0, Math.min(t, grip.climax())));
    }

    private static Hand fist(FinishShow show, Grip grip, double t) {
        return show.hand(true, grip == Grip.ONE, t, HOME, 0.6D);
    }

    @Test
    void theOtherHandHasItByTheSide() {
        Hand other = show(Grip.BOTH).hand(false, false, 20.0D, HOME, 0.6D);
        assertNotNull(other);
        assertTrue(other.at().x > 0.3D && other.palm().dot(show(Grip.BOTH).way(0, 20.0D).cross(FinishShow.UP)) > 0.9D, "it is not at its side: " + other);
        Hand only = show(Grip.ONE).hand(false, true, 14.0D, HOME, 0.6D);
        assertEquals(0.0D, only.at().distanceTo(fist(show(Grip.ONE), Grip.ONE, 14.0D).at()), 1.0E-9D, "one hand alone does not strike");
    }

    @Test
    void theLimbsAndTheHeadAreThrownForwardAndTheRestIsDrivenBack() {
        FinishShow show = show(Grip.BOTH);
        double t = Grip.BOTH.climax() + 1.5D;
        double before = Grip.BOTH.climax();
        Vec3 chest = show.body().torso().getCenter();
        assertEquals(0.0D, show.bend(chest, chest, false, -1, before).distanceTo(chest), 1.0E-9D);
        double driven = driven(show, chest, false, -1, t);
        assertTrue(driven > 0.2D, "it stands there: " + driven);
        Vec3 foot = show.body().limbs().get(2).joint().lerp(show.body().limbs().get(2).middle(), 2.0D);
        assertTrue(driven(show, foot, false, 2, t) < 0.0D, "its limbs are not thrown forward");
        Vec3 brow = new Vec3(0.0D, show.body().head().maxY, 0.0D);
        assertTrue(driven(show, brow, true, -1, t) < driven - 0.1D, "nor its head");
    }

    private static double driven(FinishShow show, Vec3 point, boolean isHead, int limb, double t) {
        Vec3 from = show.bend(point, point, isHead, limb, Grip.BOTH.climax());
        return show.bend(point, point, isHead, limb, t).subtract(from).dot(show.way(0, t));
    }
}
