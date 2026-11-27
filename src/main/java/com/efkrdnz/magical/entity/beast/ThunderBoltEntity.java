package com.efkrdnz.magical.entity.beast;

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
 * The bolt a Thunderhorn spits: straight, quick, no gravity, drawn as a short jagged streak by
 * {@code ThunderBoltRenderer}. A hit hurts what it meets and, from the Ancient, chains on to the
 * next bodies ({@link ThunderhornWolfEntity#chainFrom}). Never saved.
 */
public class ThunderBoltEntity extends Projectile implements BeastSpell {
    public static final double SPEED = 1.6;
    public static final int LIFE = 30;

    private float damage;
    private int age;

    public ThunderBoltEntity(EntityType<? extends ThunderBoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public static ThunderBoltEntity spit(ServerLevel level, ThunderhornWolfEntity wolf, Vec3 from, Vec3 direction, float damage) {
        ThunderBoltEntity bolt = new ThunderBoltEntity(com.efkrdnz.magical.registry.MagicalEntities.THUNDER_BOLT.get(), level);
        bolt.setOwner(wolf);
        bolt.damage = damage;
        bolt.setPos(from);
        Vec3 v = direction.normalize().scale(SPEED);
        bolt.setDeltaMovement(v);
        bolt.setYRot((float) (Math.atan2(v.x, v.z) * (180.0 / Math.PI)));
        bolt.setXRot((float) (Math.atan2(v.y, v.horizontalDistance()) * (180.0 / Math.PI)));
        level.addFreshEntity(bolt);
        return bolt;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public int beastNatures() {
        return BeastDamageTypes.LIGHTNING_NATURES;
    }

    @Override
    public void tick() {
        super.tick();
        if (++age > LIFE) {
            if (!level().isClientSide()) {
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
        if (level().isClientSide() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(),
                    (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2);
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
        Entity owner = getOwner();
        ThunderhornWolfEntity.zap(server, owner, this, body, damage, true);
        if (owner instanceof ThunderhornWolfEntity wolf) {
            wolf.chainFrom(server, body);
        }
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
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.35);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.35F, 1.8F);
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
