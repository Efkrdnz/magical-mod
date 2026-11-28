package com.efkrdnz.magical.entity.blast;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastCrater;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.BlastTimeline;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import java.util.ArrayDeque;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * One magical explosion, from its charge to its last wisp of smoke. Never saved: a blast that is
 * unloaded is over. The spec rides the synced data, so every client draws the same blast from its
 * own copy of {@link BlastTimeline}; nothing else is sent.
 *
 * <p>The server bursts it at the end of the charge ({@link MagicExplosionService#detonate}) and then
 * breaks its crater a slice a tick, nearest first, from the queue the bang planned.
 */
public final class MagicExplosionEntity extends Entity {
    private static final EntityDataAccessor<Integer> ATTRIBUTE = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DESTRUCTION = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VISUAL = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.INT);
    private static final double RENDER_DISTANCE_SQR = 256.0D * 256.0D;

    @Nullable
    private UUID owner;
    /** The cells still to break, nearest first; server only. */
    private final ArrayDeque<BlastCrater.Cell> crater = new ArrayDeque<>();
    private BlastSpec cachedSpec;
    private BlastTimeline cachedTimeline;
    /** Client only: the drawing's first-tick findings (the ground under it, the blocks it will throw). */
    public Object clientMemo;

    public MagicExplosionEntity(EntityType<? extends MagicExplosionEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setup(BlastSpec spec, @Nullable Entity owner, int seed) {
        entityData.set(ATTRIBUTE, spec.attribute().ordinal());
        entityData.set(POWER, spec.power());
        entityData.set(RADIUS, spec.radius());
        entityData.set(DESTRUCTION, spec.destruction());
        entityData.set(VISUAL, spec.visualSize());
        entityData.set(SEED, seed);
        this.owner = owner == null ? null : owner.getUUID();
        cachedSpec = null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ATTRIBUTE, MagicAttribute.ARCANE.ordinal());
        builder.define(POWER, 0.0F);
        builder.define(RADIUS, 4.0F);
        builder.define(DESTRUCTION, 0.0F);
        builder.define(VISUAL, 2.0F);
        builder.define(SEED, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        cachedSpec = null;
        cachedTimeline = null;
    }

    public BlastSpec spec() {
        if (cachedSpec == null) {
            MagicAttribute[] all = MagicAttribute.values();
            int index = entityData.get(ATTRIBUTE);
            MagicAttribute attribute = index >= 0 && index < all.length ? all[index] : MagicAttribute.ARCANE;
            cachedSpec = new BlastSpec(attribute, entityData.get(POWER), entityData.get(RADIUS), entityData.get(DESTRUCTION), entityData.get(VISUAL));
        }
        return cachedSpec;
    }

    public BlastTimeline timeline() {
        if (cachedTimeline == null) {
            cachedTimeline = BlastTimeline.of(spec());
        }
        return cachedTimeline;
    }

    public int seed() {
        return entityData.get(SEED);
    }

    /** Ticks since the bang (negative while charging), at a fraction of a tick. */
    public float age(float partialTick) {
        return tickCount - 1 + partialTick - timeline().chargeTicks();
    }

    @Nullable
    public Entity owner() {
        if (owner == null || !(level() instanceof ServerLevel server)) {
            return null;
        }
        return server.getEntity(owner);
    }

    public ArrayDeque<BlastCrater.Cell> crater() {
        return crater;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        int age = tickCount - 1 - timeline().chargeTicks();
        ServerLevel server = (ServerLevel) level();
        if (age < 0) {
            MagicExplosionService.charging(server, this, age);
        } else if (age == 0) {
            MagicExplosionService.detonate(server, this);
        }
        if (age >= 0 && !crater.isEmpty()) {
            MagicExplosionService.breakSome(server, this);
        }
        if (age >= timeline().lifeTicks() && crater.isEmpty()) {
            discard();
        }
    }

    /** Everything the renderer can draw, for culling. */
    public AABB cullingBounds() {
        double r = timeline().reach();
        return new AABB(getX() - r, getY() - r * 0.5D, getZ() - r, getX() + r, getY() + r * 1.4D, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE_SQR;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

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
    public boolean isAttackable() {
        return false;
    }

    @Override
    public void push(Entity entity) {}
}
