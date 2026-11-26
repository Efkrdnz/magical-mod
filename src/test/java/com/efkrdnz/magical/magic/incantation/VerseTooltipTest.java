package com.efkrdnz.magical.magic.incantation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A verse's description is one long lang line; the item tooltip breaks it at words, never inside one. */
class VerseTooltipTest {

    @Test
    void breaksAtWordsWithinTheWidth() {
        List<String> lines = VerseTooltip.wrap("A thin fast bolt: 3 damage, forty ticks of flight.", 20);
        assertEquals(List.of("A thin fast bolt: 3", "damage, forty ticks", "of flight."), lines);
        for (String line : lines) {
            assertTrue(line.length() <= 20);
        }
    }

    @Test
    void aWordLongerThanTheWidthStandsAlone() {
        assertEquals(List.of("a", "extraordinarily", "b"), VerseTooltip.wrap("a extraordinarily b", 5));
    }

    @Test
    void blankTextIsNoLines() {
        assertTrue(VerseTooltip.wrap("   ", 20).isEmpty());
        assertTrue(VerseTooltip.wrap(null, 20).isEmpty());
    }
}
