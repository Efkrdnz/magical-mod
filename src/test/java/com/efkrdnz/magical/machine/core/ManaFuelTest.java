package com.efkrdnz.magical.machine.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ManaFuelTest {
    @Test
    void lapisBurnsAndDirtDoesNot() {
        assertEquals(40, ManaFuel.of("minecraft:lapis_lazuli"));
        assertTrue(ManaFuel.burns("minecraft:redstone"));
        assertFalse(ManaFuel.burns("minecraft:dirt"));
        assertFalse(ManaFuel.burns(null));
    }

    @Test
    void theFuelsAreListedCheapestFirst() {
        List<Integer> worth = new ArrayList<>(ManaFuel.all().values());
        for (int i = 1; i < worth.size(); i++) {
            assertTrue(worth.get(i - 1) < worth.get(i), "fuel " + i + " is dearer than the one before it");
        }
    }

    @Test
    void aNetherStarFillsOneCell() {
        assertEquals(4000, ManaFuel.of("minecraft:nether_star"));
    }
}
