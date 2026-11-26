package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A cell in the hand keeps what was in it. */
public final class ManaCellItem extends BlockItem {
    public ManaCellItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int held = stack.getOrDefault(MagicalDataComponents.STORED_MANA.get(), 0);
        lines.add(Component.translatable("message.magical.machine.cell", held, ManaCellBlockEntity.CAPACITY).withStyle(ChatFormatting.AQUA));
    }
}
