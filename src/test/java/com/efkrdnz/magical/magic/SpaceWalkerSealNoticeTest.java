package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The login note names a sealed waypoint once, and again only if it was unsealed in between. */
class SpaceWalkerSealNoticeTest {
    private static final SpaceWaypoint HOME = new SpaceWaypoint("Home", "minecraft:overworld", 0, 64, 0);
    private static final SpaceWaypoint ARENA = new SpaceWaypoint("Arena", "othermod:boss_arena", 10, 70, -4);
    private static final SpaceWaypoint ALTAR = new SpaceWaypoint("Altar", "othermod:boss_arena", -3, 80, 9);
    private static final List<String> SEALED = List.of("othermod:boss_arena");

    @Test
    void nothingSealedSaysNothing() {
        assertTrue(SpaceWalkerSealNotice.newlySealed(List.of(HOME, ARENA), List.of(), Set.of()).isEmpty());
    }

    @Test
    void aSealedWaypointNotYetToldIsNamed() {
        assertEquals(List.of(ARENA, ALTAR), SpaceWalkerSealNotice.newlySealed(List.of(HOME, ARENA, ALTAR), SEALED, Set.of()));
    }

    @Test
    void oneAlreadyToldIsNotNamedAgain() {
        Set<String> seen = Set.of(SpaceWalkerSealNotice.key(ARENA));
        assertEquals(List.of(ALTAR), SpaceWalkerSealNotice.newlySealed(List.of(HOME, ARENA, ALTAR), SEALED, seen));
    }

    @Test
    void anUnsealedWaypointLeavesTheSealedSetSoResealingIsNews() {
        // what onLogin writes back as seen is only what is still sealed: unsealed, nothing is kept
        assertTrue(SpaceWalkerSealNotice.sealed(List.of(HOME, ARENA), List.of()).isEmpty());
        // so with an empty seen set, sealing it again names it again
        assertEquals(List.of(ARENA), SpaceWalkerSealNotice.newlySealed(List.of(HOME, ARENA), SEALED, Set.of()));
    }

    @Test
    void movingOrRenamingAWaypointMakesItANewOne() {
        SpaceWaypoint renamed = new SpaceWaypoint("Arena Gate", ARENA.dimension(), ARENA.x(), ARENA.y(), ARENA.z());
        assertNotEquals(SpaceWalkerSealNotice.key(ARENA), SpaceWalkerSealNotice.key(renamed));
    }

    @Test
    void dimensionsReadAsNames() {
        assertEquals("Overworld", SpaceWalkerSeals.prettyDimension("minecraft:overworld"));
        assertEquals("Nether", SpaceWalkerSeals.prettyDimension("minecraft:the_nether"));
        assertEquals("The End", SpaceWalkerSeals.prettyDimension("minecraft:the_end"));
        assertEquals("Boss Arena", SpaceWalkerSeals.prettyDimension("othermod:boss_arena"));
        assertEquals("Overworld", SpaceWalkerSeals.prettyDimension(""));
    }
}
