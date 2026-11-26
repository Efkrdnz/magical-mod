package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Run;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.machine.ManaLink;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block that runs an engraved Machine Core. A use with a core puts it in, a use with an empty hand is
 * its button (or a reading when it has none), and sneaking with an empty hand takes the core out.
 */
public final class MachineBlock extends BaseEntityBlock implements ManaLink {
    public static final MapCodec<MachineBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            MachineKind.CODEC.fieldOf("kind").forGetter(MachineBlock::kind), propertiesCodec()).apply(instance, MachineBlock::new));
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** A relay's front is putting out a signal. A turret never sets it. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape TURRET = box(2, 0, 2, 14, 15, 14);
    private static final VoxelShape RELAY = box(0, 0, 0, 16, 4, 16);

    private final MachineKind kind;

    public MachineBlock(MachineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    public MachineKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == MachineKind.TURRET ? TURRET : RELAY;
    }

    /** Facing away from whoever set it down, as a comparator does. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // ---------------------------------------------------------------- what runs in it

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, MagicalBlockEntities.MACHINE.get(), level.isClientSide()
                ? (world, pos, at, machine) -> machine.clientTick()
                : (world, pos, at, machine) -> machine.serverTick());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (Plates.of(stack) != PlateKind.CORE || !(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
        }
        if (!Inscription.has(stack)) {
            server.displayClientMessage(Component.translatable("message.magical.machine.blank_core"), true);
            return InteractionResult.SUCCESS;
        }
        if (!machine.mayTake(server)) {
            server.displayClientMessage(Component.translatable("message.magical.machine.too_many", MachineBlockEntity.MOST), true);
            return InteractionResult.SUCCESS;
        }
        ItemStack old = machine.insert(stack.copyWithCount(1), server);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        give(server, old);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
        }
        Inscription inscription = Inscription.of(machine.core());
        if (player.isSecondaryUseActive()) {
            give(server, machine.eject());
        } else if (inscription != null && (Run.contacts(inscription.circuit()) & Trigger.BUTTON.bit()) != 0) {
            machine.press();
        } else {
            server.displayClientMessage(machine.reading(), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), machine.eject());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    // ---------------------------------------------------------------- a relay's signal

    @Override
    protected boolean isSignalSource(BlockState state) {
        return kind == MachineKind.RELAY;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        boolean front = direction == state.getValue(FACING).getOpposite();
        return kind == MachineKind.RELAY && front && state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }
}
