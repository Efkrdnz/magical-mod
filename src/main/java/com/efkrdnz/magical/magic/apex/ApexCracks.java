package com.efkrdnz.magical.magic.apex;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Vanilla crack overlays for the current erosion frontier. */
public final class ApexCracks {
    public static final int PER_CAST_PER_TICK = 48;
    private static final int BREAKER_BASE = Integer.MIN_VALUE / 2;

    private final Map<BlockPos, Integer> shown = new HashMap<>();
    private long tick = Long.MIN_VALUE;
    private int sent;

    public void show(ServerLevel level, BlockPos pos, int stage) {
        long now = level.getGameTime();
        if (tick != now) {
            tick = now;
            sent = 0;
        }
        int safe = Math.max(-1, Math.min(9, stage));
        if (sent >= PER_CAST_PER_TICK || shown.getOrDefault(pos, -2) == safe) {
            return;
        }
        sent++;
        level.destroyBlockProgress(breaker(pos), pos, safe);
        if (safe < 0) shown.remove(pos); else shown.put(pos.immutable(), safe);
    }

    public void clear(ServerLevel level) {
        for (BlockPos pos : shown.keySet()) {
            level.destroyBlockProgress(breaker(pos), pos, -1);
        }
        shown.clear();
    }

    private static int breaker(BlockPos pos) {
        return BREAKER_BASE + Math.floorMod(Long.hashCode(pos.asLong()), 100_000_000);
    }
}
