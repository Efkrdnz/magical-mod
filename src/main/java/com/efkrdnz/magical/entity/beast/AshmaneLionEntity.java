package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.lion.AshmaneRules;
import com.efkrdnz.magical.beast.lion.Mane;
import com.efkrdnz.magical.beast.lion.SunRing;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.physics.SpellNature;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The Ashmane Lion, third of the floor beasts: a hunter whose mane is its fire ({@link Mane}). It
 * grows as the lion burns things, is spent by roaring, and water halves it; the mane scales every
 * hit of fire it deals, and a spent mane resists nothing and cannot roar - that is the opening, and
 * so is the moment after a roar. The gauge is the mane's length, the model's four collars.
 *
 * <p>Moves by rank: every rank swipes (setting what it rakes alight) and spits an ember; the Dire
 * roars a cone of fire; the Elder leaps, leaving burning ground where it left and where it lands,
 * and takes mane from burning ground; the Ancient answers fire - a fire spell feeds it and it roars
 * back at the caster; the Apex wears a white mane, burns what is near it, is immune to fire, and
 * has the Sun Roar: a ring of fire closing on it with one gap behind it, wider the thinner the mane.
 * Fire is never a block.
 */
public class AshmaneLionEntity extends Monster implements FloorBeast {
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(AshmaneLionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> AGE = SynchedEntityData.defineId(AshmaneLionEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> MANE = SynchedEntityData.defineId(AshmaneLionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> GAIT = SynchedEntityData.defineId(AshmaneLionEntity.class, EntityDataSerializers.BYTE);
    /** True through a Blaze Rush: the renderer wreathes the whole body in fire. */
    private static final EntityDataAccessor<Boolean> RUSHING = SynchedEntityData.defineId(AshmaneLionEntity.class, EntityDataSerializers.BOOLEAN);

    public static final byte GAIT_WALK = 0;
    public static final byte GAIT_STALK = 1;
    public static final byte GAIT_RUN = 2;

    public static final byte EV_SWIPE_LEFT = 100;
    public static final byte EV_SWIPE_RIGHT = 101;
    public static final byte EV_SPIT = 102;
    public static final byte EV_ROAR = 103;
    public static final byte EV_WINDUP = 104;
    public static final byte EV_LEAP = 105;
    public static final byte EV_ANSWER = 106;
    public static final byte EV_DOUSED = 107;
    public static final byte EV_SUN = 108;

    // Client: the model's animations, copied into the render state each frame.
    public final AnimationState idle = new AnimationState();
    public final AnimationState stalk = new AnimationState();
    public final AnimationState run = new AnimationState();
    public final AnimationState swipeLeft = new AnimationState();
    public final AnimationState swipeRight = new AnimationState();
    public final AnimationState spitEmber = new AnimationState();
    public final AnimationState roar = new AnimationState();
    public final AnimationState leapWindup = new AnimationState();
    public final AnimationState leap = new AnimationState();
    public final AnimationState answerFire = new AnimationState();
    public final AnimationState doused = new AnimationState();
    public final AnimationState sunRoar = new AnimationState();
    public final AnimationState hurt = new AnimationState();
    public final AnimationState death = new AnimationState();
    private final AnimationState[] oneShots = {swipeLeft, swipeRight, spitEmber, roar, leap, answerFire, doused, sunRoar, hurt};
    private final int[] oneShotEnds = new int[oneShots.length];

    private enum Action { NONE, SWIPE, SPIT, ROAR, LEAP, ANSWER, DOUSED, SUN, RUSH }

    // Server: what the lion is doing.
    private final Mane mane = new Mane(Mane.MAX);
    private Action action = Action.NONE;
    private int actionTick;
    private LivingEntity actionTarget;
    private boolean swipeLeftNext = true;
    private Vec3 leapFrom = Vec3.ZERO;
    private Vec3 leapTo = Vec3.ZERO;
    private LivingEntity answerTo;
    private final Set<Integer> struck = new HashSet<>();
    private int nextMove;
    private int nextSwipe;
    private int nextSpit;
    private int nextRoar;
    private int nextLeap;
    private int nextRush;
    private Vec3 rushDir = Vec3.ZERO;
    private double rushLeft;
    private double rushRun;
    private double rushPatched;
    private int nextSun;
    private int nextAnswer;

    public AshmaneLionEntity(EntityType<? extends AshmaneLionEntity> type, Level level) {
        super(type, level);
        this.xpReward = 7;
        applyBody(BeastRank.FERAL, BeastAge.PRIME);
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AshmaneRules.maxHealth(BeastRank.FERAL))
                .add(Attributes.MOVEMENT_SPEED, AshmaneRules.speed(BeastRank.FERAL))
                .add(Attributes.ATTACK_DAMAGE, AshmaneRules.hit(BeastRank.FERAL, AshmaneRules.SWIPE_SHARE))
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 1);
        builder.define(AGE, (byte) BeastAge.PRIME.ordinal());
        builder.define(MANE, (float) Mane.MAX);
        builder.define(GAIT, GAIT_WALK);
        builder.define(RUSHING, false);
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
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // As vanilla's zombies do: a golem is prey, and it will come for the beast anyway.
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.IronGolem.class, true));
    }

    // ------------------------------------------------------------------ rank, age, mane

    @Override
    public BeastRank beastRank() {
        return BeastRank.of(entityData.get(RANK));
    }

    /** A spent mane keeps nothing of its fire, save at the Apex, which is fire. */
    @Override
    public BeastElement beastElement() {
        return Mane.level(maneValue()) == 0 && !beastRank().isApex() ? AshmaneRules.SPENT : AshmaneRules.ELEMENT;
    }

    public BeastAge beastAge() {
        return BeastAge.byId(entityData.get(AGE));
    }

    public void setRank(BeastRank rank, boolean refill) {
        entityData.set(RANK, rank.number());
        applyBody(rank, beastAge());
        if (refill) {
            setHealth(getMaxHealth());
            mane.set(Mane.MAX);
        } else {
            setHealth(Math.min(getHealth(), getMaxHealth()));
        }
        syncMane();
    }

    public void setAge(BeastAge age, boolean refill) {
        float share = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1.0F;
        entityData.set(AGE, (byte) age.ordinal());
        applyBody(beastRank(), age);
        setHealth(refill ? getMaxHealth() : Math.max(1.0F, share * getMaxHealth()));
    }

    private void applyBody(BeastRank rank, BeastAge age) {
        base(Attributes.MAX_HEALTH, AshmaneRules.maxHealth(rank, age));
        base(Attributes.MOVEMENT_SPEED, AshmaneRules.speed(rank, age));
        base(Attributes.ATTACK_DAMAGE, AshmaneRules.physicalHit(rank, age, AshmaneRules.SWIPE_SHARE));
        base(Attributes.SCALE, AshmaneRules.scale(rank, age));
        base(Attributes.STEP_HEIGHT, AshmaneRules.stepHeight(rank));
        refreshDimensions();
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** The mane, as the wire carries it (0..12). */
    public float maneValue() {
        return entityData.get(MANE);
    }

    /** The collars shown, 0..3. */
    public int maneLevel() {
        return Mane.level(maneValue());
    }

    public byte gait() {
        return entityData.get(GAIT);
    }

    /** The mane, for tests and commands. */
    public Mane mane() {
        return mane;
    }

    public void setMane(double value) {
        mane.set(value);
        syncMane();
    }

    private void syncMane() {
        if (!level().isClientSide()) {
            entityData.set(MANE, (float) mane.value());
        }
    }

    @Override
    public boolean fireImmune() {
        return beastRank().isApex() || super.fireImmune();
    }

    @Override
    protected Component getTypeName() {
        return FloorBeasts.name(beastRank(), beastAge(), super.getTypeName());
    }

    /** Burning a body that was not burning feeds the mane. */
    void fedByBurn() {
        mane.feed(Mane.BURN_GAIN);
        syncMane();
    }

    // ------------------------------------------------------------------ fire

    /**
     * Burns a body with a lion's fire, through the mod's damage funnel so the Space laws judge it as
     * fire, and sets it alight; setting a body alight that was not burning feeds that lion's mane.
     */
    public static void burn(ServerLevel level, Entity lion, Entity direct, LivingEntity body, double amount, int ticks) {
        if (!body.isAlive() || !FloorBeasts.mayHurt(lion, body)) {
            return;
        }
        boolean was = body.isOnFire();
        if (amount > 0) {
            body.invulnerableTime = 0;
            MagicDamageService.hurt(body, lion == null ? level.damageSources().onFire() : BeastDamageTypes.fire(level, direct, lion), (float) amount);
        }
        if (body.isAlive() && !body.fireImmune() && !body.isInWaterRainOrBubble()) {
            body.igniteForTicks(Math.max(body.getRemainingFireTicks(), ticks));
            if (!was && body.isOnFire() && lion instanceof AshmaneLionEntity ashmane) {
                ashmane.fedByBurn();
            }
        }
    }

    /**
     * What the mane does with a hit before the element has its say. From the Ancient a fire spell is
     * fed to the mane, and the lion roars back at whoever cast it. Any hit of water douses it.
     */
    @Override
    public float armour(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        int natures = FloorBeasts.naturesOf(source);
        if ((natures & SpellNature.LIQUID.bit()) != 0) {
            mane.douse();
            syncMane();
            if (action == Action.NONE) {
                begin(Action.DOUSED, getTarget());
            }
        }
        boolean fire = (natures & BeastDamageTypes.FIRE_NATURES) != 0;
        if (fire && AshmaneRules.answersFire(beastRank()) && Apex.skillOf(source) != null && !Apex.piercesProtection(source)) {
            mane.feed(Mane.ANSWER_GAIN);
            syncMane();
            Vec3 c = middle();
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 20, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.05);
            if (source.getEntity() instanceof LivingEntity caster && tickCount >= nextAnswer && action == Action.NONE) {
                answerTo = caster;
                nextAnswer = tickCount + AshmaneRules.ANSWER_COOLDOWN;
                begin(Action.ANSWER, caster);
            }
            return 0.0F;
        }
        return amount;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", beastRank().number());
        tag.putString("Age", beastAge().key());
        tag.putDouble("Mane", mane.value());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        boolean fresh = !tag.contains("Health");
        super.readAdditionalSaveData(tag);
        BeastRank rank = tag.contains("Rank") ? BeastRank.of(tag.getInt("Rank")) : beastRank();
        BeastAge age = tag.contains("Age") ? BeastAge.of(tag.getString("Age")) : beastAge();
        entityData.set(AGE, (byte) age.ordinal());
        setRank(rank, fresh);
        if (tag.contains("Mane")) {
            mane.set(tag.getDouble("Mane"));
        }
        syncMane();
    }

    // ------------------------------------------------------------------ the server's turn

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (mane.wet(isInWaterRainOrBubble()) && action == Action.NONE) {
            begin(Action.DOUSED, getTarget());
        }
        mane.tick();
        BeastRank rank = beastRank();
        if (AshmaneRules.feedsOnGround(rank) && tickCount % 20 == 0 && onBurningGround(level)) {
            mane.feed(Mane.GROUND_GAIN);
        }
        if (AshmaneRules.heatField(rank) && tickCount % AshmaneRules.HEAT_PULSE == 0 && !isInWaterRainOrBubble()) {
            heat(level);
        }
        syncMane();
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

    /** Fire under its paws: a fire block, a lit campfire, magma, or a lion's burning patch. */
    private boolean onBurningGround(ServerLevel level) {
        BlockPos feet = blockPosition();
        for (BlockPos pos : new BlockPos[]{feet, feet.below()}) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK) || CampfireBlock.isLitCampfire(state)) {
                return true;
            }
        }
        return !Bodies.of(level, LionFireEntity.class, getBoundingBox().inflate(4), f -> f.holds(this)).isEmpty();
    }

    /** The Apex's heat field: what stands near it catches fire, every second. */
    private void heat(ServerLevel level) {
        double r = AshmaneRules.heatRadius(beastRank()) * beastAge().size();
        float damage = (float) AshmaneRules.fireHit(beastRank(), beastAge(), AshmaneRules.HEAT_SHARE, mane.value());
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(r), e -> FloorBeasts.mayHurt(this, e))) {
            if (body.distanceTo(this) - getBbWidth() * 0.5 <= r) {
                burn(level, this, null, body, damage, AshmaneRules.HEAT_BURN);
            }
        }
    }

    private double gap(LivingEntity target) {
        return Math.max(0.0, distanceTo(target) - (getBbWidth() + target.getBbWidth()) * 0.5);
    }

    private void choose(ServerLevel level, LivingEntity target) {
        BeastRank rank = beastRank();
        double gap = gap(target);
        boolean sees = getSensing().hasLineOfSight(target);
        boolean canRoar = mane.canRoar(tickCount);
        boolean swipe = gap <= AshmaneRules.swipeReach(rank) && tickCount >= nextSwipe;
        boolean spit = sees && tickCount >= nextSpit && gap >= 3 && gap <= 18;
        boolean roarCone = AshmaneRules.roars(rank) && canRoar && tickCount >= nextRoar && gap <= AshmaneRules.roarRange(rank) - 1;
        boolean pounce = AshmaneRules.leaps(rank) && sees && tickCount >= nextLeap && gap >= 4 && gap <= AshmaneRules.leap(rank) + 2;
        boolean rush = AshmaneRules.rushes(rank) && sees && tickCount >= nextRush && mane.value() >= AshmaneRules.RUSH_MANE
                && gap >= 3 && gap <= AshmaneRules.rush(rank) - AshmaneRules.RUSH_PIERCE;
        boolean sun = AshmaneRules.sunRoars(rank) && canRoar && tickCount >= nextSun && gap <= SunRing.START_RADIUS - 2;
        // Habits (the spec's "Ages"): the same moves, chosen in another order.
        switch (beastAge()) {
            case YEARLING -> {
                // It pounces and rakes; it spits and roars only when it cannot reach.
                if (rush) begin(Action.RUSH, target);
                else if (pounce) begin(Action.LEAP, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (sun) begin(Action.SUN, target);
                else if (roarCone && gap > 3) begin(Action.ROAR, target);
                else if (spit && gap > 6) begin(Action.SPIT, target);
            }
            case GRIZZLED -> {
                // It burns first and closes only when the fire is spent.
                if (sun) begin(Action.SUN, target);
                else if (roarCone) begin(Action.ROAR, target);
                else if (spit) begin(Action.SPIT, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (pounce) begin(Action.LEAP, target);
                else if (rush) begin(Action.RUSH, target);
            }
            default -> {
                if (sun) begin(Action.SUN, target);
                else if (pounce && gap > AshmaneRules.swipeReach(rank) + 2) begin(Action.LEAP, target);
                else if (rush && gap > AshmaneRules.swipeReach(rank) + 1) begin(Action.RUSH, target);
                else if (roarCone) begin(Action.ROAR, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (spit) begin(Action.SPIT, target);
            }
        }
    }

    private void begin(Action next, LivingEntity target) {
        action = next;
        actionTick = 0;
        actionTarget = target;
        struck.clear();
        getNavigation().stop();
        entityData.set(GAIT, GAIT_WALK);
        tickAction((ServerLevel) level());
    }

    private void end(int pause) {
        entityData.set(RUSHING, false);
        action = Action.NONE;
        actionTarget = null;
        struck.clear();
        setNoGravity(false);
        nextMove = tickCount + pause;
    }

    /** Hunts only this body from now on: for tests and captures, where a stray quarry spoils the run. */
    public void fixQuarry(LivingEntity quarry) {
        targetSelector.removeAllGoals(goal -> true);
        setTarget(quarry);
    }

    /** Begins a move now, whatever the lion was doing: for commands, tests and captures. */
    public void force(String move, LivingEntity target) {
        Action next = switch (move) {
            case "swipe" -> Action.SWIPE;
            case "spit" -> Action.SPIT;
            case "roar" -> Action.ROAR;
            case "leap" -> Action.LEAP;
            case "sun" -> Action.SUN;
            case "douse" -> Action.DOUSED;
            case "rush" -> Action.RUSH;
            default -> Action.NONE;
        };
        if (next == Action.NONE || !(level() instanceof ServerLevel)) {
            return;
        }
        if (action != Action.NONE) {
            end(0);
        }
        setTarget(target);
        begin(next, target);
    }

    private void tickAction(ServerLevel level) {
        LivingEntity target = actionTarget;
        boolean lost = target == null || !target.isAlive() || target.isRemoved() || target.level() != level();
        boolean needsTarget = action == Action.SWIPE || action == Action.SPIT && actionTick <= AshmaneRules.SPIT_RELEASE
                || action == Action.LEAP && actionTick <= AshmaneRules.LEAP_WINDUP;
        if (lost && needsTarget) {
            end(10);
            return;
        }
        boolean airborne = action == Action.LEAP && actionTick > AshmaneRules.LEAP_WINDUP
                || action == Action.RUSH && actionTick >= AshmaneRules.RUSH_WINDUP;
        if (!lost && !airborne && action != Action.DOUSED) {
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            faceTowards(target.position());
        }
        int t = actionTick++;
        switch (action) {
            case SWIPE -> tickSwipe(level, target, t);
            case SPIT -> tickSpit(level, target, t);
            case ROAR -> tickRoar(level, t);
            case LEAP -> tickLeap(level, target, t);
            case ANSWER -> tickAnswer(level, t);
            case DOUSED -> {
                if (t == 0) {
                    level.broadcastEntityEvent(this, EV_DOUSED);
                    level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() * 0.8, getZ(), 20, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.03);
                    playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
                }
                if (t >= AshmaneRules.DOUSED_TICKS) {
                    end(4);
                }
            }
            case SUN -> tickSun(level, t);
            case RUSH -> tickRush(level, lost ? null : target, t);
            default -> end(0);
        }
    }

    private void tickSwipe(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, swipeLeftNext ? EV_SWIPE_LEFT : EV_SWIPE_RIGHT);
            swipeLeftNext = !swipeLeftNext;
            playSound(SoundEvents.CAT_HISS, getSoundVolume(), getVoicePitch() * 0.6F);
        }
        if (t == AshmaneRules.SWIPE_HIT) {
            double reach = AshmaneRules.swipeReach(beastRank());
            float damage = (float) AshmaneRules.physicalHit(beastRank(), beastAge(), AshmaneRules.SWIPE_SHARE);
            Vec3 forward = forward();
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach + 1.0), e -> FloorBeasts.mayHurt(this, e))) {
                Vec3 to = body.position().subtract(position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                boolean ahead = flat.lengthSqr() < 1.0E-4 || flat.normalize().dot(forward) > 0.25;
                if (ahead && gap(body) <= reach + 0.4) {
                    body.invulnerableTime = 0;
                    MagicDamageService.hurt(body, level.damageSources().mobAttack(this), damage);
                    burn(level, this, null, body, 0.0, AshmaneRules.SWIPE_BURN);
                    level.sendParticles(ParticleTypes.FLAME, body.getX(), body.getY() + body.getBbHeight() * 0.5, body.getZ(), 6, 0.2, 0.3, 0.2, 0.03);
                }
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
        }
        if (t >= AshmaneRules.SWIPE_TICKS) {
            nextSwipe = tickCount + BeastAge.ticks(AshmaneRules.SWIPE_COOLDOWN, beastAge().physicalClock());
            end(3);
        }
    }

    private void tickSpit(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_SPIT);
        }
        if (t == AshmaneRules.SPIT_RELEASE) {
            Vec3 mouth = mouth();
            Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(mouth);
            float damage = (float) AshmaneRules.fireHit(beastRank(), beastAge(), AshmaneRules.EMBER_SHARE, mane.value());
            EmberEntity.spit(level, this, mouth, aim, damage);
            level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.7F, 1.2F);
        }
        if (t >= AshmaneRules.SPIT_TICKS) {
            nextSpit = tickCount + BeastAge.ticks(AshmaneRules.SPIT_COOLDOWN, beastAge().spellClock());
            end(6);
        }
    }

    private void tickRoar(ServerLevel level, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            if (!mane.roar(tickCount)) {
                end(10);
                return;
            }
            syncMane();
            level.broadcastEntityEvent(this, EV_ROAR);
            playSound(SoundEvents.RAVAGER_ROAR, getSoundVolume(), 1.25F);
        }
        if (t >= AshmaneRules.ROAR_FROM && t <= AshmaneRules.ROAR_UNTIL && (t - AshmaneRules.ROAR_FROM) % 3 == 0) {
            double range = AshmaneRules.roarRange(rank) * Math.max(0.8, beastAge().size());
            float damage = (float) AshmaneRules.fireHit(rank, beastAge(), AshmaneRules.ROAR_SHARE, Mane.MAX * 0.5 + mane.value() * 0.5);
            Vec3 forward = forward();
            Vec3 mouth = mouth();
            double cos = Math.cos(Math.toRadians(AshmaneRules.ROAR_HALF_ANGLE));
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(range), e -> FloorBeasts.mayHurt(this, e))) {
                if (struck.contains(body.getId())) {
                    continue;
                }
                Vec3 to = body.position().add(0, body.getBbHeight() * 0.5, 0).subtract(mouth);
                double d = to.length();
                Vec3 flat = new Vec3(to.x, 0, to.z);
                if (d > range || flat.lengthSqr() < 1.0E-4 || flat.normalize().dot(forward) < cos) {
                    continue;
                }
                struck.add(body.getId());
                burn(level, this, null, body, damage, AshmaneRules.ROAR_BURN);
            }
            // The cone, drawn: flames thrown out along it.
            for (int i = 0; i < 18; i++) {
                double yaw = Math.toRadians((random.nextDouble() * 2 - 1) * AshmaneRules.ROAR_HALF_ANGLE);
                Vec3 dir = forward.yRot((float) yaw).add(0, (random.nextDouble() - 0.4) * 0.3, 0).normalize();
                double speed = 0.35 + random.nextDouble() * 0.35 * range / 8.0;
                level.sendParticles(ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 0, dir.x, dir.y, dir.z, speed);
            }
        }
        if (t >= AshmaneRules.ROAR_TICKS) {
            nextRoar = tickCount + BeastAge.ticks(AshmaneRules.ROAR_COOLDOWN, beastAge().spellClock());
            end(8);
        }
    }

    private void tickLeap(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WINDUP);
        }
        if (t < AshmaneRules.LEAP_WINDUP) {
            return;
        }
        int u = t - AshmaneRules.LEAP_WINDUP;
        if (u == 0) {
            leapFrom = position();
            Vec3 aim = target.position().add(target.getDeltaMovement().multiply(8, 0, 8));
            Vec3 run = new Vec3(aim.x - getX(), 0, aim.z - getZ());
            if (run.length() > AshmaneRules.leap(rank)) {
                aim = position().add(run.normalize().scale(AshmaneRules.leap(rank)));
            } else if (run.lengthSqr() > 1.0E-4) {
                // Down with its forepaws on the quarry, not its belly.
                aim = aim.subtract(run.normalize().scale(Math.min(run.length(), getBbWidth() * 0.5)));
            }
            Vec3 spot = standingSpot(level, new Vec3(aim.x, target.getY(), aim.z));
            leapTo = spot != null ? spot : new Vec3(aim.x, getY(), aim.z);
            level.broadcastEntityEvent(this, EV_LEAP);
            playSound(SoundEvents.CAT_HISS, getSoundVolume(), 0.5F);
        }
        if (u == AshmaneRules.LEAP_OFF) {
            setNoGravity(true);
            LionFireEntity.patch(level, this, leapFrom.x, leapFrom.y, leapFrom.z, AshmaneRules.groundRadius(rank),
                    (float) AshmaneRules.fireHit(rank, beastAge(), AshmaneRules.GROUND_SHARE, mane.value()));
        }
        if (u >= AshmaneRules.LEAP_OFF && u <= AshmaneRules.LEAP_LAND) {
            double f = (u - AshmaneRules.LEAP_OFF) / (double) (AshmaneRules.LEAP_LAND - AshmaneRules.LEAP_OFF);
            double height = 1.5 + 0.8 * getScale();
            Vec3 p = leapFrom.lerp(leapTo, f).add(0, 4 * height * f * (1 - f), 0);
            faceTowards(leapTo.add(leapTo.subtract(leapFrom)));
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }
        if (u == AshmaneRules.LEAP_LAND) {
            setNoGravity(false);
            double r = AshmaneRules.landingRadius(rank);
            float damage = (float) AshmaneRules.physicalHit(rank, beastAge(), AshmaneRules.LEAP_SHARE);
            AABB box = new AABB(leapTo.x - r, leapTo.y - 1, leapTo.z - r, leapTo.x + r, leapTo.y + 3, leapTo.z + r);
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(this, e))) {
                body.invulnerableTime = 0;
                MagicDamageService.hurt(body, level.damageSources().mobAttack(this), damage);
                burn(level, this, null, body, 0.0, AshmaneRules.SWIPE_BURN);
            }
            LionFireEntity.patch(level, this, leapTo.x, leapTo.y, leapTo.z, AshmaneRules.groundRadius(rank),
                    (float) AshmaneRules.fireHit(rank, beastAge(), AshmaneRules.GROUND_SHARE, mane.value()));
            level.sendParticles(ParticleTypes.FLAME, leapTo.x, leapTo.y + 0.2, leapTo.z, 30, r * 0.5, 0.1, r * 0.5, 0.08);
            playSound(SoundEvents.GENERIC_BIG_FALL, 1.0F, 0.7F);
        }
        if (u >= AshmaneRules.LEAP_TICKS) {
            nextLeap = tickCount + BeastAge.ticks(AshmaneRules.LEAP_COOLDOWN, beastAge().physicalClock());
            end(6);
        }
    }

    /** True through a Blaze Rush. */
    public boolean isRushing() {
        return entityData.get(RUSHING);
    }

    /**
     * The Blaze Rush: a crouch while the mane flares, then a sprint straight through the quarry and
     * on past it in its own fire, bowling aside and setting alight everything it meets, a burning
     * patch left every few blocks of the run. A wall ends it where it stands.
     */
    private void tickRush(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        int windup = AshmaneRules.RUSH_WINDUP;
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WINDUP);
            playSound(SoundEvents.CAT_HISS, getSoundVolume(), getVoicePitch() * 0.5F);
        }
        if (t < windup) {
            if (target == null) {
                end(10);
                return;
            }
            Vec3 c = middle();
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + getBbHeight() * 0.3, c.z, 3 + t,
                    getBbWidth() * 0.5, getBbHeight() * 0.3, getBbWidth() * 0.5, 0.02);
            return;
        }
        if (t == windup) {
            if (target == null || !mane.spend(AshmaneRules.RUSH_MANE)) {
                end(10);
                return;
            }
            syncMane();
            Vec3 to = target.position().add(target.getDeltaMovement().multiply(6, 0, 6)).subtract(position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            rushDir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : flat.normalize();
            rushLeft = AshmaneRules.rushLength(rank, gap(target) + (getBbWidth() + target.getBbWidth()) * 0.5);
            rushRun = 0;
            rushPatched = 0;
            entityData.set(RUSHING, true);
            entityData.set(GAIT, GAIT_RUN);
            playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
            playSound(SoundEvents.RAVAGER_ROAR, getSoundVolume() * 0.7F, 1.2F);
        }
        double speed = AshmaneRules.RUSH_SPEED * rank.speed() * beastAge().speed();
        faceTowards(position().add(rushDir));
        Vec3 before = position();
        move(MoverType.SELF, rushDir.scale(speed));
        Vec3 old = getDeltaMovement();
        setDeltaMovement(new Vec3(0, old.y, 0));
        double moved = position().subtract(before).horizontalDistance();
        rushRun += moved;
        BeastAge age = beastAge();
        float damage = (float) AshmaneRules.fireHit(rank, age, AshmaneRules.RUSH_SHARE, mane.value());
        Vec3 across = new Vec3(rushDir.z, 0, -rushDir.x);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(0.5), e -> FloorBeasts.mayHurt(this, e))) {
            if (!struck.add(body.getId())) {
                continue;
            }
            burn(level, this, null, body, damage, AshmaneRules.RUSH_BURN);
            // Bowled aside: off the line to whichever side it stood on, and up.
            Vec3 off = body.position().subtract(position());
            double side = off.x * across.x + off.z * across.z >= 0 ? 1 : -1;
            body.push(across.x * side * 0.8 + rushDir.x * 0.3, 0.4, across.z * side * 0.8 + rushDir.z * 0.3);
            body.hurtMarked = true;
            Vec3 at = body.position().add(0, body.getBbHeight() * 0.5, 0);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 24, body.getBbWidth() * 0.4, body.getBbHeight() * 0.3,
                    body.getBbWidth() * 0.4, 0.15);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2F, 0.8F);
        }
        if (rushRun - rushPatched >= AshmaneRules.RUSH_PATCH_EVERY) {
            rushPatched = rushRun;
            LionFireEntity.patch(level, this, getX(), getY(), getZ(), AshmaneRules.groundRadius(rank) * 0.7,
                    (float) AshmaneRules.fireHit(rank, age, AshmaneRules.GROUND_SHARE, mane.value()));
        }
        Vec3 c = middle();
        level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 10, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.04);
        level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 1, getBbWidth() * 0.3, getBbHeight() * 0.3, getBbWidth() * 0.3, 0.0);
        boolean walled = horizontalCollision && moved < speed * 0.5;
        if (walled || rushRun >= rushLeft || t > windup + 40) {
            entityData.set(RUSHING, false);
            nextRush = tickCount + BeastAge.ticks(AshmaneRules.RUSH_COOLDOWN, beastAge().physicalClock());
            end(8);
        }
    }

    private void tickAnswer(ServerLevel level, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_ANSWER);
        }
        if (t == AshmaneRules.ANSWER_TAKES) {
            Vec3 c = middle();
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + getBbHeight() * 0.3, c.z, 30, getBbWidth() * 0.5, getBbHeight() * 0.3, getBbWidth() * 0.5, 0.08);
            playSound(SoundEvents.BLAZE_AMBIENT, 1.0F, 0.6F);
        }
        if (t >= AshmaneRules.ANSWER_TICKS) {
            LivingEntity to = answerTo;
            answerTo = null;
            end(0);
            if (to != null && to.isAlive() && AshmaneRules.roars(beastRank()) && mane.canRoar(tickCount)) {
                begin(Action.ROAR, to);
            }
        }
    }

    private void tickSun(ServerLevel level, int t) {
        if (t == 0) {
            if (!mane.canRoar(tickCount)) {
                end(10);
                return;
            }
            level.broadcastEntityEvent(this, EV_SUN);
            playSound(SoundEvents.RAVAGER_ROAR, getSoundVolume() * 1.3F, 0.8F);
        }
        if (t == AshmaneRules.SUN_RING) {
            int level0 = mane.level();
            double spent = mane.spendAll(tickCount);
            syncMane();
            float damage = (float) AshmaneRules.fireHit(beastRank(), beastAge(), AshmaneRules.RING_SHARE, spent);
            LionFireEntity.ring(level, this, SunRing.gapYaw(yBodyRot), level0, damage);
            playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
        }
        if (t >= AshmaneRules.SUN_TICKS) {
            nextSun = tickCount + BeastAge.ticks(AshmaneRules.SUN_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    // ------------------------------------------------------------------ geometry

    private Vec3 forward() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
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
        return position().add(0, getBbHeight() * 0.5, 0);
    }

    private Vec3 mouth() {
        return position().add(forward().scale(getBbWidth() * 0.8)).add(0, getBbHeight() * 0.65, 0);
    }

    private Vec3 standingSpot(ServerLevel level, Vec3 near) {
        for (int dy : new int[]{0, 1, -1, -2, 2}) {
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
        boolean dying = isDeadOrDying();
        byte gait = gait();
        stalk.animateWhen(gait == GAIT_STALK && !dying, tickCount);
        run.animateWhen(gait == GAIT_RUN && !dying, tickCount);
        for (int i = 0; i < oneShots.length; i++) {
            if (oneShots[i].isStarted() && tickCount >= oneShotEnds[i]) {
                oneShots[i].stop();
            }
        }
        if (dying) {
            death.startIfStopped(tickCount);
            leapWindup.stop();
            return;
        }
        // The mane smokes, and sheds embers the fuller it is.
        int level = maneLevel();
        if (random.nextInt(4) == 0) {
            Vec3 head = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.45)).add(0, getBbHeight() * 0.85, 0);
            double s = getBbWidth() * 0.35;
            level().addParticle(ParticleTypes.SMOKE, head.x + (random.nextDouble() - 0.5) * s, head.y, head.z + (random.nextDouble() - 0.5) * s, 0, 0.03, 0);
            if (level > 0 && random.nextInt(4 - level) == 0) {
                level().addParticle(ParticleTypes.SMALL_FLAME, head.x + (random.nextDouble() - 0.5) * s, head.y + random.nextDouble() * 0.2,
                        head.z + (random.nextDouble() - 0.5) * s, 0, 0.02, 0);
            }
        }
        if (AshmaneRules.heatField(beastRank()) && random.nextInt(2) == 0) {
            double r = AshmaneRules.heatRadius(beastRank());
            double a = random.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(random.nextDouble()) * r;
            level().addParticle(ParticleTypes.SMALL_FLAME, getX() + Math.cos(a) * d, getY() + 0.1, getZ() + Math.sin(a) * d, 0, 0.03, 0);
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
            case EV_SWIPE_LEFT -> play(swipeLeft, 0.7);
            case EV_SWIPE_RIGHT -> play(swipeRight, 0.7);
            case EV_SPIT -> play(spitEmber, 0.7);
            case EV_ROAR -> play(roar, 1.6);
            case EV_WINDUP -> leapWindup.start(tickCount);
            case EV_LEAP -> {
                leapWindup.stop();
                play(leap, 1.0);
            }
            case EV_ANSWER -> play(answerFire, 1.0);
            case EV_DOUSED -> play(doused, 1.4);
            case EV_SUN -> play(sunRoar, 2.6);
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
        // The death animation is 40 ticks and does its own fall; vanilla would take the body at 20.
        deathTime++;
        if (deathTime >= AshmaneRules.CORPSE_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.CAT_HISS : SoundEvents.CAT_PURR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (float) (0.75 - 0.08 * (beastRank().number() - 1)) + (random.nextFloat() - 0.5F) * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F + 0.25F * (beastRank().number() - 1);
    }

    // ------------------------------------------------------------------ the hunt

    /** Stalks into range, runs a far quarry down; the moves themselves are the server tick's. */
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
            entityData.set(GAIT, GAIT_WALK);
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
                if (action != Action.RUSH) {
                    entityData.set(GAIT, GAIT_WALK);
                }
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double gap = gap(target);
            byte gait = gap > 16 ? GAIT_RUN : gap > 6 && beastAge() != BeastAge.YEARLING ? GAIT_STALK : GAIT_WALK;
            double speed = gait == GAIT_RUN ? 1.45 : gait == GAIT_STALK ? 0.65 : 1.1;
            if (gap <= AshmaneRules.swipeReach(beastRank()) * 0.8) {
                getNavigation().stop();
                gait = GAIT_WALK;
            } else if (--repath <= 0 || getNavigation().isDone()) {
                repath = 8;
                getNavigation().moveTo(target, speed);
            }
            entityData.set(GAIT, getNavigation().isDone() ? GAIT_WALK : gait);
        }
    }
}
