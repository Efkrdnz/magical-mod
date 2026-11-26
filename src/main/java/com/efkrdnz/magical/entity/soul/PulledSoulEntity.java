package com.efkrdnz.magical.entity.soul;

import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A soul in a ghost hand, from the hand's setting out to its going home: {@link ReapService} moves it and this is
 * where it is, whose it is and what it is struck as. A hand that finds nothing is one of these with no body. Never
 * saved.
 */
public final class PulledSoulEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BODY = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.FLOAT);
    /** Goes up by one for every blow on it. */
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(PulledSoulEntity.class, EntityDataSerializers.INT);
    private static final int LERP_STEPS = 3;

    public enum State {
        /** The hand is on its way, or in to the wrist. */
        REACHING,
        /** The hand found nothing. */
        MISSED,
        /** In the hand. */
        OUT,
        /** Let go of, and flying. */
        THROWN,
        /** Going home. */
        RETURNING;

        private static final State[] VALUES = values();

        /** It is there to be struck. */
        public boolean isOut() {
            return this == OUT || this == THROWN;
        }
    }

    private UUID owner;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYaw;
    private State lastState;
    private int stateAge;
    private int struckSeen;
    private int struckAge = 100;

    public PulledSoulEntity(EntityType<? extends PulledSoulEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** A hand sets out for this body. */
    public static PulledSoulEntity reach(ServerPlayer owner, int side, LivingEntity body) {
        PulledSoulEntity soul = of(owner, side, State.REACHING);
        soul.entityData.set(BODY, body.getId());
        soul.entityData.set(WIDTH, body.getBbWidth());
        soul.entityData.set(HEIGHT, body.getBbHeight());
        soul.refreshDimensions();
        soul.moveTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), 0.0F);
        owner.level().addFreshEntity(soul);
        return soul;
    }

    /** A hand sets out for nothing. */
    public static PulledSoulEntity miss(ServerPlayer owner, int side, Vec3 at) {
        PulledSoulEntity soul = of(owner, side, State.MISSED);
        soul.setPos(at);
        owner.level().addFreshEntity(soul);
        return soul;
    }

    private static PulledSoulEntity of(ServerPlayer owner, int side, State state) {
        PulledSoulEntity soul = new PulledSoulEntity(MagicalEntities.PULLED_SOUL.get(), owner.serverLevel());
        soul.owner = owner.getUUID();
        soul.entityData.set(OWNER, owner.getId());
        soul.entityData.set(SIDE, (byte) side);
        soul.entityData.set(STATE, (byte) state.ordinal());
        return soul;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(BODY, -1);
        builder.define(SIDE, (byte) HandPair.RIGHT);
        builder.define(STATE, (byte) State.REACHING.ordinal());
        builder.define(WIDTH, 0.3F);
        builder.define(HEIGHT, 0.3F);
        builder.define(STRUCK, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WIDTH.equals(key) || HEIGHT.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(entityData.get(WIDTH), entityData.get(HEIGHT));
    }

    // ---- what it is ----

    public State state() {
        return State.VALUES[Mth.clamp(entityData.get(STATE), 0, State.VALUES.length - 1)];
    }

    public void become(State state) {
        entityData.set(STATE, (byte) state.ordinal());
    }

    public UUID owner() {
        return owner;
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    /** Which hand, as a {@link HandPair} mask. */
    public int side() {
        return entityData.get(SIDE);
    }

    public int bodyId() {
        return entityData.get(BODY);
    }

    /** The body it came out of, where this side knows of it. */
    public LivingEntity body() {
        return level().getEntity(entityData.get(BODY)) instanceof LivingEntity body ? body : null;
    }

    /** What the hand has it by. */
    public Vec3 chest(float partial) {
        return getPosition(partial).add(0.0D, getBbHeight() * SoulMath.CHEST, 0.0D);
    }

    // ---- what a client draws it by ----

    public float stateAge(float partial) {
        return stateAge + partial;
    }

    /** Ticks since something struck it. */
    public float struckAge(float partial) {
        return struckAge + partial;
    }

    public void struck() {
        entityData.set(STRUCK, entityData.get(STRUCK) + 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
        } else if (owner == null || !ReapService.owns(owner, this)) {
            discard();
        }
    }

    private void clientTick() {
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYaw, 0.0D);
            lerpSteps--;
        }
        stateAge++;
        struckAge++;
        if (state() != lastState) {
            lastState = state();
            stateAge = 0;
        }
        if (entityData.get(STRUCK) != struckSeen) {
            struckSeen = entityData.get(STRUCK);
            struckAge = 0;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = LERP_STEPS;
    }

    // ---- what is done to it ----

    @Override
    public boolean isPickable() {
        return state().isOut();
    }

    @Override
    public boolean isAttackable() {
        return state().isOut();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return state().isOut() && ReapService.struck(this, source, amount);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
