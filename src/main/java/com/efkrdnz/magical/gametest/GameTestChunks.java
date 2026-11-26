package com.efkrdnz.magical.gametest;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Waits until a test's stage really ticks before its timeline starts.
 *
 * <p>The game test server ticks as fast as it can ({@code GameTestServer.waitUntilNextTick} only runs
 * the queued tasks), while chunks load and generate on worker threads in wall time. Forcing a chunk or
 * holding it with a ticket only asks for it, so a test that stands a husk, hangs a boulder or casts a
 * catastrophe in a chunk next to its structure could run forty ticks before that chunk came up to
 * entity ticking: the husk never moved ("ticked 0, chunk ticking false"), the well read no columns, the
 * giant gathered nothing, and a tie, which ends outside ticking chunks, let its boulder fall at once.
 * Whether it did depended on where the grid put the test and how fast the machine was that run.
 *
 * <p>{@link #awaitTicking} blocks the server thread and runs the chunk system's own tasks until every
 * chunk of the stage ticks entities, the way {@code getChunk} does while it waits, so the wait costs the
 * test none of its ticks. It never asks for a chunk itself: the caller holds them first.
 */
public final class GameTestChunks {
    /** How long a stage may take to come up, in wall time, before the test fails saying so. */
    private static final long WAIT_NANOS = TimeUnit.SECONDS.toNanos(30);

    private GameTestChunks() {
    }

    /** Returns once every chunk between the two corners (relative to the test) ticks entities, or fails the test. */
    public static void awaitTicking(GameTestHelper helper, BlockPos from, BlockPos to) {
        awaitTicking(helper.getLevel(), helper.absolutePos(from), helper.absolutePos(to));
    }

    /** {@link #awaitTicking(GameTestHelper, BlockPos, BlockPos)} between two corners in world coordinates. */
    public static void awaitTicking(ServerLevel level, BlockPos from, BlockPos to) {
        int minX = Math.min(from.getX(), to.getX()) >> 4;
        int maxX = Math.max(from.getX(), to.getX()) >> 4;
        int minZ = Math.min(from.getZ(), to.getZ()) >> 4;
        int maxZ = Math.max(from.getZ(), to.getZ()) >> 4;
        long deadline = System.nanoTime() + WAIT_NANOS;
        while (true) {
            ChunkPos waiting = firstNotTicking(level, minX, maxX, minZ, maxZ);
            if (waiting == null) {
                return;
            }
            if (System.nanoTime() > deadline) {
                throw new GameTestAssertException("the stage never came up: chunk " + waiting + " does not tick entities (is it held?)");
            }
            if (!level.getChunkSource().pollTask()) {
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
            }
        }
    }

    private static ChunkPos firstNotTicking(ServerLevel level, int minX, int maxX, int minZ, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                ChunkPos chunk = new ChunkPos(x, z);
                if (!level.isPositionEntityTicking(chunk.getWorldPosition())) {
                    return chunk;
                }
            }
        }
        return null;
    }
}
