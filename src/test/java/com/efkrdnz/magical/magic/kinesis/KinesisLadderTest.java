package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The ladder is the only place a kinesis skill's rung lives, so its arithmetic is pinned here. */
class KinesisLadderTest {

    @Test
    void telekinesisClimbsFiveRungsFromTierOneToTierFive() {
        assertEquals(List.of("telekinesis", "telekinesis_2", "telekinesis_3", "telekinesis_4", "telekinesis_5"),
                KinesisLadder.TELEKINESIS.rungs());
        for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
            assertEquals(rung, KinesisLadder.rungOf(KinesisLadder.TELEKINESIS.rungs().get(rung)));
        }
    }

    @Test
    void nextWalksOneRungAndStopsAtTheTop() {
        assertEquals("telekinesis_2", KinesisLadder.next("telekinesis"));
        assertEquals("telekinesis_5", KinesisLadder.next("telekinesis_4"));
        assertNull(KinesisLadder.next("telekinesis_5"));
        assertNull(KinesisLadder.next("gabriel"));
    }

    @Test
    void aNonLadderIdHasNoRung() {
        assertEquals(-1, KinesisLadder.rungOf("gabriel"));
        assertEquals(-1, KinesisLadder.rungOf("telekinesis_clench"));
        assertFalse(KinesisLadder.isLadder("telekinesis_clench"));
        assertTrue(KinesisLadder.isLadder("telekinesis_3"));
    }

    @Test
    void everyRungAfterTheFirstBringsAGestureAndNoneIsLost() {
        List<String> previous = List.of();
        for (String rung : KinesisLadder.TELEKINESIS.rungs()) {
            List<String> modes = KinesisLadder.modesFor(rung);
            assertTrue(KinesisLadder.rungOf(rung) == 0 || modes.size() > previous.size(), rung + " adds no gesture");
            assertEquals(previous, modes.subList(0, previous.size()), rung + " reorders or drops a mode");
            previous = modes;
        }
        assertEquals(List.of("telekinesis_launch", "telekinesis_whirl", "telekinesis_shake", "telekinesis_brawl"), KinesisLadder.modesFor("telekinesis"));
        assertEquals("telekinesis_ascension", previous.get(previous.size() - 1));
    }

    @Test
    void aModeIsFirstOfferedAtTheRungThatIntroducesIt() {
        assertEquals(0, KinesisLadder.firstRungOf("telekinesis_whirl"));
        assertEquals(1, KinesisLadder.firstRungOf("telekinesis_drink_mana"));
        assertEquals(2, KinesisLadder.firstRungOf("telekinesis_batter"));
        assertEquals(1, KinesisLadder.firstRungOf("telekinesis_clench"));
        assertEquals(2, KinesisLadder.firstRungOf("telekinesis_clap"));
        assertEquals(3, KinesisLadder.firstRungOf("telekinesis_uproot"));
        assertEquals(4, KinesisLadder.firstRungOf("telekinesis_ascension"));
        assertEquals(-1, KinesisLadder.firstRungOf("telekinesis"));
    }

    @Test
    void everyIdBelongsToExactlyOneFamilyAndNoIdRepeats() {
        Set<String> seen = new HashSet<>();
        for (KinesisLadder.Family family : KinesisLadder.families()) {
            for (String rung : family.rungs()) {
                assertTrue(seen.add(rung), "duplicate id " + rung);
                assertEquals(family, KinesisLadder.familyOf(rung));
            }
            for (String mode : KinesisLadder.modesFor(family.rungs().get(KinesisLadder.RUNGS - 1))) {
                assertTrue(seen.add(mode), "duplicate id " + mode);
                assertEquals(family, KinesisLadder.familyOf(mode));
            }
        }
        assertNull(KinesisLadder.familyOf("gabriel"));
    }

    @Test
    void everyRungReachesAtLeastAsFarAndAsHardAsTheOneBelow() {
        for (int rung = 1; rung < KinesisLadder.RUNGS; rung++) {
            assertTrue(KinesisLadder.range(rung) > KinesisLadder.range(rung - 1), "range at " + rung);
            assertTrue(KinesisLadder.bodies(rung) >= KinesisLadder.bodies(rung - 1), "bodies at " + rung);
            assertTrue(KinesisLadder.force(rung) > KinesisLadder.force(rung - 1), "force at " + rung);
        }
    }

    @Test
    void oneBodyAndNoBlocksUntilTheRungsThatPromiseThem() {
        assertEquals(1, KinesisLadder.bodies(0));
        assertEquals(1, KinesisLadder.bodies(1));
        assertEquals(6, KinesisLadder.bodies(2));
        assertFalse(KinesisLadder.movesBlocks(0));
        assertTrue(KinesisLadder.movesBlocks(1));
        assertEquals(0, KinesisLadder.clumpRadius(1));
        assertEquals(1, KinesisLadder.clumpRadius(2));
        assertEquals(16, KinesisLadder.range(-3), "a stray rung reads the bottom row");
        assertEquals(64, KinesisLadder.range(9), "a stray rung reads the top row");
    }

    @Test
    void oneRungIsBelowAnotherOnlyInTheSameFamilyAndStrictly() {
        assertTrue(KinesisLadder.isBelow("telekinesis", "telekinesis_4"));
        assertFalse(KinesisLadder.isBelow("telekinesis_4", "telekinesis_4"));
        assertFalse(KinesisLadder.isBelow("telekinesis_5", "telekinesis_2"));
        assertFalse(KinesisLadder.isBelow("gabriel", "telekinesis_2"));
    }
}
