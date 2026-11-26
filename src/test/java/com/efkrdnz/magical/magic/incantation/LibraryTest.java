package com.efkrdnz.magical.magic.incantation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The Library is what the wielder owns: a count per verse, and every verse ever owned. A copy taken
 * out lowers the count and never the record of having found it.
 */
class LibraryTest {

    private static final ResourceLocation NEEDLE = VerseIds.of("needle");
    private static final ResourceLocation WEIGHT = VerseIds.of("weight");

    @Test
    void addingCountsAndMarksFound() {
        Library library = new Library();
        assertFalse(library.found(NEEDLE));
        library.add(NEEDLE, 3);
        library.add(NEEDLE, 2);
        assertEquals(5, library.owned(NEEDLE));
        assertTrue(library.found(NEEDLE));
        assertEquals(0, library.owned(WEIGHT));
    }

    @Test
    void addingNothingChangesNothing() {
        Library library = new Library();
        library.add(NEEDLE, 0);
        library.add(NEEDLE, -4);
        assertFalse(library.found(NEEDLE));
        assertEquals(0, library.owned(NEEDLE));
    }

    @Test
    void takingLowersTheCountAndKeepsFound() {
        Library library = new Library();
        library.add(NEEDLE, 2);
        assertTrue(library.take(NEEDLE, 2));
        assertEquals(0, library.owned(NEEDLE));
        assertTrue(library.found(NEEDLE), "a verse once found stays found");
    }

    @Test
    void takingPastTheCountIsRefusedWhole() {
        Library library = new Library();
        library.add(NEEDLE, 2);
        assertFalse(library.take(NEEDLE, 3));
        assertFalse(library.take(NEEDLE, 0));
        assertFalse(library.take(WEIGHT, 1));
        assertEquals(2, library.owned(NEEDLE));
    }

    @Test
    void roundTripsNbt() {
        Library library = new Library();
        library.add(NEEDLE, 4);
        library.add(WEIGHT, 1);
        library.take(WEIGHT, 1);
        Library loaded = new Library();
        loaded.load(library.save());
        assertEquals(4, loaded.owned(NEEDLE));
        assertEquals(0, loaded.owned(WEIGHT));
        assertTrue(loaded.found(WEIGHT));
    }

    @Test
    void copyFromReplacesEverything() {
        Library source = new Library();
        source.add(NEEDLE, 2);
        Library target = new Library();
        target.add(WEIGHT, 5);
        target.copyFrom(source);
        assertEquals(2, target.owned(NEEDLE));
        assertEquals(0, target.owned(WEIGHT));
        assertFalse(target.found(WEIGHT));
    }

    @Test
    void clearForgetsEverything() {
        Library library = new Library();
        library.add(NEEDLE, 2);
        library.clear();
        assertEquals(0, library.owned(NEEDLE));
        assertTrue(library.found().isEmpty());
    }
}
