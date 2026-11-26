package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Queries the live dome, never removes an enchantment or changes the player's passive choices. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class PrimordialUnnaming {
    private static final Map<MinecraftServer, Set<PrimordialEntity>> LIVE = new WeakHashMap<>();
    private static final Set<ItemStack> SILENT_ITEMS = Collections.newSetFromMap(new IdentityHashMap<>());
    private PrimordialUnnaming() {}
    public static void register(PrimordialEntity entity, MinecraftServer server) {
        LIVE.computeIfAbsent(server, ignored -> new HashSet<>()).add(entity);
    }
    public static void forget(PrimordialEntity entity, MinecraftServer server) {
        Set<PrimordialEntity> live = LIVE.get(server);
        if (live != null) live.remove(entity);
    }
    public static boolean blocks(Entity body) {
        if (body == null || body.level().isClientSide() || body.getServer() == null) return false;
        return LIVE.getOrDefault(body.getServer(), Set.of()).stream().anyMatch(dome -> dome.suppresses(body));
    }
    public static boolean blocksEnchantments(ItemStack item) { return SILENT_ITEMS.contains(item); }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        SILENT_ITEMS.clear();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            boolean suppressed = blocks(player);
            var state = player.getData(MagicalAttachments.MAGIC_STATE);
            if (state.unnamed() != suppressed) { state.setUnnamed(suppressed); state.sync(player); }
            if (suppressed) {
                player.getInventory().items.forEach(SILENT_ITEMS::add);
                player.getInventory().armor.forEach(SILENT_ITEMS::add);
                player.getInventory().offhand.forEach(SILENT_ITEMS::add);
            }
        }
    }
}
