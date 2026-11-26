package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InstantKillTest {

    @Test
    void withTheLevelCheckOffEverythingThatIsNotAPlayerDies() {
        for (int theirs = 0; theirs <= EnemyLevel.TOP; theirs++) {
            assertTrue(InstantKill.allowed(false, false, false, false, 0, theirs));
        }
    }

    @Test
    void aPlayerIsNeverKilledOutrightUnlessTheSwitchSaysSo() {
        assertFalse(InstantKill.allowed(false, true, false, false, 5, 0));
        assertTrue(InstantKill.allowed(false, true, true, false, 5, 0));
    }

    @Test
    void theLevelCheckIsStrict() {
        assertTrue(InstantKill.allowed(false, false, false, true, 3, 2));
        assertFalse(InstantKill.allowed(false, false, false, true, 3, 3));
        assertFalse(InstantKill.allowed(false, false, false, true, 5, EnemyLevel.TOP), "nothing at the top ever");
    }

    @Test
    void whatIsImmuneIsImmuneWhateverTheSwitchesSay() {
        assertFalse(InstantKill.allowed(true, false, true, false, 5, 0));
    }

    @Test
    void levelsFollowVanillaHealth() {
        assertEquals(1, EnemyLevel.forHealth(10.0D));
        assertEquals(2, EnemyLevel.forHealth(20.0D));
        assertEquals(3, EnemyLevel.forHealth(40.0D));
        assertEquals(4, EnemyLevel.forHealth(100.0D));
        assertEquals(5, EnemyLevel.forHealth(500.0D));
    }
}
