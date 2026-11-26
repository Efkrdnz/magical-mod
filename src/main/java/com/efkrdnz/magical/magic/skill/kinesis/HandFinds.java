package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandBonds;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the hands make a pair with is told once, when both halves are there for the first time. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class HandFinds {
    private static final int EVERY = 20;

    private HandFinds() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % EVERY == 0) {
            look(player);
        }
    }

    /** How many have been found just now. */
    public static int look(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        HandBonds bonds = KinesisService.bonds(state);
        int found = 0;
        for (HandBond bond : HandBond.values()) {
            if (bonds.has(bond) && state.findBond(bond)) {
                found++;
                player.sendSystemMessage(Component.translatable("message.magical.kinesis.pair." + bond.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.AQUA));
            }
        }
        if (found > 0) {
            player.playNotifySound(MagicalSounds.PAIR_FOUND.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            state.sync(player);
        }
        return found;
    }
}
