package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexSurface;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.CircleStack;
import com.efkrdnz.magical.magic.apex.DiscRings;
import com.efkrdnz.magical.magic.apex.FinalJudgement;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.magic.visual.sigil.Sigil;
import com.efkrdnz.magical.magic.visual.sigil.SigilInk;
import com.efkrdnz.magical.magic.visual.sigil.SigilMark;
import com.efkrdnz.magical.magic.visual.sigil.Sigils;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalParticles;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Judgement: five seals light in the sky from the top of the world down, a white pillar falls through
 * them onto what was aimed at, and for ten seconds the land round it burns outward to the rim. The
 * entity stands at the anchor and carries every rule of the cast; the column is one vertical
 * {@link CircleStack}, the numbers are {@link FinalJudgement}.
 *
 * <p>Synced: the caster's yaw (which way the seals turn), the radius, the tempo and the top; everything
 * else a client draws - the clock, the core, the heat front - follows from those and the timeline tick.
 * Never saved: a cast lives only as long as its {@link ApexCast}.
 *
 * <p>Nothing digs. The heat walks the surface outward ring by ring through {@link ApexSurface}, a
 * column at a time, and whatever it has not reached when the Sentence ends is dropped and counted.
 */
public class FinalJudgementEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(FinalJudgementEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(FinalJudgementEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(FinalJudgementEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOP = SynchedEntityData.defineId(FinalJudgementEntity.class, EntityDataSerializers.FLOAT);

    public static final ResourceLocation ARRAIGNED = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "final_judgement_arraigned");
    public static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "final_judgement_channel");
    /** A mob caught by the blast ring is thrown this hard away from the core, more with the heat. */
    private static final double BLAST_THROW = 0.4D;
    private static final double BLAST_THROW_HEAT = 1.2D;

    private UUID lockUuid;
    private float damage;
    private int cooldown;
    private long seed;
    private Vec3 fixed;
    private final ArrayDeque<Vec3> casterTrail = new ArrayDeque<>();
    private final Set<UUID> arraigned = new HashSet<>();
    private final Set<UUID> blasted = new HashSet<>();
    private final Map<UUID, Integer> scorchShed = new HashMap<>();
    private int heatIndex;
    private FinalJudgement.Times times;

    public FinalJudgementEntity(EntityType<? extends FinalJudgementEntity> type, Level level) {
        super(type, level);
    }

    /**
     * A cast at {@code anchor} (feet height), hunting {@code lock} when it is not null. Null when
     * {@link ApexService} refuses it; the caster has already been told why.
     */
    public static FinalJudgementEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 anchor, LivingEntity lock) {
        ServerLevel level = caster.serverLevel();
        FinalJudgementEntity judgement = new FinalJudgementEntity(MagicalEntities.FINAL_JUDGEMENT.get(), level);
        judgement.setPos(anchor.x, anchor.y, anchor.z);
        double radius = FinalJudgement.castRadius(ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        double tempo = ApexScale.tempo(stats.tuning().speed());
        judgement.entityData.set(YAW, caster.getYRot());
        judgement.entityData.set(RADIUS, (float) radius);
        judgement.entityData.set(TEMPO, (float) tempo);
        judgement.entityData.set(TOP, (float) Math.max(anchor.y + 32.0D, FinalJudgement.top(level.getMaxY())));
        judgement.damage = stats.damage();
        judgement.cooldown = stats.cooldownTicks();
        judgement.seed = caster.getRandom().nextLong();
        judgement.lockUuid = lock == null ? null : lock.getUUID();
        judgement.bind(caster, stats.definition());
        if (ApexService.begin(judgement, caster, stats.definition(), judgement.times().timeline(), FinalJudgement.editCap(radius)) == null) {
            return null;
        }
        int rings = Mth.ceil(radius);
        ApexService.prepare(() -> DiscRings.of(rings));
        return judgement;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(YAW, 0.0F);
        builder.define(RADIUS, (float) FinalJudgement.RADIUS_BASE);
        builder.define(TEMPO, 1.0F);
        builder.define(TOP, 0.0F);
    }

    public float casterYaw() {
        return entityData.get(YAW);
    }

    public double radius() {
        return entityData.get(RADIUS);
    }

    public double tempo() {
        return entityData.get(TEMPO);
    }

    public double top() {
        return entityData.get(TOP);
    }

    /** The cast's clock, from its synced tempo. */
    public FinalJudgement.Times times() {
        double tempo = tempo();
        if (times == null || times.tempo() != tempo) {
            times = FinalJudgement.times(tempo);
        }
        return times;
    }

    public double coreRadius(int tick) {
        return FinalJudgement.coreRadius(radius(), times(), tick);
    }

    /** How far the heat has burnt out from the axis at a tick. */
    public double front(int tick) {
        return FinalJudgement.front(radius(), coreRadius(tick), times(), tick);
    }

    /** The column as it stands now, anchored on this entity. Server and client build it the same way. */
    public CircleStack stack() {
        return new CircleStack(position(), top(), radius());
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        return t >= times().counterFrom() && t < times().counterUntil();
    }

    /** The seals are meant to be seen across the land the Sentence burns. */
    public static final double RENDER_DISTANCE = 512.0D;

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = ApexService.cast(this);
        if (cast == null || !(owner() instanceof ServerPlayer caster) || caster.level() != level) {
            discard();
            return;
        }
        FinalJudgement.Times times = times();
        int t = timelineTick();
        if (t >= times.total()) {
            end(level);
            discard();
            return;
        }
        if (t < times.verdict() && interrupted(caster)) {
            PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
            state.setSkillCooldown(skillId(), cooldown / 2);
            state.sync(caster);
            caster.displayClientMessage(Component.translatable("message.magical.apex.interrupted"), true);
            discard();
            return;
        }
        follow(level, t, times);
        CircleStack stack = stack();
        List<LivingEntity> victims = cast.victims(zone());
        verdict(level, caster, stack, victims, t, times);
        offerCounter(cast, stack, victims, t, times);
        if (t == times.impact()) {
            impact(level, caster, stack, victims);
        }
        if (t >= times.impact() && t <= times.sentenceEnd()) {
            blast(caster, victims, t, times);
        }
        if (t > times.impact() && t <= times.sentenceEnd()) {
            sentence(level, caster, cast, stack, victims, t, times);
        }
        if (t >= times.impact() && t < times.sentenceEnd()) {
            scorch(level, cast.terrain(), t);
        }
        if (t == times.sentenceEnd()) {
            dropUnwritten(level, cast.terrain());
        }
        if (t >= times.sentenceEnd()) {
            silence(level, stack, t, times);
        }
        sound(level, t, times);
    }

    // ------------------------------------------------------------------ the anchor

    private LivingEntity lock(ServerLevel level) {
        return lockUuid != null && level.getEntity(lockUuid) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /** A lock follows its body until 20 ticks before the Verdict ends, then fixes; in the Sentence the pillar walks after it, 12 blocks at most. */
    private void follow(ServerLevel level, int t, FinalJudgement.Times times) {
        if (t >= times.lockUntil() && fixed == null) {
            fixed = position();
        }
        LivingEntity lock = lock(level);
        if (lock == null) {
            return;
        }
        double step;
        if (t < times.lockUntil()) {
            step = FinalJudgement.LOCK_FOLLOW;
        } else if (t > times.impact() && t < times.sentenceEnd()) {
            step = FinalJudgement.WALK;
        } else {
            return;
        }
        Vec3 toward = new Vec3(lock.getX() - getX(), 0.0D, lock.getZ() - getZ());
        double distance = toward.length();
        if (distance < 1.0E-3D) {
            return;
        }
        Vec3 next = position().add(toward.scale(Math.min(step, distance) / distance));
        if (fixed != null && next.subtract(fixed).horizontalDistance() > FinalJudgement.WALK_MAX) {
            return;
        }
        setPos(next.x, getY(), next.z);
    }

    /** Death, silence, sleep, or the caster knocked three blocks inside ten ticks, while the Verdict is read. */
    private boolean interrupted(ServerPlayer caster) {
        if (!caster.isAlive() || MagicStatusService.has(caster, MagicStatus.SILENCED) || MagicStatusService.has(caster, MagicStatus.ASLEEP)) {
            return true;
        }
        casterTrail.addLast(caster.position());
        while (casterTrail.size() > FinalJudgement.INTERRUPT_WINDOW) {
            casterTrail.removeFirst();
        }
        return casterTrail.getFirst().distanceTo(caster.position()) > FinalJudgement.INTERRUPT_DISTANCE;
    }

    // ------------------------------------------------------------------ zones

    /** The box the victims are found in: the whole of R, from under the anchor to the top. */
    private AABB zone() {
        double reach = radius() + 1.0D;
        return new AABB(getX() - reach, getY() - FinalJudgement.CORE_BELOW, getZ() - reach,
                getX() + reach, top(), getZ() + reach);
    }

    private boolean inCore(CircleStack stack, LivingEntity body, int t) {
        return stack.capsuleContains(body.getBoundingBox().getCenter(), coreRadius(t), FinalJudgement.CORE_BELOW);
    }

    private double across(LivingEntity body) {
        return Math.hypot(body.getX() - getX(), body.getZ() - getZ());
    }

    // ------------------------------------------------------------------ the Verdict

    private void verdict(ServerLevel level, ServerPlayer caster, CircleStack stack, List<LivingEntity> victims, int t, FinalJudgement.Times times) {
        boolean reading = t < times.verdict();
        slow(caster, CHANNEL, reading ? FinalJudgement.CHANNEL : 1.0D);
        Set<UUID> now = new HashSet<>();
        if (reading) {
            for (LivingEntity body : victims) {
                if (inCore(stack, body, t)) {
                    now.add(body.getUUID());
                    slow(body, ARRAIGNED, FinalJudgement.ARRAIGNED);
                }
            }
            if (t % 10 == 3) {
                SigilMark mark = SigilMark.of(Sigil.SUN, Sigil.FEATHER, Sigil.CROWN).ink(SigilInk.GOLD);
                Sigils.rise(level, position(), coreRadius(t), mark, 6);
                Sigils.rise(level, position(), radius(), mark, 24);
            }
        }
        for (UUID id : arraigned) {
            if (!now.contains(id) && level.getEntity(id) instanceof LivingEntity body) {
                slow(body, ARRAIGNED, 1.0D);
            }
        }
        arraigned.clear();
        arraigned.addAll(now);
    }

    /** A transient speed multiplier; 1 takes it off. Synced, so a slowed player feels it. */
    private static void slow(LivingEntity body, ResourceLocation id, double multiplier) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (multiplier >= 1.0D) {
            if (speed.getModifier(id) != null) {
                speed.removeModifier(id);
            }
            return;
        }
        AttributeModifier current = speed.getModifier(id);
        if (current == null || current.amount() != multiplier - 1.0D) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(id, multiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private void offerCounter(ApexCast cast, CircleStack stack, List<LivingEntity> victims, int t, FinalJudgement.Times times) {
        if (t < times.counterFrom() || t > times.counterUntil()) {
            return;
        }
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : victims) {
            if (body instanceof ServerPlayer player && inCore(stack, body, t)) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position().add(0.0D, 6.0D, 0.0D), times.counterUntil() - t);
    }

    // ------------------------------------------------------------------ the Sentence

    private void impact(ServerLevel level, ServerPlayer caster, CircleStack stack, List<LivingEntity> victims) {
        int t = times().impact();
        for (LivingEntity body : victims) {
            if (inCore(stack, body, t)) {
                strike(body, caster, (float) FinalJudgement.impact(damage), true);
            }
        }
        Vec3 at = position();
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 8.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 10.0F, 0.7F);
        ApexQuake.shake(level, at, FinalJudgement.QUAKE_IMPACT, FinalJudgement.QUAKE_IMPACT_REACH * radius(), FinalJudgement.QUAKE_IMPACT_TICKS);
    }

    /** The blast ring: once a body, as the ring running out at four blocks a tick passes it. Weather, so unattributed. */
    private void blast(ServerPlayer caster, List<LivingEntity> victims, int t, FinalJudgement.Times times) {
        double reach = FinalJudgement.blastReach(times, t);
        double radius = radius();
        double core = coreRadius(t);
        for (LivingEntity body : victims) {
            double r = across(body);
            if (r > reach || r > radius || !blasted.add(body.getUUID())) {
                continue;
            }
            double heat = FinalJudgement.heat(r, core, radius);
            strike(body, caster, (float) FinalJudgement.blast(damage, heat), false);
            if (!(body instanceof Player) && r > 1.0E-3D) {
                body.knockback(BLAST_THROW + BLAST_THROW_HEAT * heat, getX() - body.getX(), getZ() - body.getZ());
            }
        }
    }

    private void sentence(ServerLevel level, ServerPlayer caster, ApexCast cast, CircleStack stack, List<LivingEntity> victims, int t,
            FinalJudgement.Times times) {
        if (times.pulseAt(t)) {
            for (LivingEntity body : victims) {
                // no cover: a roof is no shelter from a sky that has passed sentence
                if (inCore(stack, body, t)) {
                    strike(body, caster, (float) FinalJudgement.pulse(damage), true);
                }
            }
        }
        boolean heat = times.heatAt(t);
        double radius = radius();
        double core = coreRadius(t);
        double front = front(t);
        for (LivingEntity body : victims) {
            double r = across(body);
            boolean inHeat = r <= front && r < radius;
            Float stacks = cast.scorch().get(body.getUUID());
            int held = stacks == null ? 0 : stacks.intValue();
            if (heat && inHeat) {
                double amount = FinalJudgement.heatDamage(damage, FinalJudgement.heat(r, core, radius), held);
                if (body.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                    amount *= 0.5D;
                }
                // the weather does not pierce: unattributed, so a raised ward turns it aside, and a body
                // the heat never reached is not set alight either
                float before = vitality(body);
                strike(body, caster, (float) amount, false);
                if (vitality(body) < before) {
                    body.igniteForSeconds(3.0F);
                }
                cast.scorch().put(body.getUUID(), (float) Math.min(FinalJudgement.SCORCH_CAP, held + 1));
                scorchShed.put(body.getUUID(), t);
            } else if (!inHeat && held > 0 && t - scorchShed.getOrDefault(body.getUUID(), t) >= FinalJudgement.SCORCH_SHED_EVERY) {
                cast.scorch().put(body.getUUID(), (float) (held - 1));
                scorchShed.put(body.getUUID(), t);
            }
        }
        if ((t - times.impact()) % FinalJudgement.RUMBLE_EVERY == 0) {
            ApexQuake.shake(level, position(), FinalJudgement.RUMBLE, radius, FinalJudgement.RUMBLE_EVERY);
        }
        if (t % 4 == 1) {
            feathers(level, t);
        }
    }

    /** Clears the hurt cooldown first, so a pulse every five ticks is never swallowed by the last one. */
    private void strike(LivingEntity body, ServerPlayer caster, float amount, boolean attributed) {
        if (amount <= 0.0F || !body.isAlive()) {
            return;
        }
        body.invulnerableTime = 0;
        if (attributed) {
            MagicDamageService.hurt(body, damageSources().indirectMagic(this, caster), amount, skillId());
        } else {
            // Apex.skillOf reads a skill off the direct entity, and this entity is an apex threat:
            // weather must come from the caster alone or a ward would let it through as the verdict
            MagicDamageService.hurt(body, damageSources().indirectMagic(caster, caster), amount);
        }
    }

    /** Health, absorption and, for a player, the mana barrier: what a hit can take away. */
    public static float vitality(LivingEntity body) {
        float barrier = body instanceof ServerPlayer player ? player.getData(MagicalAttachments.MAGIC_STATE).barrier() : 0.0F;
        return body.getHealth() + body.getAbsorptionAmount() + barrier;
    }

    // ------------------------------------------------------------------ the scar

    /**
     * The heat front, outward ring by ring: every column inside the front not yet read is burnt at its
     * heat, at most {@link FinalJudgement#COLUMN_VISITS} a tick and only while the budget lasts. While it
     * is the only catastrophe on the server it may spend the whole server bucket, not only its share.
     */
    private void scorch(ServerLevel level, ApexTerrain terrain, int t) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        terrain.perTick(ApexService.liveCount(level.getServer()) <= 1 ? MagicalConfig.APEX_BLOCKS_PER_TICK.get() : ApexTerrain.PER_CAST_PER_TICK);
        double radius = radius();
        double core = coreRadius(t);
        DiscRings rings = DiscRings.of(Mth.ceil(radius));
        int due = rings.indexAt(front(t));
        BlockPos centre = blockPosition();
        int visits = 0;
        while (heatIndex < due && visits < FinalJudgement.COLUMN_VISITS && terrain.canSpend()) {
            int dx = rings.dx(heatIndex);
            int dz = rings.dz(heatIndex);
            heatIndex++;
            double r = Math.sqrt((double) dx * dx + (double) dz * dz);
            if (r >= radius) {
                continue;
            }
            visits++;
            ApexSurface.burnColumn(terrain, level, centre.getX() + dx, centre.getZ() + dz, FinalJudgement.heat(r, core, radius),
                    seed, FinalJudgement.certainty(r, radius), pos -> flame(level, pos));
        }
    }

    private static void flame(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.02D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 1, 0.2D, 0.2D, 0.2D, 0.01D);
    }

    /** What the front had not reached when the Sentence ended: dropped, and counted for {@code /magical apex show}. */
    private void dropUnwritten(ServerLevel level, ApexTerrain terrain) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        ApexService.noteDropped(level.getServer(), Math.max(0, DiscRings.of(Mth.ceil(radius())).size() - heatIndex));
    }

    // ------------------------------------------------------------------ the Silence

    /** The seals break bottom-up, one every six ticks. */
    private void silence(ServerLevel level, CircleStack stack, int t, FinalJudgement.Times times) {
        int into = t - times.sentenceEnd();
        if (into % 6 != 0 || into / 6 >= FinalJudgement.SEALS) {
            return;
        }
        int index = FinalJudgement.SEALS - 1 - into / 6;
        Vec3 at = stack.sealCentre(index);
        double spread = stack.sealRadius(index) * 0.5D;
        level.sendParticles(new TintedParticleOptions(MagicalParticles.MOTE.get(), 0xFFE08A, 1.6F), at.x, at.y, at.z, 18, spread, 0.3D, spread, 0.05D);
        Vec3 ground = position();
        level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.6F + index * 0.08F);
    }

    private void end(ServerLevel level) {
        Vec3 at = position();
        for (int i = 0; i < 16; i++) {
            double angle = Mth.TWO_PI * i / 16;
            level.sendParticles(ParticleTypes.POOF, at.x + Math.cos(angle) * 0.8D, at.y + 0.3D, at.z + Math.sin(angle) * 0.8D, 0, Math.cos(angle), 0.02D, Math.sin(angle), 0.6D);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 6.0F, 0.6F);
    }

    // ------------------------------------------------------------------ matter and sound

    /** Feathers settling round the column. */
    private void feathers(ServerLevel level, int t) {
        double core = coreRadius(t);
        Vec3 high = position().add(0.0D, 12.0D + random.nextDouble() * 30.0D, 0.0D);
        level.sendParticles(new TintedParticleOptions(MagicalParticles.FEATHER.get(), 0xFFFFFF, 2.2F), high.x, high.y, high.z,
                3, core * 0.8D, 2.0D, core * 0.8D, 0.01D);
    }

    private void sound(ServerLevel level, int t, FinalJudgement.Times times) {
        Vec3 at = position();
        if (t == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 6.0F, 0.5F);
        }
        // a bell as each seal lights; the seals hang far over anybody's hearing, so it rings at the anchor
        if (t < times.verdict() && (t == 0 || times.sealsLit(t) > times.sealsLit(t - 1))) {
            int lit = times.sealsLit(t);
            level.playSound(null, at.x, at.y + 8.0D, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4.0F, 0.5F + 0.12F * lit);
        }
        if (t > times.impact() && t < times.sentenceEnd() && (t - times.impact()) % 40 == 1) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 3.0F, 0.6F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 3.0F, 0.8F);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            for (UUID id : arraigned) {
                if (level.getEntity(id) instanceof LivingEntity body) {
                    slow(body, ARRAIGNED, 1.0D);
                }
            }
            arraigned.clear();
            if (owner() instanceof LivingEntity caster) {
                slow(caster, CHANNEL, 1.0D);
            }
        }
        super.remove(reason);
    }

    /** For tests: how many columns of the disc the heat has read. */
    public int columnsRead() {
        return heatIndex;
    }
}
