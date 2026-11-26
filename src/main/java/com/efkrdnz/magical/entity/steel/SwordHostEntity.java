package com.efkrdnz.magical.entity.steel;

import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordWeapons;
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

/**
 * Every sword of a wielder of Swordhand that is in neither of their hands, each with a hand of its own: what they
 * are and what they stand round. Where each of them is, both sides work out ({@link HostPose}). Never saved.
 */
public final class SwordHostEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RUNG = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> ARMS = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> STAND = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> SPENT = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> VOLLEY = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> MET = SynchedEntityData.defineId(SwordHostEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** One that has met something is seen for so long after. */
    public static final double SEEN = 8.0D;

    /** A sword of it. */
    public record Arm(ItemStack stack, WeaponKind kind) {}

    private CompoundTag read;
    private List<Arm> arms = List.of();

    public SwordHostEntity(EntityType<? extends SwordHostEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static SwordHostEntity of(ServerPlayer owner, List<ItemStack> swords, int rung) {
        SwordHostEntity host = new SwordHostEntity(MagicalEntities.SWORD_HOST.get(), owner.serverLevel());
        host.setPos(owner.position());
        host.entityData.set(OWNER, owner.getId());
        host.entityData.set(RUNG, rung);
        ListTag list = new ListTag();
        swords.forEach(sword -> list.add(sword.save(owner.registryAccess())));
        CompoundTag tag = new CompoundTag();
        tag.put("Arms", list);
        host.entityData.set(ARMS, tag);
        host.turnTo(null);
        return host;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(RUNG, 0);
        builder.define(ARMS, new CompoundTag());
        builder.define(STAND, new CompoundTag());
        builder.define(SPENT, 0);
        builder.define(VOLLEY, -1L);
        builder.define(MET, new CompoundTag());
    }

    // ---- told ----

    /** Round that body from now on; null for round their wielder. */
    public void turnTo(Entity body) {
        HostPose.Place was = entityData.get(STAND).isEmpty() ? null : place(1.0F);
        CompoundTag stand = new CompoundTag();
        stand.putInt("Target", body == null ? -1 : body.getId());
        stand.putLong("Since", level().getGameTime());
        stand.putDouble("Half", body == null ? 0.3D : body.getBbWidth() * 0.5D);
        stand.putDouble("Tall", body == null ? 1.8D : body.getBbHeight());
        if (was != null) {
            stand.putBoolean("WasHome", was.isHome());
            stand.putDouble("WasX", was.feet().x);
            stand.putDouble("WasY", was.feet().y);
            stand.putDouble("WasZ", was.feet().z);
            stand.putDouble("WasHalf", was.half());
            stand.putDouble("WasTall", was.height());
        }
        entityData.set(STAND, stand);
    }

    /** They all cut together, and it lands then. */
    public void volley(long lands) {
        entityData.set(VOLLEY, lands);
    }

    /** This one has met something that came from there, and is gone. */
    public void spend(int index, Vec3 way) {
        entityData.set(SPENT, entityData.get(SPENT) | 1 << index);
        if (way != null) {
            CompoundTag one = new CompoundTag();
            one.putLong("Time", level().getGameTime());
            one.putDouble("X", way.x);
            one.putDouble("Z", way.z);
            CompoundTag met = entityData.get(MET).copy();
            met.put(Integer.toString(index), one);
            entityData.set(MET, met);
        }
    }

    // ---- asked ----

    public int ownerId() {
        return entityData.get(OWNER);
    }

    public int rung() {
        return entityData.get(RUNG);
    }

    public double blade() {
        return Swordhand.hostBlade(rung());
    }

    /** All that set out, those that are spent as well: each keeps its place. */
    public List<Arm> arms() {
        CompoundTag tag = entityData.get(ARMS);
        if (tag != read) {
            read = tag;
            List<Arm> now = new ArrayList<>();
            for (Tag each : tag.getList("Arms", Tag.TAG_COMPOUND)) {
                ItemStack stack = ItemStack.parseOptional(registryAccess(), (CompoundTag) each);
                now.add(new Arm(stack, SwordWeapons.kind(stack)));
            }
            arms = List.copyOf(now);
        }
        return arms;
    }

    public boolean isSpent(int index) {
        return (entityData.get(SPENT) & 1 << index) != 0;
    }

    public long since() {
        return entityData.get(STAND).getLong("Since");
    }

    public boolean isHome() {
        return targetId() < 0;
    }

    public int targetId() {
        CompoundTag stand = entityData.get(STAND);
        return stand.isEmpty() ? -1 : stand.getInt("Target");
    }

    private HostPose.Place home(float partial) {
        Entity owner = level().getEntity(ownerId());
        return owner == null ? new HostPose.Place(true, getPosition(partial), 0.3D, 1.8D)
                : new HostPose.Place(true, owner.getPosition(partial), owner.getBbWidth() * 0.5D, owner.getBbHeight());
    }

    public HostPose.Place place(float partial) {
        if (isHome()) {
            return home(partial);
        }
        Entity target = level().getEntity(targetId());
        CompoundTag stand = entityData.get(STAND);
        return new HostPose.Place(false, target == null ? getPosition(partial) : target.getPosition(partial), stand.getDouble("Half"), stand.getDouble("Tall"));
    }

    private HostPose.Place was() {
        CompoundTag stand = entityData.get(STAND);
        return !stand.contains("WasX") ? null : new HostPose.Place(stand.getBoolean("WasHome"), new Vec3(stand.getDouble("WasX"), stand.getDouble("WasY"), stand.getDouble("WasZ")),
                stand.getDouble("WasHalf"), stand.getDouble("WasTall"));
    }

    /** Ticks since the cut this one is at landed, below 0 before it has; NaN when it is at none. */
    public double cutting(int index, double time) {
        double together = time - entityData.get(VOLLEY);
        if (entityData.get(VOLLEY) >= 0L && HostPose.isAtIt(together)) {
            return together;
        }
        return isHome() ? Double.NaN : HostPose.turned(time - since(), index, arms().size());
    }

    /** Where this one is, {@code partial} of a tick after the last. */
    public HostPose pose(int index, float partial) {
        return pose(index, level().getGameTime() + partial, partial);
    }

    /** The same at another time, with everything else where it is now. */
    public HostPose pose(int index, double time, float partial) {
        int count = arms().size();
        HostPose.Place place = place(partial);
        HostPose stood = HostPose.between(was(), place, time - since(), index, count, time);
        double t = cutting(index, time);
        return Double.isNaN(t) ? stood : HostPose.cut(stood, place, index, count, time, t);
    }

    /** Where one that is spent is, for the little while it is seen; null for one that is gone. */
    public HostPose met(int index, float partial) {
        CompoundTag met = entityData.get(MET).getCompound(Integer.toString(index));
        double t = level().getGameTime() + partial - met.getLong("Time");
        return met.isEmpty() || t > SEEN ? null
                : HostPose.meet(home(partial), new Vec3(met.getDouble("X"), 0.0D, met.getDouble("Z")), t);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            Entity owner = level().getEntity(ownerId());
            if (!(owner instanceof ServerPlayer player) || !player.isAlive()) {
                discard();
                return;
            }
            setPos(place(1.0F).feet());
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
