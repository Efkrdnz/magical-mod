package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A pack can seal a dimension in the middle of a save, and the waypoints there lock without a word.
 * On login this names the ones that have locked since the player was last told, once: the keys
 * already told ride the player's persistent data, and a waypoint that is unsealed drops out of them,
 * so sealing it again is news again.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SpaceWalkerSealNotice {
    static final String SEEN_KEY = "magical:space_walker_sealed_seen";
    private static final int NAMED = 4;
    private static final int COLOR = 0x88DFFF;

    private SpaceWalkerSealNotice() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!state.hasUnlocked(MagicContent.SPACE_WALKER.id())) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        Set<String> seen = readSeen(data);
        List<? extends String> sealedDimensions = SpaceWalkerSeals.sealedDimensions();
        List<SpaceWaypoint> locked = sealed(state.spaceWaypoints(), sealedDimensions);
        if (locked.isEmpty() && seen.isEmpty()) {
            return;
        }
        List<SpaceWaypoint> fresh = newlySealed(state.spaceWaypoints(), sealedDimensions, seen);
        if (!fresh.isEmpty()) {
            player.sendSystemMessage(message(fresh));
        }
        writeSeen(data, locked);
    }

    /** The waypoints that lie in a sealed dimension. */
    static List<SpaceWaypoint> sealed(List<SpaceWaypoint> waypoints, Collection<? extends String> sealedDimensions) {
        List<SpaceWaypoint> out = new ArrayList<>();
        for (SpaceWaypoint waypoint : waypoints) {
            if (SpaceWalkerSeals.isSealed(waypoint.dimension(), sealedDimensions)) {
                out.add(waypoint);
            }
        }
        return out;
    }

    /** The sealed waypoints the player has not been told about yet. */
    static List<SpaceWaypoint> newlySealed(List<SpaceWaypoint> waypoints, Collection<? extends String> sealedDimensions, Set<String> seen) {
        List<SpaceWaypoint> out = new ArrayList<>();
        for (SpaceWaypoint waypoint : sealed(waypoints, sealedDimensions)) {
            if (!seen.contains(key(waypoint))) {
                out.add(waypoint);
            }
        }
        return out;
    }

    /** Where a waypoint is and what it is called: renaming or moving one makes it a new one. */
    static String key(SpaceWaypoint waypoint) {
        return waypoint.dimension() + "|" + waypoint.x() + "|" + waypoint.y() + "|" + waypoint.z() + "|" + waypoint.name();
    }

    static Component message(List<SpaceWaypoint> fresh) {
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < Math.min(NAMED, fresh.size()); i++) {
            if (i > 0) {
                names.append(", ");
            }
            SpaceWaypoint waypoint = fresh.get(i);
            names.append(waypoint.name()).append(" (").append(SpaceWalkerSeals.prettyDimension(waypoint.dimension())).append(")");
        }
        MutableComponent list = Component.literal(names.toString());
        if (fresh.size() > NAMED) {
            list.append(", ").append(Component.translatable("message.magical.space_walker_sealed_more", fresh.size() - NAMED));
        }
        return Component.translatable("message.magical.space_walker_sealed_notice", fresh.size(), list).withColor(COLOR);
    }

    private static Set<String> readSeen(CompoundTag data) {
        Set<String> seen = new HashSet<>();
        ListTag list = data.getList(SEEN_KEY, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            seen.add(list.getString(i));
        }
        return seen;
    }

    private static void writeSeen(CompoundTag data, List<SpaceWaypoint> locked) {
        if (locked.isEmpty()) {
            data.remove(SEEN_KEY);
            return;
        }
        ListTag list = new ListTag();
        for (SpaceWaypoint waypoint : locked) {
            list.add(StringTag.valueOf(key(waypoint)));
        }
        data.put(SEEN_KEY, list);
    }
}
