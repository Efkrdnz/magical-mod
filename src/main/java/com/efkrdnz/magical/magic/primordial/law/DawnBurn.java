package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.magic.apex.ApexSurface;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One step of the heat ramp a lit block takes under Dawn, or null where the ramp ends. Each planned
 * stage of a column takes one step, so a lawn goes grass, dirt, coarse dirt, magma and cools to basalt
 * while the sun stands over it; stone goes to blackstone and then to magma; sand fuses to glass; the
 * soft things - plants, snow, leaves, wood, wool - burn away, uncovering what was under them for the
 * next stage. Water steams off a layer at a time.
 */
public final class DawnBurn {
    private DawnBurn() {}

    public static BlockState next(BlockGetter level, BlockPos pos, BlockState standing) {
        if (standing.isAir() || standing.is(Blocks.BASALT) || standing.is(Blocks.GLASS) || standing.is(Blocks.TERRACOTTA)) {
            return null;
        }
        if (standing.is(Blocks.MAGMA_BLOCK)) {
            return Blocks.BASALT.defaultBlockState();
        }
        if (standing.is(Blocks.COARSE_DIRT) || standing.is(Blocks.BLACKSTONE)) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        return switch (ApexSurface.classify(standing)) {
            case GRASS -> Blocks.DIRT.defaultBlockState();
            case DIRT -> Blocks.COARSE_DIRT.defaultBlockState();
            case STONE -> Blocks.BLACKSTONE.defaultBlockState();
            case SAND -> Blocks.GLASS.defaultBlockState();
            case CLAY -> Blocks.TERRACOTTA.defaultBlockState();
            case ICE, PACKED_ICE -> Blocks.WATER.defaultBlockState();
            case SNOW, LEAVES, PLANT, WATER, STRIPPED_LOG -> Blocks.AIR.defaultBlockState();
            case LOG -> {
                BlockState stripped = AxeItem.getAxeStrippingState(standing);
                yield stripped != null ? stripped : Blocks.AIR.defaultBlockState();
            }
            case LAVA -> null;
            case OTHER -> standing.isFlammable(level, pos, Direction.UP) ? Blocks.AIR.defaultBlockState() : null;
        };
    }
}
