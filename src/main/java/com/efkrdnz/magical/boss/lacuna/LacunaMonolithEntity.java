package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A pillar of stone the Lacuna drops through the sky of its arena: {@link #WIDE} blocks square and
 * {@link #TALL} high. It falls, crushes what it lands on and throws what stands near, then stands -
 * solid, something to hide behind - and crumbles. It is never blocks in the world, so it leaves
 * nothing behind in the ground the arena gives back. Never saved.
 */
public final class LacunaMonolithEntity extends Entity {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(LacunaMonolithEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(LacunaMonolithEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> WIDTH = SynchedEntityData.defineId(LacunaMonolithEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEIGHT = SynchedEntityData.defineId(LacunaMonolithEntity.class, EntityDataSerializers.INT);

    /** What a landing does to whatever is under it. */
    public static final float CRUSH = 20.0F;
    public static final int WIDE = 3;
    public static final int TALL = 7;
    /** How far out from its foot the landing throws what stands near. */
    public static final double SHOCK = 5.0D;
    /** Ticks it stands after landing before it crumbles. */
    public static final int STANDS = 240;
    private static final double GRAVITY = 0.04D;
    private static final double TERMINAL = 1.2D;

    private UUID owner;
    private int standing;

    public LacunaMonolithEntity(EntityType<? extends LacunaMonolithEntity> type, Level level) {
        super(type, level);
    }

    public static LacunaMonolithEntity drop(ServerLevel level, Vec3 at, BlockState block, Entity owner) {
        LacunaMonolithEntity monolith = new LacunaMonolithEntity(MagicalEntities.LACUNA_MONOLITH.get(), level);
        monolith.setPos(at.x, at.y, at.z);
        monolith.entityData.set(BLOCK, block);
        monolith.entityData.set(WIDTH, WIDE);
        monolith.entityData.set(HEIGHT, TALL);
        monolith.refreshDimensions();
        monolith.owner = owner == null ? null : owner.getUUID();
        level.addFreshEntity(monolith);
        return monolith;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCK, Blocks.OBSIDIAN.defaultBlockState());
        builder.define(LANDED, false);
        builder.define(WIDTH, 1);
        builder.define(HEIGHT, 1);
    }

    public int width() {
        return entityData.get(WIDTH);
    }

    public int height() {
        return entityData.get(HEIGHT);
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        return net.minecraft.world.entity.EntityDimensions.fixed(width() - 0.02F, height() - 0.02F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WIDTH.equals(key) || HEIGHT.equals(key)) {
            refreshDimensions();
        }
    }

    public BlockState block() {
        return entityData.get(BLOCK);
    }

    public boolean landed() {
        return entityData.get(LANDED);
    }

    @Override
    public void tick() {
        super.tick();
        if (!landed()) {
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(0.0D, Math.max(-TERMINAL, motion.y - GRAVITY), 0.0D);
            move(MoverType.SELF, getDeltaMovement());
            if (!level().isClientSide() && (onGround() || verticalCollisionBelow)) {
                land((ServerLevel) level());
            }
            if (tickCount > 200 && !level().isClientSide()) {
                discard();
            }
            return;
        }
        if (level() instanceof ServerLevel level && ++standing > STANDS) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block()), getX(), getY() + height() * 0.5D, getZ(),
                    120, width() * 0.4D, height() * 0.35D, width() * 0.4D, 0.08D);
            level.playSound(null, getX(), getY(), getZ(), block().getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0F, 0.6F);
            discard();
        }
    }

    private void land(ServerLevel level) {
        entityData.set(LANDED, true);
        setDeltaMovement(Vec3.ZERO);
        Entity source = owner == null ? null : level.getEntity(owner);
        AABB crush = getBoundingBox().inflate(0.15D, 0.2D, 0.15D);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, crush, LivingEntity::isAlive)) {
            if (body != source && !(body instanceof LacunaEntity)) {
                body.hurtServer(level, level.damageSources().fallingBlock(this), CRUSH);
            }
        }
        // The shock that runs out over the floor: what stands near is thrown off its feet.
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(SHOCK, 0.5D, SHOCK), LivingEntity::isAlive)) {
            if (body == source || body instanceof LacunaEntity) {
                continue;
            }
            Vec3 away = body.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (away.lengthSqr() > 1.0E-4D) {
                Vec3 push = away.normalize().scale(0.9D).add(0.0D, 0.45D, 0.0D);
                body.push(push.x, push.y, push.z);
                body.hurtMarked = true;
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block()), getX(), getY() + 0.05D, getZ(),
                160, width() * 0.6D, 0.1D, width() * 0.6D, 0.2D);
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.05D, getZ(), 30, width() * 0.8D, 0.05D, width() * 0.8D, 0.05D);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.35F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    @Override
    public boolean canBeCollidedWith() {
        return landed();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
