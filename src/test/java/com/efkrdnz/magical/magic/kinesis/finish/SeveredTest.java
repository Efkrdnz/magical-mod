package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** What a wire has cut: where it went, whichever way that was. */
class SeveredTest {
    private static final Vec3 STILL = Vec3.ZERO;

    private static FinishShow show(Vec3 point, Vec3 normal, Vec3 motion) {
        Anatomy body = Staging.standing(0.0D, FinisherTest.ZOMBIE).placed(FinisherTest.ZOMBIE);
        return new FinishShow(Finisher.SEVER, body, Grip.WIRE, Among.ALONE, new Severed(Slice.through(point, normal.normalize()), motion));
    }

    @Test
    void itIsCutWhereItWasMetAndTheUpperHalfIsTheOneThatGoes() {
        for (Vec3 normal : new Vec3[] {new Vec3(0.3D, 0.9D, 0.4D), new Vec3(-0.3D, -0.9D, -0.4D)}) {
            FinishShow show = show(new Vec3(0.0D, 1.2D, 0.0D), normal, STILL);
            assertEquals(2, show.pieces());
            assertEquals(0.0D, show.sides(1).getFirst().past(new Vec3(0.0D, 1.2D, 0.0D)), 1.0E-9D);
            assertEquals(1, show.piece(new Vec3(0.0D, 1.9D, 0.0D), true, -1));
            assertEquals(0, show.piece(new Vec3(0.0D, 0.1D, 0.0D), false, -1));
        }
    }

    @Test
    void theUpperHalfSlidesDownItAndNotThroughIt() {
        FinishShow show = show(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.35D, 0.8D, 0.45D), STILL);
        Vec3 top = show.seat(1);
        Vec3 moved = show.bend(top, top, false, -1, show.released(1)).subtract(show.bend(top, top, false, -1, Grip.WIRE.climax() + 1.0D));
        assertTrue(moved.y < -0.01D, "it does not slide down: " + moved);
        assertEquals(0.0D, moved.normalize().dot(show.sides(1).getFirst().normal()), 1.0E-6D);
    }

    @Test
    void whatIsCutOnItsWayGoesOnWithIt() {
        FinishShow show = show(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.0D, 0.0D, 0.4D));
        double t = show.released(1);
        assertTrue(show.bend(show.seat(1), show.seat(1), false, -1, t).z - show.seat(1).z > 1.5D, "what is over the cut stays");
        assertTrue(show.bend(show.seat(0), show.seat(0), false, -1, t).distanceTo(show.seat(0)) < 0.05D, "and what is under it goes");
        assertTrue(show.thrown(1, t).z >= 0.4D);
    }

    @Test
    void oneThatIsCutDownTheMiddleFallsApart() {
        FinishShow show = show(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(1.0D, 0.05D, 0.0D), STILL);
        assertEquals(show.released(0), show.released(1));
        double t = show.released(0);
        Vec3 left = show.bend(show.seat(1), show.seat(1), false, -1, t).subtract(show.seat(1));
        Vec3 right = show.bend(show.seat(0), show.seat(0), false, -1, t).subtract(show.seat(0));
        assertTrue(left.x > 0.05D && right.x < -0.05D, left + " and " + right);
    }

    @Test
    void oneThatWasOnlyJustMetIsCutWellThroughAllTheSame() {
        AABB core = FinisherTest.ZOMBIE.core();
        FinishShow show = show(new Vec3(0.0D, core.maxY + 0.4D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), STILL);
        assertEquals(1, show.piece(new Vec3(0.0D, core.maxY - 0.02D, 0.0D), false, -1));
        assertEquals(0, show.piece(new Vec3(0.0D, core.minY + 0.02D, 0.0D), false, -1));
    }

    @Test
    void itIsForNothingElse() {
        assertTrue(Finisher.SEVER.suits(Grip.WIRE, FinisherTest.ZOMBIE));
        for (Grip grip : Grip.values()) {
            for (Finisher finisher : Finisher.values()) {
                if ((grip == Grip.WIRE) != (finisher == Finisher.SEVER)) {
                    assertFalse(finisher.suits(grip, FinisherTest.ZOMBIE), finisher + " with " + grip);
                }
            }
        }
        assertTrue(Grip.WIRE.isShown() && Grip.FLAT.isShown() && !Grip.EDGE.isShown());
    }
}
