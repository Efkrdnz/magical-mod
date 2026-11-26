package com.efkrdnz.magical.machine.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class ManaGridTest {
    /** A world of conduits and nodes, written down by hand. */
    private static final class Bench implements ManaGrid.GridWorld {
        final Set<Long> conduits = new HashSet<>();
        final Set<Long> nodes = new HashSet<>();

        Bench conduit(int x, int y, int z) {
            conduits.add(ManaGrid.pack(x, y, z));
            return this;
        }

        Bench node(int x, int y, int z) {
            nodes.add(ManaGrid.pack(x, y, z));
            return this;
        }

        @Override
        public boolean carries(long pos) {
            return conduits.contains(pos);
        }

        @Override
        public boolean isNode(long pos) {
            return nodes.contains(pos);
        }
    }

    @Test
    void aPositionPacksTheWayMinecraftPacksIt() {
        int[][] points = {{0, 0, 0}, {1, -64, 2}, {-30_000_000, 319, 29_999_999}, {12345, -1, -54321}};
        for (int[] p : points) {
            long packed = ManaGrid.pack(p[0], p[1], p[2]);
            assertEquals(BlockPos.asLong(p[0], p[1], p[2]), packed);
            assertEquals(p[0], ManaGrid.x(packed));
            assertEquals(p[1], ManaGrid.y(packed));
            assertEquals(p[2], ManaGrid.z(packed));
        }
        assertEquals(ManaGrid.pack(3, -2, 9), ManaGrid.offset(ManaGrid.pack(1, 0, 10), 2, -2, -1));
    }

    @Test
    void itWalksConduitsToTheNodesOnThem() {
        Bench bench = new Bench().conduit(1, 0, 0).conduit(2, 0, 0).conduit(2, 1, 0).node(3, 0, 0).node(2, 2, 0).node(9, 0, 0);
        List<Long> found = ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0));
        assertEquals(Set.of(ManaGrid.pack(3, 0, 0), ManaGrid.pack(2, 2, 0)), Set.copyOf(found));
    }

    @Test
    void theNearestComesFirst() {
        Bench bench = new Bench().conduit(1, 0, 0).conduit(2, 0, 0).conduit(3, 0, 0).node(4, 0, 0).node(1, 1, 0);
        List<Long> found = ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0));
        assertEquals(List.of(ManaGrid.pack(1, 1, 0), ManaGrid.pack(4, 0, 0)), found);
    }

    @Test
    void nodesThatTouchShareANetworkWithNoConduit() {
        Bench bench = new Bench().node(1, 0, 0).node(1, 0, 1);
        assertEquals(List.of(ManaGrid.pack(1, 0, 0), ManaGrid.pack(1, 0, 1)), ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0)));
    }

    @Test
    void theBlockItselfIsNotCounted() {
        Bench bench = new Bench().node(0, 0, 0).node(1, 0, 0);
        assertEquals(List.of(ManaGrid.pack(1, 0, 0)), ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0)));
    }

    @Test
    void theCapCountsConduitsNotTheAirBesideThem() {
        Bench bench = new Bench();
        int length = ManaGrid.MOST - 10;
        for (int x = 1; x < length; x++) {
            bench.conduit(x, 0, 0);
        }
        bench.node(length, 0, 0);
        assertEquals(List.of(ManaGrid.pack(length, 0, 0)), ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0)));
    }

    @Test
    void aLongLineStopsAtTheCap() {
        Bench bench = new Bench();
        for (int x = 1; x < 1000; x++) {
            bench.conduit(x, 0, 0);
        }
        bench.node(999, 0, 0);
        assertTrue(ManaGrid.nodes(bench, ManaGrid.pack(0, 0, 0)).isEmpty(), "a node past the cap is never reached");
    }
}
