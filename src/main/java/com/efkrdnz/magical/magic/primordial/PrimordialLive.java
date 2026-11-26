package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * Every live Primordial cast on a server, and the one rule that has to reach a body from outside its
 * cast's tick: a caster is never hurt by falling into ground their own cast took away.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class PrimordialLive {
    private static final Map<MinecraftServer, Set<PrimordialEntity>> LIVE = new WeakHashMap<>();

    private PrimordialLive() {}

    public static void register(PrimordialEntity cast, MinecraftServer server) {
        LIVE.computeIfAbsent(server, ignored -> new HashSet<>()).add(cast);
    }

    public static void forget(PrimordialEntity cast, MinecraftServer server) {
        Set<PrimordialEntity> live = LIVE.get(server);
        if (live != null) {
            live.remove(cast);
        }
    }

    public static Set<PrimordialEntity> all(MinecraftServer server) {
        Set<PrimordialEntity> live = LIVE.get(server);
        return live == null ? Set.of() : Collections.unmodifiableSet(live);
    }

    /**
     * A server stopping mid-cast (a singleplayer world quit with an island in the sky) ticks no cast
     * again, and the casts are never saved: their ground in the air is written now, while the chunks
     * are still loaded and before they are saved, or it is lost.
     */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (PrimordialEntity cast : List.copyOf(all(event.getServer()))) {
            cast.finishGround();
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (PrimordialEntity cast : all(player.server)) {
            if (cast.guards(player)) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
