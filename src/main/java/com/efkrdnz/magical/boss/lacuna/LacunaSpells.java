package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Magic in a shrunk body is shrunk with it: a spell's size follows its caster's factor, so a fireball
 * thrown by a player an eighth of their size is an eighth of its size and looks, to them, as it
 * always did. Asked by every player cast through {@code MagicSinService.adjustStatsBeforeCast}, and
 * nothing at all for a whole body. It also remembers the last spell each held player cast in a
 * globe, which is what the Lacuna un-scales.
 */
public final class LacunaSpells {
    private static final Map<UUID, ResourceLocation> LAST = new ConcurrentHashMap<>();

    private LacunaSpells() {}

    public static MagicSkillResolvedStats adjust(ServerPlayer player, MagicSkillResolvedStats stats) {
        double factor = DiminutionService.factor(player);
        if (factor >= Diminution.WHOLE) {
            return stats;
        }
        if (LacunaGlobeEntity.holding(player) != null) {
            LAST.put(player.getUUID(), stats.definition().id());
        }
        return new MagicSkillResolvedStats(stats.definition(), stats.tuning(), stats.damage(), stats.speed(),
                (float) (stats.size() * factor), stats.manaCost(), stats.cooldownTicks(), stats.durationTicks(),
                stats.knockback(), stats.barrierRestore(), stats.costScale());
    }

    /** The last spell this player cast in a globe, or null. */
    public static ResourceLocation lastCast(UUID player) {
        return LAST.get(player);
    }

    /** Forgets a player's last spell, once it has been answered or the globe is gone. */
    public static void forget(UUID player) {
        LAST.remove(player);
    }
}
