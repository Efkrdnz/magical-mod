package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Inscription Table, after Arcane Engineering by Gorilla of Destiny: a desk with a plate held in a vice
 * on its top. Anybody who stands at it can use it; it opens the same table the blacksmith's door does.
 */
public final class InscriptionTableBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<InscriptionTableBlock> CODEC = simpleCodec(InscriptionTableBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15), box(3, 3, 3, 13, 11, 13), box(0, 11, 0, 16, 15, 16));
    /** How far from it a player may be and still be working at it. */
    public static final double REACH = 8.0D;

    public InscriptionTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            InscriptionService.openAt(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Now and then a grain of the etching dust lifts off the top and catches the light. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(new TintedParticleOptions(MagicalParticles.MOTE.get(), 0xBFD8FF, 0.45F),
                    pos.getX() + 0.2D + random.nextDouble() * 0.6D, pos.getY() + 0.97D, pos.getZ() + 0.2D + random.nextDouble() * 0.6D,
                    0.0D, 0.012D + random.nextDouble() * 0.01D, 0.0D);
        }
    }
}
