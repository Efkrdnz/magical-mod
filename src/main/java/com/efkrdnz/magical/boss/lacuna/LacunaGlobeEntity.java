package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.mind.DreamReturn;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lacuna's arena: a sealed sphere it raises round the player it has locked onto. A cloud gathers
 * first and hides the making - the ground inside taken through a reversible edit, the floor and the
 * shell first so the room is shut before it is emptied - and clears to show a sky of another world on
 * every side. While it stands nothing walks in or out. When the fight ends the wall cracks, breaks,
 * and the ground comes back, with every body in it lifted out of anything that came back round it.
 * Never saved: a server that stops with one standing gives its ground back as an orphaned edit, and
 * the players are lifted out through {@link LacunaEvents}.
 */
public final class LacunaGlobeEntity extends Entity {
    private static final EntityDataAccessor<Integer> RADIUS = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FORMED = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> CRACK = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.FLOAT);

    /** A body with this tag was let in by the Lacuna and leaves with the arena. */
    public static final String WHOLE_TAG = "magical_lacuna_whole";
    /** Ticks a bound arena waits with no player in it before it gives up the fight. */
    public static final int EMPTY_GRACE = 600;
    /** Cells looked at a tick while the room is made, and at most how many of them change. */
    public static final int CHECKS_PER_TICK = 6144;
    public static final int EDITS_PER_TICK = 1024;
    /** The least the cloud stands before it clears, however fast the room was made. */
    public static final int CLOUD_TICKS = 50;
    /** Ticks the cloud takes to clear once the room is made. */
    public static final int CLEAR_TICKS = 30;
    private static final int SETTLE_SWEEPS = 2;
    private static final int SETTLE_GAP = 10;
    /** The longest an arena stands with no Lacuna keeping it: ten minutes. */
    public static final int MAX_LIFE = 12000;

    private static final Set<LacunaGlobeEntity> LIVE = ConcurrentHashMap.newKeySet();

    private ConjuredTerrainService.Edit edit;
    private List<GlobeShape.Placed> plan;
    private int cursor;
    private int sweepsLeft = SETTLE_SWEEPS;
    private int nextSweep;
    private final Set<UUID> held = new HashSet<>();
    private boolean closed;
    private UUID keeper;
    private final Set<UUID> intrusions = new HashSet<>();
    private int ending = -1;
    private int empty;
    /** Client only: ticks since the room was made, which clears the cloud. */
    private int clearing;

    public LacunaGlobeEntity(EntityType<? extends LacunaGlobeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Raises an arena whose floor replaces the block {@code ground}, so the floor is where the
     * ground was and the middle is half a radius above it.
     */
    public static LacunaGlobeEntity raise(ServerLevel level, BlockPos ground, int radius) {
        GlobeShape shape = new GlobeShape(radius);
        BlockPos centre = ground.above(-shape.floorOffset());
        LacunaGlobeEntity globe = new LacunaGlobeEntity(MagicalEntities.LACUNA_GLOBE.get(), level);
        globe.setPos(centre.getX() + 0.5D, centre.getY() + 0.5D, centre.getZ() + 0.5D);
        globe.entityData.set(RADIUS, shape.radius());
        level.addFreshEntity(globe);
        return globe;
    }

    /** Every arena standing on this server. */
    public static Set<LacunaGlobeEntity> live() {
        return LIVE;
    }

    /** The arena standing in this body's level that holds it, or null. */
    public static LacunaGlobeEntity holding(LivingEntity body) {
        for (LacunaGlobeEntity globe : LIVE) {
            if (globe.level() == body.level() && globe.holds(body.getUUID())) {
                return globe;
            }
        }
        return null;
    }

    /** Binds the arena to the Lacuna fighting in it: it stands as long as that fight does. */
    public void bind(LacunaEntity lacuna) {
        keeper = lacuna.getUUID();
    }

    /** Something the Lacuna let in, taken away again when the arena closes. */
    public void intrude(Entity entity) {
        intrusions.add(entity.getUUID());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, GlobeShape.DEFAULT);
        builder.define(FORMED, false);
        builder.define(CRACK, 0.0F);
    }

    public GlobeShape shape() {
        return new GlobeShape(entityData.get(RADIUS));
    }

    public int radius() {
        return entityData.get(RADIUS);
    }

    public boolean formed() {
        return entityData.get(FORMED);
    }

    /** How cracked the wall is, 0 whole to 1 breaking. */
    public float crack() {
        return entityData.get(CRACK);
    }

    /** How thick the cloud is, 0 none to 1 opaque: whole while the room is made, then clearing. Client side. */
    public float cloud(float partialTick) {
        if (!formed()) {
            return Math.min(1.0F, (tickCount + partialTick) / 12.0F);
        }
        return Math.max(0.0F, 1.0F - (clearing + partialTick) / CLEAR_TICKS);
    }

    /** Whether the arena is ending: the wall cracking. */
    public boolean ending() {
        return ending >= 0;
    }

    /** Starts the end: the wall cracks, breaks, and the ground comes back. */
    public void shatter() {
        if (ending < 0 && !closed) {
            ending = 0;
        }
    }

    /** Every body this arena holds. */
    public Set<UUID> held() {
        return Collections.unmodifiableSet(held);
    }

    /** The top of the floor, where a body inside stands. */
    public double floorTop() {
        return getY() + shape().floorOffset() + 0.5D;
    }

    /** Whether a point is in the room, above the floor and inside the shell. */
    public boolean holds(Vec3 point) {
        return shape().holds(point.x - getX(), point.y - getY(), point.z - getZ());
    }

    public boolean holds(UUID body) {
        return held.contains(body);
    }

    private BlockPos centreCell() {
        return BlockPos.containing(getX(), getY(), getZ());
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide()) {
            LIVE.add(this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (formed()) {
                clearing++;
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || closed) {
            return;
        }
        if (!formed()) {
            carve(level);
        }
        if (ending >= 0) {
            ending++;
            entityData.set(CRACK, (float) Ending.crack(ending));
            if (Ending.done(ending)) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 6.0F, 0.4F);
                close();
                return;
            }
        }
        if (tickCount % 2 == 0) {
            hold(level);
        }
        if (keeper != null) {
            if (ending < 0 && !(level.getEntity(keeper) instanceof LacunaEntity lacuna && lacuna.isAlive())) {
                // The Lacuna went some way other than falling (a command, a reset): nothing to crack.
                close();
                return;
            }
            boolean anyone = held.stream().anyMatch(id -> level.getEntity(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator());
            empty = anyone || !formed() ? 0 : empty + 1;
            if (empty > EMPTY_GRACE) {
                close();
            }
        } else if (tickCount > MAX_LIFE) {
            close();
        }
    }

    private void carve(ServerLevel level) {
        if (plan == null) {
            plan = shape().plan();
            edit = ConjuredTerrainService.begin(level);
        }
        BlockPos centre = centreCell();
        int checks = CHECKS_PER_TICK;
        int edits = EDITS_PER_TICK;
        while (cursor < plan.size() && checks-- > 0 && edits > 0) {
            if (take(level, centre, plan.get(cursor++))) {
                edits--;
            }
        }
        if (cursor < plan.size() || tickCount < nextSweep) {
            return;
        }
        if (sweepsLeft-- > 0) {
            // What flowed or slid in while the room was being emptied is taken again.
            for (GlobeShape.Placed placed : plan) {
                if (placed.cell() == GlobeShape.Cell.HOLLOW) {
                    take(level, centre, placed);
                }
            }
            nextSweep = tickCount + SETTLE_GAP;
            return;
        }
        if (tickCount >= CLOUD_TICKS) {
            entityData.set(FORMED, true);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 6.0F, 0.5F);
        }
    }

    /** Takes one cell; whether the world changed. */
    private boolean take(ServerLevel level, BlockPos centre, GlobeShape.Placed placed) {
        BlockPos pos = centre.offset(placed.dx(), placed.dy(), placed.dz());
        BlockState now = level.getBlockState(pos);
        BlockState becomes = switch (placed.cell()) {
            case FLOOR -> MagicalBlocks.LACUNA_FLOOR.get().defaultBlockState();
            case SHELL -> MagicalBlocks.LACUNA_SHELL.get().defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
        // A block entity would lose what it holds, and bedrock is not the arena's to borrow.
        if (now == becomes || now.hasBlockEntity() || (now.getDestroySpeed(level, pos) < 0.0F && !ours(now))) {
            return false;
        }
        ConjuredTerrainService.replace(level, edit, pos, becomes);
        return true;
    }

    private static boolean ours(BlockState state) {
        return state.is(MagicalBlocks.LACUNA_FLOOR.get()) || state.is(MagicalBlocks.LACUNA_SHELL.get());
    }

    /** Remembers every body in the room, and lets go of any that is no longer in it. */
    private void hold(ServerLevel level) {
        double reach = radius() + 1.0D;
        AABB box = new AABB(getX() - reach, getY() - reach, getZ() - reach, getX() + reach, getY() + reach, getZ() + reach);
        Set<UUID> inside = new HashSet<>();
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, LivingEntity::isAlive)) {
            if (!holds(body.position().add(0.0D, 0.01D, 0.0D))) {
                continue;
            }
            inside.add(body.getUUID());
            if (held.add(body.getUUID()) && body instanceof ServerPlayer player && !player.hasData(MagicalAttachments.LACUNA_RETURN)) {
                player.setData(MagicalAttachments.LACUNA_RETURN, DreamReturn.of(player));
            }
        }
        for (UUID id : new ArrayList<>(held)) {
            if (!inside.contains(id) && level.getEntity(id) instanceof LivingEntity living) {
                // Out of the room some way the shell did not stop (a command, a teleport).
                held.remove(id);
                if (living instanceof ServerPlayer player) {
                    player.removeData(MagicalAttachments.LACUNA_RETURN);
                    LacunaEcho.forget(id);
                }
            }
            // A body the level cannot find has logged out or died; the login sets it right.
        }
    }

    /** Ends the arena: the ground given back, and every body it held lifted out of it. */
    public void close() {
        end();
        discard();
    }

    private void end() {
        if (closed) {
            return;
        }
        closed = true;
        LIVE.remove(this);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (edit != null) {
            ConjuredTerrainService.restore(level, edit);
        }
        for (UUID id : intrusions) {
            Entity intruder = level.getEntity(id);
            if (intruder != null) {
                intruder.discard();
            }
        }
        intrusions.clear();
        for (UUID id : held) {
            LacunaEcho.forget(id);
            if (level.getEntity(id) instanceof LivingEntity body) {
                if (body instanceof ServerPlayer player) {
                    LacunaEvents.setDown(player);
                } else {
                    PrimordialService.unbury(level, body, body.getY());
                }
            }
        }
        held.clear();
        if (keeper != null && level.getEntity(keeper) instanceof LacunaEntity lacuna && lacuna.isAlive()) {
            lacuna.discard();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        end();
        super.remove(reason);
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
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
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0D * 384.0D;
    }
}
