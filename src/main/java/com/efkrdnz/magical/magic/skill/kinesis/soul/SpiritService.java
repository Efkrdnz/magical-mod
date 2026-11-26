package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.mind.SleeperEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.soul.LeavePose;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.magic.mind.DreamService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisExtras;
import com.efkrdnz.magical.network.SpiritPayload;
import com.efkrdnz.magical.network.SpiritPayload.Stage;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A wielder out of their own body. The player is the spirit: they fly, pass through walls, are not hurt and touch
 * nothing; their body lies where it was ({@link SleeperEntity}) until they are back in it, and what is done to it is
 * done to them. It is all on the player, never on a mount of theirs, and nothing of it outlives the session: where
 * the body lies is written down, so a server that went down under a spirit puts its player back.
 */
public final class SpiritService {
    private static final String HOME_TAG = "magical:spirit_home";
    private static final double DECOY = 32.0D;
    private static final int LOOK_ROUND = 10;

    private static final Map<UUID, Integer> DRAWING = new HashMap<>();
    private static final Map<UUID, Spirit> OUT = new HashMap<>();

    private record Spirit(SleeperEntity body, ServerLevel level, long until) {}

    private SpiritService() {}

    // ---- what others ask ----

    static boolean drawing(ServerPlayer player) {
        return DRAWING.containsKey(player.getUUID());
    }

    public static boolean isOut(ServerPlayer player) {
        return OUT.containsKey(player.getUUID());
    }

    /** The body this spirit left, or null. */
    public static SleeperEntity body(ServerPlayer player) {
        Spirit spirit = OUT.get(player.getUUID());
        return spirit == null ? null : spirit.body();
    }

    public static boolean isBody(SleeperEntity body) {
        return OUT.values().stream().anyMatch(spirit -> spirit.body() == body);
    }

    /** A spirit left everything but its hands behind; says so. */
    public static boolean allowsMagic(ServerPlayer player) {
        if (!isOut(player)) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.spirit_cannot"), true);
        return false;
    }

    // ---- out ----

    /** Both hands at once: into the wielder's own chest, or home. */
    public static void both(ServerPlayer player) {
        if (isOut(player)) {
            home(player, false);
            return;
        }
        if (ReadyHands.free(player) != HandPair.BOTH) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.needs_both"), true);
            return;
        }
        if (UnwakingCapabilities.refuseMovement(player)) {
            return;
        }
        if (!mayLeave(player)) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.cannot_leave"), true);
            return;
        }
        if (player.getData(MagicalAttachments.MAGIC_STATE).isSkillOnCooldown(MagicContent.REAP_LEAVE.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return;
        }
        DRAWING.put(player.getUUID(), 0);
        tell(player, Stage.DRAWING, null, LeavePose.TICKS);
        sound(player, player.getBoundingBox().getCenter(), MagicalSounds.REAP_REACH.get(), 0.9F, 0.7F);
    }

    private static boolean mayLeave(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !DreamService.isDream(player)
                && !player.level().dimension().equals(SpacePocketService.POCKET_DIMENSION) && !TowerGuard.forbidsMagic(player);
    }

    /** A button up while they draw lets go. */
    static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        if (!drawing(player)) {
            return false;
        }
        if (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP) {
            stopDrawing(player);
        }
        return true;
    }

    private static void stopDrawing(ServerPlayer player) {
        if (DRAWING.remove(player.getUUID()) != null) {
            tell(player, Stage.NONE, null, 0);
        }
    }

    /** Out of the body now; false where the world will not have the body lie there. */
    public static boolean leave(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SleeperEntity body = SleeperEntity.of(player);
        if (!level.addFreshEntity(body)) {
            return false;
        }
        MagicSkillResolvedStats stats = stats(player);
        OUT.put(player.getUUID(), new Spirit(body, level, level.getGameTime() + stats.durationTicks()));
        Spirits.set(false, player.getUUID(), true);
        remember(player);
        fly(player);
        player.stopUsingItem();
        Vec3 chest = ReapService.chest(body);
        KinesisService.impel(player, player.getLookAngle().scale(0.25D).add(0.0D, 0.22D, 0.0D));
        level.sendParticles(ParticleTypes.SOUL, chest.x, chest.y, chest.z, 20, 0.25D, 0.45D, 0.25D, 0.04D);
        sound(player, chest, MagicalSounds.REAP_LEAVE.get(), 1.2F, 1.0F);
        ApexQuake.shake(level, chest, 0.2D, 8.0D, 8);
        tell(player, Stage.OUT, body, stats.durationTicks());
        player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.left", stats.durationTicks() / 20), true);
        decoy(player, body);
        return true;
    }

    private static void fly(ServerPlayer player) {
        if (!player.getAbilities().mayfly || !player.getAbilities().flying) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        player.setForcedPose(Pose.STANDING);
        player.fallDistance = 0.0F;
    }

    private static void remember(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        player.getPersistentData().put(HOME_TAG, tag);
    }

    /** What was after the wielder is after what it can still see. */
    private static void decoy(ServerPlayer player, SleeperEntity body) {
        for (Mob mob : Bodies.of(player.serverLevel(), Mob.class, body.getBoundingBox().inflate(DECOY), mob -> mob.getTarget() == player)) {
            mob.setTarget(body);
        }
    }

    // ---- home ----

    public static void home(ServerPlayer player, boolean struck) {
        Spirit spirit = OUT.remove(player.getUUID());
        if (spirit == null) {
            return;
        }
        SleeperEntity body = spirit.body();
        settle(player);
        player.teleportTo(spirit.level(), body.getX(), body.getY(), body.getZ(), Set.of(), body.getYRot(), player.getXRot(), true);
        for (Mob mob : Bodies.of(spirit.level(), Mob.class, body.getBoundingBox().inflate(DECOY), mob -> mob.getTarget() == body)) {
            mob.setTarget(player);
        }
        body.discard();
        Vec3 chest = ReapService.chest(player);
        spirit.level().sendParticles(ParticleTypes.SOUL, chest.x, chest.y, chest.z, 14, 0.25D, 0.4D, 0.25D, 0.02D);
        sound(player, chest, MagicalSounds.REAP_HOME.get(), 1.1F, 0.8F);
        tell(player, Stage.HOME, null, 0);
        player.displayClientMessage(Component.translatable(struck ? "message.magical.kinesis.reap.struck" : "message.magical.kinesis.reap.home"), true);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setSkillCooldown(MagicContent.REAP_LEAVE.id(), stats(player).cooldownTicks());
        state.sync(player);
    }

    /** As they were before: what their game mode gives them, and no more. */
    private static void settle(ServerPlayer player) {
        Spirits.set(false, player.getUUID(), false);
        player.getPersistentData().remove(HOME_TAG);
        player.noPhysics = false;
        player.setForcedPose(null);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        boolean flying = player.isCreative();
        player.gameMode.getGameModeForPlayer().updatePlayerAbilities(player.getAbilities());
        player.getAbilities().flying |= flying;
        player.onUpdateAbilities();
    }

    /** Dead, or leaving: there is no body to go back to, or no time to. */
    static void end(ServerPlayer player, boolean comesHome) {
        DRAWING.remove(player.getUUID());
        if (comesHome) {
            home(player, false);
            return;
        }
        Spirit spirit = OUT.remove(player.getUUID());
        if (spirit != null) {
            spirit.body().discard();
            settle(player);
            tell(player, Stage.NONE, null, 0);
        }
    }

    static void clear(MinecraftServer server) {
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            end(player, true);
        }
        DRAWING.clear();
        OUT.clear();
        Spirits.clear(false);
    }

    /** At login: a spirit the server went down under is put back in its body. */
    static void recover(ServerPlayer player) {
        if (!player.getPersistentData().contains(HOME_TAG)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(HOME_TAG);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel level = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        Vec3 at = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        settle(player);
        if (level != null && Double.isFinite(at.x) && Double.isFinite(at.y) && Double.isFinite(at.z)) {
            player.teleportTo(level, at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), true);
        }
    }

    /** True for a blow on the body of a spirit, which has been brought home to it. */
    public static boolean struck(SleeperEntity body, DamageSource source, float amount) {
        for (Map.Entry<UUID, Spirit> entry : OUT.entrySet()) {
            Spirit spirit = entry.getValue();
            if (spirit.body() != body) {
                continue;
            }
            ServerPlayer player = spirit.level().getServer().getPlayerList().getPlayer(entry.getKey());
            if (player != null && amount > 0.0F && source.getEntity() != player) {
                home(player, true);
                player.invulnerableTime = 0;
                player.hurtServer(spirit.level(), source, amount);
            }
            return true;
        }
        return false;
    }

    // ---- the tick ----

    static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Integer> entry : List.copyOf(DRAWING.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                DRAWING.remove(entry.getKey());
            } else if (!mayLeave(player) || !ReadyHands.reaping(player)) {
                stopDrawing(player);
            } else if (entry.getValue() + 1 < LeavePose.TICKS) {
                DRAWING.put(entry.getKey(), entry.getValue() + 1);
            } else {
                DRAWING.remove(entry.getKey());
                if (!pays(player) || !leave(player)) {
                    tell(player, Stage.NONE, null, 0);
                }
            }
        }
        for (UUID id : List.copyOf(OUT.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                Spirit spirit = OUT.remove(id);
                spirit.body().discard();
                Spirits.set(false, id, false);
            } else {
                tick(player, OUT.get(id));
            }
        }
    }

    /** The clock runs from coming home, so it is set there. */
    private static boolean pays(ServerPlayer player) {
        return TelekinesisExtras.payFor(player, player.getData(MagicalAttachments.MAGIC_STATE), MagicContent.REAP_LEAVE);
    }

    private static void tick(ServerPlayer player, Spirit spirit) {
        if (!player.isAlive()) {
            end(player, false);
            return;
        }
        double apart = player.level() == spirit.level() ? player.position().distanceTo(spirit.body().position()) : Double.MAX_VALUE;
        boolean stays = apart < SoulMath.TORN && !spirit.body().isRemoved() && spirit.level().getGameTime() < spirit.until()
                && KinesisService.authority(player.getData(MagicalAttachments.MAGIC_STATE)) == HandBond.SOUL
                && !player.isSpectator() && !player.isPassenger() && !TowerGuard.forbidsMagic(player);
        if (!stays) {
            home(player, false);
            return;
        }
        fly(player);
        Vec3 pull = SoulMath.tether(player.position(), spirit.body().position());
        if (pull.lengthSqr() > 0.0D) {
            KinesisService.impel(player, pull);
        }
        if (player.tickCount % LOOK_ROUND == 0) {
            decoy(player, spirit.body());
        }
    }

    // ---- telling ----

    private static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.REAP_LEAVE.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.REAP_LEAVE.id()));
    }

    private static void tell(ServerPlayer player, Stage stage, SleeperEntity body, int ticks) {
        if (!player.hasDisconnected()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload(player, stage, body, ticks));
        }
    }

    private static SpiritPayload payload(ServerPlayer player, Stage stage, SleeperEntity body, int ticks) {
        return new SpiritPayload(player.getId(), player.getUUID(), stage.ordinal(), body == null ? -1 : body.getId(), ticks);
    }

    /** Somebody has just come to see this player. */
    static void seen(ServerPlayer viewer, ServerPlayer player) {
        Spirit spirit = OUT.get(player.getUUID());
        if (spirit != null) {
            PacketDistributor.sendToPlayer(viewer, payload(player, Stage.OUT, spirit.body(),
                    (int) Math.max(0L, spirit.until() - spirit.level().getGameTime())));
        }
    }

    private static void sound(ServerPlayer player, Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Whom a mob that would hunt this hunts instead: the body of a spirit, or nobody. */
    static LivingEntity instead(LivingEntity hunted) {
        if (!(hunted instanceof ServerPlayer player) || !isOut(player)) {
            return hunted;
        }
        SleeperEntity body = body(player);
        return body == null || body.isRemoved() ? null : body;
    }
}
