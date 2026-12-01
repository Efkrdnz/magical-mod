package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Requiem (Soul Sight + Hollow Maw, a Magic Originator's, kept with the Authority of Soul): a bell tolls,
 * every enemy soul within reach - through walls, as Soul Sight sees them - is marked by a crown of souls,
 * and at the last toll each is struck by what it weighs. The reach is {@link #REACH}, or {@link #SIGHTED}
 * while the wielder's Soul Sight is open.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class RequiemService {
    public static final double REACH = 24.0D;
    public static final double SIGHTED = SoulSightService.REACH;
    public static final int MOST = 24;
    /** Ticks from the first toll to the stroke; a toll every {@link #TOLL_EVERY}. */
    public static final int TOLLING = 30;
    public static final int TOLL_EVERY = 10;

    private record Rite(UUID wielder, List<LivingEntity> marked, float base, int startedAt) {}

    private static final List<Rite> RITES = new ArrayList<>();

    private RequiemService() {}

    public static void cast(ServerPlayer player, PlayerMagicState state) {
        if (player == null) {
            return;
        }
        double reach = SoulSightService.seeing(player) ? SIGHTED : REACH;
        List<LivingEntity> marked = SoulCasts.enemies(player, reach, MOST);
        if (marked.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.magical.requiem.nobody"), true);
            return;
        }
        MagicSkillResolvedStats stats = SoulCasts.pay(player, state, MagicContent.REQUIEM);
        if (stats == null) {
            return;
        }
        RITES.add(new Rite(player.getUUID(), List.copyOf(marked), stats.damage(), player.server.getTickCount()));
        player.displayClientMessage(Component.translatable("message.magical.requiem.marked", marked.size()), true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (RITES.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Rite rite : List.copyOf(RITES)) {
            ServerPlayer wielder = server.getPlayerList().getPlayer(rite.wielder());
            if (wielder == null) {
                RITES.remove(rite);
                continue;
            }
            int age = now - rite.startedAt();
            ServerLevel level = wielder.serverLevel();
            if (age % TOLL_EVERY == 0) {
                level.playSound(null, wielder.getX(), wielder.getEyeY(), wielder.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS,
                        2.0F, 0.5F + 0.1F * (age / TOLL_EVERY));
            }
            for (LivingEntity body : rite.marked()) {
                if (body.isAlive() && body.level() == level) {
                    crown(level, body, age);
                }
            }
            if (age >= TOLLING) {
                RITES.remove(rite);
                strike(level, wielder, rite);
            }
        }
    }

    /** Souls turning round over a marked head. */
    private static void crown(ServerLevel level, LivingEntity body, int age) {
        double top = body.getBoundingBox().maxY + 0.5D;
        for (int i = 0; i < 3; i++) {
            float angle = age * 0.35F + i * Mth.TWO_PI / 3.0F;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, body.getX() + Mth.cos(angle) * 0.6D, top, body.getZ() + Mth.sin(angle) * 0.6D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (age % 5 == 0) {
            level.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY() + body.getBbHeight() * 0.5D, body.getZ(), 2, 0.2D, 0.3D, 0.2D, 0.02D);
        }
    }

    private static void strike(ServerLevel level, ServerPlayer wielder, Rite rite) {
        level.playSound(null, wielder.getX(), wielder.getEyeY(), wielder.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F, 0.6F);
        for (LivingEntity body : rite.marked()) {
            if (!body.isAlive() || body.level() != level) {
                continue;
            }
            SoulWound.hurt(wielder, body, SoulWeight.damage(rite.base(), WeighService.weigh(body)), MagicContent.REQUIEM);
            level.sendParticles(ParticleTypes.SCULK_SOUL, body.getX(), body.getY() + body.getBbHeight(), body.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.06D);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.7F);
        }
    }

    /** A rite of this wielder's is tolling. */
    public static boolean tolling(ServerPlayer player) {
        return RITES.stream().anyMatch(rite -> rite.wielder().equals(player.getUUID()));
    }

    public static void clear() {
        RITES.clear();
    }
}
