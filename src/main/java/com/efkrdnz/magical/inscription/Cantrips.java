package com.efkrdnz.magical.inscription;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** The one clock all the level 0 casters of one owner share, whatever they are on: cantrips have no end, so they must not stack. */
final class Cantrips {
    private static final int CLOCK = 5;
    private static final Map<UUID, Integer> NEXT = new HashMap<>();

    private Cantrips() {
    }

    /** Takes the clock and answers 0, or answers how many ticks there are still to wait. */
    static int take(ServerPlayer owner) {
        int now = owner.server.getTickCount();
        int next = NEXT.getOrDefault(owner.getUUID(), now);
        // A clock further off than it can be is another server's.
        if (next > now && next <= now + CLOCK) {
            return next - now;
        }
        NEXT.put(owner.getUUID(), now + CLOCK);
        return 0;
    }

    static void forget(ServerPlayer owner) {
        NEXT.remove(owner.getUUID());
    }
}
