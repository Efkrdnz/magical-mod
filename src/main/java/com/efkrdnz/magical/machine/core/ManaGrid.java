package com.efkrdnz.magical.machine.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A mana network: every node reachable from one block through conduits and through nodes that touch,
 * face to face. Walked breadth first, so what it finds comes nearest first, and through no more than
 * {@link #MOST} conduits and nodes (the air and stone looked at beside them are not counted). Positions are packed the way Minecraft packs a block position, so a level can
 * answer for them without this knowing what a level is.
 */
public final class ManaGrid {
    /** No network is walked through more than this many conduits and nodes. */
    public static final int MOST = 256;

    private static final int X_BITS = 26;
    private static final int Z_BITS = 26;
    private static final int Y_BITS = 12;
    private static final int X_OFFSET = Y_BITS + Z_BITS;
    private static final int Z_OFFSET = Y_BITS;
    private static final long X_MASK = (1L << X_BITS) - 1L;
    private static final long Z_MASK = (1L << Z_BITS) - 1L;
    private static final long Y_MASK = (1L << Y_BITS) - 1L;
    private static final int[][] SIDES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    /** What is at a block, as a network sees it. */
    public interface GridWorld {
        /** A conduit: carries mana and is not a node. */
        boolean carries(long pos);

        /** A node: a cell, a generator or a machine. It carries too. */
        boolean isNode(long pos);
    }

    private ManaGrid() {
    }

    /** Every node on the network this block is on, nearest first, not counting the block itself. */
    public static List<Long> nodes(GridWorld world, long from) {
        List<Long> found = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> next = new ArrayDeque<>();
        int walked = 0;
        seen.add(from);
        next.add(from);
        while (!next.isEmpty()) {
            long at = next.poll();
            for (int[] side : SIDES) {
                long beside = offset(at, side[0], side[1], side[2]);
                if (walked >= MOST || !seen.add(beside)) {
                    continue;
                }
                boolean node = world.isNode(beside);
                if (node || world.carries(beside)) {
                    walked++;
                    next.add(beside);
                    if (node) {
                        found.add(beside);
                    }
                }
            }
        }
        return found;
    }

    public static long pack(int x, int y, int z) {
        return (x & X_MASK) << X_OFFSET | (y & Y_MASK) | (z & Z_MASK) << Z_OFFSET;
    }

    public static int x(long packed) {
        return (int) (packed << 64 - X_OFFSET - X_BITS >> 64 - X_BITS);
    }

    public static int y(long packed) {
        return (int) (packed << 64 - Y_BITS >> 64 - Y_BITS);
    }

    public static int z(long packed) {
        return (int) (packed << 64 - Z_OFFSET - Z_BITS >> 64 - Z_BITS);
    }

    public static long offset(long packed, int dx, int dy, int dz) {
        return pack(x(packed) + dx, y(packed) + dy, z(packed) + dz);
    }
}
