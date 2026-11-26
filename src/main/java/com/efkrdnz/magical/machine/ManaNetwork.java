package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.machine.core.ManaGrid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The level's side of a mana network: which cells a block can reach, nearest first. What a block finds is
 * kept {@link #CACHE_TICKS} ticks, and forgotten at once when any conduit or node is put down or taken
 * away anywhere, which is rare enough that a counter is cheaper than knowing where.
 */
public final class ManaNetwork {
    public static final int CACHE_TICKS = 40;
    private static final int MOST_KEPT = 4096;

    private record Found(int epoch, long until, List<BlockPos> nodes) {
    }

    private static final Map<Level, Map<Long, Found>> FOUND = new WeakHashMap<>();
    private static int epoch;

    private ManaNetwork() {
    }

    /** A conduit or a node has come or gone. */
    public static void changed() {
        epoch++;
    }

    /** Every cell this block reaches, nearest first. */
    public static List<ManaCellBlockEntity> cells(Level level, BlockPos from) {
        List<ManaCellBlockEntity> cells = new ArrayList<>();
        for (BlockPos pos : nodes(level, from)) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ManaCellBlockEntity cell && !cell.isRemoved()) {
                cells.add(cell);
            }
        }
        return cells;
    }

    /** How much the cells this block reaches hold together. */
    public static int held(Level level, BlockPos from) {
        int held = 0;
        for (ManaCellBlockEntity cell : cells(level, from)) {
            held += cell.store().held();
        }
        return held;
    }

    /** @return how much of it the cells took, nearest first */
    public static int give(Level level, BlockPos from, int amount) {
        int left = amount;
        for (ManaCellBlockEntity cell : cells(level, from)) {
            if (left <= 0) {
                break;
            }
            left -= cell.give(left);
        }
        return amount - left;
    }

    /** @return how much of it the cells gave, nearest first */
    public static int take(Level level, BlockPos from, int amount) {
        int left = amount;
        for (ManaCellBlockEntity cell : cells(level, from)) {
            if (left <= 0) {
                break;
            }
            left -= cell.take(left);
        }
        return amount - left;
    }

    private static List<BlockPos> nodes(Level level, BlockPos from) {
        Map<Long, Found> known = FOUND.computeIfAbsent(level, any -> new HashMap<>());
        long key = from.asLong();
        long now = level.getGameTime();
        Found found = known.get(key);
        if (found == null || found.epoch != epoch || now >= found.until) {
            List<BlockPos> nodes = new ArrayList<>();
            for (long packed : ManaGrid.nodes(world(level), key)) {
                nodes.add(BlockPos.of(packed));
            }
            found = new Found(epoch, now + CACHE_TICKS, nodes);
            if (known.size() > MOST_KEPT) {
                known.clear();
            }
            known.put(key, found);
        }
        return found.nodes;
    }

    private static ManaGrid.GridWorld world(Level level) {
        return new ManaGrid.GridWorld() {
            @Override
            public boolean carries(long packed) {
                BlockPos pos = BlockPos.of(packed);
                return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof ManaConduitBlock;
            }

            @Override
            public boolean isNode(long packed) {
                BlockPos pos = BlockPos.of(packed);
                return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ManaNode;
            }
        };
    }
}
