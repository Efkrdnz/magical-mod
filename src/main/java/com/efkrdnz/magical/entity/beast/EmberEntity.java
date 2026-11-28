package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.lion.AshmaneRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The ember an Ashmane Lion spits: a coal on a shallow arc that sets what it hits alight. It edits
 * no block; it is never saved.
 */
public class EmberEntity extends Projectile implements BeastSpell {
    public static final double SPEED = 1.1;
    public static final double GRAVITY = 0.02;
    public static final int LIFE = 50;

    private float damage;
    private int age;

    public EmberEntity(EntityType<? extends EmberEntity> type, Level level) {
        super(type, level);
    }

    public static EmberEntity spit(ServerLevel level, AshmaneLionEntity lion, Vec3 from, Vec3 aim, float damage) {
        EmberEntity ember = new EmberEntity(com.efkrdnz.magical.registry.MagicalEntities.EMBER.get(), level);
        ember.setOwner(lion);
        ember.damage = damage;
        ember.setPos(from);
        // A shallow lob: aimed a little high for the drop over the distance.
        double flight = aim.length() / SPEED;
        Vec3 v = aim.add(0, 0.5 * GRAVITY * flight * flight, 0).normalize().scale(SPEED);
        ember.setDeltaMovement(v);
        level.addFreshEntity(ember);
        return ember;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public int beastNatures() {
        return BeastDamageTypes.FIRE_NATURES;
    }

    @Override
    public void tick() {
        super.tick();
        if (++age > LIFE || isInWater()) {
            if (!level().isClientSide()) {
                if (isInWater()) {
                    ((ServerLevel) level()).sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.02);
                }
                discard();
            }
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !level().isClientSide()) {
            hitTargetOrDeflectSelf(hit);
            if (isRemoved()) {
                return;
            }
        }
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        setDeltaMovement(v.x * 0.99, v.y - GRAVITY, v.z * 0.99);
        if (level().isClientSide()) {
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0.01, 0);
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.02, 0);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && FloorBeasts.mayHurt(getOwner(), target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel server) || !(result.getEntity() instanceof LivingEntity body)) {
            return;
        }
        AshmaneLionEntity.burn(server, getOwner(), this, body, damage, AshmaneRules.EMBER_BURN);
        burst(server, result.getLocation());
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel server) {
            burst(server, result.getLocation());
            discard();
        }
    }

    private void burst(ServerLevel server, Vec3 at) {
        server.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.06);
        server.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.0);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.5F, 1.3F);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
