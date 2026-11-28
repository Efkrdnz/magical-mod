package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.service.Bodies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * The Thunderhorn Wolf, first of the floor beasts: a pack hunter whose lightning runs between wolves
 * and along the path each one ran. One entity for all five ranks; the rank is synced data, saved as
 * {@code Rank} (1-5), and sets every number through {@link ThunderhornRules} - health, speed, bite,
 * size (vanilla's {@code scale} attribute, so the hitbox grows with the picture) and step height.
 *
 * <p><b>The gauge is the horns.</b> {@link #charges()} lit levels, out of {@link
 * ThunderhornRules#hornLevels}; a bolt, a strike, a dash, a zigzag step, an Overcharge or a dodge
 * each puts one out, and one relights every {@link ThunderhornRules#relightTicks} ticks without a
 * spend. With the horns dark it can only bite: that is the opening.
 *
 * <p>Moves by rank: every rank bites, spits a bolt and calls a strike (the ground crackles for the
 * rank's warning first); the Dire's bolt forks, its strikes march three in a line, and it dashes; the
 * Elder's dash leaves a live trail, its struck ground stays charged and arcs jump between it and any
 * wolf within 10 blocks; the Ancient's hits chain to three bodies and it dodges a spell about to land;
 * the Apex is immune to its element, steps as lightning, chains to six and back, dodges four in a row
 * and detonates every trail it left with Overcharge. An Apex's lightning goes through wards
 * ({@link FloorBeasts#pierces}). Lightning never edits blocks; a strike drawn to a lightning rod melts
 * the rod from the Ancient up, and only with {@code mobGriefing}.
 *
 * <p>Animations: the server says when with an entity event ({@link #EV_BITE} and on), each client
 * starts the matching {@link AnimationState}; the renderer copies them into the render state.
 */
public class ThunderhornWolfEntity extends Monster implements FloorBeast {
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(ThunderhornWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGES = SynchedEntityData.defineId(ThunderhornWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(ThunderhornWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> AGE = SynchedEntityData.defineId(ThunderhornWolfEntity.class, EntityDataSerializers.BYTE);
    /** 0 a wolf, {@link #BOLT_LANCE} running as lightning, {@link #BOLT_SKY} hanging in the sky as it. */
    private static final EntityDataAccessor<Byte> BOLT = SynchedEntityData.defineId(ThunderhornWolfEntity.class, EntityDataSerializers.BYTE);
    public static final byte BOLT_LANCE = 1;
    public static final byte BOLT_SKY = 2;

    public static final byte EV_BITE = 100;
    public static final byte EV_SPIT = 101;
    public static final byte EV_CALL = 102;
    public static final byte EV_WINDUP = 103;
    public static final byte EV_DASH = 104;
    public static final byte EV_DODGE_LEFT = 105;
    public static final byte EV_DODGE_RIGHT = 106;
    public static final byte EV_OVERCHARGE = 107;
    /** Lightning becomes a wolf again: the lunge it lands in, and a burst of sparks. */
    public static final byte EV_REFORM = 108;

    // Client: the model's animations, copied into the render state each frame.
    public final AnimationState idle = new AnimationState();
    public final AnimationState run = new AnimationState();
    public final AnimationState bite = new AnimationState();
    public final AnimationState spitBolt = new AnimationState();
    public final AnimationState callStrike = new AnimationState();
    public final AnimationState dashWindup = new AnimationState();
    public final AnimationState dash = new AnimationState();
    public final AnimationState dodgeLeft = new AnimationState();
    public final AnimationState dodgeRight = new AnimationState();
    public final AnimationState overcharge = new AnimationState();
    public final AnimationState hurt = new AnimationState();
    public final AnimationState death = new AnimationState();
    private final AnimationState[] oneShots = {bite, spitBolt, callStrike, dash, dodgeLeft, dodgeRight, overcharge, hurt};
    private final int[] oneShotEnds = new int[oneShots.length];

    private enum Action { NONE, BITE, SPIT, CALL, DASH, ZIGZAG, OVERCHARGE, STREAK, LANCE, SKYFALL }

    /** A strike called on the ground: where, and the tick of the action it lands on. */
    private record Mark(Vec3 at, int lands, boolean rod) {
    }

    // Server: what the wolf is doing.
    private Action action = Action.NONE;
    private int actionTick;
    private LivingEntity actionTarget;
    private Vec3 dashDir = Vec3.ZERO;
    private Vec3 dashFrom = Vec3.ZERO;
    private int zigzagLegs;
    private int zigzagSwing = 1;
    private final List<Mark> marks = new ArrayList<>();
    private final List<LivingEntity> struck = new ArrayList<>();
    private final List<ThunderArcEntity> trails = new ArrayList<>();
    private int relightClock;
    private int nextMove;
    private int nextBite;
    private int nextSpit;
    private int nextCall;
    private int nextDash;
    private int nextOvercharge;
    private int nextStreak;
    private int streakSide = 1;
    private Vec3 streakGoal = Vec3.ZERO;
    private int dodgesUsed;
    private int nextLance;
    private int nextSkyfall;
    // The Bolt Lance: the pass under way, where along it the bolt is, and where the wolf stood.
    private int lancePass;
    private int lanceHang;
    private Vec3 lanceAt = Vec3.ZERO;
    private Vec3 lanceDir = Vec3.ZERO;
    private Vec3 lanceStart = Vec3.ZERO;
    private Vec3 lanceFirst = Vec3.ZERO;
    private Vec3 boltOrigin = Vec3.ZERO;
    /** True while it moves as lightning (no gravity, no walls); the drawn bolt may outlast it by a few ticks. */
    private boolean boltPhysics;
    private int unhideAt;
    private double lanceLeft;
    private double lanceReach;
    // Skyfall: the mark on the ground and how high the sky over it lets the wolf go.
    private Vec3 skyMark = Vec3.ZERO;
    private double skyTop;
    private int dodgeRowEnds;
    private int dodgeCooldownUntil;

    public ThunderhornWolfEntity(EntityType<? extends ThunderhornWolfEntity> type, Level level) {
        super(type, level);
        this.xpReward = 5;
        applyBody(BeastRank.FERAL, BeastAge.PRIME);
        setHealth(getMaxHealth());
        entityData.set(CHARGES, ThunderhornRules.hornLevels(BeastRank.FERAL));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ThunderhornRules.maxHealth(BeastRank.FERAL))
                .add(Attributes.MOVEMENT_SPEED, ThunderhornRules.speed(BeastRank.FERAL))
                .add(Attributes.ATTACK_DAMAGE, ThunderhornRules.hit(BeastRank.FERAL, ThunderhornRules.BITE_SHARE))
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0)
                .add(Attributes.STEP_HEIGHT, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 1);
        builder.define(CHARGES, 0);
        builder.define(RUNNING, false);
        builder.define(AGE, (byte) BeastAge.PRIME.ordinal());
        builder.define(BOLT, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new HuntGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // In the arena it hunts the other side first, whatever kind of body that is.
        targetSelector.addGoal(0, BeastArena.foeGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ThunderhornWolfEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // As vanilla's zombies do: a golem is prey, and it will come for the beast anyway.
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.IronGolem.class, true));
    }

    // ------------------------------------------------------------------ rank and gauge

    @Override
    public BeastRank beastRank() {
        return BeastRank.of(entityData.get(RANK));
    }

    @Override
    public BeastElement beastElement() {
        return ThunderhornRules.ELEMENT;
    }

    /** Sets the rank and every number it moves; {@code refill} heals to the new maximum and lights the horns. */
    public void setRank(BeastRank rank, boolean refill) {
        entityData.set(RANK, rank.number());
        applyBody(rank, beastAge());
        if (refill) {
            setHealth(getMaxHealth());
            entityData.set(CHARGES, ThunderhornRules.hornLevels(rank));
        } else {
            setHealth(Math.min(getHealth(), getMaxHealth()));
            entityData.set(CHARGES, Math.min(charges(), ThunderhornRules.hornLevels(rank)));
        }
    }

    /** A beast's age, which sets how it fights and never how strong it is (BeastAge). */
    public BeastAge beastAge() {
        return BeastAge.byId(entityData.get(AGE));
    }

    /**
     * Sets the age and everything it moves; health keeps its share of the new maximum, so an aged
     * wolf is as hurt as it was. {@code refill} heals it whole instead.
     */
    public void setAge(BeastAge age, boolean refill) {
        float share = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1.0F;
        entityData.set(AGE, (byte) age.ordinal());
        applyBody(beastRank(), age);
        setHealth(refill ? getMaxHealth() : Math.max(1.0F, share * getMaxHealth()));
    }

    private void applyBody(BeastRank rank, BeastAge age) {
        base(Attributes.MAX_HEALTH, ThunderhornRules.maxHealth(rank, age));
        base(Attributes.MOVEMENT_SPEED, ThunderhornRules.speed(rank, age));
        base(Attributes.ATTACK_DAMAGE, ThunderhornRules.physicalHit(rank, age, ThunderhornRules.BITE_SHARE));
        base(Attributes.SCALE, ThunderhornRules.scale(rank, age));
        base(Attributes.STEP_HEIGHT, ThunderhornRules.stepHeight(rank));
        base(Attributes.KNOCKBACK_RESISTANCE, ThunderhornRules.knockbackResistance(rank));
        refreshDimensions();
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** Lit levels of the horns. */
    public int charges() {
        return entityData.get(CHARGES);
    }

    public void setCharges(int charges) {
        entityData.set(CHARGES, Mth.clamp(charges, 0, ThunderhornRules.hornLevels(beastRank())));
        relightClock = 0;
    }

    private boolean spend() {
        int lit = charges();
        if (lit <= 0) {
            return false;
        }
        entityData.set(CHARGES, lit - 1);
        relightClock = 0;
        return true;
    }

    /** A Grizzled wolf keeps its distance while it has horns to cast with; dark, it hunts like a wolf. */
    public boolean keepsDistance() {
        return beastAge() == BeastAge.GRIZZLED && charges() > 0;
    }

    public boolean isRunning() {
        return entityData.get(RUNNING);
    }

    /** 0 while it is a wolf; {@link #BOLT_LANCE} or {@link #BOLT_SKY} while it is its own lightning. */
    public byte boltForm() {
        return entityData.get(BOLT);
    }

    /** Lightning has no body to point at. */
    @Override
    public boolean isPickable() {
        return boltForm() == 0 && super.isPickable();
    }

    /** Becomes lightning: no gravity, no walls, no body; {@link #leaveBolt} undoes it. */
    private void becomeBolt(byte form) {
        if (!boltPhysics) {
            boltOrigin = position();
        }
        boltPhysics = true;
        entityData.set(BOLT, form);
        setNoGravity(true);
        noPhysics = true;
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    /**
     * A body again: gravity and walls at once, but still drawn as lightning for {@link #UNHIDE_TICKS}
     * more ticks, because the teleport that put it on the ground reaches a client a little after the
     * synced flag would, and between the two it would be seen as a wolf falling out of the sky.
     */
    private void leaveBolt() {
        if (!boltPhysics) {
            return;
        }
        boltPhysics = false;
        unhideAt = tickCount + UNHIDE_TICKS;
        setNoGravity(false);
        noPhysics = false;
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }

    private static final int UNHIDE_TICKS = 8;

    /** Puts the bolt's middle at {@code mid}: the wolf's feet are below it. */
    private void boltTo(Vec3 mid) {
        setPos(mid.x, mid.y - getBbHeight() * 0.45, mid.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /**
     * Lightning becomes a wolf again where it is: on firm footing there, on the ground below, or back
     * where it stood when it went up, so a bolt stopped by a wall never leaves a wolf inside it.
     */
    private void reform(ServerLevel level, Vec3 near) {
        Vec3 spot = standingSpot(level, near);
        if (spot == null) {
            spot = standingSpot(level, ground(level, near));
        }
        if (spot == null) {
            spot = boltOrigin;
        }
        leaveBolt();
        teleportTo(spot.x, spot.y, spot.z);
        Vec3 mid = middle();
        level.broadcastEntityEvent(this, EV_REFORM);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mid.x, mid.y, mid.z, 24, getBbWidth() * 0.4, getBbHeight() * 0.4, getBbWidth() * 0.4, 0.35);
        playSound(SoundEvents.TRIDENT_THUNDER.value(), 0.9F, 1.7F);
    }

    @Override
    public boolean fireImmune() {
        return beastRank().isApex() || super.fireImmune();
    }

    @Override
    protected Component getTypeName() {
        return FloorBeasts.name(beastRank(), beastAge(), super.getTypeName());
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", beastRank().number());
        tag.putInt("Horns", charges());
        tag.putString("Age", beastAge().key());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // A summon with {Rank:n} and no Health is a new wolf of that rank: whole, horns lit.
        boolean fresh = !tag.contains("Health");
        super.readAdditionalSaveData(tag);
        BeastRank rank = tag.contains("Rank") ? BeastRank.of(tag.getInt("Rank")) : beastRank();
        BeastAge age = tag.contains("Age") ? BeastAge.of(tag.getString("Age")) : beastAge();
        entityData.set(AGE, (byte) age.ordinal());
        setRank(rank, fresh);
        if (tag.contains("Horns")) {
            setCharges(tag.getInt("Horns"));
        }
    }

    // ------------------------------------------------------------------ the server's turn

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        relight();
        trails.removeIf(Entity::isRemoved);
        if (!boltPhysics && boltForm() != 0 && tickCount >= unhideAt) {
            entityData.set(BOLT, (byte) 0);
        }
        if (ThunderhornRules.arcs(beastRank()) && tickCount % ThunderhornRules.ARC_INTERVAL == 0 && getTarget() != null) {
            arcToPack(level);
        }
        if (action != Action.NONE) {
            tickAction(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || tickCount < nextMove) {
            return;
        }
        choose(level, target);
    }

    private void relight() {
        BeastRank rank = beastRank();
        if (charges() >= ThunderhornRules.hornLevels(rank)) {
            relightClock = 0;
            return;
        }
        if (++relightClock >= ThunderhornRules.relightTicks(rank, beastAge())) {
            relightClock = 0;
            entityData.set(CHARGES, charges() + 1);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.6F);
        }
    }

    /** The gap between this wolf's box and the target's, along the ground. */
    private double gap(LivingEntity target) {
        return Math.max(0.0, distanceTo(target) - (getBbWidth() + target.getBbWidth()) * 0.5);
    }

    private double biteReach() {
        return 1.0 + 0.3 * ThunderhornRules.scale(beastRank());
    }

    private void choose(ServerLevel level, LivingEntity target) {
        BeastRank rank = beastRank();
        double gap = gap(target);
        boolean sees = getSensing().hasLineOfSight(target);
        if (gap <= biteReach() && tickCount >= nextBite) {
            begin(Action.BITE, target);
            return;
        }
        if (charges() <= 0 || !sees) {
            return;
        }
        boolean overcharge = rank.isApex() && tickCount >= nextOvercharge
                && liveTrails() >= ThunderhornRules.OVERCHARGE_MIN_TRAILS && gap <= 16;
        boolean call = tickCount >= nextCall && gap <= 24;
        boolean spit = tickCount >= nextSpit && gap >= 2.5 && gap <= 20;
        boolean zigzag = ThunderhornRules.zigzags(rank) && tickCount >= nextDash && gap >= 3 && gap <= 16;
        boolean dash = ThunderhornRules.dashes(rank) && tickCount >= nextDash && gap >= 3 && gap <= ThunderhornRules.dash(rank) + 4;
        boolean streak = ThunderhornRules.streaks(rank) && tickCount >= nextStreak && gap >= 4;
        boolean lance = ThunderhornRules.lances(rank) && tickCount >= nextLance && gap >= 3
                && gap <= ThunderhornRules.lanceRange(rank) - ThunderhornRules.LANCE_PIERCE;
        boolean skyfall = ThunderhornRules.skyfalls(rank) && tickCount >= nextSkyfall && gap >= 4 && gap <= 24;
        // Habits (the spec's "Ages"): the same moves, chosen in another order.
        switch (beastAge()) {
            case GRIZZLED -> {
                // It casts first, and streaks only to get back to the range it holds.
                boolean outOfRange = gap < ThunderhornRules.HOLD_NEAR || gap > ThunderhornRules.HOLD_FAR;
                if (overcharge) begin(Action.OVERCHARGE, target);
                else if (skyfall) begin(Action.SKYFALL, target);
                else if (call) begin(Action.CALL, target);
                else if (spit) begin(Action.SPIT, target);
                else if (streak && outOfRange) begin(Action.STREAK, target);
                else if (lance && gap > ThunderhornRules.HOLD_NEAR) begin(Action.LANCE, target);
                else if (zigzag) begin(Action.ZIGZAG, target);
                else if (dash) begin(Action.DASH, target);
            }
            case YEARLING -> {
                // It runs you down, and casts only when it cannot close.
                boolean far = gap >= ThunderhornRules.YEARLING_CASTS_FROM;
                if (overcharge) begin(Action.OVERCHARGE, target);
                else if (lance) begin(Action.LANCE, target);
                else if (streak) begin(Action.STREAK, target);
                else if (zigzag) begin(Action.ZIGZAG, target);
                else if (dash) begin(Action.DASH, target);
                else if (far && skyfall) begin(Action.SKYFALL, target);
                else if (far && spit) begin(Action.SPIT, target);
                else if (far && call) begin(Action.CALL, target);
            }
            default -> {
                if (overcharge) begin(Action.OVERCHARGE, target);
                else if (skyfall) begin(Action.SKYFALL, target);
                else if (lance) begin(Action.LANCE, target);
                else if (streak) begin(Action.STREAK, target);
                else if (zigzag) begin(Action.ZIGZAG, target);
                else if (dash) begin(Action.DASH, target);
                else if (call) begin(Action.CALL, target);
                else if (spit) begin(Action.SPIT, target);
            }
        }
    }

    private void begin(Action next, LivingEntity target) {
        action = next;
        actionTick = 0;
        actionTarget = target;
        marks.clear();
        struck.clear();
        getNavigation().stop();
        tickAction((ServerLevel) level());
    }

    private void end(int pause) {
        if (boltPhysics && level() instanceof ServerLevel level) {
            reform(level, middle());
        }
        action = Action.NONE;
        actionTarget = null;
        marks.clear();
        struck.clear();
        nextMove = tickCount + pause;
    }

    private void tickAction(ServerLevel level) {
        LivingEntity target = actionTarget;
        boolean lost = target == null || !target.isAlive() || target.isRemoved() || target.level() != level();
        // Once it is lightning it finishes what it began: a lance runs out its pass, a skyfall comes down.
        if (lost && action != Action.CALL && action != Action.OVERCHARGE && !boltPhysics) {
            end(10);
            return;
        }
        if (!lost && action != Action.DASH && action != Action.ZIGZAG && action != Action.STREAK && !boltPhysics) {
            getLookControl().setLookAt(target, 60.0F, 60.0F);
            faceTowards(target.position());
        }
        int t = actionTick++;
        switch (action) {
            case BITE -> tickBite(level, target, t);
            case SPIT -> tickSpit(level, target, t);
            case CALL -> tickCall(level, lost ? null : target, t);
            case DASH -> tickDash(level, target, t);
            case ZIGZAG -> tickZigzag(level, target, t);
            case OVERCHARGE -> tickOvercharge(level, t);
            case STREAK -> tickStreak(level, target, t);
            case LANCE -> tickLance(level, lost ? null : target, t);
            case SKYFALL -> tickSkyfall(level, lost ? null : target, t);
            default -> end(0);
        }
    }

    private void tickBite(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_BITE);
            playSound(SoundEvents.WOLF_GROWL, getSoundVolume(), getVoicePitch());
        }
        if (t == ThunderhornRules.BITE_HIT && gap(target) <= biteReach() + 0.6) {
            doHurtTarget(level, target);
        }
        if (t >= ThunderhornRules.BITE_TICKS) {
            nextBite = tickCount + BeastAge.ticks(20, beastAge().physicalClock());
            end(4);
        }
    }

    private void tickSpit(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_SPIT);
        }
        if (t == ThunderhornRules.SPIT_RELEASE) {
            if (!spend()) {
                end(10);
                return;
            }
            Vec3 mouth = mouth();
            Vec3 aim = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(mouth);
            int bolts = ThunderhornRules.bolts(beastRank());
            float damage = (float) ThunderhornRules.spellHit(beastRank(), beastAge(), ThunderhornRules.BOLT_SHARE);
            for (int i = 0; i < bolts; i++) {
                float turn = bolts == 1 ? 0.0F : (i == 0 ? -0.5F : 0.5F) * ThunderhornRules.FORK_SPREAD;
                ThunderBoltEntity.spit(level, this, mouth, aim.yRot(turn * Mth.DEG_TO_RAD), damage);
            }
            level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.6F, 1.6F);
        }
        if (t >= ThunderhornRules.SPIT_TICKS) {
            nextSpit = tickCount + BeastAge.ticks(50, beastAge().spellClock());
            end(10);
        }
    }

    /** When the strike lands, in ticks into the call: the howl peaks at 24, but never sooner than the warning. */
    private int strikeLands() {
        return Math.max(24, beastRank().warningTicks());
    }

    private void tickCall(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        int lands = strikeLands();
        int warnFrom = lands - rank.warningTicks();
        int strikes = ThunderhornRules.strikes(rank);
        if (t == 0) {
            if (!spend()) {
                end(10);
                return;
            }
            level.broadcastEntityEvent(this, EV_CALL);
            playSound(SoundEvents.WOLF_HOWL, getSoundVolume(), getVoicePitch() * 0.9F);
        }
        if (t == warnFrom) {
            if (target == null) {
                end(10);
                return;
            }
            placeMarks(level, target, lands, strikes);
        }
        if (t > warnFrom && t % 2 == 0) {
            for (Mark mark : marks) {
                if (t <= mark.lands()) {
                    crackle(level, mark.at());
                }
            }
        }
        for (Mark mark : marks) {
            if (t == mark.lands()) {
                strike(level, mark);
            }
        }
        int done = Math.max(ThunderhornRules.CALL_TICKS, lands + (strikes - 1) * ThunderhornRules.STRIKE_STAGGER + 1);
        if (t >= done) {
            nextCall = tickCount + BeastAge.ticks(120, beastAge().spellClock());
            end(10);
        }
    }

    /** Where the strikes fall: under the target, and from the Dire three in a line through it, away from the wolf. */
    private void placeMarks(ServerLevel level, LivingEntity target, int lands, int strikes) {
        Vec3 base = target.position();
        Vec3 dir = new Vec3(base.x - getX(), 0, base.z - getZ());
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        for (int i = 0; i < strikes; i++) {
            double along = strikes == 1 ? 0.0 : (i - 1) * ThunderhornRules.STRIKE_STEP;
            Vec3 at = ground(level, base.add(dir.scale(along)));
            BlockPos rod = rodNear(level, at);
            Vec3 lands1 = rod == null ? at : Vec3.atBottomCenterOf(rod).add(0, 1, 0);
            marks.add(new Mark(lands1, lands + i * ThunderhornRules.STRIKE_STAGGER, rod != null));
        }
        level.playSound(null, base.x, base.y, base.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.5F, 1.9F);
    }

    /** The ground under a point: the first top face within a few blocks below (or the point itself). */
    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos start = BlockPos.containing(at.x, at.y + 2, at.z);
        for (int dy = 0; dy < 10; dy++) {
            BlockPos below = start.below(dy + 1);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                    && level.getBlockState(below.above()).getCollisionShape(level, below.above()).isEmpty()) {
                return new Vec3(at.x, below.getY() + 1.0, at.z);
            }
        }
        return at;
    }

    /** A lightning rod within reach draws the strike to it. */
    private static BlockPos rodNear(ServerLevel level, Vec3 at) {
        int reach = (int) ThunderhornRules.ROD_REACH;
        BlockPos centre = BlockPos.containing(at);
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -4, -reach), centre.offset(reach, 8, reach))) {
            if (level.getBlockState(pos).is(Blocks.LIGHTNING_ROD)) {
                double d = pos.distToCenterSqr(at);
                if (d < bestD && d <= ThunderhornRules.ROD_REACH * ThunderhornRules.ROD_REACH) {
                    bestD = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    private void crackle(ServerLevel level, Vec3 at) {
        double r = ThunderhornRules.STRIKE_RADIUS;
        for (int i = 0; i < 6; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double d = r * Math.sqrt(random.nextDouble());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(angle) * d, at.y + 0.1, at.z + Math.sin(angle) * d,
                    1, 0.0, 0.05, 0.0, 0.05);
        }
        for (int i = 0; i < 8; i++) {
            double angle = i / 8.0 * Math.PI * 2;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(angle) * r, at.y + 0.05, at.z + Math.sin(angle) * r,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * A strike landing now on the ground under {@code near}, drawn to a lightning rod if one is in
     * reach, with no warning and no horn spent: for game tests and captures. The called strike is
     * {@link #tickCall}.
     */
    public void strikeAt(ServerLevel level, Vec3 near) {
        Vec3 at = ground(level, near);
        BlockPos rod = rodNear(level, at);
        strike(level, new Mark(rod == null ? at : Vec3.atBottomCenterOf(rod).add(0, 1, 0), 0, rod != null));
    }

    private void strike(ServerLevel level, Mark mark) {
        BeastRank rank = beastRank();
        Vec3 at = mark.at();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(at.x, at.y, at.z);
            level.addFreshEntity(bolt);
        }
        if (mark.rod()) {
            BlockPos rod = BlockPos.containing(at.x, at.y - 1, at.z);
            if (ThunderhornRules.meltsRods(rank) && level.getBlockState(rod).is(Blocks.LIGHTNING_ROD)
                    && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                level.removeBlock(rod, false);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y - 0.5, at.z, 8, 0.2, 0.3, 0.2, 0.0);
                level.playSound(null, rod, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return;
        }
        double r = ThunderhornRules.STRIKE_RADIUS;
        AABB box = new AABB(at.x - r, at.y - 0.5, at.z - r, at.x + r, at.y + 3.0, at.z + r);
        LivingEntity first = null;
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(this, e))) {
            double dx = body.getX() - at.x;
            double dz = body.getZ() - at.z;
            if (dx * dx + dz * dz > (r + body.getBbWidth() * 0.5) * (r + body.getBbWidth() * 0.5)) {
                continue;
            }
            zap(level, this, null, body, ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.STRIKE_SHARE), true);
            if (first == null) {
                first = body;
            }
        }
        if (first != null) {
            chainFrom(level, first);
        }
        int charged = ThunderhornRules.chargedGroundTicks(rank);
        if (charged > 0) {
            ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.GROUND, at, at, charged, (float) r,
                    (float) ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.GROUND_SHARE));
        }
    }

    private void tickDash(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WINDUP);
            playSound(SoundEvents.WOLF_GROWL, getSoundVolume(), getVoicePitch() * 0.8F);
        }
        if (t < ThunderhornRules.DASH_WINDUP) {
            getLookControl().setLookAt(target, 60.0F, 60.0F);
            faceTowards(target.position());
            if (t % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.6, getZ(), 3,
                        getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.05);
            }
            return;
        }
        if (t == ThunderhornRules.DASH_WINDUP) {
            if (!spend()) {
                end(10);
                return;
            }
            dashDir = horizontal(lead(target).subtract(position()));
            dashFrom = middle();
            faceTowards(position().add(dashDir));
            level.broadcastEntityEvent(this, EV_DASH);
            playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.0F, 1.4F);
        }
        int into = t - ThunderhornRules.DASH_WINDUP;
        if (into < ThunderhornRules.DASH_TICKS) {
            double step = ThunderhornRules.dash(rank) / ThunderhornRules.DASH_TICKS;
            move(MoverType.SELF, dashDir.scale(step));
            setDeltaMovement(dashDir.scale(step * 0.5));
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(0.4),
                    e -> FloorBeasts.mayHurt(this, e) && !struck.contains(e))) {
                struck.add(body);
                zap(level, this, null, body, ThunderhornRules.physicalHit(rank, beastAge(), ThunderhornRules.DASH_SHARE), true);
            }
            return;
        }
        leaveTrail(level, dashFrom, middle());
        nextDash = tickCount + BeastAge.ticks(70, beastAge().physicalClock());
        end(8);
    }

    private void tickZigzag(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            if (!spend()) {
                end(10);
                return;
            }
            zigzagLegs = ThunderhornRules.zigzagLegs(random.nextDouble());
            zigzagSwing = random.nextBoolean() ? 1 : -1;
            playSound(SoundEvents.TRIDENT_THUNDER.value(), 1.0F, 1.5F);
        }
        int every = Math.max(1, ThunderhornRules.ZIGZAG_TICKS / zigzagLegs);
        int leg = t / every;
        if (t % every == 0 && leg < zigzagLegs) {
            if (!stepAsLightning(level, target)) {
                finishZigzag();
                return;
            }
            zigzagSwing = -zigzagSwing;
        }
        if (t >= every * zigzagLegs) {
            finishZigzag();
        }
    }

    private void finishZigzag() {
        nextDash = tickCount + BeastAge.ticks(70, beastAge().physicalClock());
        end(6);
    }

    /** One leg of the Apex's lightning step: checked for footing, gone and there, a trail left burning in the air. */
    private boolean stepAsLightning(ServerLevel level, LivingEntity target) {
        Vec3 toward = horizontal(lead(target).subtract(position()));
        double room = gap(target) - 1.5;
        double length = Math.min(ThunderhornRules.ZIGZAG_LEG, room);
        if (length < 1.0) {
            return false;
        }
        for (int attempt = 0; attempt < 2; attempt++) {
            int swing = attempt == 0 ? zigzagSwing : -zigzagSwing;
            Vec3 dir = toward.yRot(swing * ThunderhornRules.ZIGZAG_SWING * Mth.DEG_TO_RAD);
            Vec3 spot = standingSpot(level, position().add(dir.scale(length)));
            if (spot != null) {
                Vec3 from = middle();
                teleportTo(spot.x, spot.y, spot.z);
                faceTowards(target.position());
                Vec3 to = middle();
                ThunderArcEntity trail = leaveTrail(level, from, to);
                for (LivingEntity body : trail == null ? touchingLine(level, from, to) : trail.touching(ThunderhornRules.ARC_WIDTH)) {
                    if (!struck.contains(body)) {
                        struck.add(body);
                        zap(level, this, trail, body, ThunderhornRules.physicalHit(beastRank(), beastAge(), ThunderhornRules.DASH_SHARE), true);
                    }
                }
                level.broadcastEntityEvent(this, EV_DASH);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 10, 0.3, 0.4, 0.3, 0.3);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 10, 0.3, 0.4, 0.3, 0.3);
                return true;
            }
        }
        return false;
    }

    private List<LivingEntity> touchingLine(ServerLevel level, Vec3 a, Vec3 b) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, new AABB(a, b).inflate(1.5), e -> FloorBeasts.mayHurt(this, e))) {
            AABB hit = body.getBoundingBox().inflate(ThunderhornRules.ARC_WIDTH);
            if (hit.contains(a) || hit.clip(a, b).isPresent()) {
                out.add(body);
            }
        }
        return out;
    }

    /**
     * Firm footing near a point: a free box over a solid top face, looking a block up and two down.
     * Teleport steps and dodges are checked this way, so a wolf never steps into a wall or off an
     * island by accident; its ordinary dash is not, so it can still be baited over an edge.
     */
    private Vec3 standingSpot(ServerLevel level, Vec3 near) {
        for (int dy : new int[]{0, 1, -1, -2}) {
            Vec3 at = new Vec3(near.x, Math.floor(near.y) + dy, near.z);
            AABB box = getDimensions(getPose()).makeBoundingBox(at);
            BlockPos below = BlockPos.containing(at.x, at.y - 0.5, at.z);
            if (level.noCollision(this, box) && !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                    && level.getWorldBorder().isWithinBounds(at.x, at.z)) {
                return at;
            }
        }
        return null;
    }

    /**
     * From the Elder: across the ground at lightning speed to a flank of the quarry - the relay
     * that cuts off where you will run - one leg a tick, each checked for footing and each leaving a
     * streak. Needs a lit horn and spends none.
     */
    private void tickStreak(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            if (charges() <= 0) {
                end(0);
                return;
            }
            streakSide = -streakSide;
            streakGoal = flank(target, streakSide);
            level.broadcastEntityEvent(this, EV_DASH);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.5F, 1.9F);
        }
        if (!streakLeg(level, streakGoal) || t >= 4) {
            nextStreak = tickCount + ThunderhornRules.streakCooldown(beastRank(), beastAge());
            faceTowards(target.position());
            end(2);
        }
    }

    /** Where a streak ends: to one side of where the quarry will be, never further than the rank runs. */
    private Vec3 flank(LivingEntity target, int side) {
        Vec3 toward = horizontal(target.position().subtract(position()));
        Vec3 across = new Vec3(toward.z, 0, -toward.x).scale(side);
        // A Grizzled wolf streaks out to the range it likes to hold; the others to the quarry's flank.
        double radius = (beastAge() == BeastAge.GRIZZLED
                ? ThunderhornRules.HOLD_NEAR + random.nextDouble() * (ThunderhornRules.HOLD_FAR - ThunderhornRules.HOLD_NEAR)
                : ThunderhornRules.STREAK_FLANK_MIN + random.nextDouble() * ThunderhornRules.STREAK_FLANK_SPREAD)
                + getBbWidth() * 0.5 + target.getBbWidth() * 0.5;
        Vec3 goal = lead(target).add(across.scale(radius));
        Vec3 path = goal.subtract(position());
        double reach = ThunderhornRules.streak(beastRank());
        return path.horizontalDistance() > reach ? position().add(horizontal(path).scale(reach)) : goal;
    }

    /** One leg toward {@code goal}; false once it has arrived or cannot find footing. */
    private boolean streakLeg(ServerLevel level, Vec3 goal) {
        Vec3 path = new Vec3(goal.x - getX(), 0, goal.z - getZ());
        double left = path.length();
        if (left < 0.5) {
            return false;
        }
        double length = Math.min(ThunderhornRules.STREAK_LEG, left);
        Vec3 dir = path.scale(1.0 / left);
        Vec3 spot = standingSpot(level, position().add(dir.scale(length)));
        if (spot == null) {
            spot = standingSpot(level, position().add(dir.scale(length * 0.5)));
        }
        if (spot == null) {
            return false;
        }
        Vec3 from = middle();
        teleportTo(spot.x, spot.y, spot.z);
        faceTowards(position().add(dir));
        ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.STREAK, from, middle(),
                ThunderhornRules.STREAK_TRAIL_TICKS, 0.0F, 0.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 6, 0.3, 0.3, 0.3, 0.25);
        return left > length + 0.5;
    }

    /**
     * A whole streak at once toward {@code goal}, for game tests and captures: false (and nothing
     * moves) below the Elder or with the horns dark.
     */
    public boolean streakToward(ServerLevel level, Vec3 goal) {
        if (!ThunderhornRules.streaks(beastRank()) || charges() <= 0) {
            return false;
        }
        Vec3 start = position();
        double reach = ThunderhornRules.streak(beastRank());
        Vec3 path = goal.subtract(start);
        Vec3 capped = path.horizontalDistance() > reach ? start.add(horizontal(path).scale(reach)) : goal;
        for (int leg = 0; leg < 5 && streakLeg(level, capped); leg++) {
            // one leg a tick in play; all of them now
        }
        return position().distanceToSqr(start) > 0.25;
    }

    // ------------------------------------------------------------------ the Bolt Lance

    /**
     * From the Dire: the wolf crouches while its horns blaze, then is its own lightning - straight
     * through its quarry and out the far side, everything on the line struck once a pass. The
     * Ancient's comes straight back through; the Apex's runs three passes that cross in the quarry.
     * A wall stops a pass where it stands; the wolf comes back to itself at the end of the last one.
     */
    private void tickLance(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        int windup = ThunderhornRules.LANCE_WINDUP;
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WINDUP);
            playSound(SoundEvents.WOLF_GROWL, getSoundVolume(), getVoicePitch() * 0.7F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.8F, 1.8F);
        }
        if (t < windup) {
            if (target == null) {
                end(10);
                return;
            }
            getLookControl().setLookAt(target, 60.0F, 60.0F);
            faceTowards(target.position());
            // The horns gather it: more sparks every tick, drawn in toward the head.
            Vec3 head = mouth().add(0, getBbHeight() * 0.3, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, head.x, head.y, head.z, 2 + t / 2,
                    getBbWidth() * 0.6, getBbHeight() * 0.4, getBbWidth() * 0.6, 0.02);
            return;
        }
        if (t == windup) {
            if (target == null || !spend()) {
                end(10);
                return;
            }
            Vec3 from = middle();
            Vec3 to = mid(target);
            Vec3 dir = to.subtract(from);
            dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : dir.normalize();
            lanceReach = ThunderhornRules.lanceReach(getBbWidth(), target.getBbWidth());
            lanceFirst = horizontal(dir);
            lancePass = 0;
            lanceHang = 0;
            becomeBolt(BOLT_LANCE);
            startPass(from, dir, Math.min(from.distanceTo(to) + lanceReach, ThunderhornRules.lanceRange(rank)));
            level.playSound(null, from.x, from.y, from.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.6F, 1.6F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 30, 0.4, 0.4, 0.4, 0.4);
        }
        runLance(level, target);
    }

    private void startPass(Vec3 from, Vec3 dir, double length) {
        lanceStart = from;
        lanceAt = from;
        lanceDir = dir;
        lanceLeft = length;
        struck.clear();
        boltTo(from);
    }

    private void runLance(ServerLevel level, LivingEntity target) {
        BeastRank rank = beastRank();
        if (lanceHang > 0) {
            // A ball of lightning hanging where the pass came out, then a hop to where the next goes in.
            boltTo(lanceAt);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, lanceAt.x, lanceAt.y, lanceAt.z, 6, 0.3, 0.3, 0.3, 0.2);
            if (--lanceHang == 0) {
                if (target == null) {
                    finishLance(level);
                    return;
                }
                Vec3 centre = mid(target);
                double turn = ThunderhornRules.lanceTurn(rank) * lancePass;
                Vec3 dir = lanceFirst.yRot((float) (-turn * Mth.DEG_TO_RAD));
                Vec3 entry = centre.subtract(dir.scale(lanceReach));
                Vec3 clear = clearTo(level, centre, entry);
                ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.LANCE, lanceAt, clear, 10, getBbHeight() * 0.6F, 0.0F);
                startPass(clear, centre.subtract(clear).normalize(), clear.distanceTo(centre) + lanceReach);
                level.playSound(null, clear.x, clear.y, clear.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 1.0F, 1.8F);
            }
            return;
        }
        Vec3 from = lanceAt;
        double step = Math.min(ThunderhornRules.LANCE_SPEED, lanceLeft);
        Vec3 next = from.add(lanceDir.scale(step));
        net.minecraft.world.phys.BlockHitResult wall = level.clip(new net.minecraft.world.level.ClipContext(from, next,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        boolean stopped = wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
        if (stopped) {
            next = wall.getLocation().subtract(lanceDir.scale(0.4));
        }
        BeastAge age = beastAge();
        for (LivingEntity body : lanceLine(level, from, next)) {
            if (struck.contains(body)) {
                continue;
            }
            struck.add(body);
            boolean quarry = body == target;
            double share = quarry ? ThunderhornRules.LANCE_SHARE : ThunderhornRules.LANCE_GRAZE_SHARE;
            zap(level, this, null, body, ThunderhornRules.physicalHit(rank, age, share), true);
            body.push(lanceDir.x * 0.6, 0.35, lanceDir.z * 0.6);
            body.hurtMarked = true;
            Vec3 at = mid(body);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 40, body.getBbWidth() * 0.5, body.getBbHeight() * 0.4,
                    body.getBbWidth() * 0.5, 0.6);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.6F, 1.3F);
            if (quarry && lancePass == 0) {
                chainFrom(level, body);
            }
        }
        ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.LANCE, from, next, 12, getBbHeight() * 0.6F, 0.0F);
        lanceAt = next;
        lanceLeft -= step;
        boltTo(next);
        if (stopped || lanceLeft <= 1.0E-3) {
            leaveTrail(level, lanceStart, lanceAt);
            lancePass++;
            if (lancePass < ThunderhornRules.lancePasses(rank) && target != null && target.isAlive()) {
                lanceHang = ThunderhornRules.LANCE_HANG;
            } else {
                finishLance(level);
            }
        }
    }

    private void finishLance(ServerLevel level) {
        reform(level, lanceAt.subtract(0, getBbHeight() * 0.45, 0));
        nextLance = tickCount + BeastAge.ticks(ThunderhornRules.LANCE_COOLDOWN, beastAge().physicalClock());
        end(8);
    }

    /** The bodies a bolt from {@code a} to {@code b} runs through: its own width round the line. */
    private List<LivingEntity> lanceLine(ServerLevel level, Vec3 a, Vec3 b) {
        double width = ThunderhornRules.LANCE_WIDTH + getBbWidth() * 0.3;
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, new AABB(a, b).inflate(width + 1.0), e -> FloorBeasts.mayHurt(this, e))) {
            AABB hit = body.getBoundingBox().inflate(width);
            if (hit.contains(a) || hit.contains(b) || hit.clip(a, b).isPresent()) {
                out.add(body);
            }
        }
        return out;
    }

    /** As far from {@code from} toward {@code to} as the bolt goes before a wall: where a pass may start. */
    private Vec3 clearTo(ServerLevel level, Vec3 from, Vec3 to) {
        net.minecraft.world.phys.BlockHitResult wall = level.clip(new net.minecraft.world.level.ClipContext(from, to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return to;
        }
        Vec3 back = from.subtract(to);
        return wall.getLocation().add(back.lengthSqr() < 1.0E-6 ? Vec3.ZERO : back.normalize().scale(0.4));
    }

    // ------------------------------------------------------------------ Skyfall

    /**
     * From the Ancient: up as lightning, a hang in the sky while the ground under the quarry crackles
     * (the mark follows it until {@link ThunderhornRules#SKYFALL_LOCK} ticks before it lands), then
     * down as the strike itself, and a wolf again where it landed, lying low a moment.
     */
    private void tickSkyfall(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        int windup = ThunderhornRules.SKYFALL_WINDUP;
        int lands = windup + ThunderhornRules.skyfallHang(rank);
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_CALL);
            playSound(SoundEvents.WOLF_HOWL, getSoundVolume(), getVoicePitch() * 0.8F);
        }
        if (t < windup) {
            if (target == null) {
                end(10);
                return;
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight(), getZ(), 4,
                    getBbWidth() * 0.4, 0.6, getBbWidth() * 0.4, 0.15);
            return;
        }
        if (t == windup) {
            Vec3 from = middle();
            double room = skyRoom(level, from);
            if (target == null || room < ThunderhornRules.SKYFALL_MIN_ROOM || !spend()) {
                // No sky over it (a roof, a cave): it does something else, and does not try again soon.
                nextSkyfall = tickCount + 60;
                end(4);
                return;
            }
            skyTop = from.y + room;
            skyMark = ground(level, lead(target));
            Vec3 top = new Vec3(from.x, skyTop, from.z);
            becomeBolt(BOLT_SKY);
            ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.LANCE, from, top, 16, getBbHeight() * 0.7F, 0.0F);
            boltTo(top);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, getY() + 0.1, from.z, 40, getBbWidth(), 0.1, getBbWidth(), 0.5);
            level.playSound(null, from.x, from.y, from.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 2.0F, 1.4F);
            return;
        }
        if (t < lands) {
            if (target != null && t < lands - ThunderhornRules.SKYFALL_LOCK) {
                skyMark = ground(level, lead(target));
            }
            if (t == lands - ThunderhornRules.SKYFALL_LOCK) {
                level.playSound(null, skyMark.x, skyMark.y, skyMark.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 1.9F);
            }
            boltTo(new Vec3(skyMark.x, Math.max(skyTop, skyMark.y + ThunderhornRules.SKYFALL_MIN_ROOM), skyMark.z));
            if (t % 2 == 0) {
                skyWarning(level, t >= lands - ThunderhornRules.SKYFALL_LOCK);
            }
            return;
        }
        if (t == lands) {
            skyStrike(level);
            return;
        }
        if (t >= lands + ThunderhornRules.SKYFALL_RECOVER) {
            nextSkyfall = tickCount + BeastAge.ticks(ThunderhornRules.SKYFALL_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    /** How much open sky there is over a point, up to the skyfall's height. */
    private double skyRoom(ServerLevel level, Vec3 from) {
        Vec3 up = from.add(0, ThunderhornRules.SKYFALL_HEIGHT, 0);
        net.minecraft.world.phys.BlockHitResult roof = level.clip(new net.minecraft.world.level.ClipContext(from, up,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        double room = roof.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? ThunderhornRules.SKYFALL_HEIGHT
                : roof.getLocation().y - from.y - 1.0;
        return Math.min(room, level.getMaxY() - from.y - 2.0);
    }

    /** The ring the strike will fill, crackling; brighter and tighter once it has stopped following. */
    private void skyWarning(ServerLevel level, boolean locked) {
        double r = ThunderhornRules.skyfallRadius(beastRank(), beastAge());
        Vec3 at = skyMark;
        int ring = locked ? 20 : 12;
        for (int i = 0; i < ring; i++) {
            double angle = i / (double) ring * Math.PI * 2 + level.getGameTime() * 0.1;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(angle) * r, at.y + 0.05, at.z + Math.sin(angle) * r,
                    1, 0.0, locked ? 0.3 : 0.0, 0.0, 0.0);
        }
        for (int i = 0; i < (locked ? 8 : 3); i++) {
            double d = r * Math.sqrt(random.nextDouble());
            double angle = random.nextDouble() * Math.PI * 2;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(angle) * d, at.y + 0.1, at.z + Math.sin(angle) * d,
                    1, 0.0, 0.4, 0.0, 0.1);
        }
    }

    private void skyStrike(ServerLevel level) {
        BeastRank rank = beastRank();
        Vec3 at = skyMark;
        Vec3 top = new Vec3(at.x, Math.max(skyTop, at.y + ThunderhornRules.SKYFALL_MIN_ROOM), at.z);
        Vec3 start = clearTo(level, at.add(0, 0.2, 0), top);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(at.x, at.y, at.z);
            level.addFreshEntity(bolt);
        }
        ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.LANCE, start, at, 18, getBbHeight() * 0.9F, 0.0F);
        double r = ThunderhornRules.skyfallRadius(rank, beastAge());
        AABB box = new AABB(at.x - r, at.y - 0.5, at.z - r, at.x + r, at.y + 3.5, at.z + r);
        LivingEntity first = null;
        float damage = (float) ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.SKYFALL_SHARE);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(this, e))) {
            double dx = body.getX() - at.x;
            double dz = body.getZ() - at.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r + body.getBbWidth() * 0.5) {
                continue;
            }
            zap(level, this, null, body, damage, true);
            Vec3 out = d < 1.0E-3 ? Vec3.ZERO : new Vec3(dx / d, 0, dz / d);
            body.push(out.x * 0.9, 0.6, out.z * 0.9);
            body.hurtMarked = true;
            if (first == null) {
                first = body;
            }
        }
        if (first != null) {
            chainFrom(level, first);
        }
        int charged = ThunderhornRules.chargedGroundTicks(rank);
        if (charged > 0) {
            ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.GROUND, at, at, charged, (float) r,
                    (float) ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.GROUND_SHARE));
        }
        // A ring of sparks running out over the ground, and the crack of it.
        for (int i = 0; i < 32; i++) {
            double angle = i / 32.0 * Math.PI * 2;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.2, at.z, 0, Math.cos(angle), 0.05, Math.sin(angle), 0.9);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 4.0F, 0.9F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 2.0F, 1.0F);
        reform(level, at);
    }

    // ------------------------------------------------------------------ commands

    /** Hunts only this body from now on: for tests and captures, where a stray quarry spoils the run. */
    public void fixQuarry(LivingEntity quarry) {
        targetSelector.removeAllGoals(goal -> true);
        setTarget(quarry);
    }

    /** Begins a move now, whatever the wolf was doing: for commands, tests and captures. */
    public void force(String move, LivingEntity target) {
        Action next = switch (move) {
            case "bite" -> Action.BITE;
            case "spit" -> Action.SPIT;
            case "call" -> Action.CALL;
            case "dash" -> Action.DASH;
            case "streak" -> Action.STREAK;
            case "zigzag" -> Action.ZIGZAG;
            case "overcharge" -> Action.OVERCHARGE;
            case "lance" -> Action.LANCE;
            case "skyfall" -> Action.SKYFALL;
            default -> Action.NONE;
        };
        if (next == Action.NONE || !(level() instanceof ServerLevel)) {
            return;
        }
        if (action != Action.NONE) {
            end(0);
        }
        if (charges() <= 0) {
            setCharges(ThunderhornRules.hornLevels(beastRank()));
        }
        setTarget(target);
        begin(next, target);
    }

    private void tickOvercharge(ServerLevel level, int t) {
        if (t == 0) {
            if (!spend()) {
                end(10);
                return;
            }
            level.broadcastEntityEvent(this, EV_OVERCHARGE);
            playSound(SoundEvents.WOLF_HOWL, getSoundVolume() * 1.5F, getVoicePitch() * 0.7F);
        }
        if (t > 0 && t < ThunderhornRules.OVERCHARGE_DETONATE && t % 3 == 0) {
            for (ThunderArcEntity trail : trails) {
                Vec3 p = trail.from().lerp(trail.to(), random.nextDouble());
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 4, 0.2, 0.2, 0.2, 0.2);
            }
        }
        if (t == ThunderhornRules.OVERCHARGE_DETONATE) {
            float damage = (float) ThunderhornRules.spellHit(beastRank(), beastAge(), ThunderhornRules.OVERCHARGE_SHARE);
            for (ThunderArcEntity trail : List.copyOf(trails)) {
                if (!trail.isRemoved()) {
                    trail.detonate(damage);
                }
            }
            trails.clear();
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 3.0F, 1.1F);
        }
        if (t >= ThunderhornRules.OVERCHARGE_TICKS) {
            nextOvercharge = tickCount + BeastAge.ticks(ThunderhornRules.OVERCHARGE_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    public int liveTrails() {
        trails.removeIf(Entity::isRemoved);
        return trails.size();
    }

    /** A trail from the Elder up; null below it. */
    private ThunderArcEntity leaveTrail(ServerLevel level, Vec3 from, Vec3 to) {
        BeastRank rank = beastRank();
        int life = ThunderhornRules.trailTicks(rank);
        if (life <= 0 || from.distanceToSqr(to) < 0.25) {
            return null;
        }
        ThunderArcEntity trail = ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.TRAIL, from, to, life, 0.0F,
                (float) ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.TRAIL_SHARE));
        trails.add(trail);
        return trail;
    }

    /** From the Elder: lightning jumps to every wolf of the pack within reach, and hurts what stands between. */
    private void arcToPack(ServerLevel level) {
        double reach = ThunderhornRules.ARC_RANGE;
        for (ThunderhornWolfEntity other : Bodies.of(level, ThunderhornWolfEntity.class, getBoundingBox().inflate(reach),
                w -> w != this && w.isAlive() && !BeastArena.foes(this, w))) {
            if (other.distanceTo(this) > reach) {
                continue;
            }
            // Two wolves that both arc draw the arc once, from the lower id.
            if (ThunderhornRules.arcs(other.beastRank()) && other.getId() < getId()) {
                continue;
            }
            ThunderArcEntity arc = ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.ARC, middle(), other.middle(), 6, 0.0F, 0.0F);
            float damage = (float) ThunderhornRules.spellHit(beastRank(), beastAge(), ThunderhornRules.ARC_SHARE);
            for (LivingEntity body : arc.touching(ThunderhornRules.ARC_WIDTH)) {
                zap(level, this, arc, body, damage, false);
            }
        }
    }

    /** From the Ancient, a hit runs on to the nearest bodies; the Apex's runs back down the chain as well. */
    public void chainFrom(ServerLevel level, LivingEntity first) {
        BeastRank rank = beastRank();
        int links = ThunderhornRules.chain(rank);
        if (links <= 0) {
            return;
        }
        List<LivingEntity> chain = new ArrayList<>();
        chain.add(first);
        float damage = (float) ThunderhornRules.spellHit(rank, beastAge(), ThunderhornRules.CHAIN_SHARE);
        LivingEntity current = first;
        for (int i = 0; i < links; i++) {
            LivingEntity next = nearestUnchained(level, current, chain);
            if (next == null) {
                break;
            }
            ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.CHAIN, mid(current), mid(next), 5, 0.0F, 0.0F);
            zap(level, this, null, next, damage, true);
            chain.add(next);
            current = next;
        }
        if (ThunderhornRules.chainReturns(rank)) {
            for (int i = chain.size() - 1; i > 0; i--) {
                LivingEntity from = chain.get(i);
                LivingEntity to = chain.get(i - 1);
                ThunderArcEntity.spawn(level, this, ThunderArcEntity.Kind.CHAIN, mid(from), mid(to), 5, 0.0F, 0.0F);
                zap(level, this, null, to, damage, true);
            }
        }
    }

    private LivingEntity nearestUnchained(ServerLevel level, LivingEntity from, List<LivingEntity> chain) {
        double reach = ThunderhornRules.CHAIN_REACH;
        LivingEntity best = null;
        double bestD = reach * reach;
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, from.getBoundingBox().inflate(reach),
                e -> FloorBeasts.mayHurt(this, e) && !chain.contains(e))) {
            double d = body.distanceToSqr(from);
            if (d <= bestD) {
                bestD = d;
                best = body;
            }
        }
        return best;
    }

    /**
     * Hurts a body with a beast's lightning, through the mod's damage funnel so the Space laws judge
     * it as PLASMA. {@code fresh} clears the target's hurt cooldown first: a strike, a bolt or a link
     * of a chain is a hit of its own, where a lingering trail is not.
     */
    public static void zap(ServerLevel level, Entity beast, Entity direct, LivingEntity target, double amount, boolean fresh) {
        if (amount <= 0 || !target.isAlive() || !FloorBeasts.mayHurt(beast, target)) {
            return;
        }
        if (fresh) {
            target.invulnerableTime = 0;
        }
        MagicDamageService.hurt(target, BeastDamageTypes.lightning(level, direct, beast), (float) amount);
    }

    // ------------------------------------------------------------------ dodge

    /**
     * From the Ancient: a spell about to land finds the wolf four blocks aside. Once every three
     * seconds for the Ancient, up to four in a row for the Apex, each spending a horn. An apex spell
     * is not dodged: the apex answers only to the apex.
     */
    @Override
    public boolean evades(DamageSource source) {
        // Lightning has no hide to hit: while it runs or hangs as a bolt only what ends anything lands.
        if (boltPhysics && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        BeastRank rank = beastRank();
        int row = ThunderhornRules.dodgesInARow(rank);
        if (row <= 0 || charges() <= 0 || !(level() instanceof ServerLevel level) || isDeadOrDying()) {
            return false;
        }
        if (!isSpell(source) || Apex.piercesProtection(source) || tickCount < dodgeCooldownUntil) {
            return false;
        }
        if (tickCount >= dodgeRowEnds) {
            dodgesUsed = 0;
        }
        Vec3 from = source.getSourcePosition() != null ? source.getSourcePosition()
                : source.getEntity() != null ? source.getEntity().position() : null;
        Vec3 away = from == null ? getLookAngle() : position().subtract(from);
        away = horizontal(away);
        Vec3 left = new Vec3(away.z, 0, -away.x);
        int first = random.nextBoolean() ? 1 : -1;
        for (int attempt = 0; attempt < 2; attempt++) {
            int side = attempt == 0 ? first : -first;
            Vec3 spot = standingSpot(level, position().add(left.scale(side * ThunderhornRules.DODGE_STEP)));
            if (spot == null) {
                continue;
            }
            spend();
            Vec3 before = middle();
            teleportTo(spot.x, spot.y, spot.z);
            leaveTrail(level, before, middle());
            Vec3 look = getLookAngle();
            boolean wentLeft = look.x * (spot.z - before.z) - look.z * (spot.x - before.x) > 0;
            level.broadcastEntityEvent(this, wentLeft ? EV_DODGE_LEFT : EV_DODGE_RIGHT);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, before.x, before.y, before.z, 12, 0.3, 0.4, 0.3, 0.3);
            playSound(SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 2.0F);
            dodgesUsed++;
            dodgeRowEnds = tickCount + BeastAge.ticks(ThunderhornRules.DODGE_COOLDOWN, beastAge().physicalClock());
            if (dodgesUsed >= row) {
                dodgesUsed = 0;
                dodgeCooldownUntil = tickCount + BeastAge.ticks(ThunderhornRules.DODGE_COOLDOWN, beastAge().physicalClock());
            }
            return true;
        }
        return false;
    }

    /**
     * A spell, as far as a dodge is concerned: a skill's hit, or magic that somebody threw. A blade
     * or an arrow is not, and neither is poison, wither or thorns, which the magic tag also names but
     * which no one aims.
     */
    private static boolean isSpell(DamageSource source) {
        if (Apex.skillOf(source) != null) {
            return true;
        }
        return source.getEntity() != null && source.is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC)
                && !source.is(net.minecraft.world.damagesource.DamageTypes.THORNS);
    }

    // ------------------------------------------------------------------ geometry

    private Vec3 lead(LivingEntity target) {
        // A pack hunter runs to where you will be: a third of a second ahead.
        Vec3 v = target.getDeltaMovement();
        return target.position().add(v.x * 8, 0, v.z * 8);
    }

    private static Vec3 horizontal(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0, v.z);
        return flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private void faceTowards(Vec3 at) {
        double dx = at.x - getX();
        double dz = at.z - getZ();
        if (dx * dx + dz * dz < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    public Vec3 middle() {
        return position().add(0, getBbHeight() * 0.45, 0);
    }

    private static Vec3 mid(LivingEntity body) {
        return body.position().add(0, body.getBbHeight() * 0.5, 0);
    }

    private Vec3 mouth() {
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        return position().add(forward.scale(getBbWidth() * 0.9)).add(0, getBbHeight() * 0.55, 0);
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
        run.animateWhen(isRunning() && !isDeadOrDying(), tickCount);
        for (int i = 0; i < oneShots.length; i++) {
            if (oneShots[i].isStarted() && tickCount >= oneShotEnds[i]) {
                oneShots[i].stop();
            }
        }
        if (isDeadOrDying()) {
            death.startIfStopped(tickCount);
        }
        if (charges() > 0 && random.nextInt(ThunderhornRules.arcs(beastRank()) ? 6 : 14) == 0) {
            double h = getBbHeight();
            Vec3 head = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.7)).add(0, h * 0.95, 0);
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, head.x + (random.nextDouble() - 0.5) * 0.4 * h,
                    head.y + random.nextDouble() * 0.3 * h, head.z + (random.nextDouble() - 0.5) * 0.4 * h, 0, 0.05, 0);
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
            case EV_BITE -> play(bite, 0.6);
            case EV_SPIT -> play(spitBolt, 0.9);
            case EV_CALL -> play(callStrike, 1.6);
            case EV_WINDUP -> dashWindup.start(tickCount);
            case EV_DASH -> {
                dashWindup.stop();
                play(dash, 0.45);
            }
            case EV_DODGE_LEFT -> play(dodgeLeft, 0.35);
            case EV_DODGE_RIGHT -> play(dodgeRight, 0.35);
            case EV_OVERCHARGE -> play(overcharge, 2.2);
            case EV_REFORM -> {
                dashWindup.stop();
                play(dash, 0.45);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        play(hurt, 0.3);
    }

    @Override
    protected void tickDeath() {
        // The death animation is 32 ticks and does its own fall; vanilla would take the body at 20.
        deathTime++;
        if (deathTime >= ThunderhornRules.CORPSE_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.WOLF_GROWL : SoundEvents.WOLF_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (float) (1.25 - 0.13 * (beastRank().number() - 1)) + (random.nextFloat() - 0.5F) * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F + 0.25F * (beastRank().number() - 1);
    }

    // ------------------------------------------------------------------ the hunt

    /** Runs the target down whenever no move is under way; the moves themselves are the server tick's. */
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
            entityData.set(RUNNING, false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            if (action != Action.NONE) {
                entityData.set(RUNNING, false);
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double gap = gap(target);
            if (keepsDistance()) {
                // A Grizzled wolf with lit horns holds its quarry at range and backs off what closes.
                if (gap < ThunderhornRules.BACK_OFF) {
                    if (--repath <= 0 || getNavigation().isDone()) {
                        repath = 8;
                        Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(
                                ThunderhornWolfEntity.this, 10, 4, target.position());
                        if (away != null) {
                            getNavigation().moveTo(away.x, away.y, away.z, 1.3);
                        }
                    }
                } else if (gap <= ThunderhornRules.HOLD_FAR) {
                    getNavigation().stop();
                } else if (--repath <= 0 || getNavigation().isDone()) {
                    repath = 8;
                    getNavigation().moveTo(target, 1.1);
                }
            } else if (gap <= biteReach() * 0.8) {
                getNavigation().stop();
            } else if (--repath <= 0 || getNavigation().isDone()) {
                repath = 8;
                getNavigation().moveTo(target, 1.3);
            }
            entityData.set(RUNNING, !getNavigation().isDone());
        }
    }
}
