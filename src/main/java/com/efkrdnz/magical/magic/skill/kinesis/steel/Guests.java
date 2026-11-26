package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.network.SwordhandGuestsPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Swords that are with a wielder and are not in the rack: at most four, for a time. Each is a copy of a stack, for its
 * looks and for what it lands, and never an item. They stand behind the back until a hand or the Host has them.
 */
public final class Guests {
    /** The number of the first of them, past every sword of the formation. */
    static final int BASE = 16;
    static final int MOST = 4;
    private static final int TELL_EVERY = 40;

    private static final class Guest {
        final ItemStack stack;
        final long until;
        boolean isLent;

        Guest(ItemStack stack, long until) {
            this.stack = stack;
            this.until = until;
        }
    }

    private static final Map<UUID, Guests> ALL = new HashMap<>();

    private final Guest[] slots = new Guest[MOST];
    private final ResourceKey<Level> dimension;
    private boolean untold = true;
    private int age;

    private Guests(ResourceKey<Level> dimension) {
        this.dimension = dimension;
    }

    /** With four already, the one that would be the first to go makes room. */
    static void add(ServerPlayer player, ItemStack stack, int ticks) {
        Guests guests = ALL.computeIfAbsent(player.getUUID(), id -> new Guests(player.level().dimension()));
        int slot = -1;
        for (int i = 0; i < MOST; i++) {
            Guest guest = guests.slots[i];
            if (guest == null) {
                slot = i;
                break;
            }
            if (!guest.isLent && (slot < 0 || guest.until < guests.slots[slot].until)) {
                slot = i;
            }
        }
        if (slot >= 0) {
            guests.slots[slot] = new Guest(stack.copyWithCount(1), player.level().getGameTime() + ticks);
            guests.untold = true;
        }
    }

    /** Whether one more would have a place, if need be that of another that is in nobody's hand. */
    static boolean hasRoom(ServerPlayer player) {
        Guests guests = ALL.get(player.getUUID());
        return guests == null || Arrays.stream(guests.slots).anyMatch(guest -> guest == null || !guest.isLent);
    }

    static boolean isGuest(int sword) {
        return sword >= BASE && sword < BASE + MOST;
    }

    private static Guest of(ServerPlayer player, int sword) {
        Guests guests = isGuest(sword) ? ALL.get(player.getUUID()) : null;
        return guests == null ? null : guests.slots[sword - BASE];
    }

    /** Those that stand behind the back, as a mask of their numbers. */
    static int presentMask(ServerPlayer player) {
        Guests guests = ALL.get(player.getUUID());
        int mask = 0;
        for (int i = 0; guests != null && i < MOST; i++) {
            mask |= guests.slots[i] != null && !guests.slots[i].isLent ? 1 << BASE + i : 0;
        }
        return mask;
    }

    /** How many there are, wherever they are. */
    public static int count(ServerPlayer player) {
        Guests guests = ALL.get(player.getUUID());
        int count = 0;
        for (int i = 0; guests != null && i < MOST; i++) {
            count += guests.slots[i] != null ? 1 : 0;
        }
        return count;
    }

    static boolean lend(ServerPlayer player, int sword) {
        Guest guest = of(player, sword);
        if (guest == null || guest.isLent) {
            return false;
        }
        guest.isLent = true;
        ALL.get(player.getUUID()).untold = true;
        return true;
    }

    static void takeBack(ServerPlayer player, int sword) {
        Guest guest = of(player, sword);
        if (guest != null) {
            guest.isLent = false;
            ALL.get(player.getUUID()).untold = true;
        }
    }

    static boolean isLent(ServerPlayer player, int sword) {
        Guest guest = of(player, sword);
        return guest != null && guest.isLent;
    }

    /** Those in a hand last that much longer at least: nothing made of them comes apart in the middle of it. */
    static void stay(ServerPlayer player, int ticks) {
        Guests guests = ALL.get(player.getUUID());
        long until = player.level().getGameTime() + ticks;
        for (int i = 0; guests != null && i < MOST; i++) {
            Guest guest = guests.slots[i];
            if (guest != null && guest.isLent && guest.until < until) {
                guests.slots[i] = new Guest(guest.stack, until);
                guests.slots[i].isLent = true;
                guests.untold = true;
            }
        }
    }

    static ItemStack arm(ServerPlayer player, int sword) {
        Guest guest = of(player, sword);
        return guest == null ? ItemStack.EMPTY : guest.stack;
    }

    static void end(ServerPlayer player, int sword) {
        if (of(player, sword) != null) {
            ALL.get(player.getUUID()).slots[sword - BASE] = null;
            ALL.get(player.getUUID()).untold = true;
        }
    }

    /** They end at the next tick, when those who see them are told. */
    static void forget(UUID id) {
        Guests guests = ALL.get(id);
        if (guests != null) {
            Arrays.fill(guests.slots, null);
            guests.untold = true;
        }
    }

    static void clear() {
        ALL.clear();
    }

    static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Guests> entry : List.copyOf(ALL.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Guests guests = entry.getValue();
            if (player == null) {
                ALL.remove(entry.getKey());
                continue;
            }
            boolean isOver = !player.isAlive() || player.level().dimension() != guests.dimension
                    || !player.getData(MagicalAttachments.MAGIC_STATE).swordArray().drawn() || SwordService.rung(player.getData(MagicalAttachments.MAGIC_STATE)) < 0;
            for (int i = 0; i < MOST; i++) {
                if (guests.slots[i] != null && (isOver || guests.slots[i].until <= player.level().getGameTime())) {
                    guests.slots[i] = null;
                    guests.untold = true;
                }
            }
            if (guests.untold || ++guests.age % TELL_EVERY == 0) {
                guests.tell(player);
            }
            if (count(player) == 0) {
                ALL.remove(entry.getKey());
            }
        }
    }

    private void tell(ServerPlayer player) {
        untold = false;
        List<ItemStack> standing = new ArrayList<>();
        for (Guest guest : slots) {
            if (guest != null && !guest.isLent) {
                standing.add(guest.stack);
            }
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SwordhandGuestsPayload(player.getId(), standing));
    }
}
