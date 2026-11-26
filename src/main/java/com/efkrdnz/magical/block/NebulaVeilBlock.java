package com.efkrdnz.magical.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A solid full cube whose every open face is a window onto a deep blue nebula. The chunk mesh
 * draws nothing for it; {@code NebulaVeilRenderer} draws each face on the veil shader, which
 * looks through the face into layers of cloud and stars at real depths behind it.
 */
public final class NebulaVeilBlock extends Block implements EntityBlock {
    public NebulaVeilBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NebulaVeilBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
