package com.efkrdnz.magical.item;

import com.efkrdnz.magical.magic.incantation.Verse;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import com.efkrdnz.magical.magic.incantation.VerseLibraryService;
import com.efkrdnz.magical.magic.incantation.VerseTooltip;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.efkrdnz.magical.registry.MagicalItems;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A found verse. Its {@code magical:verse} component names which; right-click reads the whole stack
 * into the Library. Without a catalogue verse it is a Blank Verse and does nothing.
 */
public final class VerseItem extends Item {

    public static final int MAX_STACK = 64;

    public VerseItem(Properties properties) {
        super(properties);
    }

    public static ItemStack stackOf(ResourceLocation id, int count) {
        ItemStack stack = new ItemStack(MagicalItems.VERSE.get(), count);
        stack.set(MagicalDataComponents.VERSE.get(), id);
        return stack;
    }

    /** The catalogue verse a stack carries, or null. */
    public static ResourceLocation verseOf(ItemStack stack) {
        ResourceLocation id = stack.get(MagicalDataComponents.VERSE.get());
        return id != null && VerseContent.CATALOGUE.contains(id) ? id : null;
    }

    public static Component nameOf(ResourceLocation id) {
        return Component.translatable("verse." + id.getNamespace() + "." + id.getPath());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (verseOf(stack) == null) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        return VerseLibraryService.absorb(serverPlayer, stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation id = verseOf(stack);
        return id == null ? super.getName(stack) : nameOf(id);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ResourceLocation id = verseOf(stack);
        if (id == null) {
            return;
        }
        Verse verse = VerseContent.CATALOGUE.get(id);
        lines.add(Component.translatable("screen.magical.grimoire.type." + verse.type().name().toLowerCase(Locale.ROOT))
                .withColor(verse.type().color()));
        String description = Component.translatable("verse." + id.getNamespace() + "." + id.getPath() + ".desc").getString();
        for (String line : VerseTooltip.wrap(description, VerseTooltip.WIDTH)) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
