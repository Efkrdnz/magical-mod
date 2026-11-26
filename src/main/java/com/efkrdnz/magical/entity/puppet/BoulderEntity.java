package com.efkrdnz.magical.entity.puppet;

import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Ground a puppeteer's hand let go of in one lump, hung on a string until something walks under it, then dropped. It
 * rolls to rest and crushes what it comes down on by how big it is. At its end every block of it falls where it is, as
 * a golem's do, and only those that were the world's to begin with stay.
 */
public final class BoulderEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> MADE_OF = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> HUNG = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double FALL = 0.08D;
    private static final double ROLLS = 0.92D;
    /** How fast it has to come down to crush. */
    private static final double CRUSHES_FROM = 0.25D;
    private static final int LIFE = 1200;
    private static final double SCATTER = 0.1D;

    private UUID owner;
    private BitSet kept = new BitSet();
    private int left = LIFE;
    private boolean crumbled;
    private List<BlockState> states = List.of();
    private float radius = 0.5F;
    /** Client only: how far round it has rolled. */
    public float roll;
    public float rollO;

    public BoulderEntity(EntityType<? extends BoulderEntity> type, Level level) {
        super(type, level);
    }

    /** Hung where the lump was; null where the world would not have it. */
    public static BoulderEntity make(ServerPlayer owner, Vec3 at, List<BlockState> states, BitSet kept) {
        ServerLevel level = owner.serverLevel();
        BoulderEntity boulder = new BoulderEntity(MagicalEntities.BOULDER.get(), level);
        boulder.owner = owner.getUUID();
        boulder.kept = kept;
        boulder.setStates(states);
        boulder.setHung(true);
        boulder.setPos(at.x, at.y - boulder.radius, at.z);
        return level.addFreshEntity(boulder) ? boulder : null;
    }

    // ---- what it is made of ----

    private void setStates(List<BlockState> blocks) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("states", blocks.stream().mapToInt(Block::getId).toArray());
        entityData.set(MADE_OF, tag);
        read();
    }

    private void read() {
        int[] ids = entityData.get(MADE_OF).getIntArray("states");
        List<BlockState> read = new ArrayList<>(ids.length);
        for (int id : ids) {
            read.add(Block.stateById(id));
        }
        states = read;
        radius = radius(read.size());
        refreshDimensions();
    }

    /** Of a ball of so many blocks. */
    public static float radius(int blocks) {
        return (float) Math.max(0.5D, Math.cbrt(Math.max(1, blocks) * 3.0D / (4.0D * Math.PI)));
    }

    public List<BlockState> states() {
        return states;
    }

    public float radius() {
        return radius;
    }

    public boolean isHung() {
        return entityData.get(HUNG);
    }

    public void setHung(boolean hung) {
        entityData.set(HUNG, hung);
        setNoGravity(hung);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(radius * 2.0F, radius * 2.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MADE_OF, new CompoundTag());
        builder.define(HUNG, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MADE_OF.equals(key)) {
            read();
        }
    }

    // ---- the tick ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            rollO = roll;
            roll += (float) (getDeltaMovement().horizontalDistance() / Math.max(0.5D, radius));
            return;
        }
        if (--left <= 0) {
            crumble();
            return;
        }
        if (isHung()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 was = getDeltaMovement();
        boolean wasFalling = !onGround() && was.y < -CRUSHES_FROM;
        Vec3 now = new Vec3(was.x, (was.y - FALL) * 0.98D, was.z);
        setDeltaMovement(now);
        move(MoverType.SELF, now);
        if (onGround()) {
            if (wasFalling) {
                land(-was.y);
            }
            setDeltaMovement(getDeltaMovement().x * ROLLS, 0.0D, getDeltaMovement().z * ROLLS);
        }
        hasImpulse = true;
    }

    /** Down on whatever is under it, by how hard and how big. */
    private void land(double speed) {
        ServerLevel level = (ServerLevel) level();
        float damage = (float) ((3.0D + 2.5D * radius) * Math.min(2.5D, speed * 2.0D));
        Entity by = owner == null ? null : level.getEntity(owner);
        DamageSource source = level.damageSources().fallingBlock(this);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(0.2D, 0.4D, 0.2D),
                body -> body.isAlive() && body != by && !(by instanceof ServerPlayer player && KinesisService.spared(player, body)))) {
            MagicDamageService.hurt(body, source, damage, MagicContent.PUPPET_HANG.id());
        }
        BlockState first = states.isEmpty() ? null : states.getFirst();
        if (first != null) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, first), getX(), getY() + 0.1D, getZ(), 30, radius * 0.6D, 0.1D, radius * 0.6D, 0.1D);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F + 0.2F * radius, 0.7F);
    }

    /** Every block of it falls from where it is. */
    public void crumble() {
        if (crumbled || !(level() instanceof ServerLevel level)) {
            return;
        }
        crumbled = true;
        for (int i = 0; i < states.size(); i++) {
            BlockState state = states.get(i);
            Vec3 at = position().add(random.nextGaussian() * radius * 0.4D, radius + random.nextGaussian() * radius * 0.3D, random.nextGaussian() * radius * 0.4D);
            if (i % 3 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 6, 0.3D, 0.3D, 0.3D, 0.05D);
            }
            if (!kept.get(i)) {
                continue;
            }
            FallingBlockEntity block = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
            CompoundTag tag = new CompoundTag();
            tag.put("BlockState", NbtUtils.writeBlockState(state));
            tag.putInt("Time", 1);
            block.load(tag);
            block.setPos(at);
            block.setStartPos(BlockPos.containing(at));
            block.setDeltaMovement(random.nextGaussian() * SCATTER, random.nextDouble() * SCATTER, random.nextGaussian() * SCATTER);
            level.addFreshEntity(block);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F);
        discard();
    }

    // ---- what it is not ----

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !kept.isEmpty() && super.shouldBeSaved();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag blocks = new ListTag();
        states.forEach(state -> blocks.add(NbtUtils.writeBlockState(state)));
        tag.put("MadeOf", blocks);
        tag.putLongArray("Kept", kept.toLongArray());
        tag.putInt("Left", left);
        // Nothing holds it up once it has been saved.
        tag.putBoolean("Hung", false);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        List<BlockState> blocks = new ArrayList<>();
        for (Tag block : tag.getList("MadeOf", Tag.TAG_COMPOUND)) {
            blocks.add(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), (CompoundTag) block));
        }
        setStates(blocks);
        kept = BitSet.valueOf(tag.getLongArray("Kept"));
        left = tag.contains("Left") ? tag.getInt("Left") : LIFE;
        setHung(tag.getBoolean("Hung"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
