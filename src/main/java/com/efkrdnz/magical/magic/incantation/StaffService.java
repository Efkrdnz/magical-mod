package com.efkrdnz.magical.magic.incantation;

import com.efkrdnz.magical.item.StaffItem;
import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Imbuing a held staff: the Grimoire's ask to set its sockets. A verse put into a socket takes a free
 * copy out of the Library and one taken out goes back, so a socket spends a copy for as long as it is
 * placed and no longer. The server checks the staff, the tier, the verses and the copies; the screen
 * only asks.
 */
public final class StaffService {

    private StaffService() {
    }

    public static boolean setSockets(ServerPlayer player, InteractionHand hand, List<ResourceLocation> sockets) {
        ItemStack stack = player.getItemInHand(hand);
        if (sockets == null || !(stack.getItem() instanceof StaffItem staff)) {
            return false;
        }
        StaffSockets.Problem problem = StaffSockets.problem(staff.tier(), sockets);
        if (problem != null) {
            refuse(player, problem.name().toLowerCase(Locale.ROOT).replace('_', ' '));
            return false;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        Grimoire grimoire = state.grimoire();
        Map<ResourceLocation, Integer> change = StaffSockets.change(StaffItem.socketsOf(stack), sockets);
        for (Map.Entry<ResourceLocation, Integer> entry : change.entrySet()) {
            if (entry.getValue() > 0 && grimoire.free(entry.getKey()) < entry.getValue()) {
                refuse(player, Component.translatable("message.magical.staff_no_copy", VerseItem.nameOf(entry.getKey())).getString());
                return false;
            }
        }
        for (Map.Entry<ResourceLocation, Integer> entry : change.entrySet()) {
            if (entry.getValue() > 0) {
                grimoire.library().take(entry.getKey(), entry.getValue());
            } else {
                grimoire.library().add(entry.getKey(), -entry.getValue());
            }
        }
        if (sockets.isEmpty()) {
            stack.remove(MagicalDataComponents.STAFF_SOCKETS.get());
        } else {
            stack.set(MagicalDataComponents.STAFF_SOCKETS.get(), List.copyOf(sockets));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("message.magical.staff_imbued", stack.getHoverName()), true);
        state.sync(player);
        return true;
    }

    private static void refuse(ServerPlayer player, String why) {
        player.displayClientMessage(Component.translatable("message.magical.staff_refused", why), true);
    }
}
