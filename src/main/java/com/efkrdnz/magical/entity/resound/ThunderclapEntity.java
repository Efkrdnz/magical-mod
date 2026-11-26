package com.efkrdnz.magical.entity.resound;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.rend.AirShatterEntity;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.sound.Cup;
import com.efkrdnz.magical.magic.kinesis.sound.ThunderFront;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What leaves a clap ({@link ThunderFront}). With enough in it, it can be countered, takes what is frail and digs. */
public final class ThunderclapEntity extends Entity implements CounterableSkillThreat {
    private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(ThunderclapEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(ThunderclapEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CUP = SynchedEntityData.defineId(ThunderclapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ThunderclapEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(ThunderclapEntity.class, EntityDataSerializers.FLOAT);

    private static final int SCAR_TICKS = 1200;
    private static final double SAMPLE = 0.8D;
    private static final float FRAIL = 0.3F;
    private static final float DUG = 3.0F;
    /** Leaves and the like a line goes through before it is spent, and how deep one that digs goes. */
    private static final int THROUGH = 6;
    private static final int DEEP = 2;
    private static final int THROWN = 60;
    /** Not the ground the wielder is standing on. */
    private static final double STANCE = 2.6D;
    private static final int COLOR = 0xF4E6C0;

    private final Set<UUID> hit = new HashSet<>();
    private final Set<BlockPos> seen = new HashSet<>();
    private final Deque<BlockPos> ground = new ArrayDeque<>();
    /** For every line what it has come through, or -1 for one that is spent, and where it did last. */
    private byte[] through;
    private long[] last;
    private UUID owner;
    private float damage;
    private double reached;
    private int thrown;
    private ApexTerrain terrain;

    public ThunderclapEntity(EntityType<? extends ThunderclapEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static ThunderclapEntity loose(ServerPlayer owner, double charge, Cup cup, MagicSkillResolvedStats stats, float damage) {
        ServerLevel level = owner.serverLevel();
        ThunderclapEntity front = new ThunderclapEntity(MagicalEntities.THUNDERCLAP.get(), level);
        Vec3 look = owner.getLookAngle();
        front.setPos(owner.getEyePosition().add(look.scale(1.4D)).subtract(0.0D, 0.2D, 0.0D));
        front.owner = owner.getUUID();
        front.damage = damage;
        front.entityData.set(WAY, look.toVector3f());
        front.entityData.set(CHARGE, (float) charge);
        front.entityData.set(CUP, cup.ordinal());
        front.entityData.set(SIZE, stats.size());
        front.entityData.set(SPEED, stats.speed());
        if (charge > ThunderFront.STRIPS) {
            front.terrain = new ApexTerrain(level, owner, ApexService.terrainModeFor(owner), ThunderFront.CAP);
            front.through = new byte[front.front().rays()];
            front.last = new long[front.through.length];
        }
        level.addFreshEntity(front);
        return front;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WAY, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(CHARGE, 0.0F);
        builder.define(CUP, Cup.VOICE.ordinal());
        builder.define(SIZE, 1.0F);
        builder.define(SPEED, 1.0F);
    }

    public ThunderFront front() {
        return ThunderFront.of(position(), new Vec3(entityData.get(WAY)), entityData.get(CHARGE), Cup.byOrdinal(entityData.get(CUP)),
                entityData.get(SIZE), entityData.get(SPEED));
    }

    public float charge() {
        return entityData.get(CHARGE);
    }

    @Override
    public void tick() {
        super.tick();
        ThunderFront front = front();
        int end = front.runs() + ThunderFront.TAIL;
        if (!(level() instanceof ServerLevel level)) {
            if (tickCount > end + 40) {
                discard();
            }
            return;
        }
        ServerPlayer caster = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (caster == null || caster.level() != level || tickCount > end) {
            discard();
            return;
        }
        if (tickCount == 1 && front.windup() > 0) {
            offer(level, caster, front);
        }
        double before = reached;
        reached = front.reached(tickCount);
        if (reached > before) {
            if (before == 0.0D) {
                breaksLoose(level, front);
            }
            strike(level, caster, front, before);
            if (terrain != null) {
                march(level, caster, front, before);
            }
        }
        if (terrain != null) {
            dig(level, front);
        }
    }

    private void breaksLoose(ServerLevel level, ThunderFront front) {
        float c = charge();
        ApexQuake.shake(level, front.from(), 0.12D + 0.7D * c, 24.0D + 60.0D * c, 6 + (int) (12 * c));
        if (c > ThunderFront.WARNS) {
            Vec3 at = front.from();
            level.playSound(null, at.x, at.y, at.z, MagicalSounds.RESOUND_THUNDER.get(), SoundSource.PLAYERS, 4.0F + 6.0F * c, 1.0F);
        }
    }

    // ---- bodies ----

    private void offer(ServerLevel level, ServerPlayer caster, ThunderFront front) {
        for (ServerPlayer player : level.players()) {
            Vec3 at = player.getBoundingBox().getCenter();
            if (player != caster && front.holds(at) && SkillTargets.isHostile(caster, player) && !KinesisService.spared(caster, player)) {
                MagicCounterService.offerCounter(player, this, at);
            }
        }
    }

    private void strike(ServerLevel level, ServerPlayer caster, ThunderFront front, double before) {
        for (LivingEntity body : KinesisService.enemies(caster, front.bounds(before, reached).inflate(2.0D),
                found -> !hit.contains(found.getUUID()) && front.meets(found.getBoundingBox(), before, reached))) {
            Vec3 centre = body.getBoundingBox().getCenter();
            if (AirShatterEntity.walled(level, front.from(), centre) || TowerGuard.clip(level, front.from(), centre) != centre) {
                continue;
            }
            hit.add(body.getUUID());
            ResoundService.learn(caster);
            if (body instanceof ServerPlayer player) {
                MagicCounterService.expirePrompt(player, this);
            }
            double along = Math.max(0.0D, front.along(centre));
            body.invulnerableTime = 0;
            SkillTargets.hurt(level, caster, body, damage * front.share(along), skill(), false);
            if (body.isAlive() && !UnwakingCapabilities.controlled(body)) {
                KinesisService.impel(body, front.way().scale(front.thrown(along)).add(0.0D, 0.3D + 0.25D * charge(), 0.0D));
            }
        }
    }

    // ---- the ground ----

    /** Every line goes as far as the front has: through what is frail, and no further than what is not. */
    private void march(ServerLevel level, ServerPlayer caster, ThunderFront front, double before) {
        for (int i = 0; i < through.length; i++) {
            for (double along = before; along < reached && through[i] >= 0; along += SAMPLE) {
                meet(level, caster, front, i, BlockPos.containing(front.ray(i, along)));
            }
        }
    }

    private void meet(ServerLevel level, ServerPlayer caster, ThunderFront front, int i, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            through[i] = -1;
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty() || last[i] == pos.asLong()) {
            return;
        }
        last[i] = pos.asLong();
        float hardness = state.getDestroySpeed(level, pos);
        boolean isFrail = hardness >= 0.0F && (hardness <= FRAIL || state.is(BlockTags.LEAVES) || state.is(BlockTags.SNOW));
        boolean isDug = !isFrail && front.digs(i) && hardness >= 0.0F && hardness <= DUG && !state.hasBlockEntity();
        if (!isFrail && !isDug) {
            through[i] = -1;
            return;
        }
        through[i] = (byte) (1 + (isDug ? Math.max(through[i], THROUGH - DEEP) : through[i]));
        if (through[i] >= THROUGH) {
            through[i] = -1;
        }
        if (pos.getCenter().distanceToSqr(caster.position()) > STANCE * STANCE) {
            if (seen.add(pos)) {
                ground.add(pos);
            }
        }
    }

    private void dig(ServerLevel level, ThunderFront front) {
        while (!ground.isEmpty() && terrain.canSpend()) {
            BlockPos pos = ground.poll();
            BlockState state = level.getBlockState(pos);
            boolean isThrown = thrown < THROWN && state.getDestroySpeed(level, pos) > FRAIL && random.nextInt(8) == 0;
            if (isThrown) {
                FallingBlockEntity block = KinesisService.liftOut(terrain, level, pos, HandBond.RUNG);
                if (block != null) {
                    thrown++;
                    Vec3 out = new Vec3(random.nextGaussian(), 0.6D + random.nextDouble(), random.nextGaussian()).scale(0.22D);
                    KinesisService.loose(block, front.way().scale(0.5D + 0.6D * random.nextDouble()).add(out));
                }
            } else if (terrain.carve(pos) && (pos.asLong() & 3L) == 0L) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        8, 0.3D, 0.3D, 0.3D, 0.25D);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (terrain != null) {
            terrain.finish(SCAR_TICKS, null);
            terrain = null;
        }
        super.remove(reason);
    }

    /** Ticks into it, for what is drawn. */
    public float age(float partial) {
        return tickCount + partial;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 220.0D * 220.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    // ---- the counter ----

    private MagicSkillDefinition skill() {
        return charge() > 0.0F ? MagicContent.RESOUND_FEEDBACK : MagicContent.RESOUND_CLAP;
    }

    @Override
    public Entity counterEntity() {
        return this;
    }

    @Override
    public ResourceLocation counterSkillId() {
        return skill().id();
    }

    @Override
    public MagicAttribute counterAttribute() {
        return skill().attribute();
    }

    @Override
    public Entity counterOwner() {
        return owner == null || !(level() instanceof ServerLevel level) ? null : level.getEntity(owner);
    }

    @Override
    public void onCountered(ServerLevel level, ServerPlayer defender, MagicSkillDefinition counterSkill, Vec3 clashPosition) {
        MagicCounterService.spawnClash(level, clashPosition, COLOR, counterSkill.color());
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
