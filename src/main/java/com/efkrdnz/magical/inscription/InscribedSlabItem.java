package com.efkrdnz.magical.inscription;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Only so many of one owner's stand in one level at once. */
public final class InscribedSlabItem extends BlockItem {
    public InscribedSlabItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean canPlace(BlockPlaceContext context, BlockState state) {
        if (context.getPlayer() instanceof ServerPlayer player
                && InscribedSlabBlockEntity.placedBy(player.serverLevel(), player.getUUID()) >= LooseSite.MOST) {
            player.displayClientMessage(Component.translatable("message.magical.inscription.too_many_slabs", LooseSite.MOST), true);
            return false;
        }
        return super.canPlace(context, state);
    }
}
