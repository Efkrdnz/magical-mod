package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class BladePoseTest {
    private static final double BLADE = 4.0D;
    private static final Cut[] SWINGS = {Cut.SLASH, Cut.RISING, Cut.SWEEP, Cut.LUNGE, Cut.CHOP, Cut.THRUST, Cut.FLURRY};

    private static BladePose.Frame frame(Cut cut, WeaponKind kind, boolean right) {
        return new BladePose.Frame(new Vec3(right ? 1.0D : -1.0D, -0.6D, 1.3D), 0.5D, BLADE, Swordhand.reach(BLADE, cut, kind), cut.total(kind, 1.0D),
                new Vec3(0.0D, -1.6D, 4.5D), 1.0D);
    }

    private static WeaponKind kind(Cut cut) {
        return switch (cut) {
            case CHOP -> WeaponKind.AXE;
            case THRUST, RAISE, HURL -> WeaponKind.POLE;
            case FLURRY -> WeaponKind.TWIN;
            case SLAM -> WeaponKind.MACE;
            case AIM, STRING, LOOSE -> WeaponKind.BOW;
            default -> WeaponKind.SWORD;
        };
    }

    private static BladePose at(Cut cut, double t, boolean right) {
        return BladePose.of(cut, kind(cut), t, frame(cut, kind(cut), right), right);
    }

    private static Vec3 tip(BladePose pose) {
        return pose.at().add(pose.blade().scale(pose.length()));
    }

    @Test
    void thePointIsStraightAheadAtTheEndOfItsReachWhenItLands() {
        for (Cut cut : SWINGS) {
            for (boolean right : new boolean[] {true, false}) {
                Vec3 tip = tip(at(cut, cut.lands(), right));
                double reach = Swordhand.reach(BLADE, cut, kind(cut));
                assertTrue(Math.abs(tip.z - reach) < 0.35D, cut + " lands its point at " + tip + ", of a reach of " + reach);
                assertTrue(Math.abs(tip.x) < 0.8D && Math.abs(tip.y) < 0.9D, cut + " lands its point at " + tip);
                assertEquals(BLADE, at(cut, cut.lands(), right).length(), 1.0E-6D);
            }
        }
    }

    @Test
    void theTwoHandsMirrorEachOther() {
        for (Cut cut : Cut.values()) {
            if (cut == Cut.GROW) {
                // Two hands on one grip.
                continue;
            }
            for (double t = 0.0D; t < 12.0D; t += 0.7D) {
                BladePose right = at(cut, t, true);
                BladePose left = at(cut, t, false);
                assertEquals(right.at().x, -left.at().x, 1.0E-6D, cut + " at " + t);
                assertEquals(right.at().y, left.at().y, 1.0E-6D, cut + " at " + t);
                assertEquals(right.blade().x, -left.blade().x, 1.0E-6D, cut + " at " + t);
                assertEquals(right.blade().z, left.blade().z, 1.0E-6D, cut + " at " + t);
            }
        }
    }

    @Test
    void theEdgeLeadsThroughTheBlow() {
        for (Cut cut : new Cut[] {Cut.SLASH, Cut.RISING, Cut.SWEEP, Cut.CHOP}) {
            BladePose before = at(cut, cut.lands() - 0.3D, true);
            BladePose now = at(cut, cut.lands(), true);
            Vec3 moved = tip(now).subtract(tip(before));
            assertTrue(moved.normalize().dot(now.edge()) > 0.9D, cut + " goes " + moved + " with its edge to " + now.edge());
        }
    }

    @Test
    void itIsWholeAndNeverJumps() {
        for (Cut cut : Cut.values()) {
            double end = cut.isHeld() ? 20.0D : cut.total(kind(cut), 1.0D);
            BladePose last = null;
            for (double t = 0.0D; t <= end; t += 0.05D) {
                BladePose pose = at(cut, t, true);
                assertEquals(1.0D, pose.blade().length(), 1.0E-6D, cut + " at " + t);
                assertEquals(0.0D, pose.blade().dot(pose.edge()), 1.0E-6D, cut + " at " + t);
                assertTrue(pose.hand() > 0.2D && pose.length() > 0.5D && pose.weight() >= 0.0D && pose.weight() <= 1.0D, cut + " at " + t);
                if (last != null) {
                    assertTrue(pose.at().distanceTo(last.at()) < 0.5D, cut + " jumps " + pose.at().distanceTo(last.at()) + " at " + t);
                }
                last = pose;
            }
        }
    }

    @Test
    void whatIsNotHeldEndsWhereItBegan() {
        for (Cut cut : new Cut[] {Cut.SLASH, Cut.RISING, Cut.SWEEP, Cut.LUNGE, Cut.CHOP, Cut.THRUST, Cut.FLURRY, Cut.SLAM, Cut.TAKE, Cut.COMMAND, Cut.CATCH}) {
            BladePose end = at(cut, cut.total(kind(cut), 1.0D), true);
            BladePose rest = at(Cut.NONE, 0.0D, true);
            assertTrue(end.at().distanceTo(rest.at()) < 0.05D, cut + " ends at " + end.at());
        }
        assertFalse(at(Cut.HURL, 6.0D, true).held(), "it has been thrown");
        assertFalse(at(Cut.STRING, 6.0D, true).held(), "the bow is in the other");
    }

    @Test
    void thePalmsMeetOnTheEdgeAndHoldIt() {
        for (double t = Cut.CATCH.lands(); t < GuestPose.HELD; t += 0.5D) {
            BladePose right = at(Cut.CATCH, t, true);
            BladePose left = at(Cut.CATCH, t, false);
            assertTrue(right.at().distanceTo(left.at()) < 0.25D, "they are " + right.at().distanceTo(left.at()) + " apart at " + t);
            Vec3 palm = right.blade().cross(right.edge());
            assertTrue(palm.x < -0.95D, "the right palm faces " + palm);
            assertTrue(left.edge().cross(left.blade()).x > 0.95D);
            assertFalse(right.held(), "what it holds hangs elsewhere");
        }
        assertTrue(at(Cut.CATCH, 1.5D, true).at().x > 0.7D, "they come from either side");
    }

    @Test
    void theTwoAreCrossedOverheadBeforeTheHostIsSent() {
        Vec3 right = tip(at(Cut.HAIL, 10.0D, true));
        Vec3 left = tip(at(Cut.HAIL, 10.0D, false));
        assertTrue(right.x < 0.0D && left.x > 0.0D && right.y > 1.0D, "crossed: " + right + " and " + left);
        assertTrue(at(Cut.COMMAND, Cut.COMMAND.lands(), true).blade().z > 0.95D, "it does not point ahead");
    }

    @Test
    void aHandAtRestIsNoBiggerThanAnyOther() {
        BladePose rest = at(Cut.NONE, 0.0D, true);
        assertEquals(0.5D, rest.hand(), 1.0E-6D);
        assertTrue(rest.length() < 2.0D, "a weapon at rest is " + rest.length());
    }
}
