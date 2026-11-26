package com.efkrdnz.magical.item;

import com.efkrdnz.magical.magic.incantation.Imbuement;
import com.efkrdnz.magical.magic.incantation.StaffTier;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A staff. It holds no verses: held in either hand it imbues every press of an incantation with its
 * tier's buffs and with the modifier verses in its sockets ({@link Imbuement}). Sockets are filled in
 * the Grimoire while the staff is held; their copies live in the staff, so they travel with it.
 */
public final class StaffItem extends Item {

    private final StaffTier tier;

    public StaffItem(StaffTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public StaffTier tier() {
        return tier;
    }

    public static List<ResourceLocation> socketsOf(ItemStack stack) {
        return stack.getOrDefault(MagicalDataComponents.STAFF_SOCKETS.get(), List.of());
    }

    /** The staff the entity holds, main hand first, or null. */
    public static InteractionHand staffHand(LivingEntity entity) {
        if (entity.getMainHandItem().getItem() instanceof StaffItem) {
            return InteractionHand.MAIN_HAND;
        }
        if (entity.getOffhandItem().getItem() instanceof StaffItem) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    /** What the held staff does to a press; bare hands when none is held. */
    public static Imbuement imbuementOf(LivingEntity entity) {
        InteractionHand hand = staffHand(entity);
        if (hand == null) {
            return Imbuement.NONE;
        }
        ItemStack stack = entity.getItemInHand(hand);
        return Imbuement.of(((StaffItem) stack.getItem()).tier, socketsOf(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.magical.staff.held").withStyle(ChatFormatting.GRAY));
        int mana = (int) Math.round((1.0D - tier.manaScale()) * 100.0D);
        if (mana != 0) {
            lines.add(stat("mana", mana));
        }
        int recharge = (int) Math.round((1.0D - tier.rechargeScale()) * 100.0D);
        if (recharge != 0) {
            lines.add(stat("recharge", recharge));
        }
        if (tier.extraBreath() != 0) {
            lines.add(stat("breath", tier.extraBreath()));
        }
        if (tier.damage() != 0.0D) {
            lines.add(Component.translatable("item.magical.staff.stat.potency", String.format(Locale.ROOT, "%.1f", tier.damage()))
                    .withStyle(ChatFormatting.BLUE));
        }
        if (tier.spread() != 0.0D) {
            lines.add(stat("spread", (int) Math.round(-tier.spread())));
        }
        List<ResourceLocation> sockets = socketsOf(stack);
        for (int i = 0; i < tier.sockets(); i++) {
            if (i < sockets.size()) {
                ResourceLocation id = sockets.get(i);
                lines.add(Component.translatable("item.magical.staff.socket", VerseItem.nameOf(id))
                        .withColor(com.efkrdnz.magical.magic.incantation.VerseType.MODIFIER.color()));
            } else {
                lines.add(Component.translatable("item.magical.staff.socket_empty").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private static Component stat(String key, int amount) {
        return Component.translatable("item.magical.staff.stat." + key, amount).withStyle(ChatFormatting.BLUE);
    }
}
