package com.efkrdnz.magical.entity;

import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.tower.site.TowerGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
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
 * Invisible, persistent anchor that projects the massive flux aura around a dungeon tower.
 * Place it at the center of the tower footprint, at floor level: the aura cylinder is
 * anchored at the entity's Y and rises {@code height()} blocks. Radius and height can be
 * overridden via the {@code Radius} / {@code Height} NBT tags when summoning, and {@code TopRadius}
 * is the radius at the crown, the shell bending from one to the other ({@link TowerAuraShape}); left
 * out, it is the same as {@code Radius} and the aura stands straight:
 * {@code /summon magical:tower_aura ~ ~ ~ {Radius:55f,TopRadius:22f,Height:371f}}.
 */
public final class TowerAuraEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(TowerAuraEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOP_RADIUS = SynchedEntityData.defineId(TowerAuraEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(TowerAuraEntity.class, EntityDataSerializers.FLOAT);
    private static final float MIN_RADIUS = 2.0F;
    private static final double RENDER_DISTANCE_SQR = 512.0D * 512.0D;

    public TowerAuraEntity(EntityType<? extends TowerAuraEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Default fits a 47-block-diameter tower with a small breathing margin.
        builder.define(RADIUS, 26.0F);
        builder.define(TOP_RADIUS, 26.0F);
        builder.define(HEIGHT, 320.0F);
    }

    @Override
    public void tick() {
        super.tick();
        // Menace at the crown: a visual-only lightning strike at the aura's peak,
        // on average every ~11 seconds (with occasional double strikes).
        if (level() instanceof ServerLevel server && random.nextInt(220) == 0) {
            strikeCrown(server);
            if (random.nextInt(4) == 0) {
                strikeCrown(server);
            }
        }
    }

    private void strikeCrown(ServerLevel server) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(server, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(getX(), getY() + height(), getZ());
            server.addFreshEntity(bolt);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Radius")) {
            entityData.set(RADIUS, Math.max(MIN_RADIUS, tag.getFloat("Radius")));
        }
        // Read after Radius: an aura summoned without a crown radius stands straight at its own.
        entityData.set(TOP_RADIUS, tag.contains("TopRadius") ? Math.max(MIN_RADIUS, tag.getFloat("TopRadius")) : radius());
        if (tag.contains("Height")) {
            entityData.set(HEIGHT, Math.max(4.0F, tag.getFloat("Height")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Radius", radius());
        tag.putFloat("TopRadius", topRadius());
        tag.putFloat("Height", height());
    }

    /** Culling volume spanning the whole aura, at its widest; used by the renderer. */
    public AABB cullingBounds() {
        double r = TowerAuraShape.widest(radius(), topRadius()) + 4.0D;
        return new AABB(getX() - r, getY() - 2.0D, getZ() - r, getX() + r, getY() + height() + 4.0D, getZ() + r);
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

    /** {@code /kill} and everything else that kills outright: the aura of the guarded overworld tower stays. */
    @Override
    public void kill(ServerLevel level) {
        if (TowerGuard.protects(level, blockPosition())) {
            return;
        }
        super.kill(level);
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

    public float radius() {
        return entityData.get(RADIUS);
    }

    /** The radius at the crown; equal to {@link #radius()} for a straight aura. */
    public float topRadius() {
        return entityData.get(TOP_RADIUS);
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    public static TowerAuraEntity create(ServerLevel level, double x, double y, double z, float radius, float topRadius, float height) {
        TowerAuraEntity aura = new TowerAuraEntity(MagicalEntities.TOWER_AURA.get(), level);
        aura.setPos(x, y, z);
        aura.entityData.set(RADIUS, Math.max(MIN_RADIUS, radius));
        aura.entityData.set(TOP_RADIUS, Math.max(MIN_RADIUS, topRadius));
        aura.entityData.set(HEIGHT, height);
        return aura;
    }
}
