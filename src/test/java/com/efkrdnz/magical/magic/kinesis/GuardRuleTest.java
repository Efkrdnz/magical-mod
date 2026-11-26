package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import org.junit.jupiter.api.Test;

/** The table of the Guard stance: power against rung. */
class GuardRuleTest {
    private static final int[] REACH = {2, 3, 4, 4, 5};

    private static Answer answer(int power, int rung) {
        return GuardRule.magic(power, rung, REACH[rung]);
    }

    @Test
    void weakerIsFlickedEqualIsBlockedOneAboveTakesBoth() {
        assertEquals(Answer.FLICK, answer(0, 2));
        assertEquals(Answer.FLICK, answer(1, 2));
        assertEquals(Answer.BLOCK, answer(2, 2));
        assertEquals(Answer.FLICK, answer(2, 3));
        assertEquals(Answer.BLOCK, answer(3, 3));
        assertEquals(Answer.BRACE, answer(4, 3));
        assertEquals(Answer.BLOCK, answer(4, 4));
        assertEquals(Answer.BRACE, answer(5, 4));
        assertEquals(Answer.NONE, answer(6, 4));
    }

    @Test
    void theApexAnswersOnlyToTheApex() {
        assertEquals(Answer.NONE, answer(3, 2));
        assertNotEquals(Answer.NONE, answer(3, 3));
    }

    @Test
    void forbiddenMagicBreaksBothHandsAndOnlyWithinReach() {
        assertEquals(Answer.BRACE, answer(-1, 2));
        assertEquals(Answer.BRACE, answer(-4, 2));
        assertEquals(Answer.NONE, answer(-5, 2));
        assertEquals(Answer.NONE, answer(-5, 3));
        assertEquals(Answer.BRACE, answer(-5, 4));
        // an Authority answers to nothing, whatever the reach
        assertEquals(Answer.NONE, GuardRule.magic(-6, 4, 9));
    }

    @Test
    void manaGrowsWithThePowerAndDoublesForTwoHands() {
        assertEquals(4, GuardRule.mana(4, 0, Answer.CATCH));
        assertEquals(8, GuardRule.mana(4, 1, Answer.FLICK));
        assertEquals(20, GuardRule.mana(4, 4, Answer.BLOCK));
        assertEquals(40, GuardRule.mana(4, 4, Answer.BRACE));
        assertEquals(24, GuardRule.mana(4, -2, Answer.BRACE));
    }

    @Test
    void whatIsStoppedHarderCostsTheHandsLonger() {
        Answer[] order = {Answer.CATCH, Answer.FLICK, Answer.BLOCK, Answer.BRACE};
        for (int i = 1; i < order.length; i++) {
            assertEquals(true, order[i].ticks() > order[i - 1].ticks());
        }
        assertEquals(200, GuardRule.ticks(Answer.BLOCK, 0.5D));
        assertEquals(400, GuardRule.ticks(Answer.BLOCK, 1.0D));
        for (Answer answer : Answer.values()) {
            assertEquals(answer, Answer.byOrdinal(answer.ordinal()));
        }
        assertEquals(Answer.NONE, Answer.byOrdinal(99));
        assertEquals(Answer.NONE, Answer.byOrdinal(-1));
    }
}
