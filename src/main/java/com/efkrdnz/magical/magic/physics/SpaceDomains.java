package com.efkrdnz.magical.magic.physics;

import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.level.Level;

/**
 * Every live subspace, per level, on both sides, so a spell or a hit can ask which laws stand where
 * it is without scanning for entities. Filled by {@link SpaceMagicEvents} as a subspace joins and
 * leaves its level.
 *
 * <p>Two maps, one per side, because the integrated server and the client are two threads and a
 * {@link WeakHashMap} touched from both is a race; each side only ever reads and writes its own.
 */
public final class SpaceDomains {
    private static final Map<Level, Set<SpaceSubspaceEntity>> SERVER = new WeakHashMap<>();
    private static final Map<Level, Set<SpaceSubspaceEntity>> CLIENT = new WeakHashMap<>();

    private SpaceDomains() {}

    private static Map<Level, Set<SpaceSubspaceEntity>> side(Level level) {
        return level.isClientSide() ? CLIENT : SERVER;
    }

    static void add(SpaceSubspaceEntity domain) {
        side(domain.level()).computeIfAbsent(domain.level(), ignored -> new HashSet<>()).add(domain);
    }

    static void remove(SpaceSubspaceEntity domain) {
        Set<SpaceSubspaceEntity> live = side(domain.level()).get(domain.level());
        if (live != null) {
            live.remove(domain);
        }
    }

    /** Whether any subspace stands in this level: the one check every hook makes before anything else. */
    public static boolean any(Level level) {
        Set<SpaceSubspaceEntity> live = side(level).get(level);
        return live != null && !live.isEmpty();
    }

    /** The live subspaces in a level, a copy, without any that were removed since they joined. */
    public static List<SpaceSubspaceEntity> in(Level level) {
        Set<SpaceSubspaceEntity> live = side(level).get(level);
        if (live == null || live.isEmpty()) {
            return List.of();
        }
        live.removeIf(SpaceSubspaceEntity::isRemoved);
        return new ArrayList<>(live);
    }
}
