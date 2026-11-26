package com.efkrdnz.magical.block.firmament;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sea of light under the Torn Firmament. It is not water and holds nothing up: whatever falls
 * into it is thrown back to the land or taken ({@code FirmamentEvents}). Motes rise off it.
 */
public class RiftLightBlock extends Block {
    public static final MapCodec<RiftLightBlock> CODEC = simpleCodec(RiftLightBlock::new);

    public RiftLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends RiftLightBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0 && !level.getBlockState(pos.above()).is(this)) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + 1.0,
                    pos.getZ() + random.nextDouble(), 0.0, 0.04 + random.nextDouble() * 0.05, 0.0);
        }
    }
}
