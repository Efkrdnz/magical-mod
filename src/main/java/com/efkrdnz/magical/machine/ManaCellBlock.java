package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.efkrdnz.magical.tower.site.TowerGuard;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/** Holds mana for the network it is on. A use reads it; sneaking, a use pours some of your own into it. */
public final class ManaCellBlock extends BaseEntityBlock implements ManaLink {
    public static final MapCodec<ManaCellBlock> CODEC = simpleCodec(ManaCellBlock::new);
    /** What one sneaking use pours in. */
    public static final int POUR = 50;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public ManaCellBlock(Properties properties) {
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
        return new ManaCellBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, MagicalBlockEntities.MANA_CELL.get(), (world, pos, at, cell) -> cell.serverTick());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ManaCellBlockEntity cell ? cell.store().comparator() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ManaCellBlockEntity cell)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            pour(server, cell);
        } else {
            server.displayClientMessage(Component.translatable("message.magical.machine.cell", cell.store().held(), cell.store().capacity()), true);
        }
        return InteractionResult.SUCCESS;
    }

    /** A cell set down already holding mana: its comparator read it as empty when the block went in. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer,
            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        level.updateNeighbourForOutputSignal(pos, this);
    }

    private static void pour(ServerPlayer player, ManaCellBlockEntity cell) {
        int amount = Math.min(POUR, cell.store().room());
        if (amount <= 0) {
            player.displayClientMessage(Component.translatable("message.magical.machine.cell_full"), true);
            return;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        // Only what is in the pool: no barrier, blood, credit or hoard is turned into mana to be stored.
        if (!TowerGuard.allowsMagic(player) || !player.isCreative() && !state.spendMana(amount)) {
            player.displayClientMessage(Component.translatable("message.magical.machine.no_mana"), true);
            return;
        }
        cell.give(amount);
        state.sync(player);
        player.level().playSound(null, cell.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.3F);
        player.displayClientMessage(Component.translatable("message.magical.machine.cell", cell.store().held(), cell.store().capacity()), true);
    }
}
