package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Held tight while use is down, which is its button, and thrown when it is let go. */
public final class InscribedShellItem extends Item {
    private static final int FOR_EVER = 72000;
    private static final double SPEED = 1.05D;
    private static final double LIFT = 0.12D;

    public InscribedShellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return FOR_EVER;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!(user instanceof ServerPlayer player)) {
            return true;
        }
        ServerLevel server = player.serverLevel();
        long loose = server.getEntities(MagicalEntities.THROWN_SHELL.get(), shell -> shell.isOwnedBy(player)).size();
        if (loose >= LooseSite.MOST) {
            player.displayClientMessage(Component.translatable("message.magical.inscription.too_many_shells", LooseSite.MOST), true);
            return false;
        }
        Place place = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? Place.MAIN : Place.OFF;
        Working working = InscriptionRuntimes.release(player, place);
        Vec3 look = player.getLookAngle();
        Vec3 from = player.getEyePosition().add(look.scale(0.4D)).add(0.0D, -0.25D, 0.0D);
        Vec3 speed = look.scale(SPEED).add(0.0D, LIFT, 0.0D).add(player.getKnownMovement().multiply(1.0D, 0.0D, 1.0D).scale(0.5D));
        server.addFreshEntity(ThrownShellEntity.thrown(player, stack.copyWithCount(1), working, from, speed));
        server.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.7F);
        stack.shrink(1);
        return true;
    }
}
