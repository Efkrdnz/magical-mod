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
    private static final EntityDataAccessor<Float> CRACK = SynchedEntityData.defineId(LacunaGlobeEntity.class, EntityDataSerializers.FLOAT);

    /** A body with this tag is let in whole and never shrunk: the Lacuna's intrusions. */
    public static final String WHOLE_TAG = "magical_lacuna_whole";
    /** Ticks a bound globe waits with no player in it before it gives up the fight. */
    public static final int EMPTY_GRACE = 600;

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
    private UUID keeper;
    private final Set<UUID> intrusions = new HashSet<>();
    private int ending = -1;
    private double endingFrom = Diminution.GLOBE;
    private int empty;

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

    /** The globe standing in this body's level that has taken it, or null. */
    public static LacunaGlobeEntity holding(LivingEntity body) {
        for (LacunaGlobeEntity globe : LIVE) {
            if (globe.level() == body.level() && globe.holds(body.getUUID())) {
                return globe;
            }
        }
        return null;
    }

    /** Whether a body keeps its own size in a globe: the Lacuna itself and what it let in whole. */
    public static boolean keepsItsSize(LivingEntity body) {
        return body instanceof LacunaEntity || body.getTags().contains(WHOLE_TAG);
    }

    /** Binds the globe to the Lacuna fighting in it: it stands as long as that fight does. */
    public void bind(LacunaEntity lacuna) {
        keeper = lacuna.getUUID();
    }

    /** Something the Lacuna let in, taken away again when the globe closes. */
    public void intrude(Entity entity) {
        intrusions.add(entity.getUUID());
    }

    /** How cracked the wall is, 0 whole to 1 about to break. */
    public float crack() {
        return entityData.get(CRACK);
    }

    /** Whether the globe is ending: cracking, then growing everyone back. */
    public boolean ending() {
        return ending >= 0;
    }

    /** Starts the end: the wall cracks, everyone grows back whole, and then the ground comes back. */
    public void shatter() {
        if (ending < 0 && !closed) {
            ending = 0;
            endingFrom = factor();
        }
    }

    /** Every body this globe has taken. */
    public Set<UUID> held() {
        return java.util.Collections.unmodifiableSet(held);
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
        builder.define(CRACK, 0.0F);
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
        if (ending >= 0) {
            tickEnding(level);
            if (closed) {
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
            boolean anyone = held.stream().anyMatch(id -> level.getEntity(id) instanceof ServerPlayer player && player.isAlive());
            empty = anyone || !formed() ? 0 : empty + 1;
            if (empty > EMPTY_GRACE) {
                close();
            }
        } else if (tickCount > MAX_LIFE) {
            close();
        }
    }

    private void tickEnding(ServerLevel level) {
        ending++;
        entityData.set(CRACK, (float) Ending.crack(ending));
        if (ending == Ending.CRACK) {
            clearOfTheWall(level);
            level.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.GLASS_BREAK,
                    net.minecraft.sounds.SoundSource.HOSTILE, 4.0F, 0.5F);
        }
        setFactor(Ending.factorAt(endingFrom, ending));
        if (Ending.done(ending)) {
            close();
        }
    }

    /** Moves every held body far enough from the shell that a whole body grows into the room, not the wall. */
    private void clearOfTheWall(ServerLevel level) {
        double floorY = getY() + shape().floorOffset() + 0.5D;
        double keep = Math.max(1.0D, radius() * 0.6D - Ending.WALL_CLEARANCE);
        for (UUID id : held) {
            if (!(level.getEntity(id) instanceof LivingEntity body)) {
                continue;
            }
            double dx = body.getX() - getX();
            double dz = body.getZ() - getZ();
            double across = Math.sqrt(dx * dx + dz * dz);
            if (across <= keep) {
                continue;
            }
            double k = keep / across;
            body.teleportTo(getX() + dx * k, Math.max(floorY, body.getY()), getZ() + dz * k);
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
            if (keepsItsSize(body) || !holds(body.position().add(0.0D, 0.01D, 0.0D))) {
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
                    LacunaSpells.forget(id);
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
        for (UUID id : intrusions) {
            Entity intruder = level.getEntity(id);
            if (intruder != null) {
                intruder.discard();
            }
        }
        intrusions.clear();
        held.forEach(LacunaSpells::forget);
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
        return distance < 256.0D * 256.0D;
    }
}
