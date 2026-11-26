package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** What swords have cut, and when it knows. */
class SlicedTest {
    private static FinishShow show(Finisher finisher, Anatomy body) {
        return new FinishShow(finisher, Staging.standing(2.0D, body).placed(body), finisher == Finisher.QUARTER ? Grip.EDGES : Grip.EDGE);
    }

    @Test
    void everyPointIsOfThePieceWhoseSidesItIsOn() {
        for (Finisher finisher : new Finisher[] {Finisher.SHEATHE, Finisher.QUARTER}) {
            FinishShow show = show(finisher, FinisherTest.ZOMBIE);
            assertEquals(finisher == Finisher.QUARTER ? 4 : 2, show.pieces());
            for (int piece = 0; piece < show.pieces(); piece++) {
                int which = piece;
                assertEquals(which, show.piece(show.seat(piece), false, -1));
                assertTrue(show.sides(piece).stream().allMatch(side -> side.past(show.seat(which)) > 0.1D), "its seat is at its edge");
                // A cut is a line to whoever made it.
                show.sides(piece).forEach(side -> assertEquals(0.0D, side.normal().z, 1.0E-9D));
            }
        }
    }

    @Test
    void itStandsUntilTheSwordIsHome() {
        FinishShow show = show(Finisher.SHEATHE, FinisherTest.ZOMBIE);
        Vec3 top = new Vec3(0.0D, 1.9D, 0.0D);
        for (double t = 0.0D; t < Grip.EDGE.climax(); t += 0.5D) {
            assertTrue(show.bend(top, show.seat(1), false, -1, t).distanceTo(top) < 0.02D, "it moves before it knows");
        }
        double last = 0.0D;
        for (double t = Grip.EDGE.climax() + 1.0D; t < show.released(1); t += 1.0D) {
            Vec3 moved = show.bend(top, show.seat(1), false, -1, t).subtract(top);
            assertTrue(moved.length() > last, "it does not slide on");
            assertTrue(moved.y < 0.0D, "it slides up: " + moved);
            last = moved.length();
        }
        assertTrue(last > 0.25D, "it has slid " + last);
        Vec3 foot = new Vec3(0.0D, 0.1D, 0.0D);
        assertTrue(show.bend(foot, show.seat(0), false, -1, show.released(0)).distanceTo(foot) < 0.05D, "what is under it does not stand");
        assertTrue(show.released(1) < show.released(0) && show.released(0) < Grip.EDGE.total() + 6.0D);
        assertEquals(0, show.beats().length);
    }

    @Test
    void theUpperHalfSlidesAlongTheCutAndNotThroughIt() {
        FinishShow show = show(Finisher.SHEATHE, FinisherTest.SPIDER);
        Vec3 top = show.seat(1);
        Vec3 moved = show.bend(top, top, false, -1, show.released(1)).subtract(show.bend(top, top, false, -1, Grip.EDGE.climax() + 1.0D));
        assertEquals(0.0D, moved.normalize().dot(show.sides(1).getFirst().normal()), 1.0E-6D);
    }

    @Test
    void twoCutsAreMadeOneAfterTheOtherAndFourQuartersGoTheirWays() {
        FinishShow show = show(Finisher.QUARTER, FinisherTest.ZOMBIE);
        double[] beats = show.beats();
        assertEquals(2, beats.length);
        assertTrue(beats[0] < beats[1] - 2.0D && beats[1] < Grip.EDGES.climax() - 2.0D);
        for (int piece = 1; piece < 4; piece++) {
            Vec3 seat = show.seat(piece);
            Vec3 moved = show.bend(seat, seat, false, -1, show.released(piece)).subtract(seat);
            assertTrue(moved.length() > 0.2D, piece + " has gone " + moved);
            assertTrue(moved.dot(seat.subtract(show.middle(0.0D))) > 0.0D, piece + " goes in");
        }
        assertEquals(Vec3.ZERO, show.thrown(0, show.released(0)));
        assertFalse(show.isRemote());
    }

    @Test
    void severalAreCutThisWayAndThat() {
        FinishShow one = new FinishShow(Finisher.SHEATHE, FinisherTest.ZOMBIE, Grip.EDGE, new Among(0, 2, 0, 0, 0, 0, 0, 0));
        FinishShow two = new FinishShow(Finisher.SHEATHE, FinisherTest.ZOMBIE, Grip.EDGE, new Among(1, 2, 0, 0, 0, 0, 0, 0));
        assertEquals(-one.sides(1).getFirst().normal().x, two.sides(1).getFirst().normal().x, 1.0E-9D);
    }

    @Test
    void thereAreNoHandsOnIt() {
        assertEquals(null, show(Finisher.SHEATHE, FinisherTest.ZOMBIE).hand(true, true, 20.0D, new Vec3(-0.8D, 1.0D, -2.0D), 0.6D));
    }
}
