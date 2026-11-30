package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.mind.DreamReturn;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * What keeps the globe honest when the server loses track of a player inside it. A shrinking is
 * never saved, so a player who logs back in is whole; if no standing globe holds them they are set
 * down where they stood when it took them, which is ground the world had before the globe and has
 * again after it.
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

    /** Sets a player down whole where the globe took them, out of any ground that has come back. */
    static void setDown(ServerPlayer player) {
        DiminutionService.clear(player);
        DreamReturn point = player.hasData(MagicalAttachments.LACUNA_RETURN) ? player.getData(MagicalAttachments.LACUNA_RETURN) : null;
        player.removeData(MagicalAttachments.LACUNA_RETURN);
        ServerLevel level = point == null ? null : point.level(player.server);
        if (level != null) {
            player.teleportTo(level, point.x(), point.y(), point.z(), java.util.Set.of(), point.yaw(), point.pitch(), true);
        }
        PrimordialService.unbury(player.serverLevel(), player, player.getY());
        player.fallDistance = 0.0F;
    }
}
