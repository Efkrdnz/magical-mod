package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.HandPair.State;
import org.junit.jupiter.api.Test;

/** Two hands, one clock each, and who may do what with them. */
class HandPairTest {
    private static final int L = HandPair.LEFT;
    private static final int R = HandPair.RIGHT;
    private static final int B = HandPair.BOTH;

    @Test
    void wholeHandsAreReadyAndABusyOneIsNot() {
        assertEquals(State.READY, HandPair.WHOLE.state(L, 0, 100));
        assertEquals(State.BUSY, HandPair.WHOLE.state(R, R, 100));
        assertEquals(L, HandPair.WHOLE.ready(R, 100));
        assertEquals(B, HandPair.WHOLE.free(0, 100));
        assertTrue(HandPair.WHOLE.whole(0));
    }

    @Test
    void aRestingHandGrabsAndDoesNotAnswer() {
        HandPair pair = HandPair.WHOLE.rest(L, 100, 40);
        assertEquals(State.RESTING, pair.state(L, 0, 139));
        assertEquals(R, pair.ready(0, 139));
        assertEquals(B, pair.free(0, 139));
        assertEquals(State.READY, pair.state(L, 0, 140));
    }

    @Test
    void aBrokenHandDoesNothingUntilItsClockEnds() {
        HandPair pair = HandPair.WHOLE.shatter(R, 100, 400);
        assertEquals(State.BROKEN, pair.state(R, 0, 499));
        assertEquals(L, pair.free(0, 499));
        assertEquals(B, pair.free(0, 500));
        assertFalse(pair.whole(499));
        assertTrue(pair.whole(500));
    }

    @Test
    void restingNeverMendsABrokenHand() {
        HandPair pair = HandPair.WHOLE.shatter(L, 100, 400).rest(L, 110, 40);
        assertEquals(State.BROKEN, pair.state(L, 0, 499));
        assertEquals(State.READY, pair.state(L, 0, 500));
        HandPair later = HandPair.WHOLE.rest(L, 100, 80).shatter(L, 120, 400);
        assertEquals(State.BROKEN, later.state(L, 0, 519));
        // a clock long over leaves nothing behind
        assertEquals(State.RESTING, HandPair.WHOLE.shatter(L, 0, 10).rest(L, 50, 40).state(L, 0, 60));
    }

    @Test
    void aGrabTakesTheRightHandFirstAndBothFromTierFour() {
        assertEquals(R, HandPair.grab(B, 0));
        assertEquals(R, HandPair.grab(B, 2));
        assertEquals(B, HandPair.grab(B, 3));
        assertEquals(L, HandPair.grab(L, 4));
        assertEquals(R, HandPair.grab(R, 4));
        assertEquals(0, HandPair.grab(0, 4));
    }

    @Test
    void theNearHandAnswersAndTheOtherCoversForIt() {
        assertEquals(R, HandPair.answering(B, 1, true));
        assertEquals(L, HandPair.answering(B, 1, false));
        assertEquals(L, HandPair.answering(L, 1, true));
        assertEquals(0, HandPair.answering(0, 1, true));
        assertEquals(B, HandPair.answering(B, 2, true));
        assertEquals(0, HandPair.answering(R, 2, true));
        assertEquals(0, HandPair.answering(B, 0, true));
    }

    @Test
    void oneHandCarriesHalf() {
        assertEquals(12, HandPair.carried(24, true));
        assertEquals(24, HandPair.carried(24, false));
        assertEquals(1, HandPair.carried(1, true));
    }
}
