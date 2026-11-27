package com.efkrdnz.magical.entity.beast;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/**
 * Keeps the chunks round a beast test ticking while its leaps and rings run past the template's own
 * chunk (two chunks round it entity-ticking). A portal ticket, not a forced chunk: it lapses by itself after 300 ticks and stacks with any
 * other test's tickets, where un-forcing a chunk at the end of one test stopped it ticking under the
 * test beside it.
 */
final class BeastTestChunks {
    private BeastTestChunks() {
    }

    static void hold(ServerLevel level, BlockPos at) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(at), 4, at, true);
    }

    /**
     * Throws until every chunk within {@code reach} blocks of {@code at} ticks its entities: fresh
     * test ground is generated as it is asked for, so a move started on the first tick can throw
     * its plates or its fire into chunks that are not there yet. For {@code thenWaitUntil}.
     */
    static void ready(net.minecraft.gametest.framework.GameTestHelper helper, BlockPos at, int reach) {
        ServerLevel level = helper.getLevel();
        for (int dx = -reach; dx <= reach; dx += 8) {
            for (int dz = -reach; dz <= reach; dz += 8) {
                helper.assertTrue(level.isPositionEntityTicking(at.offset(dx, 0, dz)), "the ground round the test is still loading");
            }
        }
    }
}
