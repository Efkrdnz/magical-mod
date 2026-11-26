package com.efkrdnz.magical.magic.skill.kinesis.soul;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;

/**
 * Who is out of their body, on either side: what the movement of a player asks every tick. The two sides are kept
 * apart because an integrated server shares the game with its client.
 */
public final class Spirits {
    private static final Set<UUID> SERVER = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> CLIENT = ConcurrentHashMap.newKeySet();

    private Spirits() {}

    public static boolean isOut(Player player) {
        return (player.level().isClientSide ? CLIENT : SERVER).contains(player.getUUID());
    }

    /** One set lookup for the hooks that run for everybody, always. */
    public static boolean none(boolean client) {
        return (client ? CLIENT : SERVER).isEmpty();
    }

    public static void set(boolean client, UUID player, boolean out) {
        Set<UUID> side = client ? CLIENT : SERVER;
        if (out) {
            side.add(player);
        } else {
            side.remove(player);
        }
    }

    public static void clear(boolean client) {
        (client ? CLIENT : SERVER).clear();
    }
}
