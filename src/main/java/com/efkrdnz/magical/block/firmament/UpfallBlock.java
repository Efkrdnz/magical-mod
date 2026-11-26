package com.efkrdnz.magical.block.firmament;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * An upfall: a river of the Torn Firmament that reached its island's brink and poured upward. It
 * carries whatever enters it up, like a bubble column with no water round it; sneaking sinks
 * instead. The glide given at its top is {@code FirmamentEvents}' work, on the server.
 */
public class UpfallBlock extends Block {
    public static final MapCodec<UpfallBlock> CODEC = simpleCodec(UpfallBlock::new);
    private static final double RISE = 0.55;
    private static final double SINK = -0.15;
    private static final double PULL = 0.12;

    public UpfallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends UpfallBlock> codec() {
        return CODEC;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        double vy = entity.isShiftKeyDown() ? Math.max(SINK, motion.y - PULL) : Math.min(RISE, motion.y + PULL);
        entity.setDeltaMovement(motion.x * 0.9, vy, motion.z * 0.9);
        entity.resetFallDistance();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean top = !level.getBlockState(pos.above()).is(this);
        if (top) {
            for (int i = 0; i < 3; i++) {
                level.addParticle(ParticleTypes.SPLASH, pos.getX() + random.nextDouble(), pos.getY() + 1.0,
                        pos.getZ() + random.nextDouble(), 0.0, 0.3, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextDouble(), pos.getY() + 1.2,
                        pos.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 0.1, 0.05, (random.nextDouble() - 0.5) * 0.1);
            }
        } else if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.4, 0.0);
        }
    }
}
