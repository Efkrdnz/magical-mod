package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Budgeted return of BORROWED catastrophe terrain. The ledger itself survives a restart. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ApexScars {
    public static final int CELLS_PER_TICK = 32;
    private record Pending(ResourceKey<Level> level, UUID edit, long due, Predicate<BlockState> ours) {}
    private static final List<Pending> PENDING = new ArrayList<>();

    private ApexScars() {}

    public static void giveBackLater(ServerLevel level, ConjuredTerrainService.Edit edit, int ticks,
            Predicate<BlockState> ours) {
        if (edit != null && edit.size() > 0) {
            PENDING.add(new Pending(level.dimension(), edit.id(), level.getGameTime() + Math.max(0, ticks), ours));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            ServerLevel level = event.getServer().getLevel(pending.level());
            if (level == null) {
                it.remove();
                continue;
            }
            if (level.getGameTime() < pending.due()) {
                continue;
            }
            ConjuredTerrainService.Edit edit = ConjuredTerrainService.lookup(level, pending.edit());
            if (edit == null || edit.size() == 0) {
                it.remove();
                continue;
            }
            List<BlockPos> restoring = new ArrayList<>();
            List<LivingEntity> inside = new ArrayList<>();
            for (BlockPos pos : List.copyOf(edit.positions())) {
                if (restoring.size() >= CELLS_PER_TICK || !level.isLoaded(pos)) {
                    continue;
                }
                BlockState now = level.getBlockState(pos);
                if (!now.isAir() && !now.canBeReplaced() && !pending.ours().test(now)) {
                    ConjuredTerrainService.forget(level, edit, pos);
                    continue;
                }
                restoring.add(pos);
                for (LivingEntity body : Bodies.of(level, LivingEntity.class, new AABB(pos), LivingEntity::isAlive)) {
                    if (!inside.contains(body)) inside.add(body);
                }
            }
            ConjuredTerrainService.restorePositions(level, edit, restoring);
            for (LivingEntity body : inside) {
                PrimordialService.unbury(level, body, body.getY());
            }
            if (edit.size() == 0) {
                ConjuredTerrainService.restore(level, edit);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
    }
}
