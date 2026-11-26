package com.efkrdnz.magical.magic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

/**
 * One question, asked at every place a cast charges for itself.
 *
 * <p>The forbidden schools each bill in their own currency - Blood takes health, Dark takes
 * Corruption, Eldritch takes Regard - and none of those flow through the mana pipeline, so there is
 * no single deduction to guard. This is the shared gate instead: every cost site asks here first,
 * and a creative player is charged nothing by any of them.
 *
 * <p>Spectators are covered too. They cannot cast, but a skill that ticks on after the caster
 * changed mode should not start billing them for it.
 */
public final class MagicPrice {
    private static final Map<UUID, Integer> WAIVERS = new HashMap<>();

    private MagicPrice() {
    }

    /** Creative pays nothing: no mana, no health, no Corruption, no Vessel, no Regard. */
    public static boolean waived(Player player) {
        return player != null && (player.isCreative() || player.isSpectator() || WAIVERS.containsKey(player.getUUID()));
    }

    /** Run one debug/test cast with every standard price waived, including nested calls. */
    public static void waiving(Player player, Runnable action) {
        UUID id = player.getUUID();
        WAIVERS.merge(id, 1, Integer::sum);
        try {
            action.run();
        } finally {
            int left = WAIVERS.getOrDefault(id, 1) - 1;
            if (left <= 0) {
                WAIVERS.remove(id);
            } else {
                WAIVERS.put(id, left);
            }
        }
    }
}
