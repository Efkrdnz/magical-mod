package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastElement;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.beast.bear.PlateArmour;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.service.Bodies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The Ironclad Bear, second of the floor beasts: a brute grown into iron plates. The rule is the
 * plates ({@link PlateArmour}): magic does nothing to its back, the flanks turn light hits away until
 * three heavy blows crack a plate off, the head plate goes when its charge is baited into a wall, and a
 * plate heated and then chilled shatters. Rearing to slam bares the belly. On all fours nothing pushes
 * or throws it ({@link #setDeltaMovement}). The gauge is the plates' cracks, glowing brighter as a
 * plate nears coming off.
 *
 * <p>Moves by rank: every rank swipes and rears to slam; the Dire charges; the Elder's slam throws a
 * ring of stone, its head is plated and its plates grow back; the Ancient keeps the magic its back
 * stops and gives it back on the next ring, and turns its back on a cast; the Apex is sealed all round,
 * rears a second only, throws its plates and calls them home through its quarry, and has the Ironfall.
 * Tier 4+ magic goes through every plate.
 */
public class IroncladBearEntity extends Monster implements FloorBeast {
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> AGE = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> PLATES = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STORED = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(IroncladBearEntity.class, EntityDataSerializers.BOOLEAN);

    public static final byte EV_SWIPE_LEFT = 100;
    public static final byte EV_SWIPE_RIGHT = 101;
    public static final byte EV_SLAM = 102;
    public static final byte EV_SLAM_QUICK = 103;
    public static final byte EV_WINDUP = 104;
    public static final byte EV_CHARGE = 105;
    public static final byte EV_STAGGER = 106;
    public static final byte EV_BRACE = 107;
    public static final byte EV_UNBRACE = 108;
    public static final byte EV_SHAKE = 109;
    public static final byte EV_IRONFALL = 110;

    // Client: the model's animations, copied into the render state each frame.
    public final AnimationState idle = new AnimationState();
    public final AnimationState run = new AnimationState();
    public final AnimationState charge = new AnimationState();
    public final AnimationState swipeLeft = new AnimationState();
    public final AnimationState swipeRight = new AnimationState();
    public final AnimationState rearSlam = new AnimationState();
    public final AnimationState rearSlamQuick = new AnimationState();
    public final AnimationState chargeWindup = new AnimationState();
    public final AnimationState stagger = new AnimationState();
    public final AnimationState brace = new AnimationState();
    public final AnimationState shakeOff = new AnimationState();
    public final AnimationState ironfall = new AnimationState();
    public final AnimationState hurt = new AnimationState();
    public final AnimationState death = new AnimationState();
    private final AnimationState[] oneShots = {swipeLeft, swipeRight, rearSlam, rearSlamQuick, stagger, shakeOff, ironfall, hurt};
    private final int[] oneShotEnds = new int[oneShots.length];

    private enum Action { NONE, SWIPE, SLAM, CHARGE, STAGGER, BRACE, SHAKE, IRONFALL, FAULT }

    // Server: what the bear is doing.
    private final PlateArmour armour = new PlateArmour();
    private Action action = Action.NONE;
    private int actionTick;
    private LivingEntity actionTarget;
    private boolean swipeLeftNext = true;
    private Vec3 chargeDir = Vec3.ZERO;
    private double charged;
    private Vec3 leapFrom = Vec3.ZERO;
    private Vec3 leapTo = Vec3.ZERO;
    private final Set<Integer> struck = new HashSet<>();
    private final int[] platesAway = new int[PlateArmour.Zone.values().length];
    private int awaySince = -1;
    private boolean selfMoving;
    private boolean braceWanted;
    private int turnBackUntil;
    private Vec3 turnFrom = Vec3.ZERO;
    private int nextMove;
    private int nextSwipe;
    private int nextSlam;
    private int nextFault;
    private int nextCharge;
    private int nextBrace;
    private int nextThrow;
    private int nextIronfall;

    public IroncladBearEntity(EntityType<? extends IroncladBearEntity> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        applyBody(BeastRank.FERAL, BeastAge.PRIME);
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, IroncladRules.maxHealth(BeastRank.FERAL))
                .add(Attributes.MOVEMENT_SPEED, IroncladRules.speed(BeastRank.FERAL))
                .add(Attributes.ATTACK_DAMAGE, IroncladRules.hit(BeastRank.FERAL, IroncladRules.SWIPE_SHARE))
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 1);
        builder.define(AGE, (byte) BeastAge.PRIME.ordinal());
        builder.define(PLATES, 0);
        builder.define(STORED, 0.0F);
        builder.define(RUNNING, false);
        builder.define(CHARGING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new HuntGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // In the arena it hunts the other side first, whatever kind of body that is.
        targetSelector.addGoal(0, BeastArena.foeGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // As vanilla's zombies do: a golem is prey, and it will come for the beast anyway.
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.IronGolem.class, true));
    }

    // ------------------------------------------------------------------ rank, age, plates

    @Override
    public BeastRank beastRank() {
        return BeastRank.of(entityData.get(RANK));
    }

    @Override
    public BeastElement beastElement() {
        return IroncladRules.ELEMENT;
    }

    public BeastAge beastAge() {
        return BeastAge.byId(entityData.get(AGE));
    }

    /** Sets the rank and every number it moves; {@code refill} heals it whole and mends every plate. */
    public void setRank(BeastRank rank, boolean refill) {
        entityData.set(RANK, rank.number());
        applyBody(rank, beastAge());
        if (refill) {
            setHealth(getMaxHealth());
            armour.loadState(new int[PlateArmour.Zone.values().length], tickCount);
        } else {
            setHealth(Math.min(getHealth(), getMaxHealth()));
        }
        syncPlates();
    }

    /** Sets the age; health keeps its share of the new maximum unless {@code refill}. */
    public void setAge(BeastAge age, boolean refill) {
        float share = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1.0F;
        entityData.set(AGE, (byte) age.ordinal());
        applyBody(beastRank(), age);
        setHealth(refill ? getMaxHealth() : Math.max(1.0F, share * getMaxHealth()));
    }

    private void applyBody(BeastRank rank, BeastAge age) {
        base(Attributes.MAX_HEALTH, IroncladRules.maxHealth(rank, age));
        base(Attributes.MOVEMENT_SPEED, IroncladRules.speed(rank, age));
        base(Attributes.ATTACK_DAMAGE, IroncladRules.physicalHit(rank, age, IroncladRules.SWIPE_SHARE));
        base(Attributes.SCALE, IroncladRules.scale(rank, age));
        base(Attributes.STEP_HEIGHT, IroncladRules.stepHeight(rank));
        refreshDimensions();
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** The plates as the wire carries them ({@link PlateArmour#pack}). */
    public int plates() {
        return entityData.get(PLATES);
    }

    /** How full the back is of kept magic, 0..1. */
    public float storedShare() {
        return entityData.get(STORED);
    }

    /** The plates, for tests and commands. */
    public PlateArmour armour() {
        return armour;
    }

    private void syncPlates() {
        if (level().isClientSide()) {
            return;
        }
        entityData.set(PLATES, armour.pack(tickCount));
        double cap = IroncladRules.storeCap(beastRank());
        entityData.set(STORED, cap <= 0 ? 0.0F : (float) Mth.clamp(armour.stored() / cap, 0.0, 1.0));
    }

    public boolean isRunning() {
        return entityData.get(RUNNING);
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    /** Rearing: the slam before it lands, and the Ironfall in the air. Only then can it be moved. */
    public boolean rearing() {
        return switch (action) {
            case SLAM -> actionTick < IroncladRules.slamAt(beastRank());
            case IRONFALL -> actionTick >= IroncladRules.IRONFALL_LEAP && actionTick < IroncladRules.IRONFALL_LAND;
            default -> false;
        };
    }

    @Override
    protected Component getTypeName() {
        return FloorBeasts.name(beastRank(), beastAge(), super.getTypeName());
    }

    // ------------------------------------------------------------------ the plates

    /**
     * What a hit does once the plates have had their say: the zone it came from, what the plate there
     * let through, and the brace. A hit with nowhere it came from (fire, a fall, the void) reaches no
     * plate.
     */
    @Override
    public float armour(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        Vec3 from = hitFrom(source);
        if (from == null) {
            return amount;
        }
        BeastRank rank = beastRank();
        PlateArmour.Zone zone = zoneOf(from);
        boolean magic = FloorBeasts.isMagic(source);
        boolean apex = magic && Apex.piercesProtection(source);
        int natures = FloorBeasts.naturesOf(source);
        boolean heat = (natures & SpellNature.mask(SpellNature.HEAT, SpellNature.COMBUSTION)) != 0;
        boolean cold = (natures & SpellNature.COLD.bit()) != 0;
        PlateArmour.Outcome outcome = armour.hit(zone, rank, amount, magic, apex, heat, cold, tickCount,
                IroncladRules.storeCap(rank));
        show(level, outcome, from);
        double factor = outcome.factor();
        if (action == Action.BRACE && !magic) {
            factor *= IroncladRules.BRACED_TAKES;
        }
        if (IroncladRules.turnsBack(rank) && magic && zone != PlateArmour.Zone.BACK && action == Action.NONE) {
            turnBack(source.getEntity() != null ? source.getEntity().position() : from);
        }
        if (!magic && amount >= PlateArmour.HEAVY && tickCount >= nextBrace) {
            braceWanted = true;
        }
        syncPlates();
        return (float) (amount * factor);
    }

    /** Where a hit came from: its own point, or its causer's when the point is in the bear's middle. */
    private Vec3 hitFrom(DamageSource source) {
        Vec3 point = source.getSourcePosition();
        Entity cause = source.getEntity();
        if (point != null) {
            double dx = point.x - getX();
            double dz = point.z - getZ();
            if (dx * dx + dz * dz > Mth.square(getBbWidth() * 0.25) || cause == null || cause == this) {
                return point;
            }
        }
        return cause != null && cause != this ? cause.position() : null;
    }

    /** Which plate faces a point. */
    public PlateArmour.Zone zoneOf(Vec3 from) {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 left = new Vec3(forward.z, 0, -forward.x);
        double dx = from.x - getX();
        double dz = from.z - getZ();
        double relativeYaw = Math.toDegrees(Math.atan2(left.x * dx + left.z * dz, forward.x * dx + forward.z * dz));
        double elevation = Math.toDegrees(Math.atan2(from.y - (getY() + getBbHeight() * 0.5), Math.sqrt(dx * dx + dz * dz)));
        return PlateArmour.zone(relativeYaw, elevation, rearing());
    }

    private void show(ServerLevel level, PlateArmour.Outcome outcome, Vec3 from) {
        Vec3 c = middle();
        Vec3 at = c.add(from.subtract(c).normalize().scale(getBbWidth() * 0.5));
        BlockParticleOption iron = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState());
        float size = getScale();
        switch (outcome.event()) {
            case BOUNCED -> {
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.15, 0.15, 0.15, 0.4);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.9F, 0.7F);
            }
            case STOPPED -> {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.2);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
            case STORED -> {
                level.sendParticles(new DustParticleOptions(StoneRingEntity.AMBER, 1.4F), at.x, at.y, at.z, 14, 0.3 * size, 0.2 * size, 0.3 * size, 0.0);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.0F, 0.7F);
            }
            case GLANCED -> level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 5, 0.15, 0.15, 0.15, 0.3);
            case CRACKED -> {
                level.sendParticles(iron, at.x, at.y, at.z, 12, 0.2 * size, 0.2 * size, 0.2 * size, 0.1);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 0.8F);
            }
            case BROKE -> {
                level.sendParticles(iron, at.x, at.y, at.z, 40, 0.4 * size, 0.4 * size, 0.4 * size, 0.2);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
            case SHATTERED -> {
                level.sendParticles(iron, at.x, at.y, at.z, 40, 0.4 * size, 0.4 * size, 0.4 * size, 0.3);
                level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 20, 0.4 * size, 0.4 * size, 0.4 * size, 0.1);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            default -> {
            }
        }
        if (outcome.heated()) {
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.02);
        }
    }

    /** Turns its back on a cast, so the plate that keeps magic is the one it meets. */
    private void turnBack(Vec3 from) {
        turnFrom = from;
        turnBackUntil = tickCount + IroncladRules.TURN_TICKS;
    }

    /** One of its thrown or fallen plates is home. */
    public void plateHome(int plate) {
        PlateArmour.Zone zone = IronPlateEntity.zoneOf(plate);
        int z = zone.ordinal();
        if (platesAway[z] > 0 && --platesAway[z] == 0) {
            armour.setAway(zone, false);
        }
        if (allHome()) {
            awaySince = -1;
        }
        playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 0.6F);
        syncPlates();
    }

    private boolean allHome() {
        for (int n : platesAway) {
            if (n > 0) {
                return false;
            }
        }
        return true;
    }

    private void callAllHome() {
        for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
            platesAway[zone.ordinal()] = 0;
            armour.setAway(zone, false);
        }
        awaySince = -1;
        syncPlates();
    }

    private void sendPlate(IronPlateEntity plate) {
        PlateArmour.Zone zone = IronPlateEntity.zoneOf(plate.plate());
        platesAway[zone.ordinal()]++;
        armour.setAway(zone, true);
        if (awaySince < 0) {
            awaySince = tickCount;
        }
    }

    // ------------------------------------------------------------------ not on all fours, nothing moves it

    /**
     * On all fours nothing pushes or throws it: a velocity written from outside its own step (a
     * knockback, an explosion, a body, a skill) keeps its old run and can only make it fall faster.
     * Its own step is {@link #aiStep}, where it walks, charges and leaps.
     */
    @Override
    public void setDeltaMovement(Vec3 motion) {
        if (armour != null && !selfMoving && !level().isClientSide() && !rearing() && !isDeadOrDying()) {
            Vec3 old = getDeltaMovement();
            motion = new Vec3(old.x, Math.min(motion.y, old.y), old.z);
        }
        super.setDeltaMovement(motion);
    }

    @Override
    public void aiStep() {
        selfMoving = true;
        try {
            super.aiStep();
        } finally {
            selfMoving = false;
        }
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", beastRank().number());
        tag.putString("Age", beastAge().key());
        tag.putIntArray("Plates", armour.saveState());
        tag.putDouble("Stored", armour.stored());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // A summon with {Rank:n} and no Health is a new bear of that rank: whole, every plate on.
        boolean fresh = !tag.contains("Health");
        super.readAdditionalSaveData(tag);
        BeastRank rank = tag.contains("Rank") ? BeastRank.of(tag.getInt("Rank")) : beastRank();
        BeastAge age = tag.contains("Age") ? BeastAge.of(tag.getString("Age")) : beastAge();
        entityData.set(AGE, (byte) age.ordinal());
        setRank(rank, fresh);
        if (tag.contains("Plates")) {
            armour.loadState(tag.getIntArray("Plates"), tickCount);
        }
        if (tag.contains("Stored")) {
            armour.setStored(Math.min(tag.getDouble("Stored"), IroncladRules.storeCap(rank)));
        }
        syncPlates();
    }

    // ------------------------------------------------------------------ the server's turn

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 10 == 0 && armour.regrow(beastRank(), tickCount)) {
            playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 0.5F);
            level.sendParticles(new DustParticleOptions(StoneRingEntity.AMBER, 1.2F), getX(), getY() + getBbHeight() * 0.7, getZ(),
                    16, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.0);
        }
        if (awaySince >= 0 && tickCount - awaySince > IroncladRules.PLATES_AWAY_LIMIT + 10) {
            callAllHome();
        }
        syncPlates();
        if (action != Action.NONE) {
            tickAction(level);
            return;
        }
        LivingEntity target = getTarget();
        if (braceWanted) {
            braceWanted = false;
            begin(Action.BRACE, target);
            return;
        }
        if (target != null && IroncladRules.turnsBack(beastRank()) && tickCount % 5 == 0 && casting(level, target)) {
            turnBack(target.position());
        }
        if (tickCount < turnBackUntil) {
            getNavigation().stop();
            entityData.set(RUNNING, false);
            faceTowards(position().add(position().subtract(turnFrom)));
            return;
        }
        if (target == null || !target.isAlive() || tickCount < nextMove) {
            return;
        }
        choose(level, target);
    }

    /** Whether its quarry has a spell in the air near the bear: a projectile or a spell body of theirs. */
    private boolean casting(ServerLevel level, LivingEntity target) {
        AABB box = getBoundingBox().inflate(IroncladRules.TURN_RANGE);
        return !Bodies.around(level, this, box, e -> (e instanceof Projectile p && p.getOwner() == target)
                || (e instanceof SpellEffectEntity s && s.owner() == target)).isEmpty();
    }

    private double gap(LivingEntity target) {
        return Math.max(0.0, distanceTo(target) - (getBbWidth() + target.getBbWidth()) * 0.5);
    }

    private void choose(ServerLevel level, LivingEntity target) {
        BeastRank rank = beastRank();
        double gap = gap(target);
        boolean sees = getSensing().hasLineOfSight(target);
        boolean whole = allHome();
        boolean swipe = gap <= IroncladRules.swipeReach(rank) && tickCount >= nextSwipe;
        boolean slam = gap <= IroncladRules.slamRadius(rank) + 0.5 && tickCount >= nextSlam;
        boolean charge = IroncladRules.charges(rank) && sees && tickCount >= nextCharge
                && gap >= 4 && gap <= IroncladRules.charge(rank) + 3;
        boolean throwPlates = IroncladRules.throwsPlates(rank) && sees && whole && tickCount >= nextThrow && gap >= 4 && gap <= 20;
        boolean fault = IroncladRules.faults(rank) && sees && tickCount >= nextFault
                && gap >= 4 && gap <= IroncladRules.fault(rank) - 2;
        boolean fall = IroncladRules.ironfalls(rank) && sees && whole && tickCount >= nextIronfall
                && gap >= IroncladRules.IRONFALL_NEAR && gap <= IroncladRules.IRONFALL_FAR;
        // Habits (the spec's "Ages"): the same moves, chosen in another order.
        switch (beastAge()) {
            case GRIZZLED -> {
                // It leans on its plates: the Ironfall, the throw and the slam first, a charge only from afar.
                if (fall) begin(Action.IRONFALL, target);
                else if (fault) begin(Action.FAULT, target);
                else if (throwPlates) begin(Action.SHAKE, target);
                else if (slam) begin(Action.SLAM, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (charge && gap > 8) begin(Action.CHARGE, target);
            }
            case YEARLING -> {
                // It runs you down and rakes you; it rears only when it cannot reach to rake.
                if (charge) begin(Action.CHARGE, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (fall) begin(Action.IRONFALL, target);
                else if (throwPlates) begin(Action.SHAKE, target);
                else if (fault && gap > 8) begin(Action.FAULT, target);
                else if (slam) begin(Action.SLAM, target);
            }
            default -> {
                if (fall) begin(Action.IRONFALL, target);
                else if (throwPlates) begin(Action.SHAKE, target);
                else if (fault && gap > 6) begin(Action.FAULT, target);
                else if (slam) begin(Action.SLAM, target);
                else if (swipe) begin(Action.SWIPE, target);
                else if (charge) begin(Action.CHARGE, target);
            }
        }
    }

    private void begin(Action next, LivingEntity target) {
        action = next;
        actionTick = 0;
        actionTarget = target;
        struck.clear();
        getNavigation().stop();
        entityData.set(RUNNING, false);
        tickAction((ServerLevel) level());
    }

    private void end(int pause) {
        action = Action.NONE;
        actionTarget = null;
        struck.clear();
        entityData.set(CHARGING, false);
        setNoGravity(false);
        nextMove = tickCount + pause;
    }

    /** Cracks a plate that far (three takes it off): for commands and captures. */
    public void crackForCapture(PlateArmour.Zone zone, int cracks) {
        armour.setCracks(zone, cracks, tickCount);
        syncPlates();
    }

    /** Fills the back with kept magic: for commands and captures. */
    public void storeForCapture(double amount) {
        armour.setStored(amount);
        syncPlates();
    }

    /** Hunts only this body from now on: for tests and captures, where a stray quarry spoils the run. */
    public void fixQuarry(LivingEntity quarry) {
        targetSelector.removeAllGoals(goal -> true);
        setTarget(quarry);
    }

    /** Begins a move now, whatever the bear was doing: for commands, tests and captures. */
    public void force(String move, LivingEntity target) {
        Action next = switch (move) {
            case "swipe" -> Action.SWIPE;
            case "slam" -> Action.SLAM;
            case "charge" -> Action.CHARGE;
            case "brace" -> Action.BRACE;
            case "throw" -> Action.SHAKE;
            case "ironfall" -> Action.IRONFALL;
            case "fault" -> Action.FAULT;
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
        boolean needsTarget = action == Action.SWIPE || action == Action.CHARGE && actionTick < IroncladRules.CHARGE_WINDUP
                || action == Action.SHAKE && actionTick < IroncladRules.SHAKE_RELEASE
                || action == Action.IRONFALL && actionTick < IroncladRules.IRONFALL_LEAP;
        if (lost && needsTarget) {
            end(10);
            return;
        }
        if (!lost && action != Action.CHARGE && action != Action.IRONFALL && action != Action.BRACE && action != Action.STAGGER) {
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            faceTowards(target.position());
        }
        int t = actionTick++;
        switch (action) {
            case SWIPE -> tickSwipe(level, target, t);
            case SLAM -> tickSlam(level, t);
            case CHARGE -> tickCharge(level, target, t);
            case STAGGER -> {
                if (t >= IroncladRules.STAGGER_TICKS) {
                    end(10);
                }
            }
            case BRACE -> tickBrace(level, t);
            case SHAKE -> tickShake(level, target, t);
            case IRONFALL -> tickIronfall(level, target, t);
            case FAULT -> tickFault(level, lost ? null : target, t);
            default -> end(0);
        }
    }

    private void tickSwipe(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, swipeLeftNext ? EV_SWIPE_LEFT : EV_SWIPE_RIGHT);
            swipeLeftNext = !swipeLeftNext;
            playSound(SoundEvents.POLAR_BEAR_WARNING, getSoundVolume() * 0.6F, getVoicePitch());
        }
        if (t == IroncladRules.SWIPE_HIT) {
            double reach = IroncladRules.swipeReach(beastRank());
            float damage = (float) IroncladRules.physicalHit(beastRank(), beastAge(), IroncladRules.SWIPE_SHARE);
            Vec3 forward = forward();
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(reach + 1.0), e -> FloorBeasts.mayHurt(this, e))) {
                Vec3 to = body.position().subtract(position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                boolean ahead = flat.lengthSqr() < 1.0E-4 || flat.normalize().dot(forward) > 0.25;
                if (ahead && gap(body) <= reach + 0.4) {
                    hit(level, body, damage, forward.scale(0.6), 0.2);
                }
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        }
        if (t >= IroncladRules.SWIPE_TICKS) {
            nextSwipe = tickCount + BeastAge.ticks(IroncladRules.SWIPE_COOLDOWN, beastAge().physicalClock());
            end(4);
        }
    }

    private void tickSlam(ServerLevel level, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, IroncladRules.quickSlam(rank) ? EV_SLAM_QUICK : EV_SLAM);
            playSound(SoundEvents.POLAR_BEAR_WARNING, getSoundVolume(), getVoicePitch() * 0.85F);
        }
        if (t == IroncladRules.slamAt(rank)) {
            Vec3 at = position().add(forward().scale(getBbWidth() * 0.6));
            crush(level, at, IroncladRules.slamRadius(rank),
                    (float) IroncladRules.physicalHit(rank, beastAge(), IroncladRules.SLAM_SHARE), 0.45);
            ring(level, at);
        }
        if (t >= IroncladRules.slamTicks(rank)) {
            nextSlam = tickCount + BeastAge.ticks(IroncladRules.SLAM_COOLDOWN, beastAge().physicalClock());
            end(6);
        }
    }

    /**
     * The Fault Line: the rear-slam, but driven into the ground toward the quarry, so the earth splits
     * in a line from the bear's forepaws to past where it stands ({@link FaultLineEntity}).
     */
    private void tickFault(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, IroncladRules.quickSlam(rank) ? EV_SLAM_QUICK : EV_SLAM);
            playSound(SoundEvents.RAVAGER_ROAR, getSoundVolume() * 0.8F, getVoicePitch() * 0.7F);
        }
        if (t == IroncladRules.slamAt(rank)) {
            Vec3 dir = target != null ? target.position().subtract(position()) : forward();
            Vec3 at = position().add(forward().scale(getBbWidth() * 0.6));
            BeastAge age = beastAge();
            float damage = (float) IroncladRules.physicalHit(rank, age, IroncladRules.FAULT_SHARE);
            float burst = IroncladRules.faultBursts(rank) ? (float) IroncladRules.physicalHit(rank, age, IroncladRules.FAULT_BURST_SHARE) : 0.0F;
            FaultLineEntity.split(level, this, new Vec3(at.x, getY(), at.z), dir, IroncladRules.fault(rank) * age.size(),
                    getScale(), damage, burst);
            // The slam itself still lands where the paws come down.
            crush(level, at, IroncladRules.slamRadius(rank) * 0.6,
                    (float) IroncladRules.physicalHit(rank, age, IroncladRules.SLAM_SHARE * 0.5), 0.3);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.5F);
        }
        if (t >= IroncladRules.slamTicks(rank)) {
            nextFault = tickCount + BeastAge.ticks(IroncladRules.FAULT_COOLDOWN, beastAge().physicalClock());
            nextSlam = tickCount + BeastAge.ticks(IroncladRules.SLAM_COOLDOWN / 2, beastAge().physicalClock());
            end(8);
        }
    }

    /** The Elder's slam throws a ring of stone; the Ancient's gives back what its back kept on it. */
    private void ring(ServerLevel level, Vec3 at) {
        BeastRank rank = beastRank();
        if (!IroncladRules.throwsRing(rank)) {
            return;
        }
        float charge = (float) armour.release();
        float damage = (float) IroncladRules.spellHit(rank, beastAge(), IroncladRules.RING_SHARE);
        Vec3 ground = new Vec3(at.x, getY(), at.z);
        StoneRingEntity.throwRing(level, this, ground, IroncladRules.ring(rank) * beastAge().size(), damage, charge);
        if (charge > 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        syncPlates();
    }

    private void tickCharge(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_WINDUP);
            playSound(SoundEvents.POLAR_BEAR_WARNING, getSoundVolume(), getVoicePitch() * 0.9F);
        }
        if (t < IroncladRules.CHARGE_WINDUP) {
            if (target != null) {
                faceTowards(target.position());
            }
            return;
        }
        if (t == IroncladRules.CHARGE_WINDUP) {
            Vec3 to = target.position().subtract(position());
            chargeDir = new Vec3(to.x, 0, to.z).lengthSqr() < 1.0E-4 ? forward() : new Vec3(to.x, 0, to.z).normalize();
            charged = 0;
            level.broadcastEntityEvent(this, EV_CHARGE);
            entityData.set(CHARGING, true);
        }
        double speed = IroncladRules.CHARGE_SPEED * rank.speed() * beastAge().speed();
        faceTowards(position().add(chargeDir));
        Vec3 before = position();
        move(MoverType.SELF, chargeDir.scale(speed));
        Vec3 old = getDeltaMovement();
        setDeltaMovement(new Vec3(0, old.y, 0));
        double moved = position().subtract(before).horizontalDistance();
        charged += moved;
        float damage = (float) IroncladRules.physicalHit(rank, beastAge(), IroncladRules.CHARGE_SHARE);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, getBoundingBox().inflate(0.4), e -> FloorBeasts.mayHurt(this, e))) {
            if (struck.add(body.getId())) {
                hit(level, body, damage, chargeDir.scale(1.4), 0.5);
            }
        }
        if (tickCount % 2 == 0) {
            BlockPos under = BlockPos.containing(getX(), getY() - 0.5, getZ());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under)),
                    getX(), getY() + 0.1, getZ(), 6, getBbWidth() * 0.4, 0.05, getBbWidth() * 0.4, 0.1);
        }
        if (horizontalCollision && moved < speed * 0.5) {
            wall(level);
            return;
        }
        if (charged >= IroncladRules.charge(rank) || t > IroncladRules.CHARGE_WINDUP + 40) {
            nextCharge = tickCount + BeastAge.ticks(IroncladRules.CHARGE_COOLDOWN, beastAge().physicalClock());
            end(8);
        }
    }

    /** A charge into a wall: it staggers, and from the Elder the head plate cracks off. */
    private void wall(ServerLevel level) {
        entityData.set(CHARGING, false);
        nextCharge = tickCount + BeastAge.ticks(IroncladRules.CHARGE_COOLDOWN, beastAge().physicalClock());
        Vec3 face = position().add(chargeDir.scale(getBbWidth() * 0.6)).add(0, getBbHeight() * 0.6, 0);
        level.playSound(null, face.x, face.y, face.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.5F);
        level.sendParticles(ParticleTypes.CRIT, face.x, face.y, face.z, 20, 0.4, 0.4, 0.4, 0.4);
        if (IroncladRules.wallCracksHead(beastRank()) && armour.plated(PlateArmour.Zone.HEAD, beastRank())) {
            armour.breakOff(PlateArmour.Zone.HEAD, tickCount);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()),
                    face.x, face.y, face.z, 40, 0.4, 0.4, 0.4, 0.2);
            level.playSound(null, face.x, face.y, face.z, SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 1.0F, 0.8F);
            syncPlates();
        }
        action = Action.STAGGER;
        actionTick = 0;
        level.broadcastEntityEvent(this, EV_STAGGER);
    }

    private void tickBrace(ServerLevel level, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_BRACE);
            playSound(SoundEvents.POLAR_BEAR_HURT, getSoundVolume() * 0.7F, getVoicePitch() * 0.8F);
        }
        if (t >= IroncladRules.BRACE_TICKS) {
            level.broadcastEntityEvent(this, EV_UNBRACE);
            double clock = beastAge() == BeastAge.GRIZZLED ? 0.6 : beastAge() == BeastAge.YEARLING ? 1.5 : 1.0;
            nextBrace = tickCount + (int) Math.round(IroncladRules.BRACE_COOLDOWN * clock);
            end(4);
        }
    }

    private void tickShake(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_SHAKE);
            playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.5F);
        }
        if (t == IroncladRules.SHAKE_RELEASE) {
            float damage = (float) IroncladRules.spellHit(beastRank(), beastAge(), IroncladRules.THROWN_PLATE_SHARE);
            Vec3 quarry = target.position().add(0, target.getBbHeight() * 0.5, 0);
            int n = IronPlateEntity.PLATES.length;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                Vec3 goal = quarry.add(Math.cos(a) * 2.5, 0.6 + 0.4 * Math.sin(a * 2), Math.sin(a) * 2.5);
                IronPlateEntity plate = IronPlateEntity.launch(level, this, i, platePoint(i), goal,
                        IroncladRules.PLATE_OUT_TICKS, IroncladRules.PLATE_HANG_TICKS, damage, true);
                plate.quarry(target);
                sendPlate(plate);
            }
            playSound(SoundEvents.ANVIL_LAND, 1.2F, 0.6F);
            syncPlates();
        }
        if (t >= IroncladRules.SHAKE_TICKS) {
            nextThrow = tickCount + BeastAge.ticks(IroncladRules.THROW_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    private void tickIronfall(ServerLevel level, LivingEntity target, int t) {
        BeastRank rank = beastRank();
        if (t == 0) {
            level.broadcastEntityEvent(this, EV_IRONFALL);
            playSound(SoundEvents.RAVAGER_ROAR, getSoundVolume(), 0.6F);
        }
        if (t == IroncladRules.IRONFALL_LEAP) {
            leapFrom = position();
            // It comes down with its jaws on its quarry, not its belly: the landing is short of them by half its length.
            Vec3 aim = target.position().add(target.getDeltaMovement().multiply(10, 0, 10));
            Vec3 run = new Vec3(aim.x - getX(), 0, aim.z - getZ());
            if (run.lengthSqr() > 1.0E-4) {
                double back = Math.min(run.length(), getBbWidth() * 0.6);
                aim = aim.subtract(run.normalize().scale(back));
            }
            Vec3 spot = standingSpot(level, aim);
            leapTo = spot != null ? spot : target.position();
            setNoGravity(true);
            float damage = (float) IroncladRules.spellHit(rank, beastAge(), IroncladRules.FALLING_PLATE_SHARE);
            int n = IronPlateEntity.PLATES.length;
            double ring = IroncladRules.IRONFALL_PLATE_RING * getScale();
            int fall = IroncladRules.IRONFALL_PLATES_LAND - IroncladRules.IRONFALL_LEAP;
            int hang = IroncladRules.IRONFALL_LAND - IroncladRules.IRONFALL_PLATES_LAND + 12;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                Vec3 ground = leapTo.add(Math.cos(a) * ring, 0.15, Math.sin(a) * ring);
                Vec3 from = ground.add(0, 6 + 2 * getScale(), 0);
                sendPlate(IronPlateEntity.launch(level, this, i, from, ground, fall, hang, damage, false));
            }
            syncPlates();
        }
        if (t >= IroncladRules.IRONFALL_LEAP && t <= IroncladRules.IRONFALL_LAND) {
            double f = (t - IroncladRules.IRONFALL_LEAP) / (double) (IroncladRules.IRONFALL_LAND - IroncladRules.IRONFALL_LEAP);
            double height = 3.0 + 1.5 * getScale();
            Vec3 p = leapFrom.lerp(leapTo, f).add(0, 4 * height * f * (1 - f), 0);
            faceTowards(leapTo.add(leapTo.subtract(leapFrom)));
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }
        if (t == IroncladRules.IRONFALL_LAND) {
            setNoGravity(false);
            crush(level, leapTo, IroncladRules.landingRadius(rank),
                    (float) IroncladRules.physicalHit(rank, beastAge(), IroncladRules.IRONFALL_SHARE), 0.6);
            ring(level, leapTo);
            level.playSound(null, leapTo.x, leapTo.y, leapTo.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.6F);
            level.sendParticles(ParticleTypes.EXPLOSION, leapTo.x, leapTo.y + 0.5, leapTo.z, 3, 1.0, 0.2, 1.0, 0.0);
        }
        if (t >= IroncladRules.IRONFALL_TICKS) {
            nextIronfall = tickCount + BeastAge.ticks(IroncladRules.IRONFALL_COOLDOWN, beastAge().spellClock());
            end(10);
        }
    }

    // ------------------------------------------------------------------ blows

    /** Every body within {@code radius} of a point on the ground is crushed and thrown up. */
    private void crush(ServerLevel level, Vec3 at, double radius, float damage, double lift) {
        AABB box = new AABB(at.x - radius, at.y - 1, at.z - radius, at.x + radius, at.y + 2 + getBbHeight() * 0.5, at.z + radius);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(this, e))) {
            double dx = body.getX() - at.x;
            double dz = body.getZ() - at.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > radius + body.getBbWidth() * 0.5) {
                continue;
            }
            Vec3 out = d < 1.0E-3 ? forward() : new Vec3(dx / d, 0, dz / d);
            hit(level, body, damage, out.scale(0.7), lift);
        }
        BlockPos under = BlockPos.containing(at.x, at.y - 0.5, at.z);
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under).isAir()
                ? Blocks.STONE.defaultBlockState() : level.getBlockState(under));
        level.sendParticles(crumb, at.x, at.y + 0.2, at.z, (int) (30 * radius), radius * 0.5, 0.2, radius * 0.5, 0.2);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.3F, 0.45F);
    }

    private void hit(ServerLevel level, LivingEntity body, float damage, Vec3 push, double lift) {
        body.invulnerableTime = 0;
        MagicDamageService.hurt(body, level.damageSources().mobAttack(this), damage);
        if (body.isAlive()) {
            body.push(push.x, lift, push.z);
            body.hurtMarked = true;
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

    /** Where a plate sits on the body, roughly: the back bands along the spine, the ribs at the sides. */
    private Vec3 platePoint(int plate) {
        Vec3 forward = forward();
        Vec3 left = new Vec3(forward.z, 0, -forward.x);
        double h = getBbHeight();
        double w = getBbWidth();
        return switch (plate) {
            case 0, 1, 2, 3 -> position().add(forward.scale(w * (0.45 - 0.3 * plate))).add(0, h * 0.95, 0);
            // plate_rib_left is on the bear's right, plate_rib_right on its left (IronPlateEntity.zoneOf).
            case 4 -> position().add(left.scale(-w * 0.5)).add(0, h * 0.6, 0);
            default -> position().add(left.scale(w * 0.5)).add(0, h * 0.6, 0);
        };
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
        run.animateWhen(isRunning() && !isCharging() && !dying, tickCount);
        charge.animateWhen(isCharging() && !dying, tickCount);
        for (int i = 0; i < oneShots.length; i++) {
            if (oneShots[i].isStarted() && tickCount >= oneShotEnds[i]) {
                oneShots[i].stop();
            }
        }
        if (dying) {
            death.startIfStopped(tickCount);
            brace.stop();
            chargeWindup.stop();
        }
        // A heated plate smokes; a full back sheds amber.
        int packed = plates();
        if (random.nextInt(4) == 0) {
            for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
                if (PlateArmour.hot(packed, zone)) {
                    Vec3 p = position().add((random.nextDouble() - 0.5) * getBbWidth(), getBbHeight() * (0.6 + 0.4 * random.nextDouble()),
                            (random.nextDouble() - 0.5) * getBbWidth());
                    level().addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0.05, 0);
                }
            }
        }
        float stored = storedShare();
        if (stored > 0 && random.nextFloat() < stored * 0.6F) {
            Vec3 p = position().add((random.nextDouble() - 0.5) * getBbWidth() * 0.6, getBbHeight() * (0.9 + 0.1 * random.nextDouble()),
                    (random.nextDouble() - 0.5) * getBbWidth() * 0.6);
            level().addParticle(new DustParticleOptions(StoneRingEntity.AMBER, 1.0F), p.x, p.y, p.z, 0, 0.03, 0);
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
            case EV_SWIPE_LEFT -> play(swipeLeft, 0.9);
            case EV_SWIPE_RIGHT -> play(swipeRight, 0.9);
            case EV_SLAM -> play(rearSlam, 1.8);
            case EV_SLAM_QUICK -> play(rearSlamQuick, 1.1);
            case EV_WINDUP -> chargeWindup.start(tickCount);
            case EV_CHARGE -> chargeWindup.stop();
            case EV_STAGGER -> play(stagger, 1.0);
            case EV_BRACE -> brace.start(tickCount);
            case EV_UNBRACE -> brace.stop();
            case EV_SHAKE -> play(shakeOff, 1.3);
            case EV_IRONFALL -> play(ironfall, 1.6);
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
        if (deathTime >= IroncladRules.CORPSE_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (float) (0.95 - 0.1 * (beastRank().number() - 1)) + (random.nextFloat() - 0.5F) * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F + 0.3F * (beastRank().number() - 1);
    }

    // ------------------------------------------------------------------ the hunt

    /** Lumbers after its quarry whenever no move is under way; the moves are the server tick's. */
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
            if (action != Action.NONE || tickCount < turnBackUntil) {
                entityData.set(RUNNING, false);
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double gap = gap(target);
            if (gap <= IroncladRules.swipeReach(beastRank()) * 0.8) {
                getNavigation().stop();
            } else if (--repath <= 0 || getNavigation().isDone()) {
                repath = 8;
                getNavigation().moveTo(target, gap > 6 ? 1.35 : 1.0);
            }
            entityData.set(RUNNING, !getNavigation().isDone() && gap > 6);
        }
    }
}
