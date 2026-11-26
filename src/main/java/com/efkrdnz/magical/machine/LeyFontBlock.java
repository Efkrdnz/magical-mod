package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.machine.core.LeyFont;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Draws a trickle of mana out of the ground for the network it is on: more under an open night sky. */
public final class LeyFontBlock extends BaseEntityBlock implements ManaLink {
    public static final MapCodec<LeyFontBlock> CODEC = simpleCodec(LeyFontBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 10, 15);
    private static final int TICKS_A_SECOND = 20;

    public LeyFontBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LeyFontBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, MagicalBlockEntities.LEY_FONT.get(), (world, pos, at, font) -> font.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof LeyFontBlockEntity font)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            String key = font.crowded() ? "message.magical.machine.font_crowded" : "message.magical.machine.font";
            int perSecond = font.drawnEachPulse() * TICKS_A_SECOND / LeyFont.PULSE_TICKS;
            player.displayClientMessage(Component.translatable(key, perSecond, ManaNetwork.held(level, pos)), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) {
            return;
        }
        double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.5D;
        double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.5D;
        level.addParticle(ParticleTypes.END_ROD, x, pos.getY() + 0.7D, z, 0.0D, 0.03D + random.nextDouble() * 0.03D, 0.0D);
    }
}
