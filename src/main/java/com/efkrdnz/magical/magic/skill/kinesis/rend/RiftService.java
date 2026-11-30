package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.lacuna.LacunaGlobeEntity;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.SpaceWalkerSeals;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.rend.RiftRules;
import com.efkrdnz.magical.magic.mind.DreamService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.network.RiftPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.phys.EntityHitResult;

/**
 * The Rift, the hands of Space in their Rift mode ({@link RiftRules}). A button steps the wielder through
 * into a plane laid over the world; there, the left pulls what is looked at in after them and the right
 * steps back out. Nothing of the world touches what is in a rift and nothing in it touches the world, so
 * a fight pulled in is fought alone, and the world goes on round it unseen. Staying costs mana every
 * second. Refused where nothing may be taken in or out - a sealed dimension, a dream, a pocket room, the
 * tower - and in a boss's arena, and left the moment the wielder is somewhere it is refused. Never saved:
 * a logout, a death or a change of dimension ends it.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class RiftService {

    /** One rift: its wielder, where it is, and who was pulled in after them, with when each is let go. */
    private static final class Rift {
        final UUID wielder;
        final ResourceKey<Level> level;
        final Map<UUID, Long> pulled = new LinkedHashMap<>();

        Rift(UUID wielder, ResourceKey<Level> level) {
            this.wielder = wielder;
            this.level = level;
        }
    }

    private static final Map<UUID, Rift> RIFTS = new HashMap<>();
    /** Body to the wielder whose rift it is in. */
    private static final Map<UUID, UUID> PLANE = new HashMap<>();
    private static final Map<UUID, Long> COOLING = new HashMap<>();
    private static final Set<ResourceKey<Level>> DIRTY = new HashSet<>();

    private RiftService() {}

    // ---- what others ask ----

    /** The rift a body is in, named by its wielder, or null for the world. */
    public static UUID plane(Entity entity) {
        return entity == null || PLANE.isEmpty() ? null : PLANE.get(entity.getUUID());
    }

    /** Whether these two may hurt or hunt each other. */
    public static boolean touch(Entity one, Entity other) {
        return PLANE.isEmpty() || RiftRules.touch(plane(one), plane(other));
    }

    public static boolean inRift(Entity entity) {
        return plane(entity) != null;
    }

    // ---- the buttons ----

    /** A button in Rift mode: out in the world it steps in; inside, the left pulls in, the right steps out. */
    public static void press(ServerPlayer player, int side) {
        Rift rift = RIFTS.get(player.getUUID());
        if (rift == null) {
            enter(player);
        } else if (side == HandPair.LEFT) {
            pull(player, rift);
        } else {
            leave(player.getServer(), player.getUUID(), true);
        }
    }

    /** Why a rift may not be here, or null. */
    private static Component refusal(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (SpaceWalkerSeals.isSealed(level.dimension()) || DreamService.isDream(player)
                || level.dimension().equals(SpacePocketService.POCKET_DIMENSION) || TowerGuard.forbidsMagic(player)) {
            return Component.translatable("message.magical.kinesis.rift.sealed");
        }
        if (LacunaGlobeEntity.holding(player) != null || UnwakingCapabilities.refuseMovement(player)) {
            return Component.translatable("message.magical.kinesis.rift.arena");
        }
        return null;
    }

    private static float costScale(ServerPlayer player) {
        return CrackService.stats(player, MagicContent.REND_TEAR).costScale();
    }

    private static boolean pay(ServerPlayer player, int base) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(player, state, RiftRules.price(base, costScale(player)))) {
            return false;
        }
        state.sync(player);
        return true;
    }

    private static void enter(ServerPlayer player) {
        Component refused = refusal(player);
        long now = player.serverLevel().getGameTime();
        if (refused == null && COOLING.getOrDefault(player.getUUID(), 0L) > now) {
            refused = Component.translatable("message.magical.skill_cooling");
        }
        if (refused == null && !pay(player, RiftRules.ENTER)) {
            refused = Component.translatable("message.magical.not_enough_mana");
        }
        if (refused != null) {
            player.displayClientMessage(refused, true);
            return;
        }
        Rift rift = new Rift(player.getUUID(), player.level().dimension());
        RIFTS.put(player.getUUID(), rift);
        PLANE.put(player.getUUID(), player.getUUID());
        COOLING.put(player.getUUID(), now + RiftRules.COOLDOWN);
        forgetHunters(player.serverLevel(), player);
        crossing(player.serverLevel(), player, true);
        player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.entered"), true);
        DIRTY.add(rift.level);
    }

    private static void pull(ServerPlayer player, Rift rift) {
        LivingEntity body = aimed(player);
        if (body == null) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.nothing"), true);
            return;
        }
        if (anchored(body) || SkillTargets.isOwnedBy(player, body) || PLANE.containsKey(body.getUUID())
                || body instanceof Player other && (other.isCreative() || other.isSpectator())) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.holds_fast"), true);
            return;
        }
        if (rift.pulled.size() >= RiftRules.MOST_PULLED) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.full"), true);
            return;
        }
        if (!pay(player, RiftRules.PULL)) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        long until = player.serverLevel().getGameTime() + RiftRules.pulledFor(body instanceof Player);
        rift.pulled.put(body.getUUID(), until);
        PLANE.put(body.getUUID(), player.getUUID());
        forgetHunters(player.serverLevel(), body);
        if (body instanceof Mob mob) {
            mob.setTarget(player);
        }
        if (body instanceof ServerPlayer other) {
            other.displayClientMessage(Component.translatable("message.magical.kinesis.rift.pulled_in"), true);
        }
        crossing(player.serverLevel(), body, true);
        DIRTY.add(rift.level);
    }

    /** The living body nearest the middle of the look, within reach and in sight. */
    private static LivingEntity aimed(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB box = player.getBoundingBox().expandTowards(look.scale(RiftRules.REACH)).inflate(2.0D);
        LivingEntity best = null;
        double nearest = RiftRules.AIM;
        for (LivingEntity body : Bodies.of(player.serverLevel(), LivingEntity.class, box, LivingEntity::isAlive)) {
            if (body == player) {
                continue;
            }
            Vec3 to = body.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance > RiftRules.REACH || distance < 1.0E-3D) {
                continue;
            }
            double off = Math.acos(Math.max(-1.0D, Math.min(1.0D, to.normalize().dot(look))));
            if (off < nearest && player.hasLineOfSight(body)) {
                nearest = off;
                best = body;
            }
        }
        return best;
    }

    /** A boss, or something that is not anybody's to move. */
    private static boolean anchored(Entity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES) || entity instanceof EnderDragon || entity instanceof MagicOpponentEntity
                || entity instanceof TrainingDummyEntity || UnwakingCapabilities.controlled(entity)
                || entity instanceof com.efkrdnz.magical.boss.lacuna.LacunaEntity;
    }

    /** Out of the rift: the wielder and everything pulled in after them. */
    public static void leave(MinecraftServer server, UUID wielder, boolean said) {
        Rift rift = RIFTS.remove(wielder);
        if (rift == null) {
            return;
        }
        PLANE.remove(wielder);
        ServerLevel level = server == null ? null : server.getLevel(rift.level);
        for (UUID id : rift.pulled.keySet()) {
            PLANE.remove(id);
            Entity body = level == null ? null : level.getEntity(id);
            if (body != null) {
                crossing(level, body, false);
            }
        }
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(wielder);
        if (player != null) {
            if (player.level().dimension().equals(rift.level)) {
                crossing(player.serverLevel(), player, false);
            }
            if (said) {
                player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.left"), true);
            }
        }
        DIRTY.add(rift.level);
    }

    /** Nothing that was hunting this body across the planes goes on hunting it. */
    private static void forgetHunters(ServerLevel level, LivingEntity body) {
        for (Mob mob : Bodies.of(level, Mob.class, body.getBoundingBox().inflate(48.0D), mob -> mob.getTarget() == body)) {
            if (!touch(mob, body)) {
                mob.setTarget(null);
            }
        }
    }

    private static void crossing(ServerLevel level, Entity body, boolean in) {
        Vec3 at = body.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 40, body.getBbWidth() * 0.6D, body.getBbHeight() * 0.4D,
                body.getBbWidth() * 0.6D, 0.08D);
        level.playSound(null, at.x, at.y, at.z, in ? MagicalSounds.REND_OPEN.get() : MagicalSounds.REND_SHUT.get(), SoundSource.PLAYERS,
                0.9F, in ? 0.6F : 1.3F);
    }

    // ---- the tick ----

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!RIFTS.isEmpty()) {
            for (Rift rift : new ArrayList<>(RIFTS.values())) {
                tick(server, rift);
            }
        }
        if (!DIRTY.isEmpty()) {
            for (ResourceKey<Level> key : List.copyOf(DIRTY)) {
                ServerLevel level = server.getLevel(key);
                if (level != null) {
                    PacketDistributor.sendToPlayersInDimension(level, payload(level));
                }
            }
            DIRTY.clear();
        }
    }

    private static void tick(MinecraftServer server, Rift rift) {
        ServerPlayer player = server.getPlayerList().getPlayer(rift.wielder);
        ServerLevel level = server.getLevel(rift.level);
        if (player == null || level == null || !player.isAlive() || player.level() != level) {
            leave(server, rift.wielder, false);
            return;
        }
        if (refusal(player) != null || !com.efkrdnz.magical.magic.skill.kinesis.ReadyHands.in(player, com.efkrdnz.magical.magic.kinesis.StanceMode.RIFT)) {
            // Somewhere a rift may not be, or the hands that hold it open are put away or turned to something else.
            leave(server, rift.wielder, true);
            return;
        }
        long now = level.getGameTime();
        if (now % 20L == 0L && !pay(player, RiftRules.UPKEEP)) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rift.spent"), true);
            leave(server, rift.wielder, false);
            return;
        }
        boolean changed = rift.pulled.entrySet().removeIf(entry -> {
            Entity body = level.getEntity(entry.getKey());
            boolean over = body == null || !body.isAlive() || now >= entry.getValue();
            if (over) {
                PLANE.remove(entry.getKey());
                if (body != null) {
                    crossing(level, body, false);
                }
            }
            return over;
        });
        if (changed) {
            DIRTY.add(rift.level);
        }
        if (now % 10L == 0L) {
            // What was pulled in fights what pulled it in, and nothing outside goes on hunting what is in.
            for (UUID id : rift.pulled.keySet()) {
                if (level.getEntity(id) instanceof Mob mob && (mob.getTarget() == null || !touch(mob, mob.getTarget()))) {
                    mob.setTarget(player);
                }
            }
            forgetHunters(level, player);
            if (now % 40L == 0L) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(), 4, 0.3D, 0.6D, 0.3D, 0.02D);
            }
        }
    }

    private static RiftPayload payload(ServerLevel level) {
        List<RiftPayload.Member> members = new ArrayList<>();
        for (Map.Entry<UUID, UUID> entry : PLANE.entrySet()) {
            Entity body = level.getEntity(entry.getKey());
            Entity wielder = level.getEntity(entry.getValue());
            if (body != null && wielder != null) {
                members.add(new RiftPayload.Member(body.getId(), wielder.getId()));
            }
        }
        return new RiftPayload(members);
    }

    // ---- the planes kept apart ----

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (PLANE.isEmpty()) {
            return;
        }
        Entity from = event.getSource().getEntity() != null ? event.getSource().getEntity() : event.getSource().getDirectEntity();
        if (from != null && !touch(from, event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (!PLANE.isEmpty() && event.getNewAboutToBeSetTarget() != null && !touch(event.getEntity(), event.getNewAboutToBeSetTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!PLANE.isEmpty() && event.getRayTraceResult() instanceof EntityHitResult hit) {
            Entity shooter = event.getProjectile().getOwner() != null ? event.getProjectile().getOwner() : event.getProjectile();
            if (!touch(shooter, hit.getEntity())) {
                // It passes through: the two are not in the same world.
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        leave(event.getEntity().getServer(), event.getEntity().getUUID(), false);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        leave(event.getEntity().getServer(), event.getEntity().getUUID(), true);
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload(player.serverLevel()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload(player.serverLevel()));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        leave(event.getEntity().getServer(), event.getEntity().getUUID(), false);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        RIFTS.clear();
        PLANE.clear();
        COOLING.clear();
        DIRTY.clear();
    }

    /** For a test: forgets every rift with no word to anyone. */
    public static void clear() {
        RIFTS.clear();
        PLANE.clear();
        COOLING.clear();
    }

    /** For a test or a command: whether this wielder's cooldown is passed. */
    public static void cool(UUID wielder) {
        COOLING.remove(wielder);
    }
}
