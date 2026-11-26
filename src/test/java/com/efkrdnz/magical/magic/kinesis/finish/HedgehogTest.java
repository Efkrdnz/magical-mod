package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.Hedgehog.Pin;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Swords from every side, one by one, and out again all at once. */
class HedgehogTest {
    private static FinishShow show(int count, int at, int of, int all) {
        FinishShow show = new FinishShow(Finisher.HEDGEHOG, FinisherTest.ZOMBIE, Grip.HOST, of == 1 ? Among.ALONE : new Among(at, of, 0, 0, 0, 0, 0, 0));
        show.armed(count, all, 3.0D);
        return show;
    }

    @Test
    void theyGoInOneAfterAnotherAndEveryPointIsThenThroughTheBody() {
        FinishShow show = show(9, 0, 1, 9);
        AABB body = FinisherTest.ZOMBIE.core();
        double[] beats = show.beats();
        assertEquals(9, beats.length);
        for (int i = 0; i < 9; i++) {
            assertEquals(beats[i], show.hedgehog().in(i), 1.0E-9D);
            assertTrue(beats[i] > show.grab() && beats[i] < Grip.HOST.climax() - 3.0D);
            assertTrue(i == 0 || beats[i] > beats[i - 1] + 1.0D, "two at once");
            Pin before = show.hedgehog().pin(i, beats[i] - 2.0D);
            Pin in = show.hedgehog().pin(i, beats[i] + 0.1D);
            assertTrue(body.inflate(0.15D).clip(in.at(), in.at().add(in.blade().scale(show.hedgehog().reach()))).isPresent(), i + " is not in it");
            assertTrue(!body.inflate(0.1D).contains(in.at()), i + "'s grip is in it");
            assertTrue(!body.contains(before.at().add(before.blade().scale(show.hedgehog().reach()))), i + " is in it too soon");
            assertEquals(1.0D, in.weight(), 1.0E-9D);
        }
    }

    @Test
    void theyComeFromAllRound() {
        FinishShow show = show(11, 0, 1, 11);
        Vec3 all = Vec3.ZERO;
        for (int i = 0; i < 11; i++) {
            all = all.add(show.hedgehog().way(i));
        }
        assertTrue(Math.hypot(all.x, all.z) < 3.0D, "they all come from one side: " + all);
    }

    @Test
    void atTheClimaxAllOfThemAreOutAtOnceAndThenGoHome() {
        FinishShow show = show(6, 0, 1, 6);
        double then = Grip.HOST.climax();
        for (int i = 0; i < 6; i++) {
            Vec3 in = show.hedgehog().pin(i, then).at();
            Vec3 out = show.hedgehog().pin(i, then + 3.0D).at();
            assertTrue(out.distanceTo(in) > 1.0D, i + " is still in it");
            assertTrue(out.subtract(in).dot(show.hedgehog().way(i)) < 0.0D, i + " goes on through");
            assertEquals(0.0D, show.hedgehog().pin(i, Grip.HOST.total()).weight(), 0.05D);
        }
    }

    @Test
    void severalShareThem() {
        FinishShow one = show(3, 0, 2, 5);
        FinishShow two = show(2, 1, 2, 5);
        assertTrue(one.beats()[0] < two.beats()[0] && two.beats()[0] < one.beats()[1], "they do not take turns");
    }
}
