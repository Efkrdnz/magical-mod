package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

/** No drops, explosion dupes or piston movement for permanent matter laid by a catastrophe. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class ApexMatterGuard {
    private ApexMatterGuard() {}

    private static boolean matter(ServerLevel level, BlockPos pos) {
        return ApexMatter.get(level).contains(pos);
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (event.getLevel() instanceof ServerLevel level && matter(level, event.getPos())) {
            event.setCanceled(true);
            ApexMatter.get(level).remove(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getAffectedBlocks().removeIf(pos -> matter(level, pos));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.isCanceled()) {
            return;
        }
        List<BlockSnapshot> placed = event instanceof BlockEvent.EntityMultiPlaceEvent multi
                ? multi.getReplacedBlockSnapshots() : List.of(event.getBlockSnapshot());
        for (BlockSnapshot snapshot : placed) {
            ApexMatter.get(level).remove(snapshot.getPos());
        }
    }

    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (event.getPistonMoveType() == PistonEvent.PistonMoveType.RETRACT
                && !event.getState().is(Blocks.STICKY_PISTON)) {
            return;
        }
        if (event.getPistonMoveType() == PistonEvent.PistonMoveType.EXTEND
                && matter(level, event.getFaceOffsetPos())) {
            event.setCanceled(true);
            return;
        }
        PistonStructureResolver structure = event.getStructureHelper();
        if (structure == null) {
            return;
        }
        structure.resolve();
        Direction push = structure.getPushDirection();
        for (BlockPos pos : structure.getToPush()) {
            if (matter(level, pos) || matter(level, pos.relative(push))) {
                event.setCanceled(true);
                return;
            }
        }
        for (BlockPos pos : structure.getToDestroy()) {
            if (matter(level, pos)) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
