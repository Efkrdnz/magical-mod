package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Several bodies that die of one another: every stage has to agree on where they meet. */
class TogetherTest {
    private static final Vec3 HOME = new Vec3(-0.8D, 1.0D, -2.0D);
    private static final double END = Grip.BOTH.climax() - 0.01D;

    /** Bodies of a fan, with the world's frame the wielder's: eyes at the origin, x to their left, z ahead. */
    record Crowd(Finisher finisher, Grip grip, List<FinishPlace.Spot> spots, List<FinishShow> shows) {
        static Crowd of(Finisher finisher, Grip grip, Anatomy... bodies) {
            List<Anatomy> staged = new ArrayList<>();
            double[] widths = new double[bodies.length];
            double[] heights = new double[bodies.length];
            for (int i = 0; i < bodies.length; i++) {
                staged.add(Staging.of(finisher, bodies[i]).placed(bodies[i]));
                widths[i] = bodies[i].core().getXsize();
                heights[i] = bodies[i].whole().getYsize();
            }
            List<FinishPlace.Spot> spots = bodies.length == 1 ? List.of(new FinishPlace.Spot(20.0F, 3.0F)) : FinishPlace.Spot.fanned(widths, heights);
            List<FinishShow> shows = new ArrayList<>();
            for (int i = 0; i < bodies.length; i++) {
                shows.add(new FinishShow(finisher, staged.get(i), grip, Among.of(i, staged, spots)));
            }
            Crowd crowd = new Crowd(finisher, grip, spots, shows);
            Vec3 meet = Vec3.ZERO;
            for (int i = 0; i < shows.size(); i++) {
                meet = meet.add(crowd.world(i, staged.get(i).core().getCenter()));
            }
            meet = meet.scale(1.0D / shows.size());
            for (int i = 0; i < shows.size(); i++) {
                shows.get(i).stand(crowd.stage(i, meet), crowd.stage(i, Vec3.ZERO));
            }
            return crowd;
        }

        private double yaw(int i) {
            return -Math.toRadians(spots.get(i).angle());
        }

        private Vec3 feet(int i) {
            Vec3 middle = Anatomy.turned(new Vec3(0.0D, 0.0D, spots.get(i).distance()), yaw(i));
            return middle.subtract(0.0D, shows.get(i).body().whole().getYsize() * 0.5D, 0.0D);
        }

        Vec3 world(int i, Vec3 stage) {
            return feet(i).add(Anatomy.turned(stage, yaw(i)));
        }

        Vec3 stage(int i, Vec3 world) {
            return Anatomy.turned(world.subtract(feet(i)), -yaw(i));
        }

        Vec3 meet() {
            return world(0, shows.getFirst().meet());
        }

        Vec3 bent(int i, Vec3 point, boolean isHead, double t) {
            return world(i, shows.get(i).bend(point, point, isHead, -1, t));
        }

        Vec3 heart(int i, double t) {
            return world(i, shows.get(i).heart(t));
        }

        Vec3 middle(int i, double t) {
            return world(i, shows.get(i).middle(t));
        }
    }

    private static List<Vec3> corners(AABB box) {
        List<Vec3> corners = new ArrayList<>();
        for (double x : new double[] {box.minX, box.maxX}) {
            for (double y : new double[] {box.minY, box.maxY}) {
                for (double z : new double[] {box.minZ, box.maxZ}) {
                    corners.add(new Vec3(x, y, z));
                }
            }
        }
        return corners;
    }

    @Test
    void theFanIsToldFromTheLeft() {
        Crowd crowd = Crowd.of(Finisher.CLASH, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.SPIDER);
        assertTrue(crowd.middle(0, 0.0D).x > crowd.middle(1, 0.0D).x, "the first is not the left one");
        assertTrue(Together.left(crowd.shows.get(0)).x > 0.8D);
        assertTrue(Together.ahead(crowd.shows.get(1)).z > 0.8D);
    }

    @Test
    void nothingIsMovedBeforeTheHandsHaveClosed() {
        for (Finisher finisher : new Finisher[] {Finisher.CLASH, Finisher.KNOCK, Finisher.MASH, Finisher.STACK, Finisher.CLUB}) {
            Crowd crowd = Crowd.of(finisher, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.ZOMBIE);
            for (int i = 0; i < 2; i++) {
                for (Vec3 corner : corners(crowd.shows.get(i).body().core())) {
                    assertEquals(0.0D, crowd.shows.get(i).bend(corner, corner, false, -1, 0.0D).distanceTo(corner), 1.0E-6D, finisher.name());
                }
            }
        }
    }

    @Test
    void twoAreSmashedTogetherDrawnApartAndCrushedIntoOneAnother() {
        for (Anatomy other : new Anatomy[] {FinisherTest.ZOMBIE, FinisherTest.SPIDER, FinisherTest.GOLEM}) {
            Crowd crowd = Crowd.of(Finisher.CLASH, Grip.BOTH, FinisherTest.ZOMBIE, other);
            double[] beats = crowd.shows.getFirst().beats();
            assertEquals(2, beats.length);
            double met = apart(crowd, beats[0]);
            double drawn = apart(crowd, (beats[0] + beats[1]) * 0.5D);
            double crushed = apart(crowd, END);
            assertTrue(apart(crowd, beats[0] - 3.0D) > met + 0.5D, "they were not apart");
            assertTrue(drawn > met + 0.3D, "they are not drawn apart again: " + met + " " + drawn);
            assertTrue(crushed < met * 0.6D, "they are not crushed: " + met + " " + crushed);
            assertTrue(beats[1] < Grip.BOTH.climax());
        }
    }

    private static double apart(Crowd crowd, double t) {
        return crowd.middle(0, t).distanceTo(crowd.middle(1, t));
    }

    @Test
    void thePalmsAreBehindThemAndOneToEachSide() {
        for (Finisher finisher : new Finisher[] {Finisher.CLASH, Finisher.KNOCK}) {
            Crowd crowd = Crowd.of(finisher, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.ZOMBIE);
            for (double t : new double[] {8.0D, 17.0D, END}) {
                Hand left = crowd.shows.get(0).hand(false, false, t, HOME, 0.6D);
                Hand right = crowd.shows.get(1).hand(true, false, t, HOME, 0.6D);
                Vec3 at = crowd.world(0, left.at());
                Vec3 to = crowd.world(1, right.at());
                assertTrue(at.x > crowd.meet().x && to.x < crowd.meet().x, finisher + " at " + t + ": " + at + " " + to);
                assertTrue(left.palm().dot(Together.left(crowd.shows.get(0))) < -0.9D, "its palm is not to the other");
            }
        }
    }

    @Test
    void theHeadsMeetAndTheBodiesHangApart() {
        Crowd crowd = Crowd.of(Finisher.KNOCK, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.ZOMBIE);
        Vec3 a = crowd.world(0, crowd.shows.get(0).headMiddle(END));
        Vec3 b = crowd.world(1, crowd.shows.get(1).headMiddle(END));
        assertTrue(a.distanceTo(b) < 0.35D, "the heads have not met: " + a + " " + b);
        FinishShow show = crowd.shows.getFirst();
        assertEquals(1, show.piece(Vec3.ZERO, true, -1));
        assertTrue(show.released(1) == Grip.BOTH.climax() && show.released(0) > show.released(1));
        Vec3 neck = show.ownNeck();
        assertEquals(0.0D, show.bend(neck, neck, false, -1, END).distanceTo(show.headMiddle(END)), 0.5D, "the body is not under its head");
    }

    @Test
    void manyAreKneadedIntoOneBall() {
        for (Grip grip : new Grip[] {Grip.ONE, Grip.BOTH}) {
            Crowd crowd = Crowd.of(Finisher.MASH, grip, TornTest.MAN, FinisherTest.SPIDER, FinisherTest.SLIME, FinisherTest.CHICK);
            double end = grip.climax() + 2.0D;
            double ball = crowd.shows.getFirst().ball(end);
            for (int i = 0; i < 4; i++) {
                for (Vec3 corner : corners(crowd.shows.get(i).body().whole())) {
                    double far = crowd.bent(i, corner, false, end).distanceTo(crowd.heart(i, end));
                    assertTrue(far < ball * 1.2D, i + " sticks out of it by " + (far - ball));
                }
                assertEquals(0.0D, crowd.heart(i, end).distanceTo(crowd.heart(0, end)), 1.0E-6D, "they are not brought to one place");
                assertTrue(crowd.heart(i, end).length() <= crowd.meet().length() + 1.0E-6D, "it is taken further off");
                assertEquals(ball, crowd.shows.get(i).ball(end), 1.0E-9D, "they do not agree how big it is");
                assertTrue(crowd.shows.get(i).isRemote());
            }
            assertTrue(ball > 0.35D && ball < 1.4D, "a ball of " + ball);
            assertEquals(1.0D, crowd.shows.getFirst().packed(end), 1.0E-6D);
        }
    }

    @Test
    void oneByItselfIsMashedWhereItIs() {
        Crowd crowd = Crowd.of(Finisher.MASH, Grip.ONE, FinisherTest.ZOMBIE);
        FinishShow show = crowd.shows.getFirst();
        double end = Grip.ONE.climax();
        for (Vec3 corner : corners(show.body().whole())) {
            assertTrue(show.bend(corner, corner, false, -1, end).distanceTo(show.heart(end)) < 0.6D);
        }
        Hand left = show.hand(false, true, end - 1.0D, new Vec3(-HOME.x, HOME.y, HOME.z), 0.6D);
        assertTrue(left.at().distanceTo(new Vec3(-HOME.x, HOME.y, HOME.z)) < 1.0D, "the hand is the wielder's: " + left);
    }

    @Test
    void aStackIsPressedFlatBetweenThePalms() {
        Crowd crowd = Crowd.of(Finisher.STACK, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.SPIDER, FinisherTest.ZOMBIE);
        double before = 17.0D;
        for (int i = 0; i < 2; i++) {
            assertTrue(crowd.middle(i, before).y < crowd.middle(i + 1, before).y, "they are not on one another");
        }
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            for (Vec3 corner : corners(crowd.shows.get(i).body().core())) {
                double y = crowd.bent(i, corner, false, END).y;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        assertTrue(high - low < 0.45D, "they are " + (high - low) + " high");
        Hand over = crowd.shows.getFirst().hand(true, false, END, HOME, 0.6D);
        Hand under = crowd.shows.getFirst().hand(false, false, END, HOME, 0.6D);
        assertTrue(over.palm().y < -0.9D && under.palm().y > 0.9D && over.at().y > under.at().y);
        assertEquals(high, crowd.world(0, over.at()).y, 0.5D);
        Hand only = Crowd.of(Finisher.STACK, Grip.ONE, FinisherTest.ZOMBIE, FinisherTest.ZOMBIE).shows.getFirst().hand(false, true, 14.0D, HOME, 0.6D);
        assertTrue(only.palm().y < -0.9D, "the one hand there is presses down, whichever it is");
    }

    @Test
    void theClubGoesThroughThemOneAfterAnother() {
        Crowd crowd = Crowd.of(Finisher.CLUB, Grip.BOTH, FinisherTest.ZOMBIE, FinisherTest.SPIDER, FinisherTest.ZOMBIE, FinisherTest.ZOMBIE);
        FinishShow club = crowd.shows.getLast();
        double last = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            double met = crowd.shows.get(i).released(0);
            assertTrue(met >= Grip.BOTH.climax() && met < last, "the first from the left is the last to be met: " + i + " at " + met);
            last = met;
            Vec3 head = club.body().head().getCenter();
            Vec3 there = crowd.bent(3, head, true, met).multiply(1.0D, 0.0D, 1.0D).normalize();
            Vec3 its = crowd.middle(i, met).multiply(1.0D, 0.0D, 1.0D).normalize();
            assertTrue(there.dot(its) > 0.94D, "the club is elsewhere when " + i + " goes: " + there + " " + its);
            assertTrue(Anatomy.turned(crowd.shows.get(i).sent(), crowd.yaw(i)).x > 0.2D, "it is batted the wrong way");
            assertNull(crowd.shows.get(i).hand(true, false, met, HOME, 0.6D));
        }
        assertTrue(club.released(0) > crowd.shows.get(0).released(0));
        Hand hand = club.hand(true, false, 24.0D, HOME, 0.6D);
        assertNotNull(hand);
        Vec3 head = crowd.bent(3, club.body().head().getCenter(), true, 24.0D);
        assertTrue(head.length() > crowd.world(3, hand.at()).length() + 0.5D, "it is not held by the legs");
        assertEquals(1.0D, hand.palm().length(), 1.0E-6D);
    }

    @Test
    void theWhirledGoRoundWhereTheyMeet() {
        Crowd crowd = Crowd.of(Finisher.WHIRL, Grip.BOTH, TornTest.MAN, TornTest.MAN, TornTest.BEAST);
        double t = 22.0D;
        for (int i = 0; i < 3; i++) {
            Vec3 middle = crowd.middle(0, t).add(crowd.middle(1, t)).add(crowd.middle(2, t)).scale(1.0D / 3.0D);
            assertTrue(middle.distanceTo(crowd.meet()) < 1.6D, "they go round somewhere else");
            Vec3 off = crowd.middle(i, t).subtract(middle).multiply(1.0D, 0.0D, 1.0D);
            assertTrue(off.length() > 0.6D && off.length() < 2.2D, i + " is " + off.length() + " out");
            Vec3 next = crowd.middle((i + 1) % 3, t).subtract(middle).multiply(1.0D, 0.0D, 1.0D);
            assertTrue(off.normalize().dot(next.normalize()) < 0.0D, "two of them are on one side");
        }
        FinishShow show = crowd.shows.getFirst();
        assertTrue(show.thrown(0, show.released(0)).length() > 0.2D, "the trunk is let drop");
    }
}
