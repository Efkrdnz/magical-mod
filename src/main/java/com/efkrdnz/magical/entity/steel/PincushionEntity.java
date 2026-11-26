package com.efkrdnz.magical.entity.steel;

import com.efkrdnz.magical.magic.kinesis.steel.PinPose;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The swords of a Pincushion that go into one thing, for who sees them: where they are is {@link PinPose}. Never saved. */
public final class PincushionEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> ARMS = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Long> BEGUN = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> HALF = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OUT = SynchedEntityData.defineId(PincushionEntity.class, EntityDataSerializers.INT);

    private CompoundTag read;
    private List<ItemStack> arms = List.of();

    public PincushionEntity(EntityType<? extends PincushionEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** {@code target} null for ground, which has its middle at {@code middle}. */
    public static PincushionEntity of(ServerPlayer owner, Entity target, Vec3 middle, double half, List<ItemStack> swords, int out) {
        PincushionEntity pins = new PincushionEntity(MagicalEntities.PINCUSHION.get(), owner.serverLevel());
        pins.setPos(middle);
        pins.entityData.set(OWNER, owner.getId());
        pins.entityData.set(TARGET, target == null ? -1 : target.getId());
        pins.entityData.set(HALF, (float) half);
        pins.entityData.set(OUT, out);
        pins.entityData.set(BEGUN, owner.level().getGameTime());
        ListTag list = new ListTag();
        swords.forEach(sword -> list.add(sword.save(owner.registryAccess())));
        CompoundTag tag = new CompoundTag();
        tag.put("Arms", list);
        pins.entityData.set(ARMS, tag);
        owner.serverLevel().addFreshEntity(pins);
        return pins;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(TARGET, -1);
        builder.define(ARMS, new CompoundTag());
        builder.define(BEGUN, 0L);
        builder.define(HALF, 0.5F);
        builder.define(OUT, PinPose.IN + PinPose.STAYS);
    }

    /** They come out then, and not when they were to. */
    public void out(int tick) {
        entityData.set(OUT, tick);
    }

    public int out() {
        return entityData.get(OUT);
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    public int targetId() {
        return entityData.get(TARGET);
    }

    public double half() {
        return entityData.get(HALF);
    }

    public double age(float partial) {
        return level().getGameTime() + partial - entityData.get(BEGUN);
    }

    public List<ItemStack> arms() {
        CompoundTag tag = entityData.get(ARMS);
        if (tag != read) {
            read = tag;
            List<ItemStack> now = new ArrayList<>();
            for (Tag each : tag.getList("Arms", Tag.TAG_COMPOUND)) {
                now.add(ItemStack.parseOptional(registryAccess(), (CompoundTag) each));
            }
            arms = List.copyOf(now);
        }
        return arms;
    }

    /** The middle of what they go into. */
    public Vec3 middle(float partial) {
        Entity target = targetId() < 0 ? null : level().getEntity(targetId());
        return target == null ? getPosition(partial) : target.getPosition(partial).add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
    }

    @Override
    public void tick() {
        super.tick();
        Entity target = targetId() < 0 ? null : level().getEntity(targetId());
        if (target != null) {
            // Where it was is where they are when it is gone.
            setPos(target.getBoundingBox().getCenter());
        }
        if (!level().isClientSide && age(0.0F) > out() + PinPose.COMES_OUT + PinPose.GONE) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
