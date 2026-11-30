package com.efkrdnz.magical.entity.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import com.efkrdnz.magical.registry.MagicalEntities;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An orb of a golem's attribute, flown straight at what it was aimed at, that bursts where it lands
 * as a small {@link MagicExplosionService} blast of that attribute - so a Water bolt throws, a Dark
 * bolt pulls into a little hole and a Divine bolt is stopped by a wall like any light. The blast is
 * owned by the golem that threw it, so its kind are spared; a bolt never sets off a Chaos cascade
 * ({@code generation} 1), or a Chaos golem's volley would be a hundred blasts.
 *
 * <p>Drawn by {@code client/renderer/blast/GolemBoltRenderer} on the blast's own light shader. Never
 * saved: a bolt that is unloaded is spent.
 */
public final class GolemBoltEntity extends Projectile {
    private static final EntityDataAccessor<Integer> ATTRIBUTE = SynchedEntityData.defineId(GolemBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GolemBoltEntity.class, EntityDataSerializers.FLOAT);
    /** A bolt that has met nothing in this long bursts where it is. */
    public static final int LIFE = 100;

    private BlastSpec spec;

    public GolemBoltEntity(EntityType<? extends GolemBoltEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static GolemBoltEntity make(ServerLevel level, GolemEntity owner, MagicAttribute attribute, BlastSpec spec, Vec3 at, Vec3 velocity) {
        GolemBoltEntity bolt = new GolemBoltEntity(MagicalEntities.GOLEM_BOLT.get(), level);
        bolt.setOwner(owner);
        bolt.spec = spec;
        bolt.entityData.set(ATTRIBUTE, attribute.ordinal());
        bolt.entityData.set(SIZE, spec.visualSize());
        bolt.setPos(at);
        bolt.setDeltaMovement(velocity);
        return bolt;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ATTRIBUTE, MagicAttribute.ARCANE.ordinal());
        builder.define(SIZE, 0.7F);
    }

    public MagicAttribute attribute() {
        MagicAttribute[] all = MagicAttribute.values();
        int index = entityData.get(ATTRIBUTE);
        return index >= 0 && index < all.length ? all[index] : MagicAttribute.ARCANE;
    }

    /** The orb's radius in blocks, as the blast it carries is sized. */
    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                burst(hit.getLocation());
                return;
            }
            if (tickCount > LIFE) {
                burst(position());
                return;
            }
        }
        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.5F);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof GolemEntity) && !(target instanceof GolemBoltEntity);
    }

    private void burst(Vec3 at) {
        if (spec != null && level() instanceof ServerLevel level) {
            // Pulled back a touch along the flight, so a burst on a wall is not inside it.
            Vec3 back = getDeltaMovement().normalize().scale(-0.3D);
            Entity owner = getOwner();
            MagicExplosionService.explode(level, at.add(back), spec, owner, 1);
        }
        discard();
    }

    @Override
    public boolean isNoGravity() {
        return true;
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
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Nullable
    public BlastSpec spec() {
        return spec;
    }
}
