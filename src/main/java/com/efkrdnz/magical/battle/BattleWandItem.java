package com.efkrdnz.magical.battle;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * An operator's wand for watching creatures fight: left click one (it takes no blow, and glows), right
 * click another, and the two are set on each other ({@link Feuds}) until one of them falls. Sneak and
 * use it on nothing to forget the first. Only for those who may use command blocks, like everything
 * else in the Operator Utilities tab.
 */
public final class BattleWandItem extends Item {
    public BattleWandItem(Properties properties) {
        super(properties);
    }

    /** A left click chooses and never strikes, on both sides, so not even the swing's knockback lands. */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player instanceof ServerPlayer server && entity instanceof LivingEntity living && living.isAlive() && allowed(server)) {
            Feuds.choose(server, living);
        }
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer server && allowed(server)) {
            Feuds.pit(server, target);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer server) {
                Feuds.forget(server);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.magical.battle_wand.left").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.magical.battle_wand.right").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.magical.battle_wand.sneak").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static boolean allowed(ServerPlayer player) {
        if (player.canUseGameMasterBlocks()) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.magical.battle_wand.operators").withStyle(ChatFormatting.GRAY), true);
        return false;
    }
}
