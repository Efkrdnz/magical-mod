package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class CracksTest {
    private static final String HERE = "minecraft:overworld";
    private static final Vec3 NORTH = new Vec3(0.0D, 0.0D, -1.0D);

    private static Cracks.Crack crack(int id, String dimension, Vec3 at) {
        return new Cracks.Crack(id, dimension, at, NORTH, 1, 400L);
    }

    private static Cracks row(int count) {
        Cracks cracks = Cracks.NONE;
        for (int id = 1; id <= count; id++) {
            cracks = cracks.leave(crack(id, HERE, new Vec3(id * 4.0D, 64.0D, 0.0D)));
        }
        return cracks;
    }

    private static List<Integer> ids(Cracks cracks) {
        return cracks.standing().stream().map(Cracks.Crack::id).toList();
    }

    @Test
    void aSeventhEndsTheOldest() {
        assertEquals(List.of(1, 2, 3, 4, 5, 6), ids(row(6)));
        assertEquals(List.of(2, 3, 4, 5, 6, 7), ids(row(7)));
    }

    @Test
    void itIsLeftThenSpreadThenBrittleAndABrittleOneIsNotSpreadAgain() {
        Cracks cracks = row(1);
        assertFalse(cracks.get(1).isBrittle(), "left already brittle: it would shatter on the second blow");
        Cracks struck = cracks.strike(1, 700L);
        assertEquals(2, struck.get(1).stage());
        assertEquals(700L, struck.get(1).until(), "its clock did not start again");
        assertTrue(struck.get(1).isBrittle());
        assertEquals(struck, struck.strike(1, 900L));
        assertEquals(1, cracks.get(1).stage(), "the old one was changed");
        assertEquals(List.of(), ids(struck.without(1)));
    }

    @Test
    void theNextOneIsByAgeRoundAndInTheSameDimension() {
        Cracks cracks = row(2).leave(crack(9, "minecraft:the_nether", Vec3.ZERO)).leave(crack(3, HERE, Vec3.ZERO));
        assertEquals(2, cracks.after(1).id());
        assertEquals(3, cracks.after(2).id());
        assertEquals(1, cracks.after(3).id());
        assertNull(cracks.after(9), "the only one there");
        assertNull(cracks.after(77));
        assertNull(row(1).after(1));
    }

    @Test
    void onePlaceIsSixtyFourBlocksWide() {
        Cracks cracks = row(1).leave(crack(2, HERE, new Vec3(4.0D + Cracks.LINKED, 64.0D, 0.0D)))
                .leave(crack(3, HERE, new Vec3(5.0D + Cracks.LINKED, 64.0D, 0.0D)))
                .leave(crack(4, "minecraft:the_nether", new Vec3(4.0D, 64.0D, 0.0D)));
        assertEquals(List.of(2), cracks.linked(1).stream().map(Cracks.Crack::id).toList());
    }

    @Test
    void aFistMeetsTheNearestOneOnItsLineAndNoneBehindIt() {
        Cracks cracks = Cracks.NONE.leave(crack(1, HERE, new Vec3(0.0D, 64.0D, 6.0D))).leave(crack(2, HERE, new Vec3(1.0D, 64.0D, 4.0D)))
                .leave(crack(3, HERE, new Vec3(0.0D, 64.0D, -2.0D)));
        Vec3 eye = new Vec3(0.0D, 64.0D, 0.0D);
        Vec3 south = new Vec3(0.0D, 0.0D, 1.0D);
        assertEquals(2, cracks.met(HERE, eye, south, 9.0D, 2.0D).id());
        assertEquals(1, cracks.met(HERE, eye, south, 9.0D, 0.5D).id());
        assertNull(cracks.met(HERE, eye, south, 3.0D, 2.0D), "past the fist's reach");
        assertNull(cracks.met("minecraft:the_nether", eye, south, 9.0D, 2.0D));
    }
}
