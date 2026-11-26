package com.efkrdnz.magical.magic.incantation;

import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/**
 * Where a verse item and the Library meet. Absorbing reads a stack into owned copies; extracting writes
 * free copies back out as items. Both are the server's to decide: the screen only asks.
 */
public final class VerseLibraryService {

    private VerseLibraryService() {
    }

    /** Reads the whole stack into the Library. Verses are everyone's magic: anyone may read one. */
    public static InteractionResult absorb(ServerPlayer player, ItemStack stack) {
        ResourceLocation id = VerseItem.verseOf(stack);
        if (id == null) {
            return InteractionResult.FAIL;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        int count = stack.getCount();
        state.grimoire().library().add(id, count);
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(count);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 1.4F);
        player.displayClientMessage(Component.translatable("message.magical.verse_absorbed", count, VerseItem.nameOf(id)), true);
        state.sync(player);
        return InteractionResult.SUCCESS;
    }

    /** Writes one free copy (or every free copy) back out as items; nothing when none are free. */
    public static int extract(ServerPlayer player, ResourceLocation id, boolean all) {
        if (id == null || !VerseContent.CATALOGUE.contains(id)) {
            return 0;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        Grimoire grimoire = state.grimoire();
        int free = grimoire.free(id);
        if (free <= 0) {
            player.displayClientMessage(Component.translatable("message.magical.verse_none_free", VerseItem.nameOf(id)), true);
            return 0;
        }
        int amount = all ? free : 1;
        if (!grimoire.library().take(id, amount)) {
            return 0;
        }
        for (int left = amount; left > 0; ) {
            int size = Math.min(left, VerseItem.MAX_STACK);
            ItemStack stack = VerseItem.stackOf(id, size);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            left -= size;
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("message.magical.verse_extracted", amount, VerseItem.nameOf(id)), true);
        state.sync(player);
        return amount;
    }
}
