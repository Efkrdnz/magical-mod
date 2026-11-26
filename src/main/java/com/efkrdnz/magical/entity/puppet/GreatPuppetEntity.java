package com.efkrdnz.magical.entity.puppet;

import com.efkrdnz.magical.entity.apex.CatastropheEntity;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexMatter;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.CatastropheTimeline;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPlan;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Action;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Box;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Great Puppet: the ground before its wielder stood up as a hollow figure up to thirty blocks tall, hung on twelve
 * strings from two hands in the sky, and worked by the buttons ({@code GreatPuppetService}). Its blows are fists, a
 * stamp and, last of all, falling on its face; it is cut down by its strings. At its end the blocks fall, and only what
 * was the world's to begin with, in a lasting cast, stays: as a heap. Never saved.
 */
public final class GreatPuppetEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> STATES = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CUT = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_AT = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> REACH = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> STRIDE = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DOWN_AT = SynchedEntityData.defineId(GreatPuppetEntity.class, EntityDataSerializers.INT);

    public static final double AHEAD = 14.0D;
    public static final int RADIUS = 12;
    private static final int DEEPEST = 8;
    public static final int GATHER = 60;
    public static final int STANDS = 400;
    /** Ticks from coming down to the end, and when what it comes down on is struck. */
    public static final int DOWN = 40;
    public static final int DOWN_LANDS = 20;
    public static final double WADES = 0.35D;
    public static final double KEEPS_NEAR = 24.0D;
    public static final double REACHES = 40.0D;
    public static final double STRING_HEALTH = 20.0D;
    public static final int UPKEEP = 8;
    private static final int TERRAIN_CAP = 2 * GiantPlan.MOST + 2400;
    private static final int DENT_CAP = 220;
    private static final int FALLING_CAP = 200;
    private static final int HEAP_A_TICK = 200;
    private static final int SCARS = 1200;
    /** How far a slam, a stamp and a fall reach, and how wide its fall is. */
    private static final double SHOCK = 7.0D;
    private static final double STAMPS = 12.0D;
    private static final double FALLS = 30.0D;
    private static final double FALL_WIDE = 3.0D;
    /** Each blow, of the skill's damage (38): a stamp 24, its fall 60, what it comes down on 40, a throw 10. */
    private static final double STAMP = 24.0D / 38.0D;
    private static final double FELL = 60.0D / 38.0D;
    private static final double COLLAPSE = 40.0D / 38.0D;
    private static final double THROWN = 10.0D / 38.0D;
    private static final double TRAMPLE = 8.0D / 38.0D;

    private GolemPlan plan;
    private Map<Part, Box> boxes = Map.of();
    private List<BlockState> states = List.of();
    /** Client: whether it walked last tick, for its legs. */
    private boolean isWading;
    private float strideWas;
    // ---- the server's ----
    private final List<BlockPos> taken = new ArrayList<>();
    private final List<BlockState> takenStates = new ArrayList<>();
    private final BitSet kept = new BitSet();
    /** Of {@link #taken}, the cells that really left the world, and so may come back or fall as a heap. */
    private final BitSet took = new BitSet();
    private int carved;
    /** Its session, kept here too: a stopped cast (apex clear, the server stopping) still owes the ground back. */
    private ApexTerrain terrain;
    private float damage = 38.0F;
    private final double[] strings = new double[GiantPose.THREADS];
    private List<GiantPose.Thread> threads = List.of();
    private UUID held;
    private final List<BlockState> heap = new ArrayList<>();
    private final List<BlockPos> heapCells = new ArrayList<>();
    private int heaped = -1;
    private boolean isLetGo;
    private int lastTrample;
    private int lastUpkeep;

    public GreatPuppetEntity(EntityType<? extends GreatPuppetEntity> type, Level level) {
        super(type, level);
        Arrays.fill(strings, STRING_HEALTH);
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(COUNT, 0);
        builder.define(STATES, new CompoundTag());
        builder.define(YAW, 0.0F);
        builder.define(CUT, 0);
        builder.define(ACTION, 0);
        builder.define(ACTION_AT, 0);
        builder.define(REACH, new Vector3f());
        builder.define(STRIDE, 0.0F);
        builder.define(DOWN_AT, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (COUNT.equals(key) || STATES.equals(key)) {
            read();
        }
    }

    private void read() {
        plan = GiantPlan.of(entityData.get(COUNT));
        boxes = plan == null ? Map.of() : GiantPose.boxes(plan);
        int[] ids = entityData.get(STATES).getIntArray("states");
        List<BlockState> read = new ArrayList<>(ids.length);
        for (int id : ids) {
            read.add(Block.stateById(id));
        }
        states = read;
    }

    // ---- made ----

    /** The ground in a disc ahead of the wielder, measured; null and nothing billed if there is too little of it. */
    public static GreatPuppetEntity raise(ServerPlayer wielder, MagicSkillResolvedStats stats) {
        ServerLevel level = wielder.serverLevel();
        Vec3 flat = new Vec3(wielder.getLookAngle().x, 0.0D, wielder.getLookAngle().z);
        flat = flat.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        Vec3 ahead = wielder.position().add(flat.scale(AHEAD));
        int cx = Mth.floor(ahead.x);
        int cz = Mth.floor(ahead.z);
        List<BlockPos> ground = ground(level, cx, cz);
        GolemPlan plan = GiantPlan.of(ground.size());
        if (plan == null) {
            return null;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
        GreatPuppetEntity giant = new GreatPuppetEntity(MagicalEntities.GREAT_PUPPET.get(), level);
        giant.setPos(cx + 0.5D, top, cz + 0.5D);
        giant.damage = stats.damage();
        giant.entityData.set(YAW, wielder.getYRot());
        List<BlockPos> used = ground.subList(0, plan.cells().size());
        giant.taken.addAll(used);
        used.forEach(pos -> giant.takenStates.add(level.getBlockState(pos)));
        giant.entityData.set(COUNT, plan.cells().size());
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("states", giant.takenStates.stream().mapToInt(Block::getId).toArray());
        giant.entityData.set(STATES, tag);
        giant.bind(wielder, MagicContent.PUPPET_GIANT);
        giant.startAt(level.getGameTime());
        CatastropheTimeline timeline = new CatastropheTimeline(new CatastropheTimeline.Length("gather", GATHER),
                new CatastropheTimeline.Length("stand", STANDS), new CatastropheTimeline.Length("down", DOWN + 40));
        if (ApexService.begin(giant, wielder, MagicContent.PUPPET_GIANT, timeline, TERRAIN_CAP) == null) {
            return null;
        }
        ApexCast cast = ApexService.cast(giant);
        cast.terrain().perTick(HEAP_A_TICK);
        giant.terrain = cast.terrain();
        boolean lasting = cast.terrain().mode() == ApexTerrainMode.LASTING;
        ApexMatter matter = ApexMatter.get(level);
        for (int i = 0; i < used.size(); i++) {
            // Only real ground, lasting, may become a real heap: another cast's matter, or a lent cell, falls nowhere.
            giant.kept.set(i, lasting && !matter.contains(used.get(i)));
        }
        if (!level.addFreshEntity(giant)) {
            ApexService.stop(giant, 0, null);
            return null;
        }
        return giant;
    }

    /** What can be taken of the disc, the top of every column first, then a layer down, and so on. */
    private static List<BlockPos> ground(ServerLevel level, int cx, int cz) {
        List<BlockPos> found = new ArrayList<>();
        List<int[]> columns = new ArrayList<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz <= RADIUS * RADIUS) {
                    columns.add(new int[] {cx + dx, cz + dz, dx * dx + dz * dz});
                }
            }
        }
        columns.sort(Comparator.comparingInt(column -> column[2]));
        for (int depth = 1; depth <= DEEPEST && found.size() < GiantPlan.MOST; depth++) {
            for (int[] column : columns) {
                BlockPos pos = new BlockPos(column[0], level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column[0], column[1]) - depth, column[1]);
                if (found.size() < GiantPlan.MOST && level.isLoaded(pos) && KinesisService.liftable(level, pos, KinesisLadder.RUNGS - 1)) {
                    found.add(pos);
                }
            }
        }
        return found;
    }

    // ---- read by both sides ----

    public GolemPlan plan() {
        if (plan == null && entityData.get(COUNT) > 0) {
            read();
        }
        return plan;
    }

    public Map<Part, Box> boxes() {
        plan();
        return boxes;
    }

    public List<BlockState> states() {
        plan();
        return states;
    }

    public float facing() {
        return entityData.get(YAW);
    }

    public int cut() {
        return entityData.get(CUT);
    }

    public Action action() {
        int ordinal = entityData.get(ACTION);
        return ordinal >= 0 && ordinal < Action.values().length ? Action.values()[ordinal] : Action.NONE;
    }

    public int downAt() {
        return entityData.get(DOWN_AT);
    }

    public boolean isStanding() {
        return timelineTick() >= GATHER && downAt() < 0;
    }

    /** How it is, a tick in, for the pose. */
    public GiantPose.Frame frame(double t) {
        Action action = action();
        double actionAge = t - entityData.get(ACTION_AT);
        if (action != Action.NONE && action.ticks() > 0 && actionAge > action.ticks() + 6) {
            action = Action.NONE;
        }
        int down = downAt();
        if (down >= 0 && action != Action.FALL) {
            // Come down off its strings: it falls as it would on its face.
            action = Action.FALL;
            actionAge = (t - down) * (double) Action.FALL.lands() / DOWN_LANDS;
        }
        Vector3f reach = entityData.get(REACH);
        double rise = Math.min(1.0D, t / GATHER);
        return new GiantPose.Frame(t, rise, entityData.get(STRIDE), isWading ? 1.0D : 0.0D, action, actionAge,
                reach.lengthSquared() < 1.0E-6F ? null : new Vec3(reach), cut());
    }

    public GiantPose pose(double t) {
        return GiantPose.of(boxes(), frame(t));
    }

    public double tall() {
        return plan() == null ? 0.0D : plan.height();
    }

    public Vec3 world(Vec3 local) {
        return GiantPose.world(local, position(), facing());
    }

    // ---- the tick ----

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            isWading = Math.abs(entityData.get(STRIDE) - strideWas) > 1.0E-4F;
            strideWas = entityData.get(STRIDE);
            return;
        }
        ApexCast cast = ApexService.cast(this);
        ServerPlayer wielder = owner() instanceof ServerPlayer player && player.isAlive() && player.level() == level ? player : null;
        int t = timelineTick();
        if (cast == null || plan() == null) {
            // Its cast was ended from outside: what it took is settled before it goes.
            settle(level, false);
            discard();
            return;
        }
        if (heaped >= 0) {
            heap(level, cast.terrain(), false);
            if (heaped >= heap.size() && t - downAt() > DOWN) {
                discard();
            }
            return;
        }
        if (t < GATHER) {
            if (wielder == null || isLetGo) {
                giveBack(level, cast.terrain());
                discard();
                return;
            }
            gather(level, cast, t);
            return;
        }
        if (downAt() >= 0) {
            falling(level, cast, t);
            return;
        }
        if (wielder == null || t >= GATHER + STANDS || !upkeep(wielder, t)) {
            comeDown(t);
            return;
        }
        stand(level, cast, wielder, t);
    }

    /** The ground comes up into it, the middle first, while the wielder still has hold of it. */
    private void gather(ServerLevel level, ApexCast cast, int t) {
        if (t == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 4.0F, 0.6F);
            ApexQuake.shake(level, position(), 0.35D, 40.0D, GATHER);
        }
        ApexTerrain terrain = cast.terrain();
        int until = Math.min(taken.size(), (int) Math.ceil(taken.size() * (t + 1.0D) / (GATHER - 10.0D)));
        for (; carved < until; carved++) {
            BlockPos pos = taken.get(carved);
            if (terrain.mode() != ApexTerrainMode.COSMETIC && terrain.carve(pos)) {
                // Only what really left the world may come back or be heaped; a refused carve leaves it standing.
                took.set(carved);
            }
            if (carved % 6 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, takenStates.get(carved)), pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 3, 0.4D, 0.3D, 0.4D, 0.1D);
            }
        }
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : cast.victims(getBoundingBox().inflate(KEEPS_NEAR + 16.0D))) {
            if (body instanceof ServerPlayer player) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position().add(0.0D, tall() * 0.5D, 0.0D), GATHER - t);
        if (t == GATHER - 1) {
            level.playSound(null, getX(), getY() + tall(), getZ(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 4.0F, 0.5F);
        }
    }

    /** Let go before it stood: the ground goes back down where it was. */
    private void giveBack(ServerLevel level, ApexTerrain terrain) {
        if (terrain.mode() == ApexTerrainMode.LASTING) {
            // All of it at once, past the buckets: a cell the tokens ran out on would be ground lost for good.
            terrain.unmetered();
            for (int i = took.nextSetBit(0); i >= 0 && i < carved; i = took.nextSetBit(i + 1)) {
                terrain.transmute(taken.get(i), takenStates.get(i));
            }
        } else if (terrain.mode() == ApexTerrainMode.BORROWED) {
            while (terrain.giveBackNewest(BlockState::isAir)) {
                // Every edit, newest first.
            }
        }
        carved = 0;
        took.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 2.0F, 0.5F);
    }

    /** Told by the service: the buttons were let go of while it gathered. */
    public void letGo() {
        isLetGo = true;
    }

    private boolean upkeep(ServerPlayer wielder, int t) {
        if (t - lastUpkeep < 20) {
            return true;
        }
        lastUpkeep = t;
        var state = wielder.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(wielder, state, UPKEEP)) {
            return false;
        }
        state.sync(wielder);
        return true;
    }

    private void stand(ServerLevel level, ApexCast cast, ServerPlayer wielder, int t) {
        entityData.set(YAW, Mth.approachDegrees(facing(), wielder.getYRot(), 4.0F));
        GiantPose pose = pose(t);
        threads = pose.threads(boxes, frame(t), tall()).stream()
                .map(thread -> new GiantPose.Thread(thread.index(), thread.part(), thread.leftHand(), world(thread.top()), world(thread.bottom()))).toList();
        strings(level, wielder);
        if (GiantPose.fallen(cut())) {
            comeDown(t);
            return;
        }
        Action action = action();
        int age = t - entityData.get(ACTION_AT);
        if (action != Action.NONE && age == action.lands()) {
            land(level, cast, wielder, pose, action);
        }
        if (action == Action.FALL && age >= action.lands()) {
            comeDown(t);
            return;
        }
        boolean busy = action != Action.NONE && (action.ticks() == 0 || age <= action.ticks());
        if (busy && action.side() != 0 && action != Action.GRAB_LEFT && action != Action.GRAB_RIGHT && age < action.lands()) {
            lunge(age, action);
        } else if (!busy) {
            wade(level, cast, wielder, t);
        }
        hold(level, pose);
    }

    /** It keeps near its wielder, wading after them and treading on what is under it. */
    private void wade(ServerLevel level, ApexCast cast, ServerPlayer wielder, int t) {
        Vec3 to = wielder.position().subtract(position());
        double far = Math.sqrt(to.x * to.x + to.z * to.z);
        if (far <= KEEPS_NEAR) {
            return;
        }
        Vec3 step = new Vec3(to.x, 0.0D, to.z).normalize().scale(WADES);
        wadeTo(position().add(step));
        entityData.set(STRIDE, entityData.get(STRIDE) + (float) (WADES / Math.max(2.0D, tall() * 0.18D)));
        if (t - lastTrample >= 20) {
            lastTrample = t;
            AABB feet = new AABB(position(), position()).inflate(tall() * 0.25D, 1.5D, tall() * 0.25D);
            hurt(cast, wielder, feet, TRAMPLE, null);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 3.0F, 0.5F);
            ApexQuake.shake(level, position(), 0.15D, 24.0D, 6);
        }
    }

    private void wadeTo(Vec3 at) {
        int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        setPos(at.x, top, at.z);
    }

    /** Before a fist lands it leans in, a stride at a time, until its arm can reach. */
    private void lunge(int age, Action action) {
        Vec3 reach = world(new Vec3(entityData.get(REACH)));
        Vec3 to = reach.subtract(position());
        double far = Math.sqrt(to.x * to.x + to.z * to.z);
        double arm = tall() * 0.55D;
        if (far > arm) {
            double step = (far - arm) / Math.max(1, action.lands() - age);
            wadeTo(position().add(new Vec3(to.x, 0.0D, to.z).normalize().scale(step)));
            entityData.set(STRIDE, entityData.get(STRIDE) + 0.3F);
        }
    }

    // ---- what it does when told ----

    /** Told by the service: a blow, at a point in the world (or none). */
    public boolean act(Action action, Vec3 at) {
        if (!isStanding()) {
            return false;
        }
        int t = timelineTick();
        Action now = action();
        int age = t - entityData.get(ACTION_AT);
        boolean busy = now != Action.NONE && (now.ticks() == 0 || age <= now.ticks());
        if (busy && !(action.side() != 0 && (now == Action.GRAB_LEFT || now == Action.GRAB_RIGHT))) {
            return false;
        }
        if (at != null) {
            Part arm = GiantPose.arm(boxes, action.side() > 0);
            Vec3 shoulder = world(pose(t).limbs().get(arm).pivot());
            Vec3 way = at.subtract(shoulder);
            Vec3 target = way.length() > REACHES ? shoulder.add(way.normalize().scale(REACHES)) : at;
            entityData.set(REACH, GiantPose.local(target, position(), facing()).toVector3f());
        }
        entityData.set(ACTION, action.ordinal());
        entityData.set(ACTION_AT, t);
        return true;
    }

    /** Takes up the body it reached for, and carries it in that fist. */
    public void grab(LivingEntity body) {
        held = body.getUUID();
    }

    /** Throws what it carried along the wielder's look. */
    public void fling(Vec3 look, Action action) {
        if (!(level() instanceof ServerLevel level) || held == null) {
            return;
        }
        Entity body = level.getEntity(held);
        held = null;
        act(action, null);
        if (body instanceof LivingEntity living && owner() instanceof ServerPlayer wielder) {
            KinesisService.impel(living, look.normalize().scale(2.6D).add(0.0D, 0.6D, 0.0D));
            MagicDamageService.hurt(living, source(wielder), (float) (damage * THROWN), MagicContent.PUPPET_GIANT.id());
        }
    }

    private void hold(ServerLevel level, GiantPose pose) {
        if (held == null) {
            return;
        }
        Action action = action();
        Entity body = level.getEntity(held);
        if (body == null || !body.isAlive() || action != Action.GRAB_LEFT && action != Action.GRAB_RIGHT) {
            held = action == Action.GRAB_LEFT || action == Action.GRAB_RIGHT ? null : held;
            return;
        }
        Vec3 fist = world(pose.fist(GiantPose.arm(boxes, action.side() > 0)));
        if (body instanceof ServerPlayer player) {
            KinesisService.tether(player, fist);
        } else {
            body.setPos(fist.x, fist.y - body.getBbHeight() * 0.5D, fist.z);
            body.setDeltaMovement(Vec3.ZERO);
            body.fallDistance = 0.0F;
        }
    }

    private void land(ServerLevel level, ApexCast cast, ServerPlayer wielder, GiantPose pose, Action action) {
        switch (action) {
            case SLAM_LEFT, SLAM_RIGHT -> {
                Vec3 at = world(new Vec3(entityData.get(REACH)));
                shock(level, cast, wielder, at, SHOCK, 1.0D, 0.6D);
                dent(level, cast.terrain(), at, 3);
            }
            case STAMP -> {
                shock(level, cast, wielder, position(), STAMPS, STAMP, 1.0D);
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(STAMPS))) {
                    item.setDeltaMovement(item.getDeltaMovement().add(0.0D, 0.9D, 0.0D));
                }
            }
            case FALL -> {
                Vec3 ahead = world(new Vec3(0.0D, 0.0D, FALLS * 0.5D));
                AABB along = new AABB(world(new Vec3(-FALL_WIDE, 0.0D, 0.0D)), world(new Vec3(FALL_WIDE, 4.0D, FALLS)));
                hurt(cast, wielder, along, FELL, ahead);
                ApexQuake.shake(level, ahead, 0.8D, 60.0D, 30);
                level.playSound(null, ahead.x, ahead.y, ahead.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 5.0F, 0.4F);
                dent(level, cast.terrain(), ahead, 4);
            }
            default -> {
            }
        }
    }

    /** A blow at a point: the most in the middle of it, less to its rim, and loose things thrown up. */
    private void shock(ServerLevel level, ApexCast cast, ServerPlayer wielder, Vec3 at, double radius, double share, double lift) {
        for (LivingEntity body : victims(cast, wielder, new AABB(at, at).inflate(radius, 4.0D, radius))) {
            double far = body.position().distanceTo(at);
            if (far > radius) {
                continue;
            }
            float amount = (float) (damage * share * (1.0D - 0.6D * far / radius));
            MagicDamageService.hurt(body, source(wielder), amount, MagicContent.PUPPET_GIANT.id());
            KinesisService.impel(body, body.position().subtract(at).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.8D).add(0.0D, lift, 0.0D));
        }
        ApexQuake.shake(level, at, 0.6D, radius * 5.0D, 16);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5D, at.z, 6, radius * 0.3D, 0.3D, radius * 0.3D, 0.0D);
    }

    private void hurt(ApexCast cast, ServerPlayer wielder, AABB box, double share, Vec3 from) {
        for (LivingEntity body : victims(cast, wielder, box)) {
            MagicDamageService.hurt(body, source(wielder), (float) (damage * share), MagicContent.PUPPET_GIANT.id());
        }
    }

    private List<LivingEntity> victims(ApexCast cast, ServerPlayer wielder, AABB box) {
        return cast.victims(box).stream().filter(body -> body != wielder && !exempts(body.getId()) && !KinesisService.spared(wielder, body)
                && !body.getUUID().equals(held)).toList();
    }

    private DamageSource source(ServerPlayer wielder) {
        return level().damageSources().indirectMagic(this, wielder);
    }

    /** The ground where a blow lands gives under it. */
    private void dent(ServerLevel level, ApexTerrain terrain, Vec3 at, int radius) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        int dented = 0;
        for (int dx = -radius; dx <= radius && dented < DENT_CAP; dx++) {
            for (int dz = -radius; dz <= radius && dented < DENT_CAP; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int x = Mth.floor(at.x) + dx;
                int z = Mth.floor(at.z) + dz;
                int depth = dx * dx + dz * dz <= radius * radius / 4 ? 2 : 1;
                for (int d = 1; d <= depth; d++) {
                    BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                    BlockState state = level.getBlockState(pos);
                    if (KinesisService.liftable(level, pos, KinesisLadder.RUNGS - 1) && terrain.canSpend() && terrain.carve(pos)) {
                        dented++;
                        if (dented % 3 == 0) {
                            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x + 0.5D, pos.getY() + 1.0D, z + 0.5D, 4, 0.4D, 0.2D, 0.4D, 0.15D);
                        }
                    }
                }
            }
        }
    }

    // ---- its strings ----

    /** A shot that meets one of its strings wears it, and a spell cuts it. */
    private void strings(ServerLevel level, ServerPlayer wielder) {
        if (threads.isEmpty()) {
            return;
        }
        AABB round = getBoundingBox().inflate(GiantPose.HAND * 2.0D, tall() + GiantPose.SKY + GiantPose.HAND, GiantPose.HAND * 2.0D);
        for (Entity entity : com.efkrdnz.magical.magic.service.Bodies.around(level, this, round, entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            Entity by = entity instanceof Projectile shot ? shot.getOwner() : entity instanceof CounterableSkillThreat threat ? threat.counterOwner() : null;
            if (by == wielder || by != null && KinesisService.spared(wielder, by) || entity instanceof GreatPuppetEntity) {
                continue;
            }
            Vec3 at = entity.getBoundingBox().getCenter();
            Vec3 step = entity.getDeltaMovement();
            for (GiantPose.Thread thread : threads) {
                if (Wire.between(thread.top(), thread.bottom(), at, at.add(step)) <= 0.6D + entity.getBbWidth() * 0.5D) {
                    wear(level, thread, entity instanceof CounterableSkillThreat ? STRING_HEALTH : 6.0D);
                }
            }
        }
    }

    /** Told by the service of what an explosion did to its strings. */
    public void blast(Vec3 at, double radius) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (GiantPose.Thread thread : threads) {
            double far = Wire.off(thread.top(), thread.bottom(), at);
            if (far < radius * 2.0D) {
                wear(level, thread, STRING_HEALTH * (1.0D - far / (radius * 2.0D)));
            }
        }
    }

    /** Told by the service: someone swung at a string within reach of them. */
    public boolean strike(Vec3 eye, Vec3 look, double reach, double amount) {
        if (!(level() instanceof ServerLevel level)) {
            return false;
        }
        for (GiantPose.Thread thread : threads) {
            if (Wire.between(thread.top(), thread.bottom(), eye, eye.add(look.scale(reach))) <= 0.6D) {
                wear(level, thread, amount);
                return true;
            }
        }
        return false;
    }

    private void wear(ServerLevel level, GiantPose.Thread thread, double amount) {
        int i = thread.index();
        if ((cut() & 1 << i) != 0) {
            return;
        }
        strings[i] -= amount;
        Vec3 mid = thread.top().lerp(thread.bottom(), 0.5D);
        if (strings[i] <= 0.0D) {
            entityData.set(CUT, cut() | 1 << i);
            level.playSound(null, mid.x, mid.y, mid.z, MagicalSounds.PUPPET_SNAP.get(), SoundSource.PLAYERS, 3.0F, 0.6F);
            level.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 20, 0.5D, 2.0D, 0.5D, 0.3D);
        } else {
            level.playSound(null, mid.x, mid.y, mid.z, MagicalSounds.PUPPET_STRAIN.get(), SoundSource.PLAYERS, 1.5F, 0.7F);
        }
    }

    // ---- its end ----

    /** For the debug command and the tests: so many of its strings, from the first, are cut. How many it has lost. */
    public int cutStrings(int how) {
        int mask = cut();
        for (int i = 0, done = 0; i < GiantPose.THREADS && done < how; i++) {
            if ((mask & 1 << i) == 0) {
                mask |= 1 << i;
                done++;
            }
        }
        entityData.set(CUT, mask);
        return Integer.bitCount(mask);
    }

    /** Its wielder is gone from it, or has put the hands away: it comes down. */
    public void bringDown() {
        comeDown(timelineTick());
    }

    private void comeDown(int t) {
        if (downAt() < 0) {
            entityData.set(DOWN_AT, t);
            held = null;
            level().playSound(null, getX(), getY() + tall(), getZ(), MagicalSounds.PUPPET_SNAP.get(), SoundSource.PLAYERS, 4.0F, 0.4F);
        }
    }

    private void falling(ServerLevel level, ApexCast cast, int t) {
        int since = t - downAt();
        ServerPlayer wielder = owner() instanceof ServerPlayer player ? player : null;
        if (since == DOWN_LANDS) {
            Vec3 ahead = world(new Vec3(0.0D, 0.0D, tall() * 0.5D));
            if (wielder != null && action() != Action.FALL) {
                AABB under = new AABB(world(new Vec3(-FALL_WIDE * 1.5D, 0.0D, 0.0D)), world(new Vec3(FALL_WIDE * 1.5D, 5.0D, tall())));
                hurt(cast, wielder, under, COLLAPSE, ahead);
            }
            ApexQuake.shake(level, ahead, 0.7D, 50.0D, 24);
            level.playSound(null, ahead.x, ahead.y, ahead.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 5.0F, 0.45F);
            crumble(level, cast.terrain());
        }
    }

    /** It comes apart where it lies: a heap of what was lasting, and some of it thrown about. */
    private void crumble(ServerLevel level, ApexTerrain terrain) {
        GiantPose pose = GiantPose.of(boxes, frame(timelineTick()));
        int thrown = 0;
        double sumX = 0.0D;
        double sumZ = 0.0D;
        List<Cell> cells = plan.cells();
        for (int i = 0; i < cells.size() && i < takenStates.size(); i++) {
            Cell cell = cells.get(i);
            Vec3 at = world(pose.place(cell.part(), new Vec3(cell.x() + 0.5D, cell.y() + 0.5D, cell.z() + 0.5D)));
            sumX += at.x;
            sumZ += at.z;
            BlockState state = takenStates.get(i);
            if (i % 9 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 4, 0.5D, 0.5D, 0.5D, 0.1D);
            }
            if (!kept.get(i) || !took.get(i)) {
                continue;
            }
            if (thrown < FALLING_CAP && i % 7 == 0) {
                FallingBlockEntity block = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
                CompoundTag tag = new CompoundTag();
                tag.put("BlockState", NbtUtils.writeBlockState(state));
                tag.putInt("Time", 1);
                block.load(tag);
                block.setPos(at);
                block.setStartPos(BlockPos.containing(at));
                block.setDeltaMovement(random.nextGaussian() * 0.15D, random.nextDouble() * 0.2D, random.nextGaussian() * 0.15D);
                level.addFreshEntity(block);
                thrown++;
            } else {
                heap.add(state);
            }
        }
        int count = Math.max(1, cells.size());
        Vec3 middle = new Vec3(sumX / count, getY(), sumZ / count);
        heapCells.addAll(mound(level, BlockPos.containing(middle), heap.size()));
        heaped = 0;
        heap(level, terrain, false);
    }

    /** Where a heap of so many goes: a low cone on the ground, from the middle out and from the bottom up. */
    private static List<BlockPos> mound(ServerLevel level, BlockPos middle, int blocks) {
        List<BlockPos> cells = new ArrayList<>(blocks);
        double radius = Math.max(1.0D, Math.cbrt(6.0D * blocks / Math.PI));
        int r = (int) Math.ceil(radius);
        List<int[]> columns = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                int high = (int) Math.round(radius * 0.5D * (1.0D - d / radius));
                if (high > 0) {
                    columns.add(new int[] {dx, dz, high});
                }
            }
        }
        for (int layer = 0; cells.size() < blocks && layer < 64; layer++) {
            boolean any = false;
            for (int[] column : columns) {
                if (column[2] > layer && cells.size() < blocks) {
                    int x = middle.getX() + column[0];
                    int z = middle.getZ() + column[1];
                    cells.add(new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 0, z));
                    any = true;
                }
            }
            if (!any) {
                // Past the cone: one more layer over all of it.
                for (int[] column : columns) {
                    column[2] = layer + 2;
                }
            }
        }
        return cells;
    }

    /** Lays so much of the heap a tick, through the session; everything that is left when it must stop is laid at once. */
    private void heap(ServerLevel level, ApexTerrain terrain, boolean all) {
        if (terrain == null || terrain.mode() != ApexTerrainMode.LASTING) {
            heaped = heap.size();
            return;
        }
        if (all) {
            terrain.unmetered();
        }
        int laid = 0;
        while (heaped < heap.size() && heaped < heapCells.size() && (all || laid < HEAP_A_TICK)) {
            BlockPos cell = heapCells.get(heaped);
            // Each column again, since what was laid under it raised it.
            BlockPos at = new BlockPos(cell.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cell.getX(), cell.getZ()), cell.getZ());
            for (int up = 0; up < 4; up++, at = at.above()) {
                // A torch or a fence post where the heap lands: over it, not lost.
                if (level.getBlockState(at).canBeReplaced()) {
                    terrain.transmute(at, heap.get(heaped));
                    break;
                }
            }
            heaped++;
            laid++;
        }
        heaped = heapCells.size() < heap.size() && heaped >= heapCells.size() ? heap.size() : heaped;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            settle(level, true);
        }
        super.remove(reason);
    }

    /**
     * Whatever it still owes the world, at once: the ground back if it never stood, else its heap. A borrowed ground
     * whose cast is already over is left to that cast's scars, which give it back on their own.
     */
    public void settle(ServerLevel level, boolean castLives) {
        if (terrain == null) {
            return;
        }
        boolean live = castLives && ApexService.cast(this) != null;
        if (heaped < 0 && timelineTick() >= GATHER) {
            crumble(level, terrain);
        } else if (heaped < 0 && carved > 0 && (live || terrain.mode() == ApexTerrainMode.LASTING)) {
            giveBack(level, terrain);
        }
        if (heaped >= 0 && heaped < heap.size()) {
            heap(level, terrain, true);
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
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0D * 256.0D;
    }

    @Override
    protected boolean counterOpen() {
        return timelineTick() < GATHER;
    }

    @Override
    protected int borrowedScarTicks() {
        return SCARS;
    }

    @Override
    protected java.util.function.Predicate<BlockState> borrowedStillOurs() {
        return BlockState::isAir;
    }
}
