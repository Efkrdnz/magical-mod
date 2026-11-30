package com.efkrdnz.magical.boss.lacuna;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The last spell each player in a Lacuna's arena cast, which is what the Lacuna throws back at them.
 * Recorded by every player cast through {@code MagicSinService.adjustStatsBeforeCast}, and only while
 * an arena holds them.
 */
public final class LacunaEcho {
    private static final Map<UUID, ResourceLocation> LAST = new ConcurrentHashMap<>();

    private LacunaEcho() {}

    public static void heard(ServerPlayer player, ResourceLocation skill) {
        if (!LacunaGlobeEntity.live().isEmpty() && LacunaGlobeEntity.holding(player) != null) {
            LAST.put(player.getUUID(), skill);
        }
    }

    /** The last spell this player cast in an arena, or null. */
    public static ResourceLocation lastCast(UUID player) {
        return LAST.get(player);
    }

    public static void forget(UUID player) {
        LAST.remove(player);
    }
}
