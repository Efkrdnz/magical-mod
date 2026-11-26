package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Fuse runes still burning after the strike that lit them is gone. A slash lives a handful of ticks and a
 * fuse eight, so the fuse cannot be kept on the strike: it is kept here, by its owner, and struck when it is
 * due. Never saved: a fuse that a restart cuts short is a fuse that went out.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class RuneFuses {
    /** At most this many burning at once for anybody: a plate with more fuses than that is a plate of noise. */
    private static final int MOST = 64;

    private record Burning(UUID owner, UUID plate, int part, int due) {
    }

    private static final List<Burning> BURNING = new ArrayList<>();

    private RuneFuses() {
    }

    /** This fuse rune is struck {@code ticks} from now, on whoever's plate it is. */
    public static void light(ServerPlayer owner, UUID plate, int part, int ticks) {
        if (ticks <= 0) {
            ForgeRunes.pulse(owner, plate, part);
            return;
        }
        if (BURNING.size() < MOST) {
            BURNING.add(new Burning(owner.getUUID(), plate, part, owner.server.getTickCount() + ticks));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BURNING.isEmpty()) {
            return;
        }
        int now = event.getServer().getTickCount();
        for (Iterator<Burning> it = BURNING.iterator(); it.hasNext(); ) {
            Burning fuse = it.next();
            if (now < fuse.due()) {
                continue;
            }
            it.remove();
            ServerPlayer owner = event.getServer().getPlayerList().getPlayer(fuse.owner());
            if (owner != null) {
                ForgeRunes.pulse(owner, fuse.plate(), fuse.part());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BURNING.clear();
    }
}
