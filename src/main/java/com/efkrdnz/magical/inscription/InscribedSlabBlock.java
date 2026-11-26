package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Run;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thin plate on any face. What is cut into it runs while whoever placed it is there. */
public final class InscribedSlabBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<InscribedSlabBlock> CODEC = simpleCodec(InscribedSlabBlock::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** How far it stands off its face, in sixteenths. */
    public static final int THICK = 2;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.UP, box(1, 0, 1, 15, THICK, 15), Direction.DOWN, box(1, 16 - THICK, 1, 15, 16, 15),
            Direction.SOUTH, box(1, 1, 0, 15, 15, THICK), Direction.NORTH, box(1, 1, 16 - THICK, 15, 15, 16),
            Direction.EAST, box(0, 1, 1, THICK, 15, 15), Direction.WEST, box(16 - THICK, 1, 1, 16, 15, 15)));

    public InscribedSlabBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean wet = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(WATERLOGGED, wet);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
            BlockPos beside, BlockState other, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, side, beside, other, random);
    }

    // ---------------------------------------------------------------- what is cut into it

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InscribedSlabBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, MagicalBlockEntities.INSCRIBED_SLAB.get(), (world, pos, at, slab) -> slab.serverTick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof InscribedSlabBlockEntity slab) {
            slab.place(stack.copyWithCount(1), placer);
        }
    }

    /** Worked with an empty hand: its button, or sneaking its switch. A slab without one is left to whatever else is done. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof InscribedSlabBlockEntity slab) || Inscription.of(slab.stack()) == null) {
            return InteractionResult.PASS;
        }
        Trigger wanted = player.isSecondaryUseActive() ? Trigger.SWITCH : Trigger.BUTTON;
        Circuit circuit = Inscription.of(slab.stack()).circuit();
        if ((Run.contacts(circuit) & wanted.bit()) == 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            slab.work(wanted);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof InscribedSlabBlockEntity slab && !slab.stack().isEmpty()
                ? List.of(slab.stack().copy()) : List.of(new ItemStack(this));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean withData) {
        return level.getBlockEntity(pos) instanceof InscribedSlabBlockEntity slab && withData && !slab.stack().isEmpty() ? slab.stack().copy()
                : super.getCloneItemStack(level, pos, state, withData);
    }
}
