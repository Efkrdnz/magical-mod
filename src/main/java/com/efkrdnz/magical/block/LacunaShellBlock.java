package com.efkrdnz.magical.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The shell of the Lacuna's globe: invisible, unbreakable and solid, so nothing walks, flows or is
 * thrown out of the room while the globe stands. The wall the eye sees is drawn by the globe; this
 * is only what holds. Light passes through it.
 */
public final class LacunaShellBlock extends Block {
    public LacunaShellBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }
}
