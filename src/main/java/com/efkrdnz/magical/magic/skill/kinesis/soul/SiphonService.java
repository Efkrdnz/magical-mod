package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.StanceMode;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Reap in its Siphon mode: a button kept down on a body drinks from it through that hand, a pulse every
 * {@link #PULSE} ticks for as long as the button is down and the body near and in sight. The left drinks
 * life - the body is wounded in its soul and the wielder healed - and costs a little mana a pulse; the
 * right drinks mana - a player's own pool, or a creature's life turned to mana at a worse rate. One hand
 * at a time, never an ally.
 */
public final class SiphonService {
    public static final int PULSE = 10;
    public static final double REACH = 14.0D;
    /** Farther than this, or out of sight, and the draught is broken. */
    public static final double LEASH = 18.0D;
    public static final float LIFE_TAKEN = 2.0F;
    public static final float LIFE_GIVEN = 1.5F;
    public static final int LIFE_PRICE = 2;
    /** Mana taken from a player a pulse, all of it given. */
    public static final int MANA_TAKEN = 6;
    /** A creature has no pool: its life is wounded and turned to this much mana a pulse. */
    public static final float CREATURE_WOUND = 2.0F;
    public static final int CREATURE_MANA = 3;

    private record Draught(int side, UUID body, long next) {}

    private static final Map<UUID, Draught> DRINKING = new HashMap<>();

    private SiphonService() {}

    public static boolean drinking(ServerPlayer player) {
        return DRINKING.containsKey(player.getUUID());
    }

    public static void press(ServerPlayer player, int side) {
        if (DRINKING.containsKey(player.getUUID()) || (ReadyHands.free(player) & side) == 0) {
            return;
        }
        Entity aimed = KinesisService.entityAt(player, REACH, entity -> entity instanceof LivingEntity living && living.isAlive());
        if (!(aimed instanceof LivingEntity body) || SkillTargets.isOwnedBy(player, body) || body == player) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.siphon_nothing"), true);
            return;
        }
        DRINKING.put(player.getUUID(), new Draught(side, body.getUUID(), player.serverLevel().getGameTime() + PULSE));
        player.level().playSound(null, body.getX(), body.getEyeY(), body.getZ(), MagicalSounds.REAP_REACH.get(), SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    /** A button up ends the draught of its hand; true if it was one. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        Draught draught = DRINKING.get(player.getUUID());
        if (draught == null) {
            return false;
        }
        int side = gesture == KinesisGesture.LEFT_UP ? HandPair.LEFT : gesture == KinesisGesture.RIGHT_UP ? HandPair.RIGHT : 0;
        if (side == draught.side()) {
            DRINKING.remove(player.getUUID());
            return true;
        }
        // The other hand is idle while one drinks.
        return gesture == KinesisGesture.LEFT || gesture == KinesisGesture.RIGHT;
    }

    public static void forget(UUID player) {
        DRINKING.remove(player);
    }

    public static void tick(MinecraftServer server) {
        if (DRINKING.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Draught> entry : List.copyOf(DRINKING.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Draught draught = entry.getValue();
            if (player == null || !ReadyHands.in(player, StanceMode.SIPHON)) {
                DRINKING.remove(entry.getKey());
                continue;
            }
            ServerLevel level = player.serverLevel();
            Entity found = level.getEntity(draught.body());
            if (!(found instanceof LivingEntity body) || !body.isAlive() || body.distanceTo(player) > LEASH || !player.hasLineOfSight(body)) {
                DRINKING.remove(entry.getKey());
                player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.siphon_broken"), true);
                continue;
            }
            stream(level, body, player);
            long now = level.getGameTime();
            if (now < draught.next()) {
                continue;
            }
            DRINKING.put(entry.getKey(), new Draught(draught.side(), draught.body(), now + PULSE));
            if (!drink(player, body, draught.side() == HandPair.LEFT)) {
                DRINKING.remove(entry.getKey());
            }
        }
    }

    /** One pulse; false when the wielder can no longer pay for it. */
    private static boolean drink(ServerPlayer player, LivingEntity body, boolean life) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (life) {
            if (!MagicSinService.spendManaForSkill(player, state, LIFE_PRICE)) {
                player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
                return false;
            }
            SoulWound.hurt(player, body, LIFE_TAKEN, MagicContent.REAP_PULL);
            player.heal(LIFE_GIVEN);
        } else if (body instanceof ServerPlayer other) {
            PlayerMagicState theirs = other.getData(MagicalAttachments.MAGIC_STATE);
            int taken = Math.min(MANA_TAKEN, theirs.mana());
            theirs.setMana(theirs.mana() - taken);
            theirs.sync(other);
            state.addMana(taken);
        } else {
            SoulWound.hurt(player, body, CREATURE_WOUND, MagicContent.REAP_PULL);
            state.addMana(CREATURE_MANA);
        }
        state.sync(player);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), MagicalSounds.REAP_REACH.get(), SoundSource.PLAYERS, 0.35F, life ? 1.6F : 1.9F);
        return true;
    }

    /** Motes running from the body to the wielder's chest. */
    private static void stream(ServerLevel level, LivingEntity body, ServerPlayer player) {
        Vec3 from = body.getBoundingBox().getCenter();
        Vec3 to = player.position().add(0.0D, player.getBbHeight() * 0.6D, 0.0D);
        double t = (level.getGameTime() % PULSE) / (double) PULSE;
        Vec3 at = from.add(to.subtract(from).scale(t));
        level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 1, 0.08D, 0.08D, 0.08D, 0.0D);
        if (level.getGameTime() % 3 == 0) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z, 1, 0.2D, 0.3D, 0.2D, 0.01D);
        }
    }
}
