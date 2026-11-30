package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * What keeps the arena honest when the server loses track of a player inside it. A player who logs
 * in marked as held by an arena that no longer stands is lifted out of whatever ground came back
 * round them.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class LacunaEvents {
    private LacunaEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(MagicalAttachments.LACUNA_RETURN)) {
            return;
        }
        for (LacunaGlobeEntity globe : LacunaGlobeEntity.live()) {
            if (globe.level() == player.level() && globe.holds(player.getUUID())) {
                return;
            }
        }
        setDown(player);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        for (LacunaGlobeEntity globe : java.util.List.copyOf(LacunaGlobeEntity.live())) {
            globe.close();
        }
    }

    /** Lifts a player out of whatever ground came back round them when the arena closed. */
    static void setDown(ServerPlayer player) {
        player.removeData(MagicalAttachments.LACUNA_RETURN);
        PrimordialService.unbury(player.serverLevel(), player, player.getY());
        player.fallDistance = 0.0F;
    }
}
