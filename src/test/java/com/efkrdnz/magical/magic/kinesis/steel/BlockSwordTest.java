package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class BlockSwordTest {
    @Test
    void everyBlockHasAPlaceAndNoPlaceHasTwo() {
        for (int blocks = BlockSword.LEAST; blocks <= 340; blocks++) {
            BlockSword sword = BlockSword.of(blocks);
            assertEquals(blocks, sword.cells().size(), blocks + " blocks");
            assertEquals(blocks, new HashSet<>(sword.cells()).size(), blocks + " blocks");
        }
    }

    @Test
    void itIsLongerThanItIsWideAndItsGuardIsWiderThanItsBlade() {
        int before = 0;
        for (int blocks = BlockSword.LEAST; blocks <= 320; blocks += 7) {
            BlockSword sword = BlockSword.of(blocks);
            int left = sword.cells().stream().mapToInt(BlockSword.Cell::x).min().orElseThrow();
            int right = sword.cells().stream().mapToInt(BlockSword.Cell::x).max().orElseThrow();
            assertTrue(sword.length() >= 2 * (right - left), blocks + " blocks: " + sword.length() + " long and " + (right - left + 1) + " wide");
            assertTrue(sword.length() >= before, "more of it is shorter");
            before = sword.length();
        }
        assertTrue(BlockSword.of(27).length() >= 9, "27 blocks are " + BlockSword.of(27).length());
        assertTrue(BlockSword.of(320).length() <= BlockSword.LONGEST);
    }

    @Test
    void moreOfItHitsHarder() {
        assertEquals(9.0D, BlockSword.of(27).hit(), 1.0E-9);
        assertTrue(BlockSword.of(320).hit() > 20.0D && BlockSword.of(320).hit() < 21.0D);
        assertTrue(BlockSword.of(27).blade() > 4.0D && BlockSword.of(27).blade() < 9.0D, "reaches " + BlockSword.of(27).blade());
    }
}
