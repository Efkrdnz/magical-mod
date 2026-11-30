package com.efkrdnz.magical.entity.golem;

import com.efkrdnz.magical.entity.BlackFlameProjectileEntity;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicMobCastingService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.blast.BlastNature;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import com.efkrdnz.magical.magic.golem.GolemDamage;
import com.efkrdnz.magical.magic.golem.GolemNature;
import com.efkrdnz.magical.magic.golem.GolemRank;
import com.efkrdnz.magical.magic.golem.GolemResistance;
import com.efkrdnz.magical.magic.golem.GolemSignature;
import com.efkrdnz.magical.magic.golem.GolemSpells;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.Leveled;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A golem: its <b>attributes</b> decide what it does and its <b>rank</b> how much of it there is. A
 * common golem (ranks 1-5) carries one attribute; a titan ({@link GolemTitanEntity}, ranks 6 and 7)
 * carries two or three, is half again bigger, has a boss bar and a second phase. Everything is synced,
 * saved and settable from NBT ({@code Attribute:"fire",Rank:3}, or for a titan {@code
 * Attributes:["fire","dark"],Rank:6}); a golem spawned with neither chooses at random.
 *
 * <p>What it does, in the order it reaches for them ({@link #choose}):
 * <ul>
 *   <li>a titan in its second phase calls a <b>convergence</b> - every attribute's nova on its target
 *       at once;
 *   <li>a titan calls a <b>combination</b>: a fusion its attributes reach (Black Flames for Fire and
 *       Dark, Scalding Geyser for Fire and Water - {@link GolemSpells#combos}), or a <b>confluence</b>,
 *       the {@link GolemSignature} shape of one of its attributes laid with the blasts of another;
 *   <li>its attribute's <b>signature</b> ({@link GolemSignature}): a pattern of blasts, told ahead by
 *       markers on the ground;
 *   <li>a <b>skill</b> from its book ({@link GolemSpells#book}), real skills of the mod cast through
 *       {@link MagicMobCastingService} with the rank as the difficulty, so a titan reaches what the
 *       Ascendants reach;
 *   <li><b>bolts</b> ({@link GolemBoltEntity}) at what is far, a <b>slam</b> at what is close, a blow
 *       at what is in between.
 * </ul>
 * Every blast is a {@link MagicExplosionService} blast owned by the golem, so golems are spared and a
 * crater asks {@code mobGriefing}. What hurts it is {@link GolemResistance}, the counter wheel read
 * from its side and averaged over a titan's attributes.
 */
public class GolemEntity extends Monster implements Leveled {
    private static final EntityDataAccessor<Integer> ATTRIBUTE = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** A titan's second and third attributes; -1 where it has none. */
    private static final EntityDataAccessor<Integer> ATTRIBUTE_2 = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTRIBUTE_3 = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** Ticks left before a slam lands; 0 when it is not rearing. Synced so every client draws the windup. */
    private static final EntityDataAccessor<Integer> SLAM = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** Ticks left of a cast's windup (bolts, signature, combination); 0 when it is not casting. */
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** A titan past half its health: everything comes faster, and the runes burn hotter. */
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.BOOLEAN);

    /** Entity event: a blow begins (the arms come down), as an iron golem's does. */
    public static final byte EVENT_BLOW = 4;
    /** Ticks a blow's swing lasts on the client. */
    public static final int BLOW_TICKS = 10;
    /** Ticks a cast rears before what it called leaves. */
    /** What each of a titan's attributes puts into a slam, against a common golem's whole blow. */
    public static final float TITAN_SLAM_SHARE = 0.8F;
    public static final int CAST_TICKS = 10;
    /** Within this, players are told what a titan calls and hear its roar. */
    public static final double ANNOUNCE_REACH = 64.0D;
    /** A titan's second phase begins at this share of its health. */
    public static final float ENRAGE_AT = 0.5F;
    /** In its second phase every clock runs this much faster. */
    public static final float ENRAGED_PACE = 0.6F;
    /** Ticks between a titan's convergences. */
    public static final int CONVERGENCE_COOLDOWN = 400;
    /** How hard a maw drags its target, a tick. */
    private static final double MAW_PULL = 0.22D;

    /** What a cast will do when its windup ends. */
    private enum Move {
        BOLT, SIGNATURE, CONFLUENCE, BLACK_FLAMES, FUSION, CONVERGENCE, CYCLONE
    }

    private record Pending(Vec3 at, int due, BlastSpec spec) {}

    private int slamCooldown;
    private int boltCooldown;
    private int blinkCooldown;
    private int signatureCooldown = 60;
    private int spellCooldown = 40;
    private int comboCooldown = 80;
    private int convergenceCooldown;
    /** A Primordial and Water titan's storm: the clock, and the storm it raised while that storm stands. */
    private int cycloneCooldown = 200;
    @Nullable
    private CycloneEntity storm;
    private int stormTurns;
    /** Whether NBT or a command chose its attributes, so the spawn does not choose again. */
    private boolean chosen;
    /** Client: ticks left of the current blow's swing. */
    private int blowTicks;
    private MagicAttribute lastShuffled;
    /** The skills it knows, saved; and the magic state it casts them from, rebuilt from them. */
    private final List<ResourceLocation> book = new ArrayList<>();
    @Nullable
    private PlayerMagicState magic;
    /** The blasts a pattern has yet to set off. */
    private final List<Pending> strikes = new ArrayList<>();
    @Nullable
    private Move pending;
    private MagicAttribute pendingShape = MagicAttribute.ARCANE;
    private MagicAttribute pendingMatter = MagicAttribute.ARCANE;
    @Nullable
    private ResourceLocation pendingSkill;
    /** The body a maw is dragging, and until when. */
    private int mawTarget = -1;
    private int mawUntil;
    @Nullable
    private ServerBossEvent bar;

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

    /** A common golem of this attribute and rank (clamped to 1-5), standing at {@code at}; not yet in the level. */
    public static GolemEntity make(ServerLevel level, MagicAttribute attribute, int rank, Vec3 at, float yaw) {
        return place(new GolemEntity(MagicalEntities.GOLEM.get(), level), List.of(attribute), Math.min(rank, GolemRank.COMMON_MAX), at, yaw);
    }

    /** A titan of these attributes and rank (clamped to 6-7), standing at {@code at}; not yet in the level. */
    public static GolemEntity titan(ServerLevel level, List<MagicAttribute> attributes, int rank, Vec3 at, float yaw) {
        int clamped = Math.max(GolemRank.TITAN_MIN, Math.min(GolemRank.MAX, rank));
        return place(new GolemTitanEntity(MagicalEntities.GOLEM_TITAN.get(), level), attributes, clamped, at, yaw);
    }

    private static GolemEntity place(GolemEntity golem, List<MagicAttribute> attributes, int rank, Vec3 at, float yaw) {
        golem.setup(attributes, rank);
        golem.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        golem.yBodyRot = yaw;
        golem.yHeadRot = yaw;
        golem.setPersistenceRequired();
        return golem;
    }

    public void setup(MagicAttribute attribute, int rank) {
        setup(List.of(attribute), rank);
    }

    /** Sets its attributes (distinct, at most three, the first its own) and its rank, and writes its book afresh. */
    public void setup(List<MagicAttribute> attributes, int rank) {
        chosen = true;
        List<MagicAttribute> distinct = attributes.stream().distinct().limit(3).toList();
        if (distinct.isEmpty()) {
            distinct = List.of(MagicAttribute.ARCANE);
        }
        entityData.set(ATTRIBUTE, distinct.get(0).ordinal());
        entityData.set(ATTRIBUTE_2, distinct.size() > 1 ? distinct.get(1).ordinal() : -1);
        entityData.set(ATTRIBUTE_3, distinct.size() > 2 ? distinct.get(2).ordinal() : -1);
        entityData.set(RANK, GolemRank.of(rank).rank());
        applyRank();
        setHealth(getMaxHealth());
        book.clear();
        book.addAll(GolemSpells.book(attributes(), rank().rank(), getUUID().getMostSignificantBits()));
        magic = null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTRIBUTE, MagicAttribute.ARCANE.ordinal());
        builder.define(ATTRIBUTE_2, -1);
        builder.define(ATTRIBUTE_3, -1);
        builder.define(RANK, GolemRank.MIN);
        builder.define(SLAM, 0);
        builder.define(CAST, 0);
        builder.define(ENRAGED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (RANK.equals(accessor)) {
            refreshDimensions();
        }
    }

    // ---- what it is ----

    /** Its own attribute: a titan's first. */
    public MagicAttribute attribute() {
        return attributeAt(entityData.get(ATTRIBUTE), MagicAttribute.ARCANE);
    }

    /** Every attribute it carries, its own first: one for a common golem, two or three for a titan. */
    public List<MagicAttribute> attributes() {
        List<MagicAttribute> out = new ArrayList<>(3);
        out.add(attribute());
        MagicAttribute second = attributeAt(entityData.get(ATTRIBUTE_2), null);
        MagicAttribute third = attributeAt(entityData.get(ATTRIBUTE_3), null);
        if (second != null && !out.contains(second)) {
            out.add(second);
        }
        if (third != null && !out.contains(third)) {
            out.add(third);
        }
        return out;
    }

    @Nullable
    private static MagicAttribute attributeAt(int index, @Nullable MagicAttribute fallback) {
        MagicAttribute[] all = MagicAttribute.values();
        return index >= 0 && index < all.length ? all[index] : fallback;
    }

    public GolemRank rank() {
        return GolemRank.of(entityData.get(RANK));
    }

    public boolean isTitan() {
        return rank().titan();
    }

    /** A titan past half its health. */
    public boolean enraged() {
        return entityData.get(ENRAGED);
    }

    public GolemNature nature() {
        return GolemNature.combined(attributes());
    }

    /** The skills it knows, by id. */
    public List<ResourceLocation> book() {
        return List.copyOf(book);
    }

    @Override
    public int enemyLevel() {
        return Math.min(GolemRank.COMMON_MAX, rank().rank());
    }

    /** The difficulty its casts are made at: its rank, so a titan's 6 and 7 are the Ascendants' own. */
    public int castDifficulty() {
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

    /** Sets every attribute the rank decides; the golem's own attributes move none of them. */
    private void applyRank() {
        GolemRank rank = rank();
        base(Attributes.MAX_HEALTH, rank.vitality());
        base(Attributes.ATTACK_DAMAGE, rank.melee());
        base(Attributes.ARMOR, rank.armor());
        base(Attributes.ARMOR_TOUGHNESS, rank.toughness());
        base(Attributes.MOVEMENT_SPEED, rank.speed());
        base(Attributes.KNOCKBACK_RESISTANCE, rank.knockbackResistance());
        base(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, rank.knockbackResistance());
        base(Attributes.SCALE, rank.scale());
        // A stride the size of the body: a titan steps over what a man must climb.
        base(Attributes.STEP_HEIGHT, 1.0D + 0.5D * (rank.scale() - 1.0D));
        base(Attributes.FOLLOW_RANGE, rank.titan() ? 64.0D : 40.0D);
        xpReward = rank.experience();
        refreshDimensions();
    }

    private void base(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** The magic it casts its book from: a pool sized by its rank, the book unlocked; rebuilt, never saved. */
    private PlayerMagicState magic() {
        if (magic == null) {
            PlayerMagicState state = new PlayerMagicState();
            int wanted = 120 + 60 * rank().rank();
            state.setClassPoolBonuses(Math.max(0, wanted - state.maxMana()), 0);
            for (ResourceLocation id : book) {
                state.unlock(id);
            }
            state.refillMana();
            magic = state;
        }
        return magic;
    }

    // ---- spawning and saving ----

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
            @Nullable SpawnGroupData data) {
        if (!chosen) {
            chooseAtRandom(difficulty);
        }
        setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** A common golem: one attribute, mostly the first two ranks, now and then a third or fourth. */
    protected void chooseAtRandom(DifficultyInstance difficulty) {
        MagicAttribute[] all = MagicAttribute.values();
        float roll = random.nextFloat() * (0.6F + 0.4F * difficulty.getSpecialMultiplier());
        int rank = roll < 0.45F ? 1 : roll < 0.75F ? 2 : roll < 0.92F ? 3 : 4;
        setup(all[random.nextInt(all.length)], rank);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Attribute", attribute().name().toLowerCase(Locale.ROOT));
        ListTag attributes = new ListTag();
        for (MagicAttribute attribute : attributes()) {
            attributes.add(StringTag.valueOf(attribute.name().toLowerCase(Locale.ROOT)));
        }
        tag.put("Attributes", attributes);
        tag.putInt("Rank", rank().rank());
        ListTag known = new ListTag();
        for (ResourceLocation id : book) {
            known.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Book", known);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        List<MagicAttribute> named = new ArrayList<>();
        if (tag.contains("Attributes", Tag.TAG_LIST)) {
            for (Tag entry : tag.getList("Attributes", Tag.TAG_STRING)) {
                MagicAttribute attribute = parse(entry.getAsString());
                if (attribute != null && !named.contains(attribute)) {
                    named.add(attribute);
                }
            }
        }
        if (named.isEmpty() && tag.contains("Attribute")) {
            MagicAttribute attribute = parse(tag.getString("Attribute"));
            if (attribute != null) {
                named.add(attribute);
            }
        }
        boolean hasRank = tag.contains("Rank");
        if (named.isEmpty() && !hasRank) {
            return;
        }
        // A summon that names them chose them; a save that held them chose them long ago.
        int rank = hasRank ? tag.getInt("Rank") : rank().rank();
        rank = clampRank(rank);
        if (named.isEmpty()) {
            named.addAll(attributes());
        }
        float health = getHealth();
        setup(named, rank);
        if (tag.contains("Book", Tag.TAG_LIST)) {
            book.clear();
            for (Tag entry : tag.getList("Book", Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
                if (id != null && MagicContent.get(id) != null) {
                    book.add(id);
                }
            }
            magic = null;
        }
        if (tag.contains("Health")) {
            setHealth(Math.min(health, getMaxHealth()));
        }
    }

    /** The ranks this kind of golem may be: 1-5 for a common golem, 6-7 for a titan. */
    protected int clampRank(int rank) {
        return Math.max(GolemRank.MIN, Math.min(GolemRank.COMMON_MAX, rank));
    }

    @Nullable
    public static MagicAttribute parse(String name) {
        for (MagicAttribute attribute : MagicAttribute.values()) {
            if (attribute.name().equalsIgnoreCase(name)) {
                return attribute;
            }
        }
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.magical.golem.named", Component.translatable("golem.magical.rank." + rank().rank()),
                attributeName(attribute()));
    }

    public static Component attributeName(MagicAttribute attribute) {
        return Component.translatable("golem.magical.attribute." + attribute.name().toLowerCase(Locale.ROOT));
    }

    public static Component signatureName(MagicAttribute attribute) {
        return Component.translatable("golem.magical.signature." + attribute.name().toLowerCase(Locale.ROOT));
    }

    // ---- the mind of it ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SlamGoal());
        goalSelector.addGoal(2, new CastGoal());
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
        // Golems are each other's allies until a Battle Wand sets two of them on each other.
        return entity instanceof GolemEntity && !com.efkrdnz.magical.battle.Feuds.feuding(this, entity)
                || super.considersEntityAsAlly(entity);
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
        int pace = enraged() ? 2 : 1;
        slamCooldown = Math.max(0, slamCooldown - pace);
        boltCooldown = Math.max(0, boltCooldown - pace);
        blinkCooldown = Math.max(0, blinkCooldown - pace);
        signatureCooldown = Math.max(0, signatureCooldown - pace);
        spellCooldown = Math.max(0, spellCooldown - pace);
        comboCooldown = Math.max(0, comboCooldown - pace);
        convergenceCooldown = Math.max(0, convergenceCooldown - pace);
        cycloneCooldown = Math.max(0, cycloneCooldown - pace);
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
                release(level);
            }
        }
        strike(level);
        drag();
        tickMagic(pace);
        if (tickCount % 20 == 0) {
            regenerate(level);
        }
        if (nature().blinks()) {
            blink(level);
        }
        if (isTitan()) {
            tickTitan(level);
        }
        tickStorm(level);
    }

    private void tickMagic(int pace) {
        if (book.isEmpty()) {
            return;
        }
        PlayerMagicState state = magic();
        if (tickCount % 20 == 0 && state.mana() < state.maxMana()) {
            state.addMana((2 + 2 * rank().rank()) * pace);
        }
        for (ResourceLocation id : state.unlockedSkills()) {
            int cooldown = state.skillCooldown(id);
            if (cooldown > 0) {
                state.setSkillCooldown(id, Math.max(0, cooldown - pace));
            }
        }
    }

    // ---- choosing what to do ----

    /**
     * What it reaches for against this target, if anything: a titan's convergence and combinations
     * first, then its signature, a skill, a bolt. A skill is cast at once (its handler has its own
     * windup); the rest set {@link #pending} and rear for {@link #CAST_TICKS}.
     */
    @Nullable
    private Move choose(ServerLevel level, LivingEntity target) {
        if (slamLeft() > 0 || castLeft() > 0) {
            return null;
        }
        double distance = distanceTo(target);
        boolean seen = getSensing().hasLineOfSight(target);
        GolemRank rank = rank();
        if (!seen || distance > rank.boltRange() + 8.0D) {
            return null;
        }
        List<MagicAttribute> attributes = attributes();
        if (isTitan()) {
            if (enraged() && convergenceCooldown == 0) {
                return Move.CONVERGENCE;
            }
            if (comboCooldown == 0) {
                return chooseCombo(level, target, attributes);
            }
        }
        if (signatureCooldown == 0 && distance <= rank.boltRange()) {
            pendingShape = attributes.get(random.nextInt(attributes.size()));
            pendingMatter = pendingShape;
            return Move.SIGNATURE;
        }
        if (spellCooldown == 0 && !book.isEmpty() && random.nextFloat() < 0.7F) {
            spellCooldown = paced(90 - 8 * (rank.rank() - 1));
            PlayerMagicState state = magic();
            MagicSkillDefinition skill = MagicMobCastingService.chooseSkill(this, state, target, castDifficulty());
            if (skill != null) {
                MagicMobCastingService.cast(this, state, skill, target, castDifficulty());
            }
            return null;
        }
        if (boltCooldown == 0 && distance > rank.slamReach() + 1.5D && distance <= rank.boltRange()) {
            return Move.BOLT;
        }
        return null;
    }

    /** A titan's combination: a fusion its attributes reach, Black Flames, or a confluence. */
    private Move chooseCombo(ServerLevel level, LivingEntity target, List<MagicAttribute> attributes) {
        List<Move> options = new ArrayList<>();
        List<ResourceLocation> fusions = new ArrayList<>();
        for (GolemSpells.Combo combo : GolemSpells.combos(attributes)) {
            for (ResourceLocation id : combo.skills()) {
                if (MagicMobCastingService.canMobUse(this, magic(), MagicContent.get(id), castDifficulty())) {
                    fusions.add(id);
                }
            }
        }
        if (!fusions.isEmpty()) {
            options.add(Move.FUSION);
            options.add(Move.FUSION);
        }
        if (GolemSpells.throwsBlackFlames(attributes)) {
            options.add(Move.BLACK_FLAMES);
            options.add(Move.BLACK_FLAMES);
        }
        if (mayRaiseCyclone(level, target)) {
            options.add(Move.CYCLONE);
            options.add(Move.CYCLONE);
            options.add(Move.CYCLONE);
        }
        options.add(Move.CONFLUENCE);
        Move move = options.get(random.nextInt(options.size()));
        switch (move) {
            case FUSION -> pendingSkill = fusions.get(random.nextInt(fusions.size()));
            case CONFLUENCE -> {
                int a = random.nextInt(attributes.size());
                int b = (a + 1 + random.nextInt(Math.max(1, attributes.size() - 1))) % attributes.size();
                pendingShape = attributes.get(a);
                pendingMatter = attributes.get(b);
            }
            default -> { }
        }
        return move;
    }

    private void begin(ServerLevel level, Move move) {
        pending = move;
        entityData.set(CAST, CAST_TICKS);
        switch (move) {
            case BOLT -> boltCooldown = paced(rank().boltCooldown());
            case SIGNATURE -> signatureCooldown = paced(signatureCooldown());
            case CONVERGENCE -> {
                convergenceCooldown = paced(CONVERGENCE_COOLDOWN);
                comboCooldown = Math.max(comboCooldown, 60);
            }
            case CYCLONE -> {
                cycloneCooldown = paced(CYCLONE_COOLDOWN);
                comboCooldown = paced(comboCooldown());
            }
            default -> comboCooldown = paced(comboCooldown());
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F + (isTitan() ? 1.0F : 0.0F), isTitan() ? 0.5F : 0.7F);
    }

    private int signatureCooldown() {
        return 200 - 15 * (rank().rank() - 1);
    }

    private int comboCooldown() {
        return rank().rank() >= GolemRank.MAX ? 130 : 160;
    }

    private int paced(int ticks) {
        return enraged() ? Math.round(ticks * ENRAGED_PACE) : ticks;
    }

    /** The windup is over: do what was called. */
    private void release(ServerLevel level) {
        Move move = pending;
        pending = null;
        LivingEntity target = getTarget();
        if (move == null || target == null || !target.isAlive()) {
            return;
        }
        switch (move) {
            case BOLT -> loose(level, target);
            case SIGNATURE -> lay(level, target, pendingShape, pendingMatter, 1.0F);
            case CONFLUENCE -> {
                announce(level, Component.translatable("golem.magical.confluence", signatureName(pendingShape), attributeName(pendingMatter)));
                lay(level, target, pendingShape, pendingMatter, 1.25F);
            }
            case BLACK_FLAMES -> {
                announce(level, SkillNames.chat(MagicContent.BLACK_FLAMES));
                throwBlackFlames(level, target);
            }
            case FUSION -> {
                MagicSkillDefinition skill = pendingSkill == null ? null : MagicContent.get(pendingSkill);
                if (skill != null) {
                    announce(level, SkillNames.chat(skill));
                    MagicMobCastingService.cast(this, magic(), skill, target, castDifficulty());
                }
            }
            case CONVERGENCE -> converge(level, target);
            case CYCLONE -> raiseCyclone(level, target);
        }
    }

    // ---- the storm (Primordial and Water) ----

    /** Ticks between two of a titan's storms; a storm lives 400 once it forms. */
    public static final int CYCLONE_COOLDOWN = 1100;
    /** How often a chaos titan's storm changes what it is made of. */
    public static final int CHAOS_TURN = 60;

    @Nullable
    public CycloneEntity storm() {
        return storm != null && storm.isAlive() ? storm : null;
    }

    private boolean mayRaiseCyclone(ServerLevel level, LivingEntity target) {
        return isTitan() && GolemSpells.raisesCyclone(attributes()) && cycloneCooldown == 0 && storm() == null
                && cycloneFoot(level, target) != null;
    }

    /** The ground under what it hunts, open to the sky; null where no storm can stand. */
    @Nullable
    private static Vec3 cycloneFoot(ServerLevel level, LivingEntity target) {
        if (level.dimensionType().hasCeiling()) {
            return null;
        }
        BlockPos floor = PrimordialService.floor(level, target.position(), 3, 16);
        if (floor == null || !PrimordialService.opensToSky(level, floor.above())) {
            return null;
        }
        return Vec3.atBottomCenterOf(floor.above());
    }

    /**
     * The real Cyclone, the one a player casts, raised under its target and steered after it: it
     * forms over its charge (the counter window), stands its life, and is made of the titan's third
     * attribute from the first ({@link GolemSpells#stormOf}). False when it could not stand.
     */
    private boolean raiseCyclone(ServerLevel level, LivingEntity target) {
        Vec3 foot = cycloneFoot(level, target);
        if (foot == null || storm() != null) {
            return false;
        }
        CycloneEntity raised = CycloneEntity.create(this, MagicContent.CYCLONE.resolve(MagicSkillTuning.DEFAULT), foot);
        if (raised == null) {
            return false;
        }
        StormElement element = GolemSpells.stormOf(attributes());
        stormTurns = 0;
        raised.infuse(element == null ? GolemSpells.chaosStorm(getUUID().getLeastSignificantBits(), 0) : element,
                GolemSpells.STORM_STACKS);
        level.addFreshEntity(raised);
        storm = raised;
        announce(level, raised.state().calm() ? SkillNames.chat(MagicContent.CYCLONE)
                : Component.translatable("golem.magical.storm", SkillNames.chat(MagicContent.CYCLONE),
                        Component.translatable(raised.state().element().key()).withColor(raised.state().element().color())));
        return true;
    }

    /** A chaos titan's storm will not keep one element. */
    private void tickStorm(ServerLevel level) {
        CycloneEntity live = storm();
        if (live == null) {
            storm = null;
            return;
        }
        if (live.phase() == CycloneEntity.FORMED && GolemSpells.stormOf(attributes()) == null
                && (live.timelineTick() - live.phaseAt()) / CHAOS_TURN > stormTurns) {
            stormTurns++;
            StormElement next = GolemSpells.chaosStorm(getUUID().getLeastSignificantBits(), stormTurns);
            live.infuse(next, GolemSpells.STORM_STACKS);
            com.efkrdnz.magical.magic.skill.water.CycloneSkill.fedCue(level, live.state(), live.position().add(0.0D, 2.0D, 0.0D));
        }
    }

    /** The moves {@link #call} takes, by name. */
    public static final List<String> CALLS = List.of("slam", "bolt", "signature", "confluence", "black_flames", "fusion", "convergence", "cyclone");

    /**
     * Makes it do one move now at its current target, whatever its clocks say: for tests, captures
     * and {@code /magical-debug golem call}. False when it has no target, is busy, or cannot do that
     * (a fusion or Black Flames its attributes do not reach, a titan's move on a common golem).
     */
    public boolean call(String name) {
        LivingEntity target = getTarget();
        if (!(level() instanceof ServerLevel level) || target == null || !target.isAlive()) {
            return false;
        }
        // A call is a debug order: whatever it was rearing for is dropped, not waited for.
        entityData.set(SLAM, 0);
        entityData.set(CAST, 0);
        pending = null;
        List<MagicAttribute> attributes = attributes();
        switch (name) {
            case "slam" -> {
                beginSlam();
                return true;
            }
            case "bolt" -> begin(level, Move.BOLT);
            case "signature" -> {
                pendingShape = attributes.get(random.nextInt(attributes.size()));
                pendingMatter = pendingShape;
                begin(level, Move.SIGNATURE);
            }
            case "confluence" -> {
                if (attributes.size() < 2) {
                    return false;
                }
                pendingShape = attributes.get(0);
                pendingMatter = attributes.get(1);
                begin(level, Move.CONFLUENCE);
            }
            case "black_flames" -> {
                if (!GolemSpells.throwsBlackFlames(attributes)) {
                    return false;
                }
                begin(level, Move.BLACK_FLAMES);
            }
            case "fusion" -> {
                List<ResourceLocation> fusions = GolemSpells.combos(attributes).stream().flatMap(c -> c.skills().stream()).toList();
                if (fusions.isEmpty() || !isTitan()) {
                    return false;
                }
                pendingSkill = fusions.get(random.nextInt(fusions.size()));
                begin(level, Move.FUSION);
            }
            case "convergence" -> {
                if (!isTitan()) {
                    return false;
                }
                begin(level, Move.CONVERGENCE);
            }
            case "cyclone" -> {
                // a call forgets the clock, never the rule: Primordial and Water, sky, one storm at a time
                cycloneCooldown = 0;
                if (!mayRaiseCyclone(level, target)) {
                    return false;
                }
                begin(level, Move.CYCLONE);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---- patterns ----

    /**
     * Lays {@code shape}'s signature pattern at the target in {@code matter}'s blasts: a golem's own
     * signature when the two are the same, a titan's confluence when they are not. Every strike is
     * marked on the ground the moment it is laid, so it can be read and stepped out of.
     */
    private void lay(ServerLevel level, LivingEntity target, MagicAttribute shape, MagicAttribute matter, float weight) {
        GolemSignature signature = GolemSignature.of(shape);
        double[] from = {getX(), getY(), getZ()};
        double[] to = {target.getX(), target.getY(), target.getZ()};
        long seed = getUUID().getLeastSignificantBits() ^ level.getGameTime();
        List<GolemSignature.Strike> pattern = signature.pattern(from, to, getBbWidth() * 0.5F, seed);
        boolean chaos = matter == MagicAttribute.CHAOS;
        for (GolemSignature.Strike strike : pattern) {
            MagicAttribute attribute = chaos ? shuffled() : matter;
            Vec3 at = ground(level, new Vec3(strike.x(), strike.y(), strike.z()));
            BlastSpec spec = strikeSpec(attribute, signature.share() * strike.weight() * weight);
            strikes.add(new Pending(at, tickCount + strike.delay(), spec));
            mark(level, attribute, at, spec.radius());
        }
        if (signature.shape() == GolemSignature.Shape.MAW) {
            mawTarget = target.getId();
            mawUntil = tickCount + signature.gap();
        }
        level.playSound(null, getX(), getY(), getZ(), boltSound(shape), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    /** A titan's second-phase ultimate: every attribute's nova on its target at once. */
    private void converge(ServerLevel level, LivingEntity target) {
        announce(level, Component.translatable("golem.magical.convergence"));
        List<MagicAttribute> attributes = attributes();
        Vec3 centre = ground(level, target.position());
        for (int i = 0; i < attributes.size(); i++) {
            double a = Mth.TWO_PI * i / attributes.size();
            double r = attributes.size() == 1 ? 0.0D : 1.5D;
            Vec3 at = centre.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
            BlastSpec spec = strikeSpec(attributes.get(i), 2.0F);
            strikes.add(new Pending(at, tickCount + 20, spec));
            mark(level, attributes.get(i), at, spec.radius());
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    /** A strike of a pattern: a bolt's blast scaled by its weight, never digging. */
    private BlastSpec strikeSpec(MagicAttribute attribute, float weight) {
        BlastSpec bolt = rank().bolt(attribute);
        float scale = Math.max(0.3F, weight);
        return new BlastSpec(attribute, bolt.power() * scale * 2.0F, bolt.radius() * (0.8F + 0.6F * scale),
                0.0F, bolt.visualSize() * (0.8F + scale));
    }

    /** Sets off every strike that is due. */
    private void strike(ServerLevel level) {
        if (strikes.isEmpty()) {
            return;
        }
        for (Iterator<Pending> it = strikes.iterator(); it.hasNext();) {
            Pending pending = it.next();
            if (pending.due() <= tickCount) {
                it.remove();
                MagicExplosionService.explode(level, pending.at(), pending.spec(), this, 1);
            }
        }
    }

    /** A maw drags its target in through the windup. */
    private void drag() {
        if (mawTarget < 0) {
            return;
        }
        if (tickCount > mawUntil) {
            mawTarget = -1;
            return;
        }
        Entity body = level().getEntity(mawTarget);
        if (!(body instanceof LivingEntity living) || !living.isAlive()) {
            mawTarget = -1;
            return;
        }
        Vec3 toward = position().subtract(living.position());
        double distance = toward.length();
        if (distance < getBbWidth() * 0.5D + 1.5D) {
            return;
        }
        double resist = 1.0D - Mth.clamp(living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
        Vec3 pull = toward.scale(MAW_PULL * resist / distance).add(0.0D, 0.04D * resist, 0.0D);
        KinesisService.impel(living, living.getDeltaMovement().scale(0.6D).add(pull));
        if (level() instanceof ServerLevel server && tickCount % 2 == 0) {
            server.sendParticles(ParticleTypes.SCULK_SOUL, living.getX(), living.getY(0.5D), living.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.02D);
        }
    }

    /** The point on the ground under {@code at}, or {@code at} when there is none near. */
    private Vec3 ground(ServerLevel level, Vec3 at) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0.0D, 4.0D, 0.0D), at.subtract(0.0D, 10.0D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().add(0.0D, 0.25D, 0.0D) : at;
    }

    /** A ring of the attribute's matter where a strike will fall: the warning. */
    private static void mark(ServerLevel level, MagicAttribute attribute, Vec3 at, float radius) {
        ParticleOptions particle = particleOf(attribute);
        int points = 10;
        double r = Math.max(0.8D, radius * 0.5D);
        for (int i = 0; i < points; i++) {
            double a = Mth.TWO_PI * i / points;
            level.sendParticles(particle, at.x + Math.cos(a) * r, at.y + 0.1D, at.z + Math.sin(a) * r, 1, 0.0D, 0.05D, 0.0D, 0.0D);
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
        slamCooldown = paced(rank.slamCooldown());
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, isTitan() ? 2.5F : 1.2F,
                Math.max(0.35F, 0.6F + 0.08F * (GolemRank.COMMON_MAX - rank.rank())));
    }

    /** The ground at its fists goes: one blast a fist, in a titan's attributes in turn. */
    private void landSlam(ServerLevel level) {
        List<MagicAttribute> attributes = attributes();
        // A titan's slam is a full blow of each of its attributes, a little less than whole so three
        // at once is a boss's blow and not three of them.
        float share = attributes.size() == 1 ? 1.0F : TITAN_SLAM_SHARE;
        Vec3 forward = Vec3.directionFromRotation(0.0F, yBodyRot);
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        for (int i = 0; i < attributes.size(); i++) {
            BlastSpec spec = rank().slam(attributes.get(i), griefing(level));
            spec = new BlastSpec(spec.attribute(), spec.power() * might(level) * share, spec.radius(),
                    i == 0 ? spec.destruction() : 0.0F, spec.visualSize());
            double across = attributes.size() == 1 ? 0.0D : (i - (attributes.size() - 1) * 0.5D) * getBbWidth() * 0.45D;
            Vec3 at = position().add(forward.scale(getBbWidth() * 0.6D)).add(side.scale(across)).add(0.0D, 0.3D, 0.0D);
            MagicExplosionService.explode(level, at, spec, this);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, isTitan() ? 3.0F : 1.5F, 0.5F);
    }

    // ---- the bolts ----

    private void loose(ServerLevel level, LivingEntity target) {
        GolemRank rank = rank();
        GolemNature nature = nature();
        List<MagicAttribute> attributes = attributes();
        Vec3 from = new Vec3(getX(), getY() + getBbHeight() * 0.72D, getZ());
        Vec3 aim = target.getBoundingBox().getCenter().subtract(from).normalize();
        int count = Math.max(1, nature.volley()) + (isTitan() ? attributes.size() - 1 : 0);
        for (int i = 0; i < count; i++) {
            float turn = (i - (count - 1) * 0.5F) * GolemNature.VOLLEY_SPREAD;
            Vec3 dir = aim.yRot(turn * Mth.DEG_TO_RAD);
            MagicAttribute attribute = attributes.size() > 1 ? attributes.get(i % attributes.size())
                    : nature.shuffles() ? shuffled() : attribute();
            GolemBoltEntity bolt = GolemBoltEntity.make(level, this, attribute, rank.bolt(attribute), from.add(dir.scale(getBbWidth() * 0.6D)),
                    dir.scale(rank.boltSpeed()));
            level.addFreshEntity(bolt);
        }
        level.playSound(null, getX(), getY(), getZ(), boltSound(attribute()), SoundSource.HOSTILE, 1.0F, 0.8F + random.nextFloat() * 0.3F);
    }

    /** Chaos: an attribute of its own choosing, never Chaos, never the one before. */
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

    private static SoundEvent boltSound(MagicAttribute attribute) {
        return switch (attribute) {
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case WATER -> SoundEvents.DROWNED_SHOOT;
            case DARK, ELDRITCH -> SoundEvents.WITHER_SHOOT;
            case WIND -> SoundEvents.BREEZE_SHOOT;
            default -> SoundEvents.EVOKER_CAST_SPELL;
        };
    }

    /** Fire and Dark together throw Black Flames' cast: the real projectile, owned by the titan. */
    private void throwBlackFlames(ServerLevel level, LivingEntity target) {
        Vec3 from = new Vec3(getX(), getY() + getBbHeight() * 0.72D, getZ());
        Vec3 aim = target.getEyePosition().subtract(from);
        lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        BlackFlameProjectileEntity flames = new BlackFlameProjectileEntity(level, this, MagicContent.BLACK_FLAMES_CAST.resolve(MagicSkillTuning.DEFAULT));
        double speed = flames.getDeltaMovement().length();
        Vec3 dir = aim.lengthSqr() < 1.0E-6D ? getLookAngle() : aim.normalize();
        flames.setPos(from.add(dir.scale(getBbWidth() * 0.6D)));
        flames.setDeltaMovement(dir.scale(speed));
        level.addFreshEntity(flames);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.4F, 0.5F);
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
            for (MagicAttribute attribute : attributes()) {
                carry(living, attribute);
            }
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

    /** What its blow leaves on a body: each attribute's blast affliction, at half its time. */
    private void carry(LivingEntity body, MagicAttribute attribute) {
        BlastNature blast = BlastNature.of(attribute);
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
            amount *= GolemResistance.factor(attributes(), GolemDamage.attributeOf(source)) / rank().fortitude();
        }
        return super.hurtServer(level, source, amount);
    }

    /**
     * The wind round a Wind golem turns an arrow or a thrown thing aside before it lands, and it is the
     * golem's from then on ({@code GolemEvents} cancels the impact). A golem's own bolts are magic,
     * not thrown things, and fly through; a verse or a blast is no projectile and never asks.
     */
    public boolean turnsAside(net.minecraft.world.entity.projectile.Projectile shot) {
        if (!nature().deflects() || !(level() instanceof ServerLevel level) || shot instanceof GolemBoltEntity) {
            return false;
        }
        if (shot.getOwner() == this) {
            // Already turned: still inside the body the tick after, it passes through rather than land.
            return true;
        }
        shot.deflect(net.minecraft.world.entity.projectile.ProjectileDeflection.REVERSE, this, this, false);
        level.sendParticles(ParticleTypes.GUST, shot.getX(), shot.getY(), shot.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.BREEZE_DEFLECT, SoundSource.HOSTILE, 1.0F, 1.0F);
        return true;
    }

    private void regenerate(ServerLevel level) {
        if (getHealth() >= getMaxHealth() || !isAlive()) {
            return;
        }
        for (MagicAttribute attribute : attributes()) {
            boolean holds = switch (GolemNature.of(attribute).regen()) {
                case WATER -> isInWaterOrRain();
                case DAYLIGHT -> level.isDay() && level.canSeeSky(blockPosition().above((int) Math.ceil(getBbHeight())));
                case DARKNESS -> level.getMaxLocalRawBrightness(blockPosition()) < GolemNature.DARK_BELOW;
                case KILLS, NONE -> false;
            };
            if (holds) {
                heal(getMaxHealth() * GolemNature.REGEN_SHARE);
                return;
            }
        }
    }

    /** A soul golem drinks what dies near it; {@code GolemEvents} calls this. */
    public void fed() {
        boolean drinks = attributes().stream().anyMatch(a -> GolemNature.of(a).regen() == GolemNature.Regen.KILLS);
        if (drinks && isAlive()) {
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
            blinkCooldown = paced(GolemNature.BLINK_COOLDOWN);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + getBbHeight() * 0.5D, from.z, 24, 0.4D, getBbHeight() * 0.3D, 0.4D, 0.05D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + getBbHeight() * 0.5D, getZ(), 24, 0.4D, getBbHeight() * 0.3D, 0.4D, 0.05D);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
        } else {
            blinkCooldown = 20;
        }
    }

    // ---- a titan ----

    private void tickTitan(ServerLevel level) {
        ServerBossEvent event = bar();
        event.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        if (!enraged() && getHealth() <= getMaxHealth() * ENRAGE_AT && isAlive()) {
            entityData.set(ENRAGED, true);
            convergenceCooldown = 0;
            event.setDarkenScreen(true);
            announce(level, Component.translatable("golem.magical.enraged"));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
    }

    private ServerBossEvent bar() {
        if (bar == null) {
            bar = new ServerBossEvent(getDisplayName(), barColor(attribute()), BossEvent.BossBarOverlay.NOTCHED_10);
            bar.setPlayBossMusic(true);
        }
        return bar;
    }

    private static BossEvent.BossBarColor barColor(MagicAttribute attribute) {
        return switch (attribute) {
            case FIRE, BLOOD -> BossEvent.BossBarColor.RED;
            case WATER, ARCANE, SOUL, SPATIAL -> BossEvent.BossBarColor.BLUE;
            case DIVINE, PRIMORDIAL -> BossEvent.BossBarColor.YELLOW;
            case DARK -> BossEvent.BossBarColor.PURPLE;
            case CHAOS -> BossEvent.BossBarColor.PINK;
            case ELDRITCH -> BossEvent.BossBarColor.GREEN;
            case SWORD, WIND -> BossEvent.BossBarColor.WHITE;
        };
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isTitan()) {
            bar().addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bar != null) {
            bar.removePlayer(player);
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (bar != null) {
            bar.setName(getDisplayName());
        }
    }

    /** Tells every player near what a titan calls, on their action bar. */
    private void announce(ServerLevel level, Component move) {
        Component line = Component.translatable("golem.magical.calls", getDisplayName(), move);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) <= ANNOUNCE_REACH * ANNOUNCE_REACH) {
                player.displayClientMessage(line, true);
            }
        }
    }

    // ---- its end ----

    @Override
    public void die(DamageSource source) {
        boolean first = !dead && !isRemoved();
        super.die(source);
        if (first && level() instanceof ServerLevel level) {
            strikes.clear();
            List<MagicAttribute> attributes = attributes();
            Vec3 centre = getBoundingBox().getCenter();
            for (int i = 0; i < attributes.size(); i++) {
                BlastSpec spec = rank().death(attributes.get(i), griefing(level));
                // Only the first digs: three craters on one spot is one crater three times as deep.
                if (i > 0) {
                    spec = new BlastSpec(spec.attribute(), spec.power(), spec.radius(), 0.0F, spec.visualSize());
                }
                double a = Mth.TWO_PI * i / attributes.size();
                double r = attributes.size() == 1 ? 0.0D : getBbWidth() * 0.4D;
                MagicExplosionService.explode(level, centre.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r), spec, this);
            }
            if (bar != null) {
                bar.removeAllPlayers();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (bar != null) {
            bar.removeAllPlayers();
        }
        // a titan taken away by a command takes its storm with it; one that dies leaves it raging
        if (reason == RemovalReason.DISCARDED && storm() != null) {
            storm.discard();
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
    protected float getSoundVolume() {
        return isTitan() ? 2.5F : 1.0F;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, isTitan() ? 2.0F : 1.0F, Math.max(0.3F, 0.8F - 0.08F * (rank().rank() - 1)));
    }

    // ---- what it gives off ----

    private void ambience() {
        if (random.nextInt(isTitan() ? 1 : 3) != 0) {
            return;
        }
        List<MagicAttribute> attributes = attributes();
        MagicAttribute attribute = attributes.get(random.nextInt(attributes.size()));
        double x = getX() + (random.nextDouble() - 0.5D) * getBbWidth();
        double y = getY() + getBbHeight() * (0.35D + random.nextDouble() * 0.5D);
        double z = getZ() + (random.nextDouble() - 0.5D) * getBbWidth();
        level().addParticle(particleOf(attribute), x, y, z, 0.0D, 0.02D, 0.0D);
    }

    static ParticleOptions particleOf(MagicAttribute attribute) {
        return switch (attribute) {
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
            case WIND -> ParticleTypes.GUST;
        };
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

    /** Stops and rears while what it called gathers: bolts, a signature, a titan's combination. */
    private final class CastGoal extends Goal {
        @Nullable
        private Move chosen;

        CastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            chosen = choose(level, target);
            return chosen != null;
        }

        @Override
        public boolean canContinueToUse() {
            return castLeft() > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            if (chosen != null && level() instanceof ServerLevel level) {
                begin(level, chosen);
            }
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

    /** Rank 1 to 7 as lang keys: {@code golem.magical.rank.<n>}. */
    public static Component rankName(int rank) {
        return Component.translatable("golem.magical.rank." + GolemRank.of(rank).rank());
    }
}
