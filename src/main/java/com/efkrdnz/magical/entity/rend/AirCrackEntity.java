package com.efkrdnz.magical.entity.rend;

import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.kinesis.rend.Cracks;
import com.efkrdnz.magical.magic.kinesis.rend.GateMath;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A crack in the air. The wielder's {@link Cracks} say what becomes of it; this is where it stands, what
 * clients see of it, and the door a projectile goes through. Never saved.
 */
public final class AirCrackEntity extends Entity {
    private static final EntityDataAccessor<Vector3f> NORMAL = SynchedEntityData.defineId(AirCrackEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(AirCrackEntity.class, EntityDataSerializers.INT);
    /** Counts the blows, so a client sees each one. */
    private static final EntityDataAccessor<Integer> BLOWS = SynchedEntityData.defineId(AirCrackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(AirCrackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(AirCrackEntity.class, EntityDataSerializers.LONG);

    /** Ticks a crack takes to close, on the client. */
    public static final int CLOSING = 14;
    private static final double[] RADIUS = {0.0D, 2.2D, 3.6D};
    private static final String PASSED = "magical:through_crack";
    private static final double SWEPT = 6.0D;

    private UUID owner;
    private int lastBlows;
    private int lastStage;
    private int blowAge = 100;
    private int stageAge;
    private int previousStage;

    public AirCrackEntity(EntityType<? extends AirCrackEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Null where the world will not have it. */
    public static AirCrackEntity stand(ServerPlayer owner, Vec3 at, Vec3 normal, long until, float size) {
        AirCrackEntity crack = new AirCrackEntity(MagicalEntities.AIR_CRACK.get(), owner.level());
        crack.setPos(at);
        crack.owner = owner.getUUID();
        crack.entityData.set(NORMAL, normal.toVector3f());
        crack.entityData.set(SIZE, (float) Math.sqrt(Math.max(0.25F, Math.min(4.0F, size))));
        crack.entityData.set(UNTIL, until);
        return owner.level().addFreshEntity(crack) ? crack : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(NORMAL, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(STAGE, 1);
        builder.define(BLOWS, 1);
        builder.define(SIZE, 1.0F);
        builder.define(UNTIL, 0L);
    }

    public void spread(int stage, long until) {
        entityData.set(STAGE, stage);
        entityData.set(UNTIL, until);
        jolt();
    }

    /** Struck, and no more than that. */
    public void jolt() {
        entityData.set(BLOWS, entityData.get(BLOWS) + 1);
    }

    public Vec3 normal() {
        return new Vec3(entityData.get(NORMAL));
    }

    public int stage() {
        return Math.max(1, Math.min(Cracks.LAST_STAGE, entityData.get(STAGE)));
    }

    /** How far it reaches from its middle. */
    public double radius() {
        return RADIUS[stage()] * entityData.get(SIZE);
    }

    // ---- what a client draws it by ----

    /** The radius, growing for a few ticks after a blow has spread it. */
    public float shownRadius(float partial) {
        float grown = Math.min(1.0F, (stageAge + partial) / 5.0F);
        float eased = 1.0F - (1.0F - grown) * (1.0F - grown) * (1.0F - grown);
        double from = previousStage == 0 ? 0.15D * RADIUS[1] : RADIUS[previousStage];
        return (float) ((from + (RADIUS[stage()] - from) * eased) * entityData.get(SIZE));
    }

    /** Ticks since the last blow on it. */
    public float sinceBlow(float partial) {
        return blowAge + partial;
    }

    /** 1 while it stands, to 0 as it closes. */
    public float opened(float partial) {
        long left = entityData.get(UNTIL) - level().getGameTime();
        return Math.max(0.0F, Math.min(1.0F, (left - partial) / CLOSING));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            blowAge++;
            stageAge++;
            if (entityData.get(BLOWS) != lastBlows) {
                lastBlows = entityData.get(BLOWS);
                blowAge = 0;
            }
            if (stage() != lastStage) {
                previousStage = lastStage;
                lastStage = stage();
                stageAge = 0;
            }
            return;
        }
        if (owner == null || tickCount > 2 && !CrackService.owns(owner, this)) {
            discard();
            return;
        }
        GateMath.Face face = GateMath.Face.of(position(), normal());
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(radius() + SWEPT), AirCrackEntity::mayPass)) {
            Vec3 crossed = GateMath.crossing(face, radius(), new Vec3(shot.xOld, shot.yOld, shot.zOld), shot.position());
            if (crossed != null) {
                pass(face, shot, crossed);
            }
        }
    }

    /** A shot and nothing more: what a spell is run by stays where its spell is. */
    private static boolean mayPass(Projectile shot) {
        return !(shot instanceof CounterableSkillThreat) && shot.getDeltaMovement().lengthSqr() > 0.01D
                && !shot.getPersistentData().getBoolean(PASSED);
    }

    private void pass(GateMath.Face face, Projectile shot, Vec3 crossed) {
        Cracks.Crack beyond = CrackService.beyond(owner, this);
        if (beyond == null) {
            return;
        }
        GateMath.Face out = GateMath.Face.of(beyond.at(), beyond.normal());
        Vec3 velocity = shot.getDeltaMovement();
        Vec3 at = GateMath.out(face, out, crossed, velocity);
        Vec3 turned = GateMath.turn(face, out, velocity);
        shot.getPersistentData().putBoolean(PASSED, true);
        shot.setPos(at);
        shot.setOldPosAndRot();
        shot.setDeltaMovement(turned);
        shot.setYRot((float) Math.toDegrees(Math.atan2(turned.x, turned.z)));
        shot.setXRot((float) Math.toDegrees(Math.atan2(turned.y, turned.horizontalDistance())));
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        jolt();
        if (level() instanceof ServerLevel level) {
            level.sendParticles(MagicalParticles.glass(), crossed.x, crossed.y, crossed.z, 5, 0.05D, 0.05D, 0.05D, 0.05D);
            level.sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 5, 0.05D, 0.05D, 0.05D, 0.05D);
            if (level.getEntity(beyond.id()) instanceof AirCrackEntity other) {
                other.jolt();
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
