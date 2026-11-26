package com.efkrdnz.magical.machine.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ManaStoreTest {
    @Test
    void nothingGoesInPastTheBrim() {
        ManaStore store = new ManaStore(100);
        assertEquals(60, store.give(60));
        assertEquals(40, store.give(60));
        assertEquals(100, store.held());
        assertEquals(0, store.room());
        assertEquals(0, store.give(5));
    }

    @Test
    void nothingComesOutBelowEmpty() {
        ManaStore store = new ManaStore(100);
        store.set(30);
        assertEquals(30, store.take(50));
        assertEquals(0, store.held());
        assertEquals(0, store.take(1));
        assertEquals(0, store.give(-5), "a negative gift gives nothing");
        assertEquals(0, store.take(-5), "a negative take takes nothing");
    }

    @Test
    void setIsHeldBetweenEmptyAndFull() {
        ManaStore store = new ManaStore(100);
        store.set(500);
        assertEquals(100, store.held());
        store.set(-5);
        assertEquals(0, store.held());
    }

    @Test
    void theComparatorReadsEmptySomeAndFull() {
        ManaStore store = new ManaStore(4000);
        assertEquals(0, store.comparator());
        store.set(1);
        assertEquals(1, store.comparator());
        store.set(2000);
        assertEquals(7, store.comparator());
        store.set(3999);
        assertEquals(13, store.comparator());
        store.set(4000);
        assertEquals(15, store.comparator());
        assertEquals(1.0F, store.fill(), 1.0E-6F);
    }
}
