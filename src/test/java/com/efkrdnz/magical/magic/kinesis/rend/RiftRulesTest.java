package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RiftRulesTest {

    @Test
    void onlyThoseOfOnePlaneTouch() {
        assertTrue(RiftRules.touch(null, null), "the world touches itself");
        assertTrue(RiftRules.touch("a", "a"), "a rift touches itself");
        assertFalse(RiftRules.touch(null, "a"), "the world does not reach into a rift");
        assertFalse(RiftRules.touch("a", null), "nor a rift out into the world");
        assertFalse(RiftRules.touch("a", "b"), "nor one rift into another");
    }

    @Test
    void theWorldIsSeenFromARiftAndARiftIsNotSeenFromTheWorld() {
        assertTrue(RiftRules.seen(null, null));
        assertTrue(RiftRules.seen("a", null), "from a rift the whole world is seen");
        assertTrue(RiftRules.seen("a", "a"), "and what is in the same rift");
        assertFalse(RiftRules.seen(null, "a"), "from the world a rift is not seen");
        assertFalse(RiftRules.seen("b", "a"), "nor from another rift");
    }

    @Test
    void aPlayerIsHeldLessThanACreatureAndEveryPriceIsAtLeastOne() {
        assertTrue(RiftRules.pulledFor(true) < RiftRules.pulledFor(false));
        assertEquals(1, RiftRules.price(2, 0.1F));
        assertEquals(30, RiftRules.price(RiftRules.ENTER, 1.0F));
    }
}
