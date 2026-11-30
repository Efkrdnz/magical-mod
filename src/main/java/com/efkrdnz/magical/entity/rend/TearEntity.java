package com.efkrdnz.magical.entity.rend;

import com.efkrdnz.magical.magic.kinesis.rend.GateMath;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An opening in the air: being ripped, or a slit, a door, one end of a gate, a seam waiting for its other
 * end, or closing. {@link TearService} says which; this is where it stands and what crosses it. It stands
 * where the hands went in, upright, and grows up from there ({@link TearSize#rise}). Never saved.
 */
public final class TearEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BEGAN = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    /** The skill's tuning, so a client knows how far the hands have pulled. */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    /** The colour of the sky on the far side; -1 for none. */
    private static final EntityDataAccessor<Integer> FAR_SKY = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.FLOAT);
    /** Stands about its own middle, any way up, rather than on where hands went in. */
    private static final EntityDataAccessor<Boolean> LOOSE = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.BOOLEAN);
    /** A slit anybody may reach into: it can be aimed at and used. */
    private static final EntityDataAccessor<Boolean> SHARED = SynchedEntityData.defineId(TearEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks an opening takes to close. */
    public static final int CLOSING_TICKS = 12;
    /** Ticks two hands take to fly to an opening and slam it, and the one they meet on. */
    public static final int SHUTTING_TICKS = 14;
    public static final int SHUT_ON = 7;
    /** How wide and how high a seam is. */
    public static final float SEAM_WIDTH = 0.14F;
    private static final int AGAIN_TICKS = 10;
    /** A mouth nothing has asked for in this long closes. */
    private static final int KEPT_TICKS = 4;
    private static final double SWEPT = 4.0D;

    public enum State {
        // Sent by ordinal: add at the end.
        RIPPING, SLIT, DOOR, GATE, SEAM, SHUTTING, CLOSING, MOUTH;

        private static final State[] VALUES = values();

        /** Something may go through. */
        public boolean isOpen() {
            return this == DOOR || this == GATE;
        }
    }

    private UUID owner;
    private int kept;
    private final Map<UUID, Vec3> before = new HashMap<>();
    private final Map<UUID, Integer> crossed = new HashMap<>();

    private State lastState;
    private State cameFrom;
    private float lastWidth;
    private float lastHeight;
    private float fromWidth;
    private float fromHeight;
    private int stateAge;

    public TearEntity(EntityType<? extends TearEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Where hands have just gone in. */
    public static TearEntity rip(ServerPlayer owner, Vec3 at, float yaw, float size, float speed) {
        TearEntity tear = stand(owner, owner.serverLevel(), at, yaw);
        tear.entityData.set(SIZE, size);
        tear.entityData.set(SPEED, speed);
        owner.level().addFreshEntity(tear);
        return tear;
    }

    /** An opening no hands made: the far end of a gate. Null where the world will not have it. */
    public static TearEntity open(ServerPlayer owner, ServerLevel level, Vec3 at, float yaw, State state, float width, float height) {
        TearEntity tear = stand(owner, level, at, yaw);
        tear.become(state, width, height);
        return level.addFreshEntity(tear) ? tear : null;
    }

    /** What a Hold pushes something through: there as long as it is {@link #keep kept}, and nothing crosses it. */
    public static TearEntity mouth(ServerPlayer owner, ServerLevel level, Vec3 middle, Vec3 way, float width, float height) {
        TearEntity tear = stand(owner, level, middle, (float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        tear.entityData.set(LOOSE, true);
        tear.entityData.set(PITCH, (float) Math.toDegrees(-Math.asin(Mth.clamp(way.y / Math.max(1.0E-6D, way.length()), -1.0D, 1.0D))));
        tear.become(State.MOUTH, width, height);
        level.addFreshEntity(tear);
        return tear;
    }

    private static TearEntity stand(ServerPlayer owner, ServerLevel level, Vec3 at, float yaw) {
        TearEntity tear = new TearEntity(MagicalEntities.TEAR.get(), level);
        tear.setPos(at);
        tear.owner = owner.getUUID();
        tear.entityData.set(OWNER, owner.getId());
        tear.entityData.set(YAW, yaw);
        tear.entityData.set(BEGAN, level.getGameTime());
        return tear;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(STATE, State.RIPPING.ordinal());
        builder.define(BEGAN, 0L);
        builder.define(WIDTH, 0.0F);
        builder.define(HEIGHT, 0.0F);
        builder.define(YAW, 0.0F);
        builder.define(SIZE, 1.0F);
        builder.define(SPEED, 1.0F);
        builder.define(FAR_SKY, -1);
        builder.define(PITCH, 0.0F);
        builder.define(LOOSE, false);
        builder.define(SHARED, false);
    }

    // ---- what it is ----

    public State state() {
        return State.VALUES[Mth.clamp(entityData.get(STATE), 0, State.VALUES.length - 1)];
    }

    public UUID owner() {
        return owner;
    }

    /** The wielder's entity id, for a client. */
    public int ownerId() {
        return entityData.get(OWNER);
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    public float yaw() {
        return entityData.get(YAW);
    }

    public int farSky() {
        return entityData.get(FAR_SKY);
    }

    public void setFarSky(int rgb) {
        entityData.set(FAR_SKY, rgb);
    }

    /** A slit anybody may reach into. */
    public boolean shared() {
        return entityData.get(SHARED);
    }

    public void setShared(boolean shared) {
        entityData.set(SHARED, shared);
        refreshBox();
    }

    public void become(State state, float width, float height) {
        entityData.set(WIDTH, width);
        entityData.set(HEIGHT, height);
        entityData.set(STATE, state.ordinal());
        stateAge = 0;
        before.clear();
        refreshBox();
    }

    /** What the hands have pulled so far. */
    public TearSize reached(float partial) {
        return TearSize.of(Math.max(0.0F, level().getGameTime() - entityData.get(BEGAN) + partial), entityData.get(SIZE), entityData.get(SPEED));
    }

    /** The way through. */
    public Vec3 way() {
        return Vec3.directionFromRotation(entityData.get(PITCH), yaw());
    }

    /** How far over where it stands its middle is, when it is that high. */
    public double rise(double high) {
        return entityData.get(LOOSE) ? 0.0D : TearSize.rise(high);
    }

    /** Another few ticks. */
    public void keep() {
        kept = tickCount;
    }

    /** The opening as a face, so wide and so high as it is now. */
    public GateMath.Face face() {
        return GateMath.Face.of(position().add(0.0D, rise(height()), 0.0D), way());
    }

    public AABB bounds(double margin) {
        GateMath.Face face = face();
        double wide = width() * 0.5D;
        double high = height() * 0.5D;
        Vec3 at = face.at();
        return new AABB(at, at).inflate(Math.abs(face.right().x) * wide + margin, high + margin, Math.abs(face.right().z) * wide + margin);
    }

    // ---- what a client draws it by ----

    /** Ticks since it became what it is. */
    public float stateAge(float partial) {
        return stateAge + partial;
    }

    /** Ticks since the hands went in. */
    public float age(float partial) {
        return Math.max(0.0F, level().getGameTime() - entityData.get(BEGAN) + partial);
    }

    /** What it was before; null for one first seen as it is. */
    public State cameFrom() {
        return cameFrom;
    }

    /** How wide it was then. */
    public float fromWidth() {
        return fromWidth;
    }

    public float shownWidth(float partial) {
        if (state() == State.RIPPING) {
            return (float) reached(partial).width();
        }
        return eased(fromWidth, width(), partial);
    }

    public float shownHeight(float partial) {
        if (state() == State.RIPPING) {
            return (float) reached(partial).height();
        }
        return eased(fromHeight, height(), partial);
    }

    private float eased(float from, float to, float partial) {
        float t = stateAge + partial;
        if (state() == State.SHUTTING) {
            // Nothing moves until the hands are on it, and then all of it at once.
            float u = Mth.clamp((t - 3.5F) / (SHUT_ON - 3.5F), 0.0F, 1.0F);
            return from + (to - from) * u * u * u;
        }
        float u = Mth.clamp(t / (state() == State.CLOSING ? CLOSING_TICKS : 7.0F), 0.0F, 1.0F);
        if (state() == State.CLOSING) {
            return from + (to - from) * u * u;
        }
        // It springs past where it was let go, and settles.
        float spring = 1.0F - (float) (Math.exp(-3.2D * u) * Math.cos(5.6D * u)) * (1.0F - u);
        return from + (to - from) * spring + (from == to ? to * 0.07F * Mth.sin(u * Mth.PI) * (1.0F - u) : 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        stateAge++;
        boolean isOver = state() == State.MOUTH ? tickCount - kept > KEPT_TICKS : owner == null || !TearService.owns(owner, this);
        if (isOver && state() != State.CLOSING && state() != State.SHUTTING) {
            close();
        }
        if (state() == State.CLOSING && stateAge > CLOSING_TICKS || state() == State.SHUTTING && stateAge > SHUTTING_TICKS) {
            discard();
            return;
        }
        crossed.values().removeIf(tick -> tickCount - tick > AGAIN_TICKS);
        if (state().isOpen()) {
            watch();
        }
    }

    private void clientTick() {
        stateAge++;
        State state = state();
        if (lastState != null && (state != lastState || lastWidth != width() || lastHeight != height())) {
            fromWidth = lastState == State.RIPPING ? (float) reached(0.0F).width() : lastWidth;
            fromHeight = lastState == State.RIPPING ? (float) reached(0.0F).height() : lastHeight;
            stateAge = 0;
            cameFrom = lastState;
        } else if (lastState == null) {
            // Seen for the first time open: it opens for us now.
            fromWidth = 0.0F;
            fromHeight = height() * 0.4F;
        }
        lastState = state;
        lastWidth = width();
        lastHeight = height();
    }

    public void close() {
        if (state() == State.CLOSING || state() == State.SHUTTING) {
            return;
        }
        TearSize now = reached(0.0F);
        if (state() == State.RIPPING) {
            entityData.set(WIDTH, (float) now.width());
            entityData.set(HEIGHT, (float) now.height());
        }
        become(State.CLOSING, 0.0F, height() * 0.5F);
    }

    /** Everything movable whose middle has gone from one side to the other since the last tick, once. */
    private void watch() {
        Map<UUID, Vec3> seen = new HashMap<>();
        GateMath.Face face = face();
        for (Entity entity : Bodies.around(level(), this, bounds(SWEPT), found -> !found.isSpectator() && !found.isPassenger())) {
            Vec3 now = entity.getBoundingBox().getCenter();
            Vec3 was = before.get(entity.getUUID());
            seen.put(entity.getUUID(), now);
            if (was == null) {
                was = entity instanceof ServerPlayer ? now : now.subtract(entity.getDeltaMovement());
            }
            Vec3 at = crossed.containsKey(entity.getUUID()) ? null : GateMath.crossing(face, width() * 0.5D, height() * 0.5D, was, now);
            if (at != null && TearService.through(this, entity, at, now.subtract(was))) {
                passed(entity);
            }
        }
        before.clear();
        before.putAll(seen);
    }

    /** It has been through, here or at the other end, and does not go again at once. */
    public void passed(Entity entity) {
        crossed.put(entity.getUUID(), tickCount);
        before.remove(entity.getUUID());
    }

    // ---- a shared slit, reached into ----

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHARED.equals(key) || WIDTH.equals(key) || HEIGHT.equals(key) || STATE.equals(key)) {
            refreshBox();
        }
    }

    private void refreshBox() {
        setBoundingBox(makeBoundingBox(position()));
    }

    /** A shared slit is as big as it looks, so a crosshair finds it; anything else keeps its small box. */
    @Override
    protected AABB makeBoundingBox(Vec3 at) {
        if (entityData == null || !shared() || state() != State.SLIT) {
            return super.makeBoundingBox(at);
        }
        double wide = Math.max(0.5D, width() * 0.5D);
        double high = Math.max(0.5D, height() * 0.5D);
        Vec3 middle = at.add(0.0D, rise(height()), 0.0D);
        Vec3 right = way().cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        double across = 0.25D;
        return new AABB(middle, middle).inflate(Math.abs(right.x) * wide + across, high, Math.abs(right.z) * wide + across);
    }

    @Override
    public boolean isPickable() {
        return shared() && state() == State.SLIT;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (!isPickable()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer reacher) {
            TearService.reachInto(this, reacher);
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200.0D * 200.0D;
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
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
