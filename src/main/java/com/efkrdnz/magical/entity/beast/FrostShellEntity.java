package com.efkrdnz.magical.entity.beast;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The ice a body is frozen solid in (the Apex owl's Dead Stillness): it rides the body it holds,
 * drawn as a shell of ice round its box by {@code FrostShellRenderer}, and shatters when its time is
 * up or its body is gone. The hold itself is the {@code ROOTED} status; this is only the ice. Never saved.
 */
public class FrostShellEntity extends Entity {
    private static final EntityDataAccessor<Integer> BODY = SynchedEntityData.defineId(FrostShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(FrostShellEntity.class, EntityDataSerializers.INT);

    private int age;

    public FrostShellEntity(EntityType<? extends FrostShellEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static FrostShellEntity encase(ServerLevel level, LivingEntity body, int life) {
        FrostShellEntity shell = new FrostShellEntity(com.efkrdnz.magical.registry.MagicalEntities.FROST_SHELL.get(), level);
        shell.setPos(body.position());
        shell.entityData.set(BODY, body.getId());
        shell.entityData.set(LIFE, life);
        level.addFreshEntity(shell);
        level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.2F, 0.6F);
        return shell;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BODY, -1);
        builder.define(LIFE, 60);
    }

    public Entity body() {
        return level().getEntity(entityData.get(BODY));
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public int age() {
        return age;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        Entity body = body();
        if (body != null) {
            setPos(body.position());
        }
        if (level() instanceof ServerLevel server && (age >= life() || body == null || !body.isAlive())) {
            double h = body == null ? 1.0 : body.getBbHeight();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    getX(), getY() + h * 0.5, getZ(), 40, 0.4, h * 0.3, 0.4, 0.2);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2F, 0.8F);
            discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
