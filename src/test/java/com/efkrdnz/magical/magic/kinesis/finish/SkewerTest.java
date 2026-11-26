package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where what a thrust killed sits on the blade, and how the blade is lifted and turned in it. */
class SkewerTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theFirstBeginsAtTheHiltAndTheRestArePackedBehindIt() {
        double[] widths = {0.6D, 0.6D, 1.4D};
        double[] depths = Skewer.depths(widths, 20.0D);
        assertEquals(Skewer.HILT + 0.3D, depths[0], EPS);
        for (int i = 1; i < depths.length; i++) {
            // Edge to edge, a gap apart, and never on one another.
            assertEquals(widths[i - 1] * 0.5D + Skewer.GAP + widths[i] * 0.5D, depths[i] - depths[i - 1], EPS);
        }
    }

    @Test
    void moreThanTheBladeIsPressedOntoItInOrder() {
        double[] widths = {0.6D, 0.6D, 0.6D, 0.6D, 0.6D, 0.6D, 0.6D, 0.6D};
        double blade = 4.0D;
        double[] depths = Skewer.depths(widths, blade);
        for (int i = 1; i < depths.length; i++) {
            assertTrue(depths[i] > depths[i - 1]);
        }
        assertTrue(depths[0] > Skewer.HILT);
        // The far side of the last is at the point, and no further.
        double squeeze = (blade - Skewer.HILT) / (8 * 0.6D + 7 * Skewer.GAP);
        assertEquals(blade, depths[7] + 0.3D * squeeze, 1.0E-6D);
    }

    @Test
    void aBladeShorterThanTheHiltStillHoldsThemAtIt() {
        double[] depths = Skewer.depths(new double[] {1.0D, 1.0D}, 0.5D);
        assertEquals(Skewer.HILT, depths[0], EPS);
        assertEquals(Skewer.HILT, depths[1], EPS);
    }

    @Test
    void itTurnsHalfOverAtTheClimaxAndNeverBack() {
        assertEquals(0.0D, Skewer.twist(Skewer.HUNG), EPS);
        assertEquals(Math.PI, Skewer.twist(Skewer.TWISTED), EPS);
        assertEquals(Math.PI, Skewer.twist(Skewer.TWISTED + 10.0D), EPS);
        double last = 0.0D;
        for (double t = 0.0D; t <= 44.0D; t += 0.25D) {
            assertTrue(Skewer.twist(t) >= last);
            last = Skewer.twist(t);
        }
        assertEquals(Skewer.SWELL, Skewer.swell(Skewer.TWISTED), EPS);
        assertEquals(1.0D, Skewer.swell(0.0D), EPS);
    }

    @Test
    void theSwordIsLiftedAsTheyHangAndLoweredAfter() {
        assertEquals(0.0D, Skewer.lift(Skewer.ON), EPS);
        assertEquals(Skewer.LIFT, Skewer.lift(Skewer.HUNG), EPS);
        assertEquals(Skewer.LIFT, Skewer.lift(Skewer.TWISTED), EPS);
        assertEquals(0.0D, Skewer.lift(44.0D), EPS);
        assertEquals(0.0D, Skewer.sway(Skewer.ON), EPS);
        assertEquals(0.0D, Skewer.sway(Skewer.TWISTED), EPS);
    }

    @Test
    void theBladeStaysThroughItWhateverIsDoneToIt() {
        FinishShow show = new FinishShow(Finisher.IMPALE, FinisherTest.ZOMBIE, Grip.POINT);
        Skewer skewer = show.skewer();
        Vec3 middle = FinisherTest.ZOMBIE.core().getCenter();
        Vec3 way = new Vec3(0.0D, -0.2D, 1.0D).normalize();
        Vec3 grip = middle.subtract(way.scale(2.0D));
        skewer.at(grip, way, 1);
        for (double t = 0.0D; t <= Skewer.TWISTED; t += 1.0D) {
            // Where the blade goes through it is on the blade, lifted as the blade is.
            Vec3 through = skewer.through(t);
            Vec3 off = through.subtract(skewer.grip());
            Vec3 blade = skewer.blade(t);
            assertEquals(0.0D, off.subtract(blade.scale(off.dot(blade))).length(), 1.0E-9D, "at " + t);
            // And the point the blade goes through is not moved off it by the turn.
            assertEquals(0.0D, skewer.bend(middle, t).subtract(through).length(), 1.0E-9D, "at " + t);
        }
    }

    @Test
    void theRowCrossesTheViewFromTheHandThatThrustAndIsNeverInLineWithTheEye() {
        for (int side : new int[] {1, -1}) {
            FinishPlace.Spot grip = Skewer.spot(0.0D, side);
            assertEquals(side > 0, grip.angle() > 0.0F, "the grip is not on the side of the hand");
            FinishPlace.Spot near = Skewer.spot(1.5D, side);
            FinishPlace.Spot far = Skewer.spot(3.0D, side);
            assertEquals(side > 0, far.angle() < 0.0F, "it does not cross over");
            // Along a line through the eye every one of them would be behind the first.
            assertTrue(Math.abs(near.angle() - far.angle()) > 5.0F, near + " " + far);
            assertTrue(far.distance() > near.distance());
        }
    }

    @Test
    void aBodyNotYetPlacedIsLeftAlone() {
        FinishShow show = new FinishShow(Finisher.SKEWER, FinisherTest.ZOMBIE, Grip.POINT);
        Vec3 point = new Vec3(0.3D, 1.2D, -0.1D);
        assertEquals(point, show.skewer().bend(point, 25.0D));
        assertEquals(null, new FinishShow(Finisher.SHEATHE, FinisherTest.ZOMBIE, Grip.POINT).skewer());
    }
}
