package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicCounterService;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Offers each defender once during a catastrophe's explicit commit window, then expires it. */
public final class ApexCounter {
    private final Set<UUID> offered = new HashSet<>();

    public void offer(CounterableSkillThreat threat, Collection<? extends ServerPlayer> defenders,
            Vec3 clash, int ticksLeft) {
        if (ticksLeft <= 0) {
            expire(threat, defenders);
            return;
        }
        for (ServerPlayer defender : defenders) {
            if (offered.add(defender.getUUID())) {
                MagicCounterService.offerCounter(defender, threat, clash, ticksLeft);
            }
        }
    }

    public void expire(CounterableSkillThreat threat, Collection<? extends ServerPlayer> defenders) {
        for (ServerPlayer defender : defenders) {
            if (MagicCounterService.hasActivePrompt(defender, threat)) {
                MagicCounterService.expirePrompt(defender, threat);
            }
        }
    }
}
