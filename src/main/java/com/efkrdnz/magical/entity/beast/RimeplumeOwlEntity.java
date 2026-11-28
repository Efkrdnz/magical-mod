package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.owl.Chill;
import com.efkrdnz.magical.beast.owl.Gaze;
import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The Rimeplume Owl, fifth floor beast: a stalker that flies in silence and whose eyes cannot move,
 * so it turns its whole head. <b>The rule</b>: whatever it looks at freezes while it stands still,
 * and moving thaws it. Each body near it carries a {@link Chill} that climbs while the owl's head
 * cone ({@link Gaze}) is on it and it stands still, and drains as it moves; the chill slows it
 * (an attribute modifier, so a player is slowed too), frosts its screen and, from the Dire, freezes
 * it outright, cold biting while it stays. <b>The gauge</b> is which way the head is turned: it
 * turns at the rank's rate, so circling the owl outruns its eyes. <b>The opening</b>: it gazes only
 * on the ground; break its sight and it takes off and must land somewhere it can see you again.
 *
 * <p>Moves by rank: every rank rakes and swoops from the air in silence; the Dire throws quills that
 * stick in the ground as ice; the Elder rimes the ground under what it chills into borrowed ice
 * ({@link RimeGround}) and screeches to shatter what it has frozen; the Ancient shows the false eyes
 * on its wings (three gazes) and snaps its head onto whoever casts behind it; the Apex is a whiteout,
 * immune to cold, and has Dead Stillness: all that has not moved for a second and a half is frozen
 * solid. Animations as the wolf's: entity events start them on the client.
 */
public class RimeplumeOwlEntity extends Monster implements FloorBeast {
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> AGE = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.BYTE);
    /** 0 on the ground, {@link #GAIT_FLY} beating up, {@link #GAIT_GLIDE} on still wings. */
    private static final EntityDataAccessor<Byte> GAIT = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.BYTE);
    /** True while its gaze is chilling something: the locked stare. */
    private static final EntityDataAccessor<Boolean> STARING = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.BOOLEAN);
    /** The Glacial Gaze: 0 none, {@link #BEAM_AIM} the thin line before it, {@link #BEAM_LIVE} the beam itself. */
    private static final EntityDataAccessor<Byte> BEAM = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> BEAM_YAW = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEAM_REACH = SynchedEntityData.defineId(RimeplumeOwlEntity.class, EntityDataSerializers.FLOAT);
    public static final byte BEAM_AIM = 1;
    public static final byte BEAM_LIVE = 2;

    public static final byte GAIT_GROUND = 0;
    public static final byte GAIT_FLY = 1;
    public static final byte GAIT_GLIDE = 2;

    public static final byte EV_SWOOP = 100;
    public static final byte EV_VOLLEY = 101;
    public static final byte EV_SNAP = 102;
    public static final byte EV_WING_EYES = 103;
    public static final byte EV_SCREECH = 104;
    public static final byte EV_RAKE = 105;
    public static final byte EV_TAKEOFF = 106;
    public static final byte EV_LAND = 107;
    public static final byte EV_STILLNESS = 108;

    private static final ResourceLocation CHILL_SLOW = ResourceLocation.fromNamespaceAndPath("magical", "rime_chill");

    // Client: the model's animations.
    public final AnimationState idle = new AnimationState();
    public final AnimationState fly = new AnimationState();
    public final AnimationState glide = new AnimationState();
    public final AnimationState stare = new AnimationState();
    public final AnimationState swoop = new AnimationState();
    public final AnimationState quillVolley = new AnimationState();
    public final AnimationState headSnap = new AnimationState();
    public final AnimationState wingEyes = new AnimationState();
    public final AnimationState screech = new AnimationState();
    public final AnimationState rake = new AnimationState();
    public final AnimationState takeoff = new AnimationState();
    public final AnimationState land = new AnimationState();
    public final AnimationState deadStillness = new AnimationState();
    public final AnimationState hurt = new AnimationState();
    public final AnimationState death = new AnimationState();
    private final AnimationState[] oneShots = {swoop, quillVolley, headSnap, wingEyes, screech, rake, takeoff, land, deadStillness, hurt};
    private final int[] oneShotEnds = new int[oneShots.length];

    private enum Action { NONE, RAKE, VOLLEY, SCREECH, WING_EYES, STILLNESS, TAKEOFF, AIR, LAND, SWOOP, STOOP, GLARE }

    /** Why it is up: to swoop on its quarry, or to find somewhere it can watch from. */
    private enum Purpose { SWOOP, PERCH, STOOP }

    /** A body under its gaze: how cold, and where it stood last tick. */
    private static final class Tracked {
        final LivingEntity body;
        final Chill chill = new Chill();
        Vec3 last;
        boolean slowed;

        Tracked(LivingEntity body) {
            this.body = body;
            this.last = body.position();
        }
    }

    // Server
    private Action action = Action.NONE;
    private int actionTick;
    private LivingEntity actionTarget;
    private Purpose purpose = Purpose.PERCH;
    private final Map<Integer, Tracked> tracked = new HashMap<>();
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();
    /** Where the head points, in world yaw; the body is {@code getYRot()}. */
    private float gazeYaw;
    private int blindTicks;
    private int airTicks;
    private Vec3 airGoal = Vec3.ZERO;
    private Vec3 swoopFrom = Vec3.ZERO;
    private Vec3 swoopTo = Vec3.ZERO;
    private Vec3 landAt = Vec3.ZERO;
    private boolean wingEyesOpen;
    private int nextMove;
    private int nextRake;
    private int nextSwoop;
    private int nextVolley;
    private int nextScreech;
    private int nextWingEyes;
    private int nextStillness;
    private int nextSnap;
    private int nextTakeoff;
    private int nextFrostfall;
    private int nextGlare;
    private double glareStart;
    private int glareSide = 1;
    private double glareReach;

    public RimeplumeOwlEntity(EntityType<? extends RimeplumeOwlEntity> type, Level level) {
        super(type, level);
        this.xpReward = 5;
        this.lookControl = new OwlLook();
        applyBody(BeastRank.FERAL, BeastAge.PRIME);
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, RimeplumeRules.maxHealth(BeastRank.FERAL))
                .add(Attributes.MOVEMENT_SPEED, RimeplumeRules.speed(BeastRank.FERAL, BeastAge.PRIME))
                .add(Attributes.ATTACK_DAMAGE, RimeplumeRules.hit(BeastRank.FERAL, RimeplumeRules.RAKE_SHARE))
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 1);
        builder.define(AGE, (byte) BeastAge.PRIME.ordinal());
        builder.define(GAIT, GAIT_GROUND);
        builder.define(STARING, false);
        builder.define(BEAM, (byte) 0);
        builder.define(BEAM_YAW, 0.0F);
        builder.define(BEAM_REACH, 0.0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new HuntGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(0, BeastArena.foeGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.IronGolem.class, true));
    }

    /** The body faces where it is set to face and nothing else: the head turns on its own (the gauge). */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                RimeplumeOwlEntity.this.yBodyRot = RimeplumeOwlEntity.this.getYRot();
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return (int) RimeplumeRules.MAX_GAZE;
    }

    // ------------------------------------------------------------------ rank and age

    @Override
    public BeastRank beastRank() {
        return BeastRank.of(entityData.get(RANK));
    }

    @Override
    public BeastElement beastElement() {
        return RimeplumeRules.ELEMENT;
    }

    public BeastAge beastAge() {
        return BeastAge.byId(entityData.get(AGE));
    }

    public void setRank(BeastRank rank, boolean refill) {
        entityData.set(RANK, rank.number());
        applyBody(rank, beastAge());
        setHealth(refill ? getMaxHealth() : Math.min(getHealth(), getMaxHealth()));
    }

    public void setAge(BeastAge age, boolean refill) {
        float share = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1.0F;
        entityData.set(AGE, (byte) age.ordinal());
        applyBody(beastRank(), age);
        setHealth(refill ? getMaxHealth() : Math.max(1.0F, share * getMaxHealth()));
    }

    private void applyBody(BeastRank rank, BeastAge age) {
        base(Attributes.MAX_HEALTH, RimeplumeRules.maxHealth(rank, age));
        base(Attributes.MOVEMENT_SPEED, RimeplumeRules.speed(rank, age));
        base(Attributes.ATTACK_DAMAGE, RimeplumeRules.physicalHit(rank, age, RimeplumeRules.RAKE_SHARE));
        base(Attributes.SCALE, RimeplumeRules.scale(rank, age));
        base(Attributes.STEP_HEIGHT, RimeplumeRules.stepHeight(rank));
        refreshDimensions();
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    public byte gait() {
        return entityData.get(GAIT);
    }

    public boolean isStaring() {
        return entityData.get(STARING);
    }

    /** The Glacial Gaze as clients draw it: 0 off, {@link #BEAM_AIM}, {@link #BEAM_LIVE}. */
    public byte beam() {
        return entityData.get(BEAM);
    }

    /** The beam's world yaw and how far out it meets the ground. */
    public float beamYaw() {
        return entityData.get(BEAM_YAW);
    }

    public float beamReach() {
        return entityData.get(BEAM_REACH);
    }

    public boolean airborne() {
        return action == Action.AIR || action == Action.SWOOP && actionTick < RimeplumeRules.SWOOP_STRIKE
                || action == Action.STOOP && actionTick < RimeplumeRules.STOOP_TICKS
                || action == Action.TAKEOFF && actionTick >= RimeplumeRules.TAKEOFF_LEAVES
                || action == Action.LAND && actionTick < RimeplumeRules.LAND_TOUCH;
    }

    /** A Grizzled owl keeps its perch and lets its eyes and ice do the work. */
    public boolean keepsDistance() {
        return beastAge() == BeastAge.GRIZZLED;
    }

    @Override
    protected Component getTypeName() {
        return FloorBeasts.name(beastRank(), beastAge(), super.getTypeName());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", beastRank().number());
        tag.putString("Age", beastAge().key());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        boolean fresh = !tag.contains("Health");
        super.readAdditionalSaveData(tag);
        BeastRank rank = tag.contains("Rank") ? BeastRank.of(tag.getInt("Rank")) : beastRank();
        BeastAge age = tag.contains("Age") ? BeastAge.of(tag.getString("Age")) : beastAge();
        entityData.set(AGE, (byte) age.ordinal());
        setRank(rank, fresh);
        gazeYaw = getYRot();
    }

    // ------------------------------------------------------------------ the gaze

    /** The chill of a body under this owl's gaze, 0 to 1; 0 for one it is not watching. */
    public double chillOf(LivingEntity body) {
        Tracked t = tracked.get(body.getId());
        return t == null ? 0.0 : t.chill.value();
    }

    /** How long a body near it has stood still, in ticks. */
    public int stillTicksOf(LivingEntity body) {
        Tracked t = tracked.get(body.getId());
        return t == null ? 0 : t.chill.stillTicks();
    }

    /** Cold from outside the gaze (a quill, a shard, a screech): onto the body's chill, up to the rank's cap. */
    public void addChill(LivingEntity body, double amount) {
        if (!(level() instanceof ServerLevel) || !FloorBeasts.mayHurt(this, body)) {
            return;
        }
        Tracked t = tracked.computeIfAbsent(body.getId(), id -> new Tracked(body));
        t.chill.add(amount, RimeplumeRules.chillCap(beastRank()));
        apply(t);
    }

    /** Sets a body's chill outright: for commands, tests and captures. */
    public void setChill(LivingEntity body, double value) {
        Tracked t = tracked.computeIfAbsent(body.getId(), id -> new Tracked(body));
        t.chill.set(value);
        apply(t);
    }

    /** Where the head points, in world yaw. */
    public float gazeYaw() {
        return gazeYaw;
    }

    /** Turns the head at once: for tests and captures. */
    public void setGazeYaw(float yaw) {
        gazeYaw = (float) Gaze.clampToBody(yaw, getYRot(), RimeplumeRules.MAX_GAZE);
        setYHeadRot(gazeYaw);
    }

    private double bearingTo(Entity body) {
        return Gaze.bearing(body.getX() - getX(), body.getZ() - getZ());
    }

    /** Whether its eyes are on a body: the head's cone (and from the Ancient, with its wings up, the false eyes'), and sight. */
    public boolean watches(LivingEntity body) {
        if (gait() != GAIT_GROUND || airborne() || !body.isAlive()) {
            return false;
        }
        BeastRank rank = beastRank();
        double range = RimeplumeRules.gazeRange(rank);
        if (body.distanceToSqr(this) > range * range) {
            return false;
        }
        double bearing = bearingTo(body);
        double half = RimeplumeRules.gazeHalfAngle(rank);
        boolean cone = Gaze.inCone(gazeYaw, bearing, half);
        if (!cone && wingEyesOpen) {
            cone = Gaze.inCone(getYRot() + 75.0, bearing, half) || Gaze.inCone(getYRot() - 75.0, bearing, half);
        }
        return cone && sees(body);
    }

    private boolean sees(LivingEntity body) {
        Vec3 eye = getEyePosition();
        Vec3 to = body.getEyePosition();
        return level().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Every body near it, chilled or thawed this tick; the slow and the frost put on or taken off. */
    private void tickGaze(ServerLevel level) {
        BeastRank rank = beastRank();
        double reach = Math.max(RimeplumeRules.gazeRange(rank), RimeplumeRules.deadStillness(rank)
                ? RimeplumeRules.stillnessReach(rank, beastAge()) : 0.0) + 4.0;
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach), e -> FloorBeasts.mayHurt(this, e))) {
            tracked.computeIfAbsent(body.getId(), id -> new Tracked(body));
        }
        double rate = RimeplumeRules.chillRate(rank, beastAge());
        double cap = RimeplumeRules.chillCap(rank);
        boolean staring = false;
        float frost = (float) RimeplumeRules.spellHit(rank, beastAge(), RimeplumeRules.FROST_SHARE);
        for (Iterator<Tracked> it = tracked.values().iterator(); it.hasNext(); ) {
            Tracked t = it.next();
            LivingEntity body = t.body;
            boolean gone = !body.isAlive() || body.isRemoved() || body.level() != level
                    || body.distanceToSqr(this) > (reach + 8) * (reach + 8) || !FloorBeasts.mayHurt(this, body);
            if (gone) {
                release(t);
                it.remove();
                continue;
            }
            double moved = body.position().distanceTo(t.last);
            t.last = body.position();
            boolean watched = watches(body);
            t.chill.tick(moved, watched, rate, cap);
            staring |= watched && t.chill.value() > 0.0;
            apply(t);
            if (t.chill.frozen() && tickCount % RimeplumeRules.FROST_PULSE == 0) {
                body.invulnerableTime = 0;
                MagicDamageService.hurt(body, BeastDamageTypes.frost(level, null, this), frost);
            }
            if (RimeplumeRules.rimes(rank) && tickCount % RimeplumeRules.RIME_EVERY == 0
                    && t.chill.value() >= RimeplumeRules.RIME_FROM && standsOnGround(body)) {
                if (RimeGround.freeze(level, BlockPos.containing(body.getX(), body.getY() - 0.2, body.getZ()), RimeplumeRules.RIME_TICKS)) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, body.getX(), body.getY() + 0.1, body.getZ(), 8, 0.4, 0.05, 0.4, 0.01);
                }
            }
            if (watched && t.chill.value() > 0 && tickCount % 4 == 0) {
                // A thread of frost between the owl's eyes and what they hold, so the gaze is seen.
                Vec3 a = getEyePosition();
                Vec3 b = body.getEyePosition();
                Vec3 p = a.lerp(b, random.nextDouble());
                level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
        entityData.set(STARING, staring);
    }

    /** Standing on a block, asked of the block and not of {@code onGround}, which a body with no AI never sets. */
    private static boolean standsOnGround(LivingEntity body) {
        BlockPos below = BlockPos.containing(body.getX(), body.getY() - 0.2, body.getZ());
        return !body.level().getBlockState(below).getCollisionShape(body.level(), below).isEmpty() && body.getY() - (below.getY() + 1.0) < 0.3;
    }

    /** The chill made real on the body: slowed by an attribute (so a player is too), the frost on its screen. */
    private void apply(Tracked t) {
        LivingEntity body = t.body;
        double chill = t.chill.value();
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double slow = RimeplumeRules.slow(chill);
            if (slow > 0.0) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(CHILL_SLOW, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                t.slowed = true;
            } else if (t.slowed) {
                speed.removeModifier(CHILL_SLOW);
                t.slowed = false;
            }
        }
        int frosted = (int) Math.round(chill * body.getTicksRequiredToFreeze());
        if (frosted > 0) {
            body.setTicksFrozen(Math.max(body.getTicksFrozen(), frosted + 2));
        }
    }

    private void release(Tracked t) {
        AttributeInstance speed = t.body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && t.slowed) {
            speed.removeModifier(CHILL_SLOW);
        }
        t.slowed = false;
    }

    private void releaseAll() {
        tracked.values().forEach(this::release);
        tracked.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            releaseAll();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) {
            releaseAll();
        }
        super.die(source);
    }

    /** The head turns toward its quarry at the rank's rate, never past what an owl's neck allows; the body follows only when it must. */
    private void turnHead(LivingEntity target) {
        if (action == Action.GLARE) {
            // The beam is where the head points: the gauge and the attack are the same thing.
            gazeYaw = beamYaw();
        } else if (airborne()) {
            gazeYaw = getYRot();
        } else if (target != null && target.isAlive()) {
            double goal = bearingTo(target);
            gazeYaw = (float) Gaze.turn(gazeYaw, goal, RimeplumeRules.turnRate(beastRank()));
            double off = Gaze.difference(goal, getYRot());
            if (Math.abs(off) > 100.0 && action == Action.NONE && getNavigation().isDone()) {
                // The neck is near its end: the body comes round, slowly.
                setYRot((float) (getYRot() + Math.copySign(4.0, off)));
            }
        }
        gazeYaw = (float) Gaze.clampToBody(gazeYaw, getYRot(), RimeplumeRules.MAX_GAZE);
        setYHeadRot(gazeYaw);
    }

    /** The look control is the gaze: whatever a goal asks, the head is where the owl turned it. */
    private final class OwlLook extends LookControl {
        OwlLook() {
            super(RimeplumeOwlEntity.this);
        }

        @Override
        public void tick() {
            mob.setYHeadRot(gazeYaw);
            LivingEntity target = getTarget();
            if (target != null) {
                double dy = target.getEyeY() - mob.getEyeY();
                double flat = Math.sqrt(mob.distanceToSqr(target.getX(), mob.getY(), target.getZ()));
                mob.setXRot((float) Mth.clamp(-Math.toDegrees(Math.atan2(dy, flat)), -40, 40));
            }
        }
    }

    // ------------------------------------------------------------------ the server's turn

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        turnHead(action == Action.NONE || action == Action.SCREECH || action == Action.VOLLEY || action == Action.RAKE ? target : actionTarget);
        tickGaze(level);
        tickRings(level);
        if (RimeplumeRules.snaps(beastRank()) && tickCount % 5 == 0 && tickCount >= nextSnap && !airborne()) {
            snapToCaster(level);
        }
        if (action != Action.NONE) {
            tickAction(level);
            return;
        }
        if (target == null || !target.isAlive()) {
            return;
        }
        blindTicks = sees(target) ? 0 : blindTicks + 1;
        if (tickCount < nextMove) {
            return;
        }
        choose(level, target);
    }

    private double gap(LivingEntity target) {
        return Math.max(0.0, distanceTo(target) - (getBbWidth() + target.getBbWidth()) * 0.5);
    }

    private void choose(ServerLevel level, LivingEntity target) {
        BeastRank rank = beastRank();
        double gap = gap(target);
        boolean sees = blindTicks == 0;
        // The opening: out of its sight it must go up and come down somewhere it can see you.
        if (blindTicks >= RimeplumeRules.BLIND_TICKS && tickCount >= nextTakeoff) {
            purpose = Purpose.PERCH;
            begin(Action.TAKEOFF, target);
            return;
        }
        boolean rakeIt = gap <= RimeplumeRules.rakeReach(rank) && tickCount >= nextRake;
        boolean swoopIt = sees && tickCount >= nextSwoop && gap >= 5 && gap <= 24;
        boolean volley = RimeplumeRules.volleys(rank) && sees && tickCount >= nextVolley && gap >= 4 && gap <= 18;
        boolean shatter = RimeplumeRules.screeches(rank) && tickCount >= nextScreech && frozenAhead() > 0;
        boolean eyes = RimeplumeRules.wingEyes(rank) && tickCount >= nextWingEyes && bodiesBesideTheHead(level) > 0;
        boolean stillness = RimeplumeRules.deadStillness(rank) && tickCount >= nextStillness
                && gap <= RimeplumeRules.stillnessReach(rank, beastAge());
        boolean crowded = gap < 2.5 && !rakeIt && tickCount >= nextTakeoff;
        boolean frostfall = RimeplumeRules.frostfalls(rank) && sees && tickCount >= nextFrostfall && gap >= 4 && gap <= 20;
        boolean glare = RimeplumeRules.glares(rank) && sees && tickCount >= nextGlare && gap >= 3 && gap <= RimeplumeRules.GLARE_FAR - 2;
        switch (beastAge()) {
            case YEARLING -> {
                // It hunts on the wing and with its talons; its eyes come second.
                if (rakeIt) begin(Action.RAKE, target);
                else if (frostfall) takeOff(Purpose.STOOP, target);
                else if (swoopIt) takeOff(Purpose.SWOOP, target);
                else if (glare) begin(Action.GLARE, target);
                else if (stillness) begin(Action.STILLNESS, target);
                else if (shatter) begin(Action.SCREECH, target);
                else if (volley) begin(Action.VOLLEY, target);
                else if (eyes) begin(Action.WING_EYES, target);
            }
            case GRIZZLED -> {
                // It keeps its perch and lets the cold work; it goes up only to get away.
                if (stillness) begin(Action.STILLNESS, target);
                else if (glare) begin(Action.GLARE, target);
                else if (shatter) begin(Action.SCREECH, target);
                else if (eyes) begin(Action.WING_EYES, target);
                else if (volley) begin(Action.VOLLEY, target);
                else if (crowded) takeOff(Purpose.PERCH, target);
                else if (rakeIt) begin(Action.RAKE, target);
                else if (swoopIt && gap > RimeplumeRules.PERCH_FAR) takeOff(Purpose.SWOOP, target);
            }
            default -> {
                if (stillness) begin(Action.STILLNESS, target);
                else if (glare) begin(Action.GLARE, target);
                else if (shatter) begin(Action.SCREECH, target);
                else if (rakeIt) begin(Action.RAKE, target);
                else if (frostfall && gap > 6) takeOff(Purpose.STOOP, target);
                else if (eyes) begin(Action.WING_EYES, target);
                else if (volley) begin(Action.VOLLEY, target);
                else if (swoopIt && chillOf(target) < 0.3) takeOff(Purpose.SWOOP, target);
                else if (crowded) takeOff(Purpose.PERCH, target);
            }
        }
    }

    private void takeOff(Purpose why, LivingEntity target) {
        purpose = why;
        begin(Action.TAKEOFF, target);
    }

    /** Frozen bodies inside the screech's cone. */
    private int frozenAhead() {
        int n = 0;
        for (Tracked t : tracked.values()) {
            if (t.chill.frozen() && inScreech(t.body)) {
                n++;
            }
        }
        return n;
    }

    private boolean inScreech(LivingEntity body) {
        return body.distanceTo(this) <= RimeplumeRules.SCREECH_RANGE + getBbWidth() * 0.5
                && Gaze.inCone(gazeYaw, bearingTo(body), RimeplumeRules.SCREECH_HALF_ANGLE);
    }

    /** Foes in range its head cone misses: worth lifting the wings for. */
    private int bodiesBesideTheHead(ServerLevel level) {
        BeastRank rank = beastRank();
        double range = RimeplumeRules.gazeRange(rank);
        int n = 0;
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(range), e -> FloorBeasts.mayHurt(this, e))) {
            if (!Gaze.inCone(gazeYaw, bearingTo(body), RimeplumeRules.gazeHalfAngle(rank)) && body.distanceTo(this) <= range) {
                n++;
            }
        }
        return n;
    }

    private void begin(Action next, LivingEntity target) {
        action = next;
        actionTick = 0;
        actionTarget = target;
        struck.clear();
        getNavigation().stop();
        tickAction((ServerLevel) level());
    }

    private void end(int pause) {
        action = Action.NONE;
        actionTarget = null;
        struck.clear();
        wingEyesOpen = false;
        entityData.set(BEAM, (byte) 0);
        setNoGravity(false);
        entityData.set(GAIT, GAIT_GROUND);
        nextMove = tickCount + pause;
    }

    private void tickAction(ServerLevel level) {
        LivingEntity target = actionTarget;
        boolean lost = target == null || !target.isAlive() || target.isRemoved() || target.level() != level();
        int t = actionTick++;
        switch (action) {
            case RAKE -> tickRake(level, lost ? null : target, t);
            case VOLLEY -> tickVolley(level, lost ? null : target, t);
            case SCREECH -> tickScreech(level, t);
            case WING_EYES -> tickWingEyes(level, t);
            case STILLNESS -> tickStillness(level, t);
            case TAKEOFF -> tickTakeoff(level, lost ? null : target, t);
            case AIR -> tickAir(level, lost ? null : target);
            case LAND -> tickLand(level, t);
            case SWOOP -> tickSwoop(level, t);
            case STOOP -> tickStoop(level, t);
            case GLARE -> tickGlare(level, lost ? null : target, t);
            default -> end(0);
        }
    }

    // ------------------------------------------------------------------ on the ground

    private void tickRake(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            if (target == null) {
                end(4);
                return;
            }
            level.broadcastEntityEvent(this, EV_RAKE);
            setYRot((float) bearingTo(target));
            Vec3 hop = Vec3.directionFromRotation(0, getYRot()).scale(0.25);
            setDeltaMovement(hop.x, 0.3, hop.z);
        }
        if (t == RimeplumeRules.RAKE_HIT) {
            double reach = RimeplumeRules.rakeReach(rank) + 0.6;
            float damage = (float) RimeplumeRules.physicalHit(rank, beastAge(), RimeplumeRules.RAKE_SHARE);
            Vec3 forward = Vec3.directionFromRotation(0, getYRot());
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach), e -> FloorBeasts.mayHurt(this, e))) {
                Vec3 to = body.position().subtract(position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                if ((flat.lengthSqr() < 1.0E-4 || flat.normalize().dot(forward) > 0.2) && gap(body) <= reach) {
                    body.invulnerableTime = 0;
                    MagicDamageService.hurt(body, level.damageSources().mobAttack(this), damage);
                }
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.3F);
        }
        if (t >= RimeplumeRules.RAKE_TICKS) {
            nextRake = tickCount + BeastAge.ticks(RimeplumeRules.RAKE_COOLDOWN, beastAge().physicalClock());
            end(4);
        }
    }

    private Vec3 beak() {
        Vec3 forward = Vec3.directionFromRotation(0, gazeYaw);
        return position().add(forward.scale(getBbWidth() * 0.6)).add(0, getBbHeight() * 0.75, 0);
    }

    private void tickVolley(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_VOLLEY);
        }
        if (t == RimeplumeRules.VOLLEY_RELEASE) {
            if (target == null) {
                end(6);
                return;
            }
            Vec3 from = beak();
            Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0)
                    .add(target.getDeltaMovement().multiply(6, 0, 6)).subtract(from);
            // A little up, for the fall over the flight.
            aim = aim.add(0, aim.horizontalDistance() * 0.08, 0);
            int quills = RimeplumeRules.quills(beastRank());
            float damage = (float) RimeplumeRules.spellHit(beastRank(), beastAge(), RimeplumeRules.QUILL_SHARE);
            for (int i = 0; i < quills; i++) {
                double turn = (i - (quills - 1) * 0.5) * RimeplumeRules.QUILL_SPREAD;
                IceQuillEntity.throwQuill(level, this, from, aim.yRot((float) (turn * Mth.DEG_TO_RAD)), damage);
            }
            level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0F, 1.5F);
        }
        if (t >= RimeplumeRules.VOLLEY_TICKS) {
            nextVolley = tickCount + BeastAge.ticks(RimeplumeRules.VOLLEY_COOLDOWN, beastAge().spellClock());
            end(6);
        }
    }

    /** The screech: what it has frozen in front of it shatters; what is only cold is thrown back and chilled. */
    private void tickScreech(ServerLevel level, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_SCREECH);
        }
        if (t == RimeplumeRules.SCREECH_FROM) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FOX_SCREECH, SoundSource.HOSTILE, 2.5F, 0.45F);
        }
        if (t >= RimeplumeRules.SCREECH_FROM && t <= RimeplumeRules.SCREECH_UNTIL) {
            Vec3 beak = beak();
            Vec3 forward = Vec3.directionFromRotation(0, gazeYaw);
            for (int i = 0; i < 4; i++) {
                Vec3 v = forward.yRot((float) ((random.nextDouble() - 0.5) * 1.2)).scale(0.6 + random.nextDouble() * 0.5);
                level.sendParticles(ParticleTypes.SNOWFLAKE, beak.x, beak.y, beak.z, 0, v.x, v.y + 0.05, v.z, 1.0);
            }
            BeastAge age = beastAge();
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(RimeplumeRules.SCREECH_RANGE + 2),
                    e -> FloorBeasts.mayHurt(this, e))) {
                if (!inScreech(body) || !struck.add(body.getId())) {
                    continue;
                }
                Tracked tr = tracked.computeIfAbsent(body.getId(), id -> new Tracked(body));
                if (tr.chill.frozen()) {
                    body.invulnerableTime = 0;
                    MagicDamageService.hurt(body, BeastDamageTypes.frost(level, null, this),
                            (float) RimeplumeRules.spellHit(rank, age, RimeplumeRules.SHATTER_SHARE));
                    tr.chill.set(0.0);
                    apply(tr);
                    double h = body.getBbHeight();
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                            body.getX(), body.getY() + h * 0.5, body.getZ(), 50, body.getBbWidth() * 0.4, h * 0.3, body.getBbWidth() * 0.4, 0.3);
                    level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.6F, 0.7F);
                } else {
                    tr.chill.add(RimeplumeRules.SCREECH_CHILL, RimeplumeRules.chillCap(rank));
                    apply(tr);
                    Vec3 push = Vec3.directionFromRotation(0, (float) bearingTo(body)).scale(0.7);
                    body.push(push.x, 0.2, push.z);
                    body.hurtMarked = true;
                }
            }
        }
        if (t >= RimeplumeRules.SCREECH_TICKS) {
            nextScreech = tickCount + BeastAge.ticks(RimeplumeRules.SCREECH_COOLDOWN, beastAge().spellClock());
            end(6);
        }
    }

    private void tickWingEyes(ServerLevel level, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WING_EYES);
            playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 0.5F);
        }
        wingEyesOpen = t >= RimeplumeRules.WING_EYES_FROM && t <= RimeplumeRules.WING_EYES_UNTIL;
        if (t >= RimeplumeRules.WING_EYES_TICKS) {
            nextWingEyes = tickCount + BeastAge.ticks(RimeplumeRules.WING_EYES_COOLDOWN, beastAge().spellClock());
            end(4);
        }
    }

    /** The Apex's Dead Stillness: wings to the sky, the crown swells, and what has not moved is frozen solid. */
    private void tickStillness(ServerLevel level, int t) {
        BeastRank rank = beastRank();
        double reach = RimeplumeRules.stillnessReach(rank, beastAge());
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_STILLNESS);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.2F, 1.6F);
        }
        if (t < RimeplumeRules.STILLNESS_FREEZE && t % 2 == 0) {
            // A ring of snow drawn in to the owl: the warning, as wide as the reach.
            double r = reach * (1.0 - t / (double) RimeplumeRules.STILLNESS_FREEZE);
            for (int i = 0; i < 24; i++) {
                double a = i / 24.0 * Math.PI * 2;
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0.01);
            }
        }
        if (t == RimeplumeRules.STILLNESS_FREEZE) {
            float damage = (float) RimeplumeRules.spellHit(rank, beastAge(), RimeplumeRules.STILLNESS_SHARE);
            for (Tracked tr : tracked.values()) {
                LivingEntity body = tr.body;
                if (!body.isAlive() || body.distanceTo(this) > reach || tr.chill.stillTicks() < RimeplumeRules.STILL_FOR) {
                    continue;
                }
                body.invulnerableTime = 0;
                MagicDamageService.hurt(body, BeastDamageTypes.frost(level, null, this), damage);
                MagicStatusService.apply(body, MagicStatus.ROOTED, RimeplumeRules.FROZEN_SOLID_TICKS, null, this);
                tr.chill.set(1.0);
                apply(tr);
                FrostShellEntity.encase(level, body, RimeplumeRules.FROZEN_SOLID_TICKS);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        if (t >= RimeplumeRules.STILLNESS_TICKS) {
            nextStillness = tickCount + BeastAge.ticks(RimeplumeRules.STILLNESS_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    /** From the Ancient: whoever casts behind it - a spell or a shot of theirs in the air near it - gets the head at once. */
    private void snapToCaster(ServerLevel level) {
        double range = RimeplumeRules.gazeRange(beastRank());
        double half = RimeplumeRules.gazeHalfAngle(beastRank());
        for (Entity e : Bodies.around(level, this, getBoundingBox().inflate(range),
                x -> x instanceof Projectile || x instanceof SpellEffectEntity || x instanceof BeastSpell)) {
            Entity owner = e instanceof Projectile p ? p.getOwner() : e instanceof SpellEffectEntity s ? s.owner()
                    : e instanceof IceQuillEntity q ? q.getOwner() : null;
            if (!(owner instanceof LivingEntity caster) || owner == this || !FloorBeasts.mayHurt(this, caster)
                    || Gaze.inCone(gazeYaw, bearingTo(caster), half)) {
                continue;
            }
            snapTo(caster);
            return;
        }
    }

    /** The whip turn: the head onto that body at once, the body coming round if the neck cannot reach. */
    public void snapTo(LivingEntity body) {
        double bearing = bearingTo(body);
        double off = Gaze.difference(bearing, getYRot());
        if (Math.abs(off) > RimeplumeRules.MAX_GAZE) {
            setYRot((float) (bearing - Math.copySign(RimeplumeRules.MAX_GAZE - 5.0, off)));
        }
        gazeYaw = (float) Gaze.clampToBody(bearing, getYRot(), RimeplumeRules.MAX_GAZE);
        setYHeadRot(gazeYaw);
        nextSnap = tickCount + RimeplumeRules.SNAP_COOLDOWN;
        setTarget(body);
        if (level() instanceof ServerLevel server) {
            server.broadcastEntityEvent(this, EV_SNAP);
        }
    }

    // ------------------------------------------------------------------ in the air

    private void tickTakeoff(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_TAKEOFF);
        }
        if (t >= RimeplumeRules.TAKEOFF_LEAVES) {
            setNoGravity(true);
            entityData.set(GAIT, GAIT_FLY);
            move(MoverType.SELF, new Vec3(0, 0.35, 0));
            setDeltaMovement(Vec3.ZERO);
        }
        if (t >= RimeplumeRules.TAKEOFF_TICKS) {
            nextTakeoff = tickCount + 60;
            airTicks = 0;
            airGoal = target == null ? position().add(0, 4, 0) : airGoalFor(level, target);
            action = Action.AIR;
            actionTick = 0;
        }
    }

    /** Where to fly: above and behind its quarry to swoop, or over a perch with sight of it to watch from. */
    private Vec3 airGoalFor(ServerLevel level, LivingEntity target) {
        Vec3 away = new Vec3(getX() - target.getX(), 0, getZ() - target.getZ());
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        if (purpose == Purpose.SWOOP) {
            return target.position().add(away.scale(9)).add(0, 6 + getBbHeight(), 0);
        }
        if (purpose == Purpose.STOOP) {
            // High over its quarry and a little off it, so the dive comes down steep.
            return target.position().add(away.scale(3)).add(0, RimeplumeRules.STOOP_HEIGHT + getBbHeight(), 0);
        }
        double distance = RimeplumeRules.PERCH_NEAR + random.nextDouble() * (RimeplumeRules.PERCH_FAR - RimeplumeRules.PERCH_NEAR);
        Vec3 best = null;
        for (int attempt = 0; attempt < 8 && best == null; attempt++) {
            Vec3 dir = away.yRot((float) ((random.nextDouble() - 0.5) * Math.PI * 1.4));
            Vec3 at = target.position().add(dir.scale(distance));
            Vec3 ground = groundUnder(level, at.add(0, 6, 0));
            if (ground != null && level.clip(new ClipContext(ground.add(0, getBbHeight() * 0.8, 0), target.getEyePosition(),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                best = ground;
            }
        }
        landAt = best != null ? best : target.position().add(away.scale(distance));
        return landAt.add(0, 5, 0);
    }

    /** The first standing ground under a point, looking twelve blocks down. */
    private Vec3 groundUnder(ServerLevel level, Vec3 from) {
        BlockPos start = BlockPos.containing(from);
        for (int dy = 0; dy < 14; dy++) {
            BlockPos below = start.below(dy + 1);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                    && level.getBlockState(below.above()).getCollisionShape(level, below.above()).isEmpty()
                    && level.getBlockState(below.above()).getFluidState().isEmpty()) {
                return new Vec3(from.x, below.getY() + 1.0, from.z);
            }
        }
        return null;
    }

    private void tickAir(ServerLevel level, LivingEntity target) {
        airTicks++;
        if (target == null || airTicks > RimeplumeRules.AIR_LIMIT) {
            beginLand(level);
            return;
        }
        if (purpose != Purpose.PERCH && airTicks % 10 == 0) {
            airGoal = airGoalFor(level, target);
        }
        Vec3 to = airGoal.subtract(position());
        double speed = RimeplumeRules.flySpeed(beastRank(), beastAge());
        Vec3 step = to.lengthSqr() > speed * speed ? to.normalize().scale(speed) : to;
        Vec3 before = position();
        move(MoverType.SELF, step);
        setDeltaMovement(Vec3.ZERO);
        if (horizontalCollision) {
            move(MoverType.SELF, new Vec3(0, 0.4, 0));
        }
        if (step.horizontalDistanceSqr() > 1.0E-4) {
            setYRot((float) Gaze.bearing(step.x, step.z));
        }
        double climb = position().y - before.y;
        entityData.set(GAIT, climb > 0.04 ? GAIT_FLY : GAIT_GLIDE);
        fallDistance = 0;
        boolean there = to.length() < 1.5;
        if (purpose != Purpose.PERCH) {
            boolean sight = level.clip(new ClipContext(getEyePosition(), target.getEyePosition(), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if ((there || airTicks > (purpose == Purpose.STOOP ? 70 : 50)) && sight) {
                if (purpose == Purpose.STOOP) {
                    beginStoop(level, target);
                } else {
                    beginSwoop(level, target);
                }
            }
        } else if (there) {
            beginLand(level);
        }
    }

    private void beginLand(ServerLevel level) {
        Vec3 ground = groundUnder(level, position().add(0, 0.5, 0));
        landAt = ground != null ? ground : position();
        action = Action.LAND;
        actionTick = 0;
        tickLand(level, actionTick++);
    }

    private void tickLand(ServerLevel level, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_LAND);
            entityData.set(GAIT, GAIT_GROUND);
            swoopFrom = position();
        }
        if (t <= RimeplumeRules.LAND_TOUCH) {
            double f = t / (double) RimeplumeRules.LAND_TOUCH;
            Vec3 p = swoopFrom.lerp(landAt, 1 - (1 - f) * (1 - f));
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }
        if (t == RimeplumeRules.LAND_TOUCH) {
            setNoGravity(false);
        }
        if (t >= RimeplumeRules.LAND_TICKS) {
            blindTicks = 0;
            end(6);
        }
    }

    private void beginSwoop(ServerLevel level, LivingEntity target) {
        swoopFrom = position();
        Vec3 toward = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
        toward = toward.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : toward.normalize();
        // Talons onto it: the strike point is the quarry, the owl's middle a hand short of it.
        swoopTo = target.position().add(target.getDeltaMovement().multiply(8, 0, 8))
                .subtract(toward.scale((getBbWidth() + target.getBbWidth()) * 0.4));
        actionTarget = target;
        action = Action.SWOOP;
        actionTick = 0;
        struck.clear();
        entityData.set(GAIT, GAIT_GROUND);
        setYRot((float) Gaze.bearing(toward.x, toward.z));
        // Silent: no flap, no cry. That is the Feral's whole trick.
        level.broadcastEntityEvent(this, EV_SWOOP);
        tickSwoop(level, actionTick++);
    }

    private void tickSwoop(ServerLevel level, int t) {
        if (t <= RimeplumeRules.SWOOP_STRIKE) {
            double f = t / (double) RimeplumeRules.SWOOP_STRIKE;
            // A dive that steepens, then levels out into the talons.
            double ease = f * f * (3 - 2 * f);
            Vec3 p = swoopFrom.lerp(swoopTo, ease);
            Vec3 next = position();
            if (level.clip(new ClipContext(next.add(0, 0.2, 0), p.add(0, 0.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() != HitResult.Type.MISS) {
                // Into a wall: it pulls up and comes down where it is.
                setNoGravity(false);
                nextSwoop = tickCount + BeastAge.ticks(RimeplumeRules.SWOOP_COOLDOWN, beastAge().physicalClock());
                end(10);
                return;
            }
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }
        if (t == RimeplumeRules.SWOOP_STRIKE) {
            setNoGravity(false);
            BeastRank rank = beastRank();
            double reach = RimeplumeRules.rakeReach(rank) + 0.8;
            float damage = (float) RimeplumeRules.physicalHit(rank, beastAge(), RimeplumeRules.SWOOP_SHARE);
            Vec3 dir = swoopTo.subtract(swoopFrom);
            Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach), e -> FloorBeasts.mayHurt(this, e))) {
                if (gap(body) <= reach && struck.add(body.getId())) {
                    body.invulnerableTime = 0;
                    MagicDamageService.hurt(body, level.damageSources().mobAttack(this), damage);
                    body.push(flat.x * 0.6, 0.3, flat.z * 0.6);
                    body.hurtMarked = true;
                }
            }
        }
        if (t >= RimeplumeRules.SWOOP_TICKS) {
            nextSwoop = tickCount + BeastAge.ticks(RimeplumeRules.SWOOP_COOLDOWN, beastAge().physicalClock());
            blindTicks = 0;
            end(6);
        }
    }

    // ------------------------------------------------------------------ Frostfall

    /** The stoop: from high over its quarry, straight down onto it, gathering speed all the way. */
    private void beginStoop(ServerLevel level, LivingEntity target) {
        swoopFrom = position();
        Vec3 ground = groundUnder(level, target.position().add(target.getDeltaMovement().multiply(6, 0, 6)).add(0, 1.0, 0));
        swoopTo = ground != null ? ground : target.position();
        actionTarget = target;
        action = Action.STOOP;
        actionTick = 0;
        struck.clear();
        entityData.set(GAIT, GAIT_GROUND);
        Vec3 dir = swoopTo.subtract(swoopFrom);
        setYRot((float) Gaze.bearing(dir.x, dir.z));
        level.broadcastEntityEvent(this, EV_SWOOP);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 1.2F, 0.6F);
        tickStoop(level, actionTick++);
    }

    private void tickStoop(ServerLevel level, int t) {
        BeastRank rank = beastRank();
        if (t < RimeplumeRules.STOOP_TICKS) {
            double f = (t + 1) / (double) RimeplumeRules.STOOP_TICKS;
            // A falcon's stoop: slow to tip over, then everything at once.
            Vec3 p = swoopFrom.lerp(swoopTo, f * f);
            if (level.clip(new ClipContext(position().add(0, 0.2, 0), p.add(0, 0.2, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
                // Something in the way: it lands on it, and the nova goes off there.
                p = position();
                t = RimeplumeRules.STOOP_TICKS - 1;
                actionTick = RimeplumeRules.STOOP_TICKS;
            }
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
            // A comet's tail of snow and ice.
            Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y, c.z, 8, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.02);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    c.x, c.y, c.z, 3, 0.2, 0.2, 0.2, 0.05);
            if (t < RimeplumeRules.STOOP_TICKS - 1) {
                return;
            }
        }
        if (t == RimeplumeRules.STOOP_TICKS - 1) {
            setNoGravity(false);
            impact(level, rank);
        }
        if (t >= RimeplumeRules.SWOOP_TICKS) {
            nextFrostfall = tickCount + BeastAge.ticks(RimeplumeRules.FROSTFALL_COOLDOWN, beastAge().spellClock());
            nextSwoop = tickCount + BeastAge.ticks(RimeplumeRules.SWOOP_COOLDOWN / 2, beastAge().physicalClock());
            blindTicks = 0;
            end(8);
        }
    }

    /** Talons into what it came down on, then the nova: one ring, or the Apex's three, and the ground round it iced. */
    private void impact(ServerLevel level, BeastRank rank) {
        BeastAge age = beastAge();
        Vec3 at = position();
        double reach = RimeplumeRules.rakeReach(rank) + 0.8;
        float talons = (float) RimeplumeRules.physicalHit(rank, age, RimeplumeRules.STOOP_SHARE);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach), e -> FloorBeasts.mayHurt(this, e))) {
            if (gap(body) <= reach) {
                body.invulnerableTime = 0;
                MagicDamageService.hurt(body, level.damageSources().mobAttack(this), talons);
            }
        }
        double radius = RimeplumeRules.novaRadius(rank, age);
        float nova = (float) RimeplumeRules.spellHit(rank, age, RimeplumeRules.NOVA_SHARE);
        IceSpikesEntity.ring(level, this, at, radius, getScale(), nova, RimeplumeRules.NOVA_CHILL);
        pendingRings = RimeplumeRules.novaRings(rank) - 1;
        ringAt = at;
        nextRing = tickCount + RimeplumeRules.NOVA_RING_GAP;
        // The ground it came down on is ice.
        BlockPos centre = BlockPos.containing(at.x, at.y - 0.2, at.z);
        int r = (int) Math.ceil(RimeplumeRules.CRATER_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -1, -r), centre.offset(r, 1, r))) {
            if (pos.distToCenterSqr(at.x, pos.getY() + 0.5, at.z) <= RimeplumeRules.CRATER_RADIUS * RimeplumeRules.CRATER_RADIUS) {
                RimeGround.freeze(level, pos.immutable(), RimeplumeRules.RIME_TICKS);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 80, radius * 0.3, 0.4, radius * 0.3, 0.2);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4F, 1.3F);
    }

    // The Apex's later rings, sent from where it landed whatever it does next.
    private int pendingRings;
    private int nextRing;
    private Vec3 ringAt = Vec3.ZERO;

    private void tickRings(ServerLevel level) {
        if (pendingRings <= 0 || tickCount < nextRing) {
            return;
        }
        BeastRank rank = beastRank();
        int k = RimeplumeRules.novaRings(rank) - pendingRings;
        double radius = RimeplumeRules.ringRadius(RimeplumeRules.novaRadius(rank, beastAge()), k);
        float nova = (float) RimeplumeRules.spellHit(rank, beastAge(), RimeplumeRules.NOVA_SHARE);
        IceSpikesEntity.ring(level, this, ringAt, radius, getScale(), nova, RimeplumeRules.NOVA_CHILL);
        pendingRings--;
        nextRing = tickCount + RimeplumeRules.NOVA_RING_GAP;
    }

    // ------------------------------------------------------------------ Glacial Gaze

    /**
     * The stare made into a beam: the eyes flare and a thin line shows where it starts, then the head
     * sweeps the arc through its quarry and the beam goes with it, freezing through what it touches
     * and leaving ice along the ground.
     */
    private void tickGlare(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        int windup = RimeplumeRules.GLARE_WINDUP;
        if (t == 0) {
            if (target == null) {
                end(6);
                return;
            }
            double centre = bearingTo(target);
            glareSide = random.nextBoolean() ? 1 : -1;
            glareStart = centre - glareSide * RimeplumeRules.GLARE_ARC * 0.5;
            glareReach = RimeplumeRules.glareReach(gap(target) + getBbWidth() * 0.5);
            setYRot((float) centre);
            entityData.set(BEAM_YAW, (float) glareStart);
            entityData.set(BEAM_REACH, (float) glareReach);
            entityData.set(BEAM, BEAM_AIM);
            level.broadcastEntityEvent(this, EV_WING_EYES);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 1.7F);
        }
        if (t < windup) {
            Vec3 eye = getEyePosition();
            level.sendParticles(ParticleTypes.SNOWFLAKE, eye.x, eye.y, eye.z, 2, 0.15, 0.15, 0.15, 0.02);
            return;
        }
        int u = t - windup;
        if (u == 0) {
            entityData.set(BEAM, BEAM_LIVE);
            IceSpikesEntity.arc(level, this, position(), glareReach, getScale(), glareStart, glareSide * RimeplumeRules.GLARE_ARC,
                    RimeplumeRules.GLARE_SWEEP);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 2.0F);
        }
        if (u <= RimeplumeRules.GLARE_SWEEP) {
            double yaw = RimeplumeRules.glareYaw(glareStart, glareSide, u);
            entityData.set(BEAM_YAW, (float) yaw);
            beamStrike(level, rank, yaw);
            if (u % 3 == 0) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.8F, 1.8F);
            }
            return;
        }
        nextGlare = tickCount + BeastAge.ticks(RimeplumeRules.GLARE_COOLDOWN, beastAge().spellClock());
        end(10);
    }

    /** Where the beam ends this tick: the ground at the reach along that yaw, or the first wall before it. */
    public Vec3 beamEnd(double yaw, double reach) {
        Vec3 dir = Vec3.directionFromRotation(0, (float) yaw);
        Vec3 out = position().add(dir.scale(reach));
        Vec3 ground = new Vec3(out.x, FaultLineEntity.groundY(level(), out.x, out.z, getY()), out.z);
        Vec3 eye = getEyePosition();
        var wall = level().clip(new ClipContext(eye, ground, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return wall.getType() == HitResult.Type.MISS ? ground : wall.getLocation();
    }

    private void beamStrike(ServerLevel level, BeastRank rank, double yaw) {
        Vec3 eye = getEyePosition();
        Vec3 end = beamEnd(yaw, glareReach);
        double width = RimeplumeRules.GLARE_WIDTH;
        float damage = (float) RimeplumeRules.spellHit(rank, beastAge(), RimeplumeRules.GLARE_SHARE);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, new AABB(eye, end).inflate(width + 1.0), e -> FloorBeasts.mayHurt(this, e))) {
            if (struck.contains(body.getId())) {
                continue;
            }
            AABB hit = body.getBoundingBox().inflate(width);
            if (!hit.contains(eye) && !hit.contains(end) && hit.clip(eye, end).isEmpty()) {
                continue;
            }
            struck.add(body.getId());
            body.invulnerableTime = 0;
            MagicDamageService.hurt(body, BeastDamageTypes.frost(level, null, this), damage);
            // Frozen through at once: the beam does in a tick what the stare does in seconds.
            Tracked tr = tracked.computeIfAbsent(body.getId(), id -> new Tracked(body));
            tr.chill.add(1.0, RimeplumeRules.chillCap(rank));
            apply(tr);
            Vec3 at = body.position().add(0, body.getBbHeight() * 0.5, 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    at.x, at.y, at.z, 30, body.getBbWidth() * 0.4, body.getBbHeight() * 0.3, body.getBbWidth() * 0.4, 0.2);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, end.x, end.y + 0.2, end.z, 6, 0.3, 0.2, 0.3, 0.05);
    }

    // ------------------------------------------------------------------ commands and tests

    /** Hunts only this body from now on: for tests and captures. */
    public void fixQuarry(LivingEntity quarry) {
        targetSelector.removeAllGoals(goal -> true);
        setTarget(quarry);
    }

    /** Begins a move now, whatever the owl was doing: for commands, tests and captures. */
    public void force(String move, LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (action != Action.NONE) {
            end(0);
        }
        setTarget(target);
        switch (move) {
            case "rake" -> begin(Action.RAKE, target);
            case "volley" -> begin(Action.VOLLEY, target);
            case "screech" -> begin(Action.SCREECH, target);
            case "wingeyes" -> begin(Action.WING_EYES, target);
            case "stillness" -> begin(Action.STILLNESS, target);
            case "swoop" -> takeOff(Purpose.SWOOP, target);
            case "frostfall" -> takeOff(Purpose.STOOP, target);
            case "glare" -> begin(Action.GLARE, target);
            case "perch", "takeoff" -> takeOff(Purpose.PERCH, target);
            case "snap" -> snapTo(target);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ the client's turn

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            animate();
        }
    }

    private void animate() {
        idle.startIfStopped(tickCount);
        byte gait = gait();
        fly.animateWhen(gait == GAIT_FLY && !isDeadOrDying(), tickCount);
        glide.animateWhen(gait == GAIT_GLIDE && !isDeadOrDying(), tickCount);
        stare.animateWhen(isStaring() && gait == GAIT_GROUND && !isDeadOrDying(), tickCount);
        for (int i = 0; i < oneShots.length; i++) {
            if (oneShots[i].isStarted() && tickCount >= oneShotEnds[i]) {
                oneShots[i].stop();
            }
        }
        if (isDeadOrDying()) {
            death.startIfStopped(tickCount);
        }
        // The whiteout: snow blown round the Apex, so little but its eyes is seen.
        if (beastRank().isApex() && !isDeadOrDying()) {
            double r = getBbWidth() * 2.5;
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double d = r * Math.sqrt(random.nextDouble());
                level().addParticle(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * d, getY() + random.nextDouble() * getBbHeight() * 1.4,
                        getZ() + Math.sin(a) * d, -Math.sin(a) * 0.08, -0.02, Math.cos(a) * 0.08);
            }
        }
    }

    private void play(AnimationState state, double seconds) {
        state.start(tickCount);
        for (int i = 0; i < oneShots.length; i++) {
            if (oneShots[i] == state) {
                oneShotEnds[i] = tickCount + (int) Math.ceil(seconds * 20) + 1;
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EV_SWOOP -> {
                fly.stop();
                glide.stop();
                play(swoop, 1.2);
            }
            case EV_VOLLEY -> play(quillVolley, 1.0);
            case EV_SNAP -> play(headSnap, 0.45);
            case EV_WING_EYES -> play(wingEyes, 1.6);
            case EV_SCREECH -> play(screech, 1.0);
            case EV_RAKE -> play(rake, 0.8);
            case EV_TAKEOFF -> play(takeoff, 0.8);
            case EV_LAND -> {
                fly.stop();
                glide.stop();
                play(land, 0.8);
            }
            case EV_STILLNESS -> play(deadStillness, 3.0);
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        play(hurt, 0.35);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= RimeplumeRules.CORPSE_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ sounds: it is silent

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (float) (0.8 - 0.08 * (beastRank().number() - 1));
    }

    // ------------------------------------------------------------------ the hunt

    /** Walks to where it can watch its quarry and stands there staring; the moves are the server tick's. */
    private final class HuntGoal extends Goal {
        private int repath;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || action != Action.NONE) {
                getNavigation().stop();
                return;
            }
            double gap = gap(target);
            // A stalker stands and stares from its perch distance; a Yearling walks in to rake.
            double want = beastAge() == BeastAge.YEARLING ? RimeplumeRules.rakeReach(beastRank()) * 0.8
                    : keepsDistance() ? RimeplumeRules.PERCH_NEAR : RimeplumeRules.PERCH_NEAR * 0.6;
            if (gap <= want || gap <= RimeplumeRules.gazeRange(beastRank()) * 0.7 && blindTicks == 0 && beastAge() != BeastAge.YEARLING) {
                getNavigation().stop();
            } else if (--repath <= 0 || getNavigation().isDone()) {
                repath = 10;
                getNavigation().moveTo(target, 1.0);
            }
        }
    }
}
