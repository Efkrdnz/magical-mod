package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.mind.DreamReturn;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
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
 * The Lacuna's globe: a room a few dozen blocks across that is enormous inside, because every body
 * in it is shrunk ({@link Diminution}). It carves its {@link GlobeShape} out of the world through a
 * reversible edit - the floor and the shell first, so the room is shut before it is emptied - shrinks
 * whatever lives inside it, and on closing gives the ground back and then sets every player down
 * whole where they stood when it took them. Never saved: a server that stops with one standing
 * gives its ground back as an orphaned edit, and the players come back through {@link LacunaEvents}.
 */
public final class LacunaGlobeEntity extends Entity {
    private static final EntityDataAccessor<Integer> RADIUS = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FACTOR = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FORMED = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.BOOLEAN);

    /** Cells taken a tick while the room is being made. */
    public static final int CARVE_BUDGET = 256;
    /** Sweeps for what flowed or fell in while it was being emptied, and the ticks between them. */
    private static final int SETTLE_SWEEPS = 2;
    private static final int SETTLE_GAP = 20;
    /** The longest a globe stands with nobody ending it: ten minutes. */
    public static final int MAX_LIFE = 12000;

    private static final Set<LacunaGlobeEntity> LIVE = ConcurrentHashMap.newKeySet();

    private ConjuredTerrainService.Edit edit;
    private List<GlobeShape.Placed> plan;
    private int cursor;
    private int sweepsLeft = SETTLE_SWEEPS;
    private int nextSweep;
    private final Set<UUID> held = new HashSet<>();
    private boolean closed;

    public LacunaGlobeEntity(EntityType<? extends LacunaGlobeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Raises a globe whose floor replaces the block {@code ground}, so the room's floor is where
     * the ground was and its middle is half a radius above it.
     */
    public static LacunaGlobeEntity raise(ServerLevel level, BlockPos ground, int radius, double factor) {
        GlobeShape shape = new GlobeShape(radius);
        BlockPos centre = ground.above(-shape.floorOffset());
        LacunaGlobeEntity globe = new LacunaGlobeEntity(MagicalEntities.LACUNA_GLOBE.get(), level);
        globe.setPos(centre.getX() + 0.5D, centre.getY() + 0.5D, centre.getZ() + 0.5D);
        globe.entityData.set(RADIUS, shape.radius());
        globe.entityData.set(FACTOR, (float) Diminution.clamp(factor));
        level.addFreshEntity(globe);
        return globe;
    }

    /** Every globe standing on this server. */
    public static Set<LacunaGlobeEntity> live() {
        return LIVE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, GlobeShape.DEFAULT);
        builder.define(FACTOR, (float) Diminution.GLOBE);
        builder.define(FORMED, false);
    }

    public GlobeShape shape() {
        return new GlobeShape(entityData.get(RADIUS));
    }

    public int radius() {
        return entityData.get(RADIUS);
    }

    public double factor() {
        return entityData.get(FACTOR);
    }

    /** Changes how small everything inside is; the next sweep takes every body there to it. */
    public void setFactor(double factor) {
        entityData.set(FACTOR, (float) Diminution.clamp(factor));
    }

    public boolean formed() {
        return entityData.get(FORMED);
    }

    /** Whether a point is in the room, above the floor and inside the shell. */
    public boolean holds(Vec3 point) {
        return shape().holds(point.x - getX(), point.y - getY(), point.z - getZ());
    }

    /** Whether this globe has taken a body. */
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
        if (!(level() instanceof ServerLevel level) || closed) {
            return;
        }
        if (!formed()) {
            carve(level);
        }
        if (tickCount % 2 == 0) {
            hold(level);
        }
        if (tickCount > MAX_LIFE) {
            close();
        }
    }

    private void carve(ServerLevel level) {
        if (plan == null) {
            plan = shape().plan();
            edit = ConjuredTerrainService.begin(level);
        }
        BlockPos centre = centreCell();
        int budget = CARVE_BUDGET;
        while (cursor < plan.size() && budget-- > 0) {
            take(level, centre, plan.get(cursor++));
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
        entityData.set(FORMED, true);
    }

    private void take(ServerLevel level, BlockPos centre, GlobeShape.Placed placed) {
        BlockPos pos = centre.offset(placed.dx(), placed.dy(), placed.dz());
        BlockState now = level.getBlockState(pos);
        BlockState becomes = switch (placed.cell()) {
            case FLOOR -> MagicalBlocks.LACUNA_FLOOR.get().defaultBlockState();
            case SHELL -> MagicalBlocks.LACUNA_SHELL.get().defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
        // A block entity would lose what it holds, and bedrock is not the globe's to borrow.
        if (now == becomes || now.hasBlockEntity() || (now.getDestroySpeed(level, pos) < 0.0F && !ours(now))) {
            return;
        }
        ConjuredTerrainService.replace(level, edit, pos, becomes);
    }

    private static boolean ours(BlockState state) {
        return state.is(MagicalBlocks.LACUNA_FLOOR.get()) || state.is(MagicalBlocks.LACUNA_SHELL.get());
    }

    /** Takes every body in the room to the globe's size, and lets go of any that is no longer in it. */
    private void hold(ServerLevel level) {
        double reach = radius() + 1.0D;
        AABB box = new AABB(getX() - reach, getY() - reach, getZ() - reach, getX() + reach, getY() + reach, getZ() + reach);
        double factor = factor();
        Set<UUID> inside = new HashSet<>();
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, LivingEntity::isAlive)) {
            if (!holds(body.position().add(0.0D, 0.01D, 0.0D))) {
                continue;
            }
            inside.add(body.getUUID());
            if (held.add(body.getUUID()) && body instanceof ServerPlayer player && !player.hasData(MagicalAttachments.LACUNA_RETURN)) {
                player.setData(MagicalAttachments.LACUNA_RETURN, DreamReturn.of(player));
            }
            if (Math.abs(DiminutionService.factor(body) - factor) > 1.0E-4D) {
                DiminutionService.apply(body, factor);
            }
        }
        for (UUID id : new ArrayList<>(held)) {
            if (inside.contains(id)) {
                continue;
            }
            Entity body = level.getEntity(id);
            if (body instanceof LivingEntity living) {
                // Out of the room some way the shell did not stop (a command, a teleport): whole again.
                held.remove(id);
                DiminutionService.clear(living);
                if (living instanceof ServerPlayer player) {
                    player.removeData(MagicalAttachments.LACUNA_RETURN);
                }
            }
            // A body the level cannot find has logged out or died; the login sets it right.
        }
    }

    /** Ends the globe: the ground given back, then every body it took set down whole. */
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
        for (UUID id : held) {
            if (level.getEntity(id) instanceof LivingEntity body) {
                DiminutionService.clear(body);
                if (body instanceof ServerPlayer player) {
                    LacunaEvents.setDown(player);
                } else {
                    PrimordialService.unbury(level, body, body.getY());
                }
            }
        }
        held.clear();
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
        return distance < 256.0D * 256.0D;
    }
}
