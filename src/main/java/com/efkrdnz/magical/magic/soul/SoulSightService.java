package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.network.SoulSightPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Soul Sight, of the Authority of Soul: a toggle. While it is open every living soul within {@link #REACH}
 * is sent to its wielder with what it weighs, every {@link #EVERY} ticks, and their client draws each one
 * through whatever is in the way. Opening it costs the skill's mana, keeping it open {@link #UPKEEP} a
 * second; it closes when that cannot be paid, at a death, a logout, a change of level, or with the Authority.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SoulSightService {
    public static final double REACH = 48.0D;
    public static final int EVERY = 10;
    public static final int UPKEEP = 1;
    private static final Set<UUID> SEEING = new HashSet<>();

    private SoulSightService() {}

    /** The press: open it, or close it for nothing. */
    public static void toggle(ServerPlayer player, PlayerMagicState state) {
        if (player == null) {
            return;
        }
        if (SEEING.contains(player.getUUID())) {
            close(player);
            return;
        }
        if (state.isSkillOnCooldown(MagicContent.SOUL_SIGHT.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return;
        }
        MagicSkillResolvedStats stats = MagicContent.SOUL_SIGHT.resolve(state.tuningFor(MagicContent.SOUL_SIGHT.id()));
        if (!MagicSinService.spendManaForSkill(player, state, stats.manaCost())) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        state.setSkillCooldown(MagicContent.SOUL_SIGHT.id(), stats.cooldownTicks());
        state.sync(player);
        SEEING.add(player.getUUID());
        send(player);
        player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    public static boolean seeing(ServerPlayer player) {
        return SEEING.contains(player.getUUID());
    }

    public static void close(ServerPlayer player) {
        if (SEEING.remove(player.getUUID())) {
            PacketDistributor.sendToPlayer(player, new SoulSightPayload(false, List.of()));
            player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.6F, 1.3F);
        }
    }

    /** What the wielder sees, nearest first. */
    static List<SoulSightPayload.Soul> souls(ServerPlayer player) {
        List<LivingEntity> bodies = new ArrayList<>(Bodies.of(player.serverLevel(), LivingEntity.class, player.getBoundingBox().inflate(REACH),
                body -> body != player && body.isAlive() && !body.isSpectator() && !(body instanceof ArmorStand)
                        && body.distanceToSqr(player) <= REACH * REACH));
        bodies.sort(Comparator.comparingDouble(body -> body.distanceToSqr(player)));
        List<SoulSightPayload.Soul> souls = new ArrayList<>();
        for (LivingEntity body : bodies.subList(0, Math.min(SoulSightPayload.MOST, bodies.size()))) {
            souls.add(new SoulSightPayload.Soul(body.getId(), WeighService.weigh(body)));
        }
        return souls;
    }

    private static void send(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SoulSightPayload(true, souls(player)));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SEEING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (UUID id : List.copyOf(SEEING)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                SEEING.remove(id);
                continue;
            }
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            if (!player.isAlive() || !AuthorityContent.SOUL.equals(state.authorityId()) || !state.hasUnlocked(MagicContent.SOUL_SIGHT.id())) {
                close(player);
                continue;
            }
            if (now % 20 == 0) {
                if (state.mana() < UPKEEP) {
                    player.displayClientMessage(Component.translatable("message.magical.soul_sight.dry"), true);
                    close(player);
                    continue;
                }
                state.setMana(state.mana() - UPKEEP);
                state.sync(player);
            }
            if (now % EVERY == 0) {
                send(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SEEING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            close(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            close(player);
        }
    }
}
