package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound;
import com.efkrdnz.magical.magic.soul.SoulWeight.Verdict;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Soul Lantern (Weigh + Lantern Brand, a Magic Originator's, kept with the Authority of Soul): a soul
 * lantern hung where the wielder looks for the skill's duration. Every enemy within {@link #RADIUS} of it
 * glows for everybody; a heavy soul is slowed, and the damned are burned a little each second by their
 * weight. One lantern a wielder; another replaces it. The lantern is a vanilla block display, tagged,
 * never kept: one a save brings back is taken away as it joins.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class LanternService {
    public static final double RADIUS = 10.0D;
    public static final double REACH = 16.0D;
    public static final int EVERY = 10;
    public static final String TAG = "magical_soul_lantern";
    /** What the damned take of the base each second. */
    private static final float DAMNED_SHARE = 0.2F;

    private record Lantern(UUID wielder, Entity display, Vec3 at, int until, float base) {}

    private static final Map<UUID, Lantern> HUNG = new HashMap<>();

    private LanternService() {}

    public static void cast(ServerPlayer player, PlayerMagicState state) {
        if (player == null) {
            return;
        }
        MagicSkillResolvedStats stats = SoulCasts.pay(player, state, MagicContent.SOUL_LANTERN);
        if (stats == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = where(player);
        Lantern old = HUNG.remove(player.getUUID());
        if (old != null) {
            old.display().discard();
        }
        Entity display = display(level, at);
        if (display == null) {
            return;
        }
        HUNG.put(player.getUUID(), new Lantern(player.getUUID(), display, at.add(0.0D, 0.4D, 0.0D),
                player.server.getTickCount() + stats.durationTicks(), stats.damage()));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** Where it hangs: a little short of the block looked at, else as far as the look reaches; raised off the floor. */
    static Vec3 where(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(REACH));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(player.getLookAngle().scale(0.6D));
        return new Vec3(at.x, Math.max(at.y, player.getY()) + 0.5D, at.z);
    }

    private static Entity display(ServerLevel level, Vec3 at) {
        try {
            CompoundTag tag = TagParser.parseTag("{id:\"minecraft:block_display\",block_state:{Name:\"minecraft:soul_lantern\"},"
                    + "brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                    + "translation:[-0.5f,0f,-0.5f],scale:[1f,1f,1f]},Tags:[\"" + TAG + "\"]}");
            Entity display = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.COMMAND, entity -> {
                entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                return entity;
            });
            return display != null && level.addFreshEntity(display) ? display : null;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
            return null;
        }
    }

    /** Whether this wielder has a lantern hung. */
    public static boolean hung(ServerPlayer player) {
        return HUNG.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (HUNG.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Lantern lantern : List.copyOf(HUNG.values())) {
            ServerPlayer wielder = server.getPlayerList().getPlayer(lantern.wielder());
            Entity display = lantern.display();
            if (wielder == null || now >= lantern.until() || display.isRemoved() || display.level() != wielder.level()) {
                HUNG.remove(lantern.wielder());
                display.discard();
                continue;
            }
            ServerLevel level = wielder.serverLevel();
            Vec3 at = lantern.at();
            if (now % 4 == 0) {
                level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.3D, at.z, 1, 0.15D, 0.1D, 0.15D, 0.01D);
            }
            if (now % 20 == 0) {
                ring(level, at);
            }
            if (now % EVERY != 0) {
                continue;
            }
            for (LivingEntity body : SoulCasts.enemies(wielder, 64.0D, 64)) {
                if (body.position().distanceTo(at) > RADIUS || SkillTargets.isOwnedBy(wielder, body)) {
                    continue;
                }
                body.addEffect(new MobEffectInstance(MobEffects.GLOWING, EVERY * 3, 0, false, false));
                Verdict verdict = Verdict.of(WeighService.weigh(body));
                if (verdict == Verdict.HEAVY || verdict == Verdict.DAMNED) {
                    body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EVERY * 3, verdict == Verdict.DAMNED ? 2 : 1, false, true));
                }
                if (verdict == Verdict.DAMNED && now % 20 == 0) {
                    SoulWound.hurt(wielder, body, SoulWeight.damage(lantern.base() * DAMNED_SHARE, WeighService.weigh(body)), MagicContent.SOUL_LANTERN);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, body.getX(), body.getEyeY(), body.getZ(), 4, 0.2D, 0.2D, 0.2D, 0.01D);
                }
            }
        }
    }

    /** Its light on the ground, round where it reaches. */
    private static void ring(ServerLevel level, Vec3 at) {
        double y = at.y - 1.0D;
        for (int i = 0; i < 32; i++) {
            float angle = i * Mth.TWO_PI / 32.0F;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x + Mth.cos(angle) * RADIUS, y, at.z + Mth.sin(angle) * RADIUS, 1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
    }

    /** A lantern a save brought back has no wielder: it goes. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (!event.getLevel().isClientSide && event.loadedFromDisk() && entity.getTags().contains(TAG)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        HUNG.values().forEach(lantern -> lantern.display().discard());
        HUNG.clear();
    }

    public static void clear() {
        HUNG.values().forEach(lantern -> lantern.display().discard());
        HUNG.clear();
    }
}
