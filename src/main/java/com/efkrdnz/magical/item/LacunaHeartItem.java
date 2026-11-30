package com.efkrdnz.magical.item;

import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Lacuna's heart: taken in, it widens its taker's mana pool for good. */
public final class LacunaHeartItem extends Item {
    /** What one heart adds to the most mana its taker can hold. */
    public static final int MANA = 25;

    public LacunaHeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            PlayerMagicState state = server.getData(MagicalAttachments.MAGIC_STATE);
            state.addMaxManaBonus(MANA);
            state.sync(server);
            server.displayClientMessage(Component.translatable("message.magical.lacuna.heart", MANA), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.6F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
