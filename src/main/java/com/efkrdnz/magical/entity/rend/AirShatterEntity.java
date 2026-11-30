package com.efkrdnz.magical.entity.rend;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.rend.ShatterCone;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A crack that has given way: for a moment the air bulges, and then everything in front of it breaks
 * along a cone ({@link ShatterCone}). Hurts and throws each body once, breaks the ground it passes, and
 * stops at a wall two blocks thick. Never saved.
 */
public final class AirShatterEntity extends Entity implements CounterableSkillThreat {
    private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(AirShatterEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(AirShatterEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(AirShatterEntity.class, EntityDataSerializers.FLOAT);

    private static final int SCAR_TICKS = 1200;
    private static final double SAMPLE = 0.5D;
    /** Samples in a row inside something solid that make it a wall: two blocks. */
    private static final int WALL_SAMPLES = 4;
    private static final int DUST_A_TICK = 14;
    private static final int COLOR = 0x88DFFF;

    private final Set<UUID> hit = new HashSet<>();
    private final Set<BlockPos> ground = new LinkedHashSet<>();
    private UUID owner;
    private float damage;
    private double reached;
    private ApexTerrain terrain;

    public AirShatterEntity(EntityType<? extends AirShatterEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static AirShatterEntity loose(ServerPlayer owner, Vec3 at, Vec3 way, MagicSkillResolvedStats stats, float damage) {
        return loose(owner, at, way, stats.size(), stats.speed(), damage, 1.0F);
    }

    /** With {@code loudness} under one for a lesser front (a chop's), heard and felt less. */
    public static AirShatterEntity loose(ServerPlayer owner, Vec3 at, Vec3 way, float size, float speed, float damage, float loudness) {
        AirShatterEntity front = new AirShatterEntity(MagicalEntities.AIR_SHATTER.get(), owner.level());
        front.setPos(at);
        front.owner = owner.getUUID();
        front.damage = damage;
        front.entityData.set(WAY, way.normalize().toVector3f());
        front.entityData.set(SIZE, size);
        front.entityData.set(SPEED, speed);
        front.terrain = new ApexTerrain(owner.serverLevel(), owner, ApexService.terrainModeFor(owner), ShatterCone.CAP);
        owner.level().addFreshEntity(front);
        ServerLevel level = owner.serverLevel();
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_SHATTER.get(), SoundSource.PLAYERS, 4.0F * loudness, 1.0F + (1.0F - loudness) * 0.4F);
        ApexQuake.shake(level, at, 0.35D * loudness, 40.0D * loudness, ShatterCone.WINDUP);
        return front;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WAY, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(SIZE, 1.0F);
        builder.define(SPEED, 1.0F);
    }

    public ShatterCone cone() {
        return ShatterCone.of(position(), new Vec3(entityData.get(WAY)), entityData.get(SIZE), entityData.get(SPEED));
    }

    @Override
    public void tick() {
        super.tick();
        ShatterCone cone = cone();
        int end = cone.runs() + ShatterCone.TAIL;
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
        if (tickCount == 1) {
            offer(level, caster, cone);
        }
        double before = reached;
        reached = cone.reached(tickCount);
        if (reached > before) {
            if (before == 0.0D) {
                burst(level, cone);
            }
            strike(level, caster, cone, before);
            loosen(level, cone, before);
        }
        dig(level);
    }

    // ---- bodies ----

    private void offer(ServerLevel level, ServerPlayer caster, ShatterCone cone) {
        for (ServerPlayer player : level.players()) {
            Vec3 at = player.getBoundingBox().getCenter();
            if (player != caster && cone.holds(at) && SkillTargets.isHostile(caster, player) && !KinesisService.spared(caster, player)) {
                MagicCounterService.offerCounter(player, this, at);
            }
        }
    }

    private void strike(ServerLevel level, ServerPlayer caster, ShatterCone cone, double before) {
        for (LivingEntity body : KinesisService.enemies(caster, cone.bounds(before, reached).inflate(2.0D),
                found -> !hit.contains(found.getUUID()) && cone.meets(found.getBoundingBox(), before, reached))) {
            Vec3 centre = body.getBoundingBox().getCenter();
            if (walled(level, cone.from(), centre)) {
                continue;
            }
            hit.add(body.getUUID());
            if (body instanceof ServerPlayer player) {
                MagicCounterService.expirePrompt(player, this);
            }
            double along = Math.max(0.0D, cone.along(centre));
            body.invulnerableTime = 0;
            SkillTargets.hurt(level, caster, body, damage * cone.share(along), MagicContent.REND_CRACK, false);
            if (body.isAlive() && !UnwakingCapabilities.controlled(body)) {
                KinesisService.impel(body, cone.way().scale(cone.thrown(along)).add(0.0D, 0.35D, 0.0D));
            }
            level.sendParticles(MagicalParticles.glass(), centre.x, centre.y, centre.z, 12, 0.3D, 0.4D, 0.3D, 0.2D);
        }
    }

    /** Something solid two blocks thick stands between. */
    public static boolean walled(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        int run = 0;
        for (double at = SAMPLE; at < far; at += SAMPLE) {
            BlockPos pos = BlockPos.containing(from.add(way.scale(at / far)));
            run = level.getBlockState(pos).isCollisionShapeFullBlock(level, pos) ? run + 1 : 0;
            if (run >= WALL_SAMPLES) {
                return true;
            }
        }
        return false;
    }

    // ---- the ground ----

    /** What the front has just passed and stands open to the air is broken, and some of what is behind it. */
    private void loosen(ServerLevel level, ShatterCone cone, double before) {
        AABB box = cone.bounds(before, reached);
        int dust = 0;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            Vec3 middle = Vec3.atCenterOf(pos);
            double along = cone.along(middle);
            if (along <= before || along > reached || !cone.holds(middle) || !level.isLoaded(pos) || !breaks(level, pos)) {
                continue;
            }
            Direction open = open(level, cone, pos);
            if (open == null) {
                continue;
            }
            BlockPos kept = pos.immutable();
            ground.add(kept);
            BlockPos behind = kept.relative(open.getOpposite());
            if (ShatterCone.goesDeeper(behind) && breaks(level, behind)) {
                ground.add(behind);
            }
            if (dust < DUST_A_TICK && ShatterCone.goesDeeper(kept.above(3))) {
                dust++;
                Vec3 face = ShatterCone.face(kept, open);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(kept)), face.x, face.y, face.z, 6, 0.3D, 0.2D, 0.3D, 0.25D);
            }
        }
    }

    private static boolean breaks(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir() && state.getFluidState().isEmpty() && hardness >= 0.0F && hardness <= ShatterCone.HARDEST;
    }

    /** A side of this cell that is open, and that the front can get at. */
    private static Direction open(ServerLevel level, ShatterCone cone, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            if (level.getBlockState(beside).getCollisionShape(level, beside).isEmpty() && !walled(level, cone.from(), ShatterCone.face(pos, side))) {
                return side;
            }
        }
        return null;
    }

    private void dig(ServerLevel level) {
        Iterator<BlockPos> cells = ground.iterator();
        while (cells.hasNext() && terrain.canSpend()) {
            BlockPos pos = cells.next();
            cells.remove();
            BlockState state = level.getBlockState(pos);
            if (terrain.carve(pos) && (pos.asLong() & 7L) == 0L) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        10, 0.3D, 0.3D, 0.3D, 0.3D);
            }
        }
    }

    private void burst(ServerLevel level, ShatterCone cone) {
        Vec3 at = cone.from();
        level.sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 60, 0.6D, 0.6D, 0.6D, 0.5D);
        ApexQuake.shake(level, at, 0.7D, 70.0D, 16);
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
        return distance < 200.0D * 200.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    // ---- the counter ----

    @Override
    public Entity counterEntity() {
        return this;
    }

    @Override
    public ResourceLocation counterSkillId() {
        return MagicContent.REND_CRACK.id();
    }

    @Override
    public MagicAttribute counterAttribute() {
        return MagicContent.REND_CRACK.attribute();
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
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
