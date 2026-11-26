package com.efkrdnz.magical.block.firmament;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The lumen frond: a two-block luminous plant of the Firmament's meadows, on any firm top face. */
public class LumenFrondBlock extends DoublePlantBlock {
    public static final MapCodec<LumenFrondBlock> CODEC = simpleCodec(LumenFrondBlock::new);

    public LumenFrondBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends LumenFrondBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isFaceSturdy(level, pos, Direction.UP);
    }
}
