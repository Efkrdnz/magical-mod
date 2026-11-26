package com.efkrdnz.magical.block;

import com.efkrdnz.magical.registry.MagicalBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Carries nothing: it exists so the Nebula Veil can be drawn by a block entity renderer. */
public final class NebulaVeilBlockEntity extends BlockEntity {
    public NebulaVeilBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.NEBULA_VEIL.get(), pos, state);
    }
}
