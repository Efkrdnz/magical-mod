package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Tidebound (Soul Vow + Rip Current, a Magic Originator's, kept with the Authority of Soul): the enemy
 * aimed at is bound by a tether of water and soul to the nearest other enemy within {@link #PARTNER_REACH}
 * for the skill's duration. What either takes, the other takes {@link #ECHO} of as a soul wound, and a
 * pair drifting more than {@link #SLACK} apart is dragged back together by the tide.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class TideboundService {
    public static final double REACH = 24.0D;
    public static final double PARTNER_REACH = 12.0D;
    public static final float ECHO = 0.6F;
    public static final double SLACK = 6.0D;
    private static final double PULL = 0.35D;

    /** A bound pair, and whose it is. */
    public record Bond(UUID wielder, LivingEntity first, LivingEntity second, int until) {
        LivingEntity other(LivingEntity body) {
            return body == first ? second : body == second ? first : null;
        }
    }

    private static final List<Bond> BONDS = new ArrayList<>();
    /** An echo being dealt now, so it does not echo back. */
    private static boolean echoing;

    private TideboundService() {}

    public static void cast(ServerPlayer player, PlayerMagicState state) {
        if (player == null) {
            return;
        }
        Entity aimed = KinesisService.entityAt(player, REACH, entity -> entity instanceof LivingEntity body && body != player && body.isAlive());
        if (!(aimed instanceof LivingEntity first) || SkillTargets.isOwnedBy(player, first)) {
            player.displayClientMessage(Component.translatable("message.magical.weigh.nothing"), true);
            return;
        }
        LivingEntity second = SoulCasts.enemies(player, REACH + PARTNER_REACH, 64).stream()
                .filter(body -> body != first && body.distanceTo(first) <= PARTNER_REACH && bondOf(body) == null)
                .min(Comparator.comparingDouble(body -> body.distanceToSqr(first))).orElse(null);
        if (second == null) {
            player.displayClientMessage(Component.translatable("message.magical.tidebound.alone"), true);
            return;
        }
        MagicSkillResolvedStats stats = SoulCasts.pay(player, state, MagicContent.TIDEBOUND);
        if (stats == null) {
            return;
        }
        BONDS.removeIf(bond -> bond.first() == first || bond.second() == first);
        BONDS.add(new Bond(player.getUUID(), first, second, player.server.getTickCount() + stats.durationTicks()));
        ServerLevel level = player.serverLevel();
        for (LivingEntity body : new LivingEntity[] {first, second}) {
            level.sendParticles(ParticleTypes.SPLASH, body.getX(), body.getY() + body.getBbHeight() * 0.5D, body.getZ(), 30, 0.3D, 0.4D, 0.3D, 0.2D);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        level.playSound(null, first.getX(), first.getY(), first.getZ(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** The bond this body is in, or null. */
    public static Bond bondOf(LivingEntity body) {
        for (Bond bond : BONDS) {
            if (bond.first() == body || bond.second() == body) {
                return bond;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (echoing || BONDS.isEmpty() || event.getNewDamage() <= 0.0F || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity hurt = event.getEntity();
        Bond bond = bondOf(hurt);
        LivingEntity other = bond == null ? null : bond.other(hurt);
        if (other == null || !other.isAlive()) {
            return;
        }
        ServerPlayer wielder = level.getServer().getPlayerList().getPlayer(bond.wielder());
        echoing = true;
        try {
            SoulWound.hurt(wielder != null ? wielder : hurt, other, event.getNewDamage() * ECHO, MagicContent.TIDEBOUND);
        } finally {
            echoing = false;
        }
        tether(level, hurt.getBoundingBox().getCenter(), other.getBoundingBox().getCenter(), 3);
        level.sendParticles(ParticleTypes.SOUL, other.getX(), other.getEyeY(), other.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.03D);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BONDS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Bond bond : List.copyOf(BONDS)) {
            LivingEntity first = bond.first();
            LivingEntity second = bond.second();
            if (now >= bond.until() || !first.isAlive() || !second.isAlive() || first.level() != second.level()
                    || !(first.level() instanceof ServerLevel level)) {
                BONDS.remove(bond);
                continue;
            }
            if (now % 2 == 0) {
                tether(level, first.getBoundingBox().getCenter(), second.getBoundingBox().getCenter(), 1);
            }
            double apart = first.distanceTo(second);
            if (now % 5 == 0 && apart > SLACK) {
                drag(first, second.position());
                drag(second, first.position());
            }
        }
    }

    private static void drag(LivingEntity body, Vec3 toward) {
        if (UnwakingCapabilities.controlled(body)) {
            return;
        }
        Vec3 way = toward.subtract(body.position());
        if (way.lengthSqr() < 1.0E-6D) {
            return;
        }
        KinesisService.impel(body, body.getDeltaMovement().add(way.normalize().scale(PULL).add(0.0D, 0.08D, 0.0D)));
    }

    /** A rope of water and souls between two points. */
    private static void tether(ServerLevel level, Vec3 from, Vec3 to, int thickness) {
        int steps = Math.max(4, (int) (from.distanceTo(to) * 4.0D));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 at = from.lerp(to, t).add(0.0D, -Math.sin(Math.PI * t) * 0.4D, 0.0D);
            level.sendParticles(i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, thickness + 1, 0.04D, 0.04D, 0.04D, 0.0D);
        }
    }

    public static void clear() {
        BONDS.clear();
    }
}
