package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.magic.service.Bodies;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An ice feather the Rimeplume Owl throws (from the Dire): straight and quick, a little gravity. A
 * body it strikes takes cold and chill; one that misses <b>sticks in the ground as ice</b> - it stands
 * where it struck for {@link RimeplumeRules#SHARD_TICKS}, chilling whatever stands at it - and then
 * shatters. It edits no block. Never saved.
 */
public class IceQuillEntity extends Projectile implements BeastSpell {
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(IceQuillEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int FLIGHT = 40;
    public static final double GRAVITY = 0.015;

    private float damage;
    private int age;
    private int stuckAge;

    public IceQuillEntity(EntityType<? extends IceQuillEntity> type, Level level) {
        super(type, level);
    }

    public static IceQuillEntity throwQuill(ServerLevel level, RimeplumeOwlEntity owl, Vec3 from, Vec3 direction, float damage) {
        IceQuillEntity quill = new IceQuillEntity(com.efkrdnz.magical.registry.MagicalEntities.ICE_QUILL.get(), level);
        quill.setOwner(owl);
        quill.damage = damage;
        quill.setPos(from);
        Vec3 v = direction.normalize().scale(RimeplumeRules.QUILL_SPEED);
        quill.setDeltaMovement(v);
        quill.face(v);
        level.addFreshEntity(quill);
        return quill;
    }

    private void face(Vec3 v) {
        setYRot((float) (Math.atan2(v.x, v.z) * (180.0 / Math.PI)));
        setXRot((float) (Math.atan2(v.y, v.horizontalDistance()) * (180.0 / Math.PI)));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STUCK, false);
    }

    public boolean stuck() {
        return entityData.get(STUCK);
    }

    public int stuckAge() {
        return stuckAge;
    }

    @Override
    public int beastNatures() {
        return com.efkrdnz.magical.magic.physics.SpellNature.COLD.bit();
    }

    @Override
    public void tick() {
        super.tick();
        if (stuck()) {
            stuckAge++;
            setDeltaMovement(Vec3.ZERO);
            if (level() instanceof ServerLevel server) {
                if (stuckAge >= RimeplumeRules.SHARD_TICKS) {
                    server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                            getX(), getY() + 0.3, getZ(), 12, 0.2, 0.2, 0.2, 0.1);
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.4F, 1.6F);
                    discard();
                    return;
                }
                if (stuckAge % 5 == 0 && getOwner() instanceof RimeplumeOwlEntity owl) {
                    double r = RimeplumeRules.SHARD_REACH;
                    for (LivingEntity body : Bodies.of(server, LivingEntity.class, new AABB(position(), position()).inflate(r, 1.5, r),
                            e -> FloorBeasts.mayHurt(owl, e))) {
                        owl.addChill(body, 0.08);
                    }
                }
            } else if (random.nextInt(6) == 0) {
                level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 0, 0.02, 0);
            }
            return;
        }
        if (++age > FLIGHT) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !level().isClientSide()) {
            hitTargetOrDeflectSelf(hit);
            if (isRemoved() || stuck()) {
                return;
            }
        }
        Vec3 v = getDeltaMovement().add(0, -GRAVITY, 0);
        setDeltaMovement(v);
        face(v);
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (level().isClientSide() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 0, 0, 0);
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
        body.invulnerableTime = 0;
        com.efkrdnz.magical.magic.MagicDamageService.hurt(body, BeastDamageTypes.frost(server, this, owner), damage);
        if (owner instanceof RimeplumeOwlEntity owl) {
            owl.addChill(body, RimeplumeRules.QUILL_CHILL);
        }
        Vec3 at = result.getLocation();
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), at.x, at.y, at.z, 10, 0.15, 0.15, 0.15, 0.1);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.5F, 1.8F);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel server) {
            // It sticks where it struck, buried a little, at the angle it flew.
            Vec3 at = result.getLocation().subtract(getDeltaMovement().normalize().scale(0.15));
            setPos(at.x, at.y, at.z);
            setDeltaMovement(Vec3.ZERO);
            entityData.set(STUCK, true);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 0.6F, 1.7F);
        }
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
