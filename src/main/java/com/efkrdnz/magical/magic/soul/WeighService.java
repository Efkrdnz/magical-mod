package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulWound;
import com.efkrdnz.magical.magic.soul.SoulWeight.Kind;
import com.efkrdnz.magical.magic.soul.SoulWeight.Reading;
import com.efkrdnz.magical.magic.soul.SoulWeight.Verdict;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Weigh, of the Authority of Soul: the soul under the crosshair is set on a scale for a second, and
 * the scale comes down as hard as it weighs ({@link SoulWeight}). A player weighs their sins, their
 * blood debt and what they have killed; a creature weighs its kind and what it has killed, which is
 * counted here as it happens. The blow is a soul wound, so no armour is in the way of it.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class WeighService {
    public static final double REACH = 32.0D;
    /** Ticks the scale swings before it comes down. */
    public static final int WEIGHING = 20;
    private static final double SLIPS = 48.0D;
    private static final String KILLS = "magical_soul_kills";
    private static final String PLAYER_KILLS = "magical_soul_player_kills";
    private static final List<ResourceLocation> SIN_IDS = List.of(MagicPassiveContent.SIN_PRIDE.id(), MagicPassiveContent.SIN_GREED.id(),
            MagicPassiveContent.SIN_LUST.id(), MagicPassiveContent.SIN_ENVY.id(), MagicPassiveContent.SIN_GLUTTONY.id(),
            MagicPassiveContent.SIN_WRATH.id(), MagicPassiveContent.SIN_SLOTH.id());

    private record Weighing(UUID wielder, LivingEntity body, float weight, float damage, int startedAt) {}

    private static final Map<UUID, Weighing> WEIGHING_NOW = new HashMap<>();

    private WeighService() {}

    /** The press: the soul under the crosshair goes on the scale, paid for once something is there. */
    public static void cast(ServerPlayer player, PlayerMagicState state) {
        if (player == null || WEIGHING_NOW.containsKey(player.getUUID())) {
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
        if (state.isSkillOnCooldown(MagicContent.WEIGH.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return;
        }
        MagicSkillResolvedStats stats = MagicContent.WEIGH.resolve(state.tuningFor(MagicContent.WEIGH.id()));
        if (!MagicSinService.spendManaForSkill(player, state, stats.manaCost())) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        state.setSkillCooldown(MagicContent.WEIGH.id(), stats.cooldownTicks());
        state.sync(player);
        float weight = weigh(body);
        WEIGHING_NOW.put(player.getUUID(), new Weighing(player.getUUID(), body, weight,
                SoulWeight.damage(stats.damage(), weight), player.server.getTickCount()));
        player.serverLevel().playSound(null, body.getX(), body.getEyeY(), body.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    /** What this soul weighs now. */
    public static float weigh(LivingEntity body) {
        return SoulWeight.weigh(read(body));
    }

    static Reading read(LivingEntity body) {
        if (body instanceof ServerPlayer player) {
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            int sins = 0;
            for (ResourceLocation sin : SIN_IDS) {
                if (state.hasPassive(sin)) {
                    sins++;
                }
            }
            float gauge = Math.max(state.prideGauge(), Math.max(state.wrathGauge(), state.slothStillness())) / (float) PlayerMagicState.MAX_SIN_GAUGE;
            float corruption = state.corruption() / (float) PlayerMagicState.MAX_CORRUPTION;
            int playerKills = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS));
            int kills = player.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
            return new Reading(Kind.PLAYER, sins, gauge, corruption, playerKills, kills);
        }
        Kind kind = body instanceof Player ? Kind.PLAYER
                : body instanceof Enemy ? Kind.MONSTER
                : body instanceof NeutralMob ? Kind.NEUTRAL
                : Kind.INNOCENT;
        CompoundTag data = body.getPersistentData();
        return Reading.of(kind, data.getInt(PLAYER_KILLS), data.getInt(KILLS));
    }

    /** A creature that kills is remembered for it. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity killer) || killer instanceof Player || killer.level().isClientSide) {
            return;
        }
        CompoundTag data = killer.getPersistentData();
        data.putInt(KILLS, data.getInt(KILLS) + 1);
        if (event.getEntity() instanceof Player) {
            data.putInt(PLAYER_KILLS, data.getInt(PLAYER_KILLS) + 1);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (WEIGHING_NOW.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (Weighing weighing : List.copyOf(WEIGHING_NOW.values())) {
            ServerPlayer wielder = server.getPlayerList().getPlayer(weighing.wielder());
            LivingEntity body = weighing.body();
            if (wielder == null || !body.isAlive() || body.level() != wielder.level() || body.distanceTo(wielder) > SLIPS) {
                WEIGHING_NOW.remove(weighing.wielder());
                if (wielder != null) {
                    wielder.displayClientMessage(Component.translatable("message.magical.weigh.slipped"), true);
                }
                continue;
            }
            int age = server.getTickCount() - weighing.startedAt();
            ServerLevel level = wielder.serverLevel();
            if (age < WEIGHING) {
                swing(level, wielder, body, weighing.weight(), age / (float) WEIGHING);
            } else {
                WEIGHING_NOW.remove(weighing.wielder());
                judge(level, wielder, body, weighing);
            }
        }
    }

    /** The scale over the body, its pans tipping toward what the soul weighs. */
    private static void swing(ServerLevel level, ServerPlayer wielder, LivingEntity body, float weight, float progress) {
        Vec3 look = body.position().subtract(wielder.position());
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 top = new Vec3(body.getX(), body.getBoundingBox().maxY + 1.0D, body.getZ());
        // The beam settles from level toward the verdict; it wavers while it does.
        float tilt = (weight - 0.5F) * 2.0F * progress + Mth.sin(progress * 18.0F) * 0.25F * (1.0F - progress);
        double reach = 1.1D;
        Vec3 heavy = top.add(right.scale(reach)).add(0.0D, -0.6D * tilt, 0.0D);
        Vec3 light = top.add(right.scale(-reach)).add(0.0D, 0.6D * tilt, 0.0D);
        for (int i = 0; i <= 6; i++) {
            Vec3 at = light.lerp(heavy, i / 6.0D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        for (Vec3 pan : new Vec3[] {heavy, light}) {
            level.sendParticles(ParticleTypes.SOUL, pan.x, pan.y - 0.2D, pan.z, 1, 0.12D, 0.04D, 0.12D, 0.0D);
        }
        level.sendParticles(ParticleTypes.ENCHANT, top.x, top.y + 0.2D, top.z, 2, 0.1D, 0.1D, 0.1D, 0.4D);
        if ((int) (progress * WEIGHING) % 5 == 0) {
            level.playSound(null, top.x, top.y, top.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.5F, 0.6F + progress);
        }
    }

    /** The scale comes down. */
    private static void judge(ServerLevel level, ServerPlayer wielder, LivingEntity body, Weighing weighing) {
        Verdict verdict = Verdict.of(weighing.weight());
        Vec3 at = body.getBoundingBox().getCenter();
        SoulWound.hurt(wielder, body, weighing.damage(), MagicContent.WEIGH);
        if (verdict == Verdict.HEAVY || verdict == Verdict.DAMNED) {
            int strength = verdict == Verdict.DAMNED ? 3 : 1;
            body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, strength));
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, body.getBoundingBox().maxY + 1.0D, at.z, 20 + 10 * strength, 0.4D, 0.2D, 0.4D, 0.08D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, body.getY() + 0.1D, at.z, 24, 0.8D, 0.0D, 0.8D, 0.05D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.5F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.6F, 0.5F);
        } else {
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 14, 0.3D, 0.5D, 0.3D, 0.03D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.4F);
        }
        wielder.displayClientMessage(Component.translatable("message.magical.weigh.result", body.getDisplayName(),
                Component.translatable("message.magical.weigh.verdict." + verdict.name().toLowerCase(Locale.ROOT)),
                String.format(Locale.ROOT, "%.2f", weighing.weight())), true);
    }

    /** A wielder's weighing in progress, or none. */
    public static boolean weighing(ServerPlayer player) {
        return WEIGHING_NOW.containsKey(player.getUUID());
    }

    public static void clear() {
        WEIGHING_NOW.clear();
    }
}
