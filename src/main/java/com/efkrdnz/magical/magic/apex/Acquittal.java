package com.efkrdnz.magical.magic.apex;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** Defenders who answered a catastrophe, plus companions standing within three blocks of them. */
public final class Acquittal {
    public static final double COMPANION_RADIUS = 3.0D;
    private final Set<UUID> ids = new HashSet<>();

    public boolean add(Entity entity) {
        return ids.add(entity.getUUID());
    }

    public boolean contains(Entity entity) {
        return ids.contains(entity.getUUID());
    }

    public boolean spares(ServerLevel level, Entity entity) {
        if (contains(entity)) {
            return true;
        }
        for (UUID id : ids) {
            Entity defender = level.getEntity(id);
            if (defender != null && defender.distanceToSqr(entity) <= COMPANION_RADIUS * COMPANION_RADIUS) {
                return true;
            }
        }
        return false;
    }

    public Set<UUID> ids() {
        return Set.copyOf(ids);
    }
}
