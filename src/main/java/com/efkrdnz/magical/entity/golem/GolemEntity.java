package com.efkrdnz.magical.entity.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastNature;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import com.efkrdnz.magical.magic.golem.GolemDamage;
import com.efkrdnz.magical.magic.golem.GolemNature;
import com.efkrdnz.magical.magic.golem.GolemRank;
import com.efkrdnz.magical.magic.golem.GolemResistance;
import com.efkrdnz.magical.magic.kinesis.Leveled;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A golem of one {@link MagicAttribute} at one {@link GolemRank}: the two are everything about it.
 * The attribute is what it does ({@link GolemNature}: what heals it, what its blow carries, how it
 * moves) and what hurts it ({@link GolemResistance}, the counter wheel read from its side); the rank
 * is how much of it there is. Both are synced, saved, and settable from NBT ({@code Attribute:"fire",
 * Rank:3}); a golem spawned with neither picks an attribute at random and a rank by the difficulty.
 *
 * <p>It fights three ways, each a {@link MagicExplosionService} blast in its own attribute, so a Fire
 * golem's slam burns, a Water golem's throws hardest, a Dark golem's death collapses into a hole and a
 * Chaos slam cascades: it <b>slams</b> what is close (rears for {@link GolemRank#slamWindup} ticks,
 * the warning, then the ground at its feet goes), lobs <b>bolts</b> ({@link GolemBoltEntity}) at what is
 * far, and swings at what is in between. When it dies, what is left of it goes at once. Every blast is
 * owned by the golem, so other golems are spared and a crater asks {@code mobGriefing}.
 *
 * <p>The body is drawn by {@code client/renderer/golem/GolemRenderer} from a Blockbench export
 * ({@code models/entity/golem/golem.geo.json}, or {@code golem_<attribute>.geo.json} when there is one),
 * tinted in the attribute's colours: the model is the one part that waits for the artist.
 */
public class GolemEntity extends Monster implements Leveled {
    private static final EntityDataAccessor<Integer> ATTRIBUTE = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** Ticks left before a slam lands; 0 when it is not rearing. Synced so every client draws the windup. */
    private static final EntityDataAccessor<Integer> SLAM = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** Ticks left before the bolts of a cast leave; 0 when it is not casting. */
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);

    /** Entity event: a blow begins (the arms come down), as an iron golem's does. */
    public static final byte EVENT_BLOW = 4;
    /** Ticks a blow's swing lasts on the client. */
    public static final int BLOW_TICKS = 10;
    /** Ticks a cast rears before its bolts leave. */
    public static final int CAST_TICKS = 10;

    private int slamCooldown;
    private int boltCooldown;
    private int blinkCooldown;
    /** Whether NBT or a command chose its attribute, so the spawn does not choose again. */
    private boolean chosen;
    /** Client: ticks left of the current blow's swing. */
    private int blowTicks;
    private MagicAttribute lastShuffled;

    public GolemEntity(EntityType<? extends GolemEntity> type, Level level) {
        super(type, level);
        xpReward = GolemRank.of(1).experience();
    }

    public static AttributeSupplier.Builder createAttributes() {
        GolemRank one = GolemRank.of(1);
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, one.health())
                .add(Attributes.ATTACK_DAMAGE, one.melee())
                .add(Attributes.ARMOR, one.armor())
                .add(Attributes.ARMOR_TOUGHNESS, one.toughness())
                .add(Attributes.MOVEMENT_SPEED, one.speed())
                .add(Attributes.KNOCKBACK_RESISTANCE, one.knockbackResistance())
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, one.knockbackResistance())
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    /** A golem of this attribute and rank, standing at {@code at}; not yet in the level. */
    public static GolemEntity make(ServerLevel level, MagicAttribute attribute, int rank, Vec3 at, float yaw) {
        GolemEntity golem = new GolemEntity(MagicalEntities.GOLEM.get(), level);
        golem.setup(attribute, rank);
        golem.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        golem.yBodyRot = yaw;
        golem.yHeadRot = yaw;
        golem.setPersistenceRequired();
        return golem;
    }

    public void setup(MagicAttribute attribute, int rank) {
        chosen = true;
        entityData.set(ATTRIBUTE, attribute.ordinal());
        entityData.set(RANK, GolemRank.of(rank).rank());
        applyRank();
        setHealth(getMaxHealth());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTRIBUTE, MagicAttribute.ARCANE.ordinal());
        builder.define(RANK, GolemRank.MIN);
        builder.define(SLAM, 0);
        builder.define(CAST, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (RANK.equals(accessor)) {
            refreshDimensions();
        }
    }

    public MagicAttribute attribute() {
        MagicAttribute[] all = MagicAttribute.values();
        int index = entityData.get(ATTRIBUTE);
        return index >= 0 && index < all.length ? all[index] : MagicAttribute.ARCANE;
    }

    public GolemRank rank() {
        return GolemRank.of(entityData.get(RANK));
    }

    public GolemNature nature() {
        return GolemNature.of(attribute());
    }

    @Override
    public int enemyLevel() {
        return rank().rank();
    }

    /** Ticks left of a slam's windup, 0 when it is not rearing. */
    public int slamLeft() {
        return entityData.get(SLAM);
    }

    public int castLeft() {
        return entityData.get(CAST);
    }

    /** 0..1 through the current blow's swing, for the renderer. */
    public float blow(float partialTick) {
        return blowTicks <= 0 ? 0.0F : Mth.clamp((BLOW_TICKS - blowTicks + partialTick) / BLOW_TICKS, 0.0F, 1.0F);
    }

    /** Sets every attribute the rank decides; the attribute itself moves none of them. */
    private void applyRank() {
        GolemRank rank = rank();
        base(Attributes.MAX_HEALTH, rank.health());
        base(Attributes.ATTACK_DAMAGE, rank.melee());
        base(Attributes.ARMOR, rank.armor());
        base(Attributes.ARMOR_TOUGHNESS, rank.toughness());
        base(Attributes.MOVEMENT_SPEED, rank.speed());
        base(Attributes.KNOCKBACK_RESISTANCE, rank.knockbackResistance());
        base(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, rank.knockbackResistance());
        base(Attributes.SCALE, rank.scale());
        xpReward = rank.experience();
        refreshDimensions();
    }

    private void base(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    // ---- spawning and saving ----

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
            @Nullable SpawnGroupData data) {
        if (!chosen) {
            MagicAttribute[] all = MagicAttribute.values();
            // Harder ground grows bigger golems: mostly the first two ranks, now and then a third or fourth.
            float roll = random.nextFloat() * (0.6F + 0.4F * difficulty.getSpecialMultiplier());
            int rank = roll < 0.45F ? 1 : roll < 0.75F ? 2 : roll < 0.92F ? 3 : 4;
            setup(all[random.nextInt(all.length)], rank);
        }
        setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Attribute", attribute().name().toLowerCase(Locale.ROOT));
        tag.putInt("Rank", rank().rank());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean named = false;
        if (tag.contains("Attribute")) {
            for (MagicAttribute attribute : MagicAttribute.values()) {
                if (attribute.name().equalsIgnoreCase(tag.getString("Attribute"))) {
                    entityData.set(ATTRIBUTE, attribute.ordinal());
                    named = true;
                }
            }
        }
        if (tag.contains("Rank")) {
            entityData.set(RANK, GolemRank.of(tag.getInt("Rank")).rank());
            named = true;
        }
        if (named) {
            // A summon that names them chose them; a save that held them chose them long ago.
            chosen = true;
            float health = getHealth();
            applyRank();
            setHealth(tag.contains("Health") ? Math.min(health, getMaxHealth()) : getMaxHealth());
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected Component getTypeName() {
        String attribute = attribute().name().toLowerCase(Locale.ROOT);
        return Component.translatable("entity.magical.golem.named",
                Component.translatable("golem.magical.rank." + rank().rank()),
                Component.translatable("golem.magical.attribute." + attribute));
    }

    // ---- the mind of it ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SlamGoal());
        goalSelector.addGoal(2, new BoltGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, GolemEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Golems stand together: no golem's blast, bolt or blow is meant for another. */
    @Override
    protected boolean considersEntityAsAlly(Entity entity) {
        return entity instanceof GolemEntity || super.considersEntityAsAlly(entity);
    }

    @Override
    public boolean fireImmune() {
        return nature().fireproof() || super.fireImmune();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (blowTicks > 0) {
                blowTicks--;
            }
            ambience();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        slamCooldown = Math.max(0, slamCooldown - 1);
        boltCooldown = Math.max(0, boltCooldown - 1);
        blinkCooldown = Math.max(0, blinkCooldown - 1);
        int slam = slamLeft();
        if (slam > 0) {
            getNavigation().stop();
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            entityData.set(SLAM, slam - 1);
            if (slam - 1 == 0) {
                landSlam(level);
            }
        }
        int cast = castLeft();
        if (cast > 0) {
            entityData.set(CAST, cast - 1);
            if (cast - 1 == 0) {
                loose(level);
            }
        }
        if (tickCount % 20 == 0) {
            regenerate(level);
        }
        if (nature().blinks()) {
            blink(level);
        }
    }

    // ---- the slam ----

    private boolean maySlam(LivingEntity target) {
        return slamCooldown == 0 && slamLeft() == 0 && castLeft() == 0 && onGround()
                && distanceTo(target) <= rank().slamReach() + target.getBbWidth() * 0.5F + getBbWidth() * 0.5F;
    }

    private void beginSlam() {
        GolemRank rank = rank();
        entityData.set(SLAM, rank.slamWindup());
        slamCooldown = rank.slamCooldown();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.2F, 0.6F + 0.08F * (GolemRank.MAX - rank.rank()));
    }

    private void landSlam(ServerLevel level) {
        BlastSpec spec = rank().slam(attribute(), griefing(level));
        spec = new BlastSpec(spec.attribute(), spec.power() * might(level), spec.radius(), spec.destruction(), spec.visualSize());
        // At its fists, a little ahead of its feet: the ground it brings them down on.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot).scale(getBbWidth() * 0.6D);
        MagicExplosionService.explode(level, position().add(ahead).add(0.0D, 0.3D, 0.0D), spec, this);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    // ---- the bolts ----

    private boolean mayCast(LivingEntity target) {
        double distance = distanceTo(target);
        return boltCooldown == 0 && slamLeft() == 0 && castLeft() == 0 && distance > rank().slamReach() + 1.5D
                && distance <= rank().boltRange() && getSensing().hasLineOfSight(target);
    }

    private void beginCast() {
        entityData.set(CAST, CAST_TICKS);
        boltCooldown = rank().boltCooldown();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    private void loose(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        GolemRank rank = rank();
        GolemNature nature = nature();
        Vec3 from = new Vec3(getX(), getY() + getBbHeight() * 0.72D, getZ());
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 aim = to.subtract(from).normalize();
        int count = Math.max(1, nature.volley());
        for (int i = 0; i < count; i++) {
            float turn = (i - (count - 1) * 0.5F) * GolemNature.VOLLEY_SPREAD;
            Vec3 dir = aim.yRot(turn * Mth.DEG_TO_RAD);
            MagicAttribute attribute = nature.shuffles() ? shuffled() : attribute();
            GolemBoltEntity bolt = GolemBoltEntity.make(level, this, attribute, rank.bolt(attribute), from.add(dir.scale(getBbWidth() * 0.6D)), dir.scale(rank.boltSpeed()));
            level.addFreshEntity(bolt);
        }
        level.playSound(null, getX(), getY(), getZ(), boltSound(), SoundSource.HOSTILE, 1.0F, 0.8F + random.nextFloat() * 0.3F);
    }

    /** Chaos: every bolt its own attribute, never Chaos, never the one before. */
    private MagicAttribute shuffled() {
        MagicAttribute[] all = MagicAttribute.values();
        MagicAttribute pick;
        int tries = 0;
        do {
            pick = all[random.nextInt(all.length)];
        } while ((pick == MagicAttribute.CHAOS || pick == lastShuffled) && ++tries < 16);
        lastShuffled = pick;
        return pick;
    }

    private SoundEvent boltSound() {
        return switch (attribute()) {
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case WATER -> SoundEvents.DROWNED_SHOOT;
            case DARK, ELDRITCH -> SoundEvents.WITHER_SHOOT;
            default -> SoundEvents.EVOKER_CAST_SPELL;
        };
    }

    // ---- the blow ----

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BLOW);
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * might(level);
        DamageSource source = damageSources().mobAttack(this);
        float before = target instanceof LivingEntity living ? living.getHealth() : 0.0F;
        boolean hit = target.hurtServer(level, source, damage);
        if (!hit) {
            return false;
        }
        double knock = Math.max(0.0D, 1.0D - (target instanceof LivingEntity l ? l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0D));
        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.4D * knock, 0.0D));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.0F, 0.7F);
        GolemNature nature = nature();
        if (target instanceof LivingEntity living) {
            carry(living);
            float taken = Math.max(0.0F, before - living.getHealth());
            if (nature.lifesteal() > 0.0F && taken > 0.0F) {
                heal(taken * nature.lifesteal());
            }
            if (nature.sweeps()) {
                sweep(level, living, damage * 0.5F, source);
            }
        }
        return true;
    }

    /** What its blow leaves on a body: the attribute's blast affliction, at half its time. */
    private void carry(LivingEntity body) {
        BlastNature blast = BlastNature.of(attribute());
        if (blast.ignites() > 0 && body.isAlive()) {
            body.igniteForSeconds(blast.ignites() * 0.5F);
        }
        Holder<MobEffect> effect = switch (blast.affliction()) {
            case SLOW, STAGGER -> MobEffects.MOVEMENT_SLOWDOWN;
            case WEAKEN -> MobEffects.WEAKNESS;
            case WITHER -> MobEffects.WITHER;
            case GLOW -> MobEffects.GLOWING;
            case NAUSEA -> MobEffects.CONFUSION;
            case DARKNESS -> MobEffects.DARKNESS;
            case NONE -> null;
        };
        if (effect != null && body.isAlive()) {
            body.addEffect(new MobEffectInstance(effect, Math.max(20, blast.afflictTicks() / 2), 0), this);
        }
    }

    private void sweep(ServerLevel level, LivingEntity struck, float damage, DamageSource source) {
        for (LivingEntity other : SkillTargets.hostilesWithin(level, this, struck.getBoundingBox().getCenter(), GolemNature.SWEEP_REACH)) {
            if (other != struck) {
                other.hurtServer(level, source, damage);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, struck.getX(), struck.getY(0.5D), struck.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /** A dark golem's blows land harder where it is dark. */
    private float might(ServerLevel level) {
        float bonus = nature().nightMight();
        if (bonus <= 0.0F) {
            return 1.0F;
        }
        return level.getMaxLocalRawBrightness(blockPosition()) < GolemNature.DARK_BELOW ? 1.0F + bonus : 1.0F;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BLOW) {
            blowTicks = BLOW_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- what hurts it ----

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= GolemResistance.factor(attribute(), GolemDamage.attributeOf(source));
        }
        return super.hurtServer(level, source, amount);
    }

    private void regenerate(ServerLevel level) {
        if (getHealth() >= getMaxHealth() || !isAlive()) {
            return;
        }
        boolean holds = switch (nature().regen()) {
            case WATER -> isInWaterOrRain();
            case DAYLIGHT -> level.isDay() && level.canSeeSky(blockPosition().above((int) Math.ceil(getBbHeight())));
            case DARKNESS -> level.getMaxLocalRawBrightness(blockPosition()) < GolemNature.DARK_BELOW;
            case KILLS, NONE -> false;
        };
        if (holds) {
            heal(getMaxHealth() * GolemNature.REGEN_SHARE);
        }
    }

    /** A soul golem drinks what dies near it; {@code GolemEvents} calls this. */
    public void fed() {
        if (nature().regen() == GolemNature.Regen.KILLS && isAlive()) {
            heal(getMaxHealth() * GolemNature.KILL_SHARE);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY(0.7D), getZ(), 6, 0.3D, 0.4D, 0.3D, 0.02D);
            }
        }
    }

    // ---- moving through space ----

    private void blink(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || blinkCooldown > 0 || slamLeft() > 0 || castLeft() > 0) {
            return;
        }
        double distance = distanceTo(target);
        if (distance < rank().slamReach() + 5.0D || distance > GolemNature.BLINK_RANGE + rank().slamReach() + 5.0D) {
            return;
        }
        Vec3 from = position();
        Vec3 toward = from.subtract(target.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(target.getBbWidth() + getBbWidth() * 0.5D + 1.5D);
        Vec3 land = target.position().add(toward);
        if (randomTeleport(land.x, target.getY(), land.z, true)) {
            blinkCooldown = GolemNature.BLINK_COOLDOWN;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + getBbHeight() * 0.5D, from.z, 24, 0.4D, getBbHeight() * 0.3D, 0.4D, 0.05D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + getBbHeight() * 0.5D, getZ(), 24, 0.4D, getBbHeight() * 0.3D, 0.4D, 0.05D);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
        } else {
            blinkCooldown = 20;
        }
    }

    // ---- its end ----

    @Override
    public void die(DamageSource source) {
        boolean first = !dead && !isRemoved();
        super.die(source);
        if (first && level() instanceof ServerLevel level && !isRemoved()) {
            BlastSpec spec = rank().death(attribute(), griefing(level));
            MagicExplosionService.explode(level, getBoundingBox().getCenter(), spec, this);
        }
    }

    private static boolean griefing(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.8F - 0.08F * (rank().rank() - 1));
    }

    // ---- what it gives off ----

    private void ambience() {
        if (random.nextInt(3) != 0) {
            return;
        }
        ParticleOptions particle = switch (attribute()) {
            case ARCANE -> ParticleTypes.ENCHANT;
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.DRIPPING_WATER;
            case SPATIAL -> ParticleTypes.REVERSE_PORTAL;
            case SOUL -> ParticleTypes.SOUL_FIRE_FLAME;
            case DIVINE -> ParticleTypes.END_ROD;
            case DARK -> ParticleTypes.SMOKE;
            case BLOOD -> ParticleTypes.DAMAGE_INDICATOR;
            case CHAOS -> ParticleTypes.WITCH;
            case PRIMORDIAL -> ParticleTypes.WHITE_ASH;
            case ELDRITCH -> ParticleTypes.SCULK_SOUL;
            case SWORD -> ParticleTypes.CRIT;
        };
        double x = getX() + (random.nextDouble() - 0.5D) * getBbWidth();
        double y = getY() + getBbHeight() * (0.35D + random.nextDouble() * 0.5D);
        double z = getZ() + (random.nextDouble() - 0.5D) * getBbWidth();
        level().addParticle(particle, x, y, z, 0.0D, 0.02D, 0.0D);
    }

    // ---- goals ----

    /** Rears and slams when its target is close: the windup is in {@link #tick}, so a goal cannot cut it short. */
    private final class SlamGoal extends Goal {
        SlamGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && maySlam(target);
        }

        @Override
        public boolean canContinueToUse() {
            return slamLeft() > 0;
        }

        @Override
        public void start() {
            beginSlam();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) {
                getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }
    }

    /** Stops, raises its arms and looses bolts at a target too far to slam. */
    private final class BoltGoal extends Goal {
        BoltGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && mayCast(target);
        }

        @Override
        public boolean canContinueToUse() {
            return castLeft() > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            beginCast();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) {
                getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }
    }

    /** Rank 1 to 5 as lang keys: {@code golem.magical.rank.<n>}. */
    public static Component rankName(int rank) {
        return Component.translatable("golem.magical.rank." + GolemRank.of(rank).rank());
    }
}
