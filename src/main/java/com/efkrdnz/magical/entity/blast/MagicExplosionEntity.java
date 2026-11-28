package com.efkrdnz.magical.entity.blast;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastCrater;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.BlastTimeline;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * One magical explosion, from its charge to its last wisp of smoke. Never saved: a blast that is
 * unloaded is over. The spec rides the synced data, so every client draws the same blast from its
 * own copy of {@link BlastTimeline}; nothing else is sent.
 *
 * <p>The server plays its whole sequence from here ({@link MagicExplosionService#tick}): the charge,
 * the bang, the front sweeping out over the bodies gathered at the bang, the afterwind, a collapse
 * and its snap, a lingering cloud's bites, and the crater cut a budgeted slice a tick.
 */
public final class MagicExplosionEntity extends Entity {
    private static final EntityDataAccessor<Integer> ATTRIBUTE = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DESTRUCTION = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VISUAL = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(MagicExplosionEntity.class, EntityDataSerializers.INT);
    private static final double RENDER_DISTANCE_SQR = 256.0D * 256.0D;
    /**
     * Every blast in the client's level, so the drawing and the particles ask a list of the few
     * blasts there are rather than walk every entity in the level each frame and each tick. Touched
     * only on the client thread.
     */
    private static final List<MagicExplosionEntity> CLIENT_LIVE = new ArrayList<>();

    @Nullable
    private UUID owner;
    /** The crater being cut, or null; server only. */
    @Nullable
    private BlastCrater.Field crater;
    /** Bodies the front has still to reach, nearest first; server only, gathered at the bang. */
    private final List<LivingEntity> waiting = new ArrayList<>();
    /** How many blasts led to this one: a Cascade's own blasts set off no more. */
    private int generation;
    /** What this blast has cost the server thread, for {@code /magical-debug blast stats}. */
    private long spentNanos;
    private long worstNanos;
    private int ticksSpent;
    private int broken;
    /** Server time spent per phase this blast, for the stats line: the front, the pulls, the ground. */
    private long frontNanos;
    private long pullNanos;
    private long digNanos;
    /** The age the crater was finished at, or -1. */
    private int dugAt = -1;
    /** The bodies and items a pull draws, gathered every few ticks rather than every pull; server only. */
    private final List<LivingEntity> pulled = new ArrayList<>();
    private final List<ItemEntity> pulledItems = new ArrayList<>();
    private int pulledAt = -1_000_000;
    private int pulledItemsAt = -1_000_000;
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

    @Nullable
    public BlastCrater.Field crater() {
        return crater;
    }

    public void crater(@Nullable BlastCrater.Field field) {
        this.crater = field;
    }

    public List<LivingEntity> waiting() {
        return waiting;
    }

    public void broke(int blocks) {
        broken += blocks;
    }

    public List<LivingEntity> pulled() {
        return pulled;
    }

    public List<ItemEntity> pulledItems() {
        return pulledItems;
    }

    /** Whether the pulled bodies were gathered {@code every} ticks ago or more, and if so marks them gathered now. */
    public boolean regatherPulled(int every) {
        if (tickCount - pulledAt < every) {
            return false;
        }
        pulledAt = tickCount;
        return true;
    }

    public boolean regatherPulledItems(int every) {
        if (tickCount - pulledItemsAt < every) {
            return false;
        }
        pulledItemsAt = tickCount;
        return true;
    }

    /** Time spent in one phase, added to this blast's stats. */
    public void spentOn(int phase, long nanos) {
        switch (phase) {
            case 0 -> frontNanos += nanos;
            case 1 -> pullNanos += nanos;
            default -> digNanos += nanos;
        }
    }

    public void dugAt(int age) {
        if (dugAt < 0) {
            dugAt = age;
        }
    }

    /** The blasts in the client's level; empty on a server. Never hold it across ticks. */
    public static List<MagicExplosionEntity> clientLive() {
        return CLIENT_LIVE;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide && !CLIENT_LIVE.contains(this)) {
            CLIENT_LIVE.add(this);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (level().isClientSide) {
            CLIENT_LIVE.remove(this);
        }
    }

    public int generation() {
        return generation;
    }

    public void generation(int generation) {
        this.generation = generation;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        int age = tickCount - 1 - timeline().chargeTicks();
        long start = System.nanoTime();
        int brokenBefore = broken;
        MagicExplosionService.tick((ServerLevel) level(), this, age);
        long spent = System.nanoTime() - start;
        if (spent > 10_000_000L) {
            com.efkrdnz.magical.magic.blast.BlastStats.slow(this, age, spent, broken - brokenBefore);
        }
        spentNanos += spent;
        worstNanos = Math.max(worstNanos, spent);
        ticksSpent++;
        boolean digging = crater != null && !crater.done();
        if (age >= timeline().lifeTicks() && !digging) {
            waiting.clear();
            pulled.clear();
            pulledItems.clear();
            com.efkrdnz.magical.magic.blast.BlastStats.report(this, spentNanos, worstNanos, ticksSpent, broken,
                    frontNanos, pullNanos, digNanos, dugAt);
            discard();
        }
    }

    /** Everything the renderer can draw, for culling. */
    public AABB cullingBounds() {
        double r = timeline().reach();
        // A pillar of light stands far above everything else a blast draws.
        double up = com.efkrdnz.magical.magic.blast.BlastLook.of(spec().attribute())
                .has(com.efkrdnz.magical.magic.blast.BlastLook.Feature.PILLAR) ? r * 2.8D : r * 1.4D;
        return new AABB(getX() - r, getY() - r * 0.5D, getZ() - r, getX() + r, getY() + up, getZ() + r);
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
