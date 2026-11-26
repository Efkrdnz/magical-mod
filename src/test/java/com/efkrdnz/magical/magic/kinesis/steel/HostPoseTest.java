package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.steel.HostPose.Place;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class HostPoseTest {
    private static final Place BODY = new Place(false, new Vec3(10.0D, 64.0D, -3.0D), 0.3D, 1.95D);
    private static final Place BIG = new Place(false, new Vec3(10.0D, 64.0D, -3.0D), 2.4D, 5.0D);
    private static final Place HOME = new Place(true, new Vec3(0.0D, 64.0D, 0.0D), 0.3D, 1.8D);

    @Test
    void aRingStandsPastTheBodyAndPointsAtIt() {
        for (Place place : new Place[] {BODY, BIG}) {
            for (int count = 2; count <= 14; count++) {
                for (int i = 0; i < count; i++) {
                    for (double time = 0.0D; time < 400.0D; time += 3.3D) {
                        HostPose pose = HostPose.stand(place, i, count, time);
                        double far = flat(pose.at().subtract(place.feet())).length();
                        assertTrue(far > place.half() + 0.5D && far < place.half() + 2.7D, count + "/" + i + " at " + far);
                        double ahead = flat(place.feet().subtract(pose.at())).normalize().dot(pose.blade());
                        assertTrue(ahead > 0.1D || pose.blade().y > 0.85D, count + "/" + i + " points " + pose.blade());
                        square(pose);
                    }
                }
            }
        }
    }

    @Test
    void noTwoStandInOnePlace() {
        for (Place place : new Place[] {BODY, HOME}) {
            for (int count = 2; count <= 14; count++) {
                for (int i = 0; i < count; i++) {
                    Vec3 here = HostPose.stand(place, i, count, 77.0D).at();
                    Vec3 next = HostPose.stand(place, (i + 1) % count, count, 77.0D).at();
                    assertTrue(here.distanceTo(next) > 0.45D, count + "/" + i + ": " + here.distanceTo(next));
                }
            }
        }
    }

    @Test
    void roundTheirWielderTheyPointOutAndAreLookedOver() {
        for (int count = 2; count <= 14; count++) {
            for (int i = 0; i < count; i++) {
                for (double time = 0.0D; time < 300.0D; time += 7.0D) {
                    HostPose pose = HostPose.stand(HOME, i, count, time);
                    assertTrue(flat(pose.at()).normalize().dot(pose.blade()) > 0.9D, "not outward");
                    double tip = pose.at().y + pose.blade().y * Swordhand.hostBlade(4) - HOME.feet().y;
                    assertTrue(tip < 1.62D, "a point is at " + tip + ", in the eyes of who looks over it");
                }
            }
        }
    }

    @Test
    void aCutIsInTheBodyWhenItLands() {
        for (Place place : new Place[] {BODY, BIG}) {
            for (int i = 0; i < 9; i++) {
                HostPose pose = HostPose.cut(HostPose.stand(place, i, 9, 200.0D), place, i, 9, 200.0D, 0.0D);
                Vec3 tip = pose.at().add(pose.blade().scale(Swordhand.hostBlade(2)));
                assertTrue(flat(tip.subtract(place.feet())).length() < Math.max(place.half(), 0.95D), i + " falls short by " + flat(tip.subtract(place.feet())).length());
                assertTrue(flat(pose.at().subtract(place.feet())).length() > place.half() + 0.5D, "the hand is in the body");
                assertTrue(tip.y > place.feet().y && tip.y < place.feet().y + place.height(), "over or under it");
            }
        }
    }

    @Test
    void aCutLeavesAndComesBackWithoutAJump() {
        for (Place place : new Place[] {BODY, HOME}) {
            for (int i = 0; i < 6; i++) {
                Vec3 last = null;
                for (double t = -HostPose.BEFORE - 1.0D; t <= HostPose.AFTER + 1.0D; t += 0.05D) {
                    HostPose stood = HostPose.stand(place, i, 6, 50.0D + t);
                    Vec3 tip = tip(HostPose.cut(stood, place, i, 6, 50.0D + t, t));
                    if (last != null) {
                        assertTrue(tip.distanceTo(last) < 0.45D, i + " jumps " + tip.distanceTo(last) + " at " + t);
                    }
                    last = tip;
                }
            }
        }
    }

    @Test
    void theyGoFromOnePlaceToTheNextWithoutAJump() {
        for (int i = 0; i < 12; i++) {
            Vec3 last = null;
            for (double e = 0.0D; e <= HostPose.TRAVEL + 6.0D; e += 0.1D) {
                Vec3 at = HostPose.between(HOME, BODY, e, i, 12, 500.0D + e).at();
                if (last != null) {
                    assertTrue(at.distanceTo(last) < 0.3D, "jumps " + at.distanceTo(last));
                }
                last = at;
            }
            assertEquals(HostPose.stand(BODY, i, 12, 520.0D).at(), HostPose.between(HOME, BODY, 20.0D, i, 12, 520.0D).at());
            assertEquals(HostPose.stand(HOME, i, 12, 520.0D).at().x, HostPose.between(HOME, BODY, 0.0D, i, 12, 520.0D).at().x, 1.0E-9D);
        }
    }

    @Test
    void everyOneOfThemHasItsTurn() {
        for (int count = 2; count <= 14; count++) {
            Set<Integer> seen = new HashSet<>();
            for (long e = 0; e < HostPose.FIRST + (long) HostPose.TURN * count; e++) {
                int index = HostPose.turn(e, count);
                if (index >= 0) {
                    assertTrue(e >= HostPose.FIRST && (e - HostPose.FIRST) % HostPose.TURN == 0);
                    seen.add(index);
                }
            }
            assertEquals(count, seen.size(), "of " + count);
        }
        assertEquals(-1, HostPose.turn(HostPose.FIRST - 1, 5));
    }

    @Test
    void whatIsDrawnLandsWhenItStrikes() {
        for (int count = 2; count <= 12; count++) {
            for (long e = HostPose.FIRST; e < 400; e++) {
                int index = HostPose.turn(e, count);
                if (index >= 0) {
                    assertEquals(0.0D, HostPose.turned(e, index, count), 1.0E-9D);
                    assertEquals(-2.0D, HostPose.turned(e - 2, index, count), 1.0E-9D);
                }
            }
        }
        assertTrue(Double.isNaN(HostPose.turned(3.0D, 0, 4)));
    }

    @Test
    void whatMeetsABlowIsOnTheSideItComesFrom() {
        HostPose pose = HostPose.meet(HOME, new Vec3(0.0D, 0.0D, 5.0D), 0.0D);
        assertTrue(pose.at().z > 1.0D);
        assertTrue(Math.abs(pose.blade().z) < 0.2D, "it is not across the way");
        square(pose);
    }

    private static Vec3 tip(HostPose pose) {
        return pose.at().add(pose.blade().scale(2.0D));
    }

    private static void square(HostPose pose) {
        assertEquals(1.0D, pose.blade().length(), 1.0E-6D);
        assertEquals(1.0D, pose.edge().length(), 1.0E-6D);
        assertEquals(0.0D, pose.blade().dot(pose.edge()), 1.0E-6D);
    }

    private static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0D, way.z);
    }
}
