package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Elder owl's slick ground: the block a chilled body stands on, borrowed as packed ice (the
 * slipperiness of ice, and it never melts into water the give-back could not take home) through
 * {@link ConjuredTerrainService}, and given back after its time. A block a player has built over is
 * theirs; a crash leaves the edit in the ledger, which gives it back on the next load. Never the
 * tower, never a block entity, a fluid or what cannot be broken, and only a full top face under air.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class RimeGround {
    private record Kept(ConjuredTerrainService.Edit edit, long dueAt) {
    }

    private static final Map<ResourceKey<Level>, List<Kept>> KEPT = new HashMap<>();

    private RimeGround() {
    }

    /** Turns the ground at {@code pos} to ice for {@code ticks}; false if it could not. */
    public static boolean freeze(ServerLevel level, BlockPos pos, int ticks) {
        BlockState state = level.getBlockState(pos);
        if (!mayFreeze(level, pos, state)) {
            return false;
        }
        ConjuredTerrainService.Edit edit = ConjuredTerrainService.begin(level);
        if (!ConjuredTerrainService.replace(level, edit, pos, Blocks.PACKED_ICE.defaultBlockState())) {
            ConjuredTerrainService.restore(level, edit);
            return false;
        }
        KEPT.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(new Kept(edit, level.getGameTime() + ticks));
        return true;
    }

    static boolean mayFreeze(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.is(Blocks.PACKED_ICE) || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || state.getDestroySpeed(level, pos) < 0 || !state.isCollisionShapeFullBlock(level, pos)
                || ConjuredTerrainService.isHeld(level, pos)) {
            return false;
        }
        BlockState above = level.getBlockState(pos.above());
        return above.getCollisionShape(level, pos.above()).isEmpty() && above.getFluidState().isEmpty();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (KEPT.isEmpty()) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            List<Kept> kept = KEPT.get(level.dimension());
            if (kept == null || kept.isEmpty()) {
                continue;
            }
            long now = level.getGameTime();
            for (Iterator<Kept> it = kept.iterator(); it.hasNext(); ) {
                Kept entry = it.next();
                if (ConjuredTerrainService.lookup(level, entry.edit().id()) != entry.edit()) {
                    it.remove();
                } else if (now >= entry.dueAt()) {
                    give(level, entry);
                    it.remove();
                }
            }
        }
    }

    /** Every rimed block in this level given back now: for tests. */
    public static int thawAll(ServerLevel level) {
        List<Kept> kept = KEPT.remove(level.dimension());
        if (kept == null) {
            return 0;
        }
        kept.forEach(entry -> give(level, entry));
        return kept.size();
    }

    private static void give(ServerLevel level, Kept entry) {
        ConjuredTerrainService.restoreUnlessBuiltOver(level, entry.edit(), s -> s.is(Blocks.PACKED_ICE) || s.isAir());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            thawAll(level);
        }
        KEPT.clear();
    }
}
