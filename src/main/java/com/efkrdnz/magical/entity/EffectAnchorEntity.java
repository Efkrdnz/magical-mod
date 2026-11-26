package com.efkrdnz.magical.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * An invisible, persistent anchor for a drawn effect - the Unstable Core, the Rift Shard, the
 * Confluence. The entity is the centre of the drawing and does nothing in the world: no collision,
 * no damage taken, no gravity, no picking. {@code Size} scales all of it and is read from the
 * summon NBT, so {@code /summon magical:<effect> ~ ~2 ~ {Size:3}} hangs one three times as big.
 * Each effect says how far it reaches at Size 1, which is its culling box.
 */
public abstract class EffectAnchorEntity extends Entity {
    public static final float MIN_SIZE = 0.1F;
    public static final float MAX_SIZE = 64.0F;
    public static final float DEFAULT_SIZE = 1.0F;

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(EffectAnchorEntity.class, EntityDataSerializers.FLOAT);
    private static final double RENDER_DISTANCE_SQR = 256.0D * 256.0D;

    protected EffectAnchorEntity(EntityType<? extends EffectAnchorEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** {@code value} held inside [MIN_SIZE, MAX_SIZE]; anything that is not a number is the default. */
    public static float clampSize(float value) {
        return Float.isNaN(value) ? DEFAULT_SIZE : Mth.clamp(value, MIN_SIZE, MAX_SIZE);
    }

    /** How far the drawing reaches from the centre at Size 1, in blocks. */
    protected abstract float reach();

    /** Client-side, every tick: the matter the effect throws off, if any. */
    protected void clientTick() {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, DEFAULT_SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Size")) {
            setSize(tag.getFloat("Size"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Size", size());
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public void setSize(float size) {
        entityData.set(SIZE, clampSize(size));
    }

    /** Everything the renderer can draw, for culling. */
    public AABB cullingBounds() {
        double r = reach() * size() + 0.5D;
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE_SQR;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damageSource, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {}
}
