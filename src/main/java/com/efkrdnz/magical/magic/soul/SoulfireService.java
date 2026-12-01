package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Soulfire (Weigh + Wildfire, a Magic Originator's, kept with the Authority of Soul): the aimed soul burns
 * in blue for the skill's duration, a soul wound a second by its weight ({@link SoulWeight#damage}), so it
 * burns what fire cannot - a blaze, a strider, a body in water - and burns the guilty hottest. A body that
 * dies burning hands the fire to the nearest enemy of its wielder within {@link #JUMP_REACH}, at most
 * {@link #JUMPS} times.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SoulfireService {
    public static final double REACH = 24.0D;
    public static final double JUMP_REACH = 6.0D;
    public static final int JUMPS = 3;
    /** Ticks between two bites of the fire. */
    public static final int EVERY = 20;

    private record Burn(UUID wielder, LivingEntity body, int until, int jumpsLeft, float base) {}

    private static final Map<UUID, Burn> BURNING = new HashMap<>();

    private SoulfireService() {}

    public static void cast(ServerPlayer player, PlayerMagicState state) {
        if (player == null) {
            return;
        }
        Entity aimed = KinesisService.entityAt(player, REACH, entity -> entity instanceof LivingEntity body && body != player && body.isAlive());
        if (!(aimed instanceof LivingEntity body)) {
            player.displayClientMessage(Component.translatable("message.magical.weigh.nothing"), true);
            return;
        }
        if (SkillTargets.isOwnedBy(player, body)) {
            player.displayClientMessage(Component.translatable("message.magical.weigh.ally"), true);
            return;
        }
        if (state.isSkillOnCooldown(MagicContent.SOULFIRE.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return;
        }
        MagicSkillResolvedStats stats = MagicContent.SOULFIRE.resolve(state.tuningFor(MagicContent.SOULFIRE.id()));
        if (!MagicSinService.spendManaForSkill(player, state, stats.manaCost())) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        state.setSkillCooldown(MagicContent.SOULFIRE.id(), stats.cooldownTicks());
        state.sync(player);
        ServerLevel level = player.serverLevel();
        // From arm's length, or the first flame of it is on its own wielder's lens.
        Vec3 to = body.getBoundingBox().getCenter();
        Vec3 from = player.getEyePosition();
        trail(level, from.add(to.subtract(from).normalize().scale(Math.min(1.5D, from.distanceTo(to) * 0.5D))), to);
        ignite(player.server, player.getUUID(), body, stats.durationTicks(), JUMPS, stats.damage());
    }

    /** Whether this body is burning with it now. */
    public static boolean burning(LivingEntity body) {
        return BURNING.containsKey(body.getUUID());
    }

    private static void ignite(MinecraftServer server, UUID wielder, LivingEntity body, int duration, int jumpsLeft, float base) {
        BURNING.put(body.getUUID(), new Burn(wielder, body, server.getTickCount() + duration, jumpsLeft, base));
        Vec3 at = body.getBoundingBox().getCenter();
        if (body.level() instanceof ServerLevel level) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 1.4F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 0.6F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 30, body.getBbWidth() * 0.4D, body.getBbHeight() * 0.4D, body.getBbWidth() * 0.4D, 0.04D);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BURNING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Burn burn : List.copyOf(BURNING.values())) {
            LivingEntity body = burn.body();
            if (!body.isAlive() || now >= burn.until() || !(body.level() instanceof ServerLevel level)) {
                BURNING.remove(body.getUUID());
                continue;
            }
            double width = body.getBbWidth() * 0.35D;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, body.getX(), body.getY() + body.getBbHeight() * 0.5D, body.getZ(),
                    3, width, body.getBbHeight() * 0.35D, width, 0.02D);
            if ((burn.until() - now) % EVERY == 0) {
                ServerPlayer wielder = server.getPlayerList().getPlayer(burn.wielder());
                Entity causing = wielder != null ? wielder : body;
                SoulWound.hurt(causing, body, SoulWeight.damage(burn.base(), WeighService.weigh(body)), MagicContent.SOULFIRE);
                level.sendParticles(ParticleTypes.SOUL, body.getX(), body.getEyeY(), body.getZ(), 4, width, 0.2D, width, 0.02D);
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SOUL_SAND_STEP, SoundSource.PLAYERS, 0.8F, 0.6F);
            }
        }
    }

    /** It dies burning: the fire looks for the next soul. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Burn burn = BURNING.remove(dead.getUUID());
        if (burn == null || burn.jumpsLeft() <= 0 || !(dead.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer wielder = level.getServer().getPlayerList().getPlayer(burn.wielder());
        if (wielder == null) {
            return;
        }
        LivingEntity next = Bodies.of(level, LivingEntity.class, dead.getBoundingBox().inflate(JUMP_REACH),
                        body -> body != dead && body != wielder && body.isAlive() && !BURNING.containsKey(body.getUUID())
                                && !SkillTargets.isOwnedBy(wielder, body) && SkillTargets.isHostile(wielder, body))
                .stream().min(Comparator.comparingDouble(body -> body.distanceToSqr(dead))).orElse(null);
        if (next == null) {
            return;
        }
        trail(level, dead.getBoundingBox().getCenter(), next.getBoundingBox().getCenter());
        int left = Math.max(EVERY * 2, burn.until() - level.getServer().getTickCount());
        ignite(level.getServer(), burn.wielder(), next, left, burn.jumpsLeft() - 1, burn.base());
    }

    /** A line of blue fire from one place to another. */
    private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = Math.max(2, (int) (from.distanceTo(to) * 3.0D));
        for (int i = 1; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
    }

    public static void clear() {
        BURNING.clear();
    }
}
