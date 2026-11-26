package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A web of wire through a body: two cuts each way at once, and nine pieces. */
class DicedTest {
    private static final Vec3 AWAY = new Vec3(0.0D, 0.0D, 1.0D);

    private static FinishShow show(Vec3 way) {
        Anatomy body = Staging.standing(0.0D, FinisherTest.ZOMBIE).placed(FinisherTest.ZOMBIE);
        Vec3 middle = body.core().getCenter();
        return new FinishShow(Finisher.DICE, body, Grip.WEB, Among.ALONE, new Severed(Slice.through(middle, way), way.scale(0.12D)));
    }

    @Test
    void itIsInNinePieces() {
        FinishShow show = show(AWAY);
        AABB core = show.body.core();
        Set<Integer> pieces = new HashSet<>();
        for (int i = 0; i <= 20; i++) {
            for (int j = 0; j <= 20; j++) {
                for (int k = 0; k <= 4; k++) {
                    Vec3 point = new Vec3(core.minX + core.getXsize() * i / 20.0D, core.minY + core.getYsize() * j / 20.0D, core.minZ + core.getZsize() * k / 4.0D);
                    pieces.add(show.piece(point, false, -1));
                }
            }
        }
        assertEquals(9, pieces.size(), "pieces: " + pieces);
        assertEquals(16, show.pieces());
    }

    @Test
    void theMiddleOfItIsOfTheMiddleAndNothingIsNowhere() {
        FinishShow show = show(AWAY);
        Vec3 middle = show.body.core().getCenter();
        int piece = show.piece(middle, false, -1);
        Vec3 seat = show.seat(piece);
        assertTrue(Double.isFinite(seat.x) && Double.isFinite(seat.y) && Double.isFinite(seat.z), "seat " + seat);
        assertEquals(piece, show.piece(seat, false, -1));
    }

    @Test
    void whatIsNotOnTheGroundIsShovedTheWayTheWebWent() {
        FinishShow show = show(AWAY);
        AABB core = show.body.core();
        Vec3 top = new Vec3(core.getCenter().x, core.maxY - 0.05D, core.getCenter().z);
        Vec3 bottom = new Vec3(core.getCenter().x, core.minY + 0.05D, core.getCenter().z);
        int upper = show.piece(top, false, -1);
        int lower = show.piece(bottom, false, -1);
        double t = show.released(upper) - 0.5D;
        assertTrue(show.thrown(upper, t).z > 0.05D, "the top is not shoved away: " + show.thrown(upper, t));
        assertTrue(show.released(lower) > show.released(upper), "the bottom goes first");
    }

    @Test
    void theCutsGoAcrossTheWayTheWebWentWhicheverWayThatWas() {
        Vec3 way = new Vec3(0.6D, -0.3D, 0.74D).normalize();
        FinishShow show = show(way);
        for (int piece = 0; piece < show.pieces(); piece++) {
            for (Slice side : show.sides(piece)) {
                assertEquals(0.0D, side.normal().dot(way), 1.0E-9D, "a cut is not along the way it went");
            }
        }
    }
}
