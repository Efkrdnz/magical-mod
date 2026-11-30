package com.efkrdnz.magical.entity.primordial;

import com.efkrdnz.magical.entity.apex.CatastropheEntity;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.SkillPerks;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.CatastropheTimeline;
import com.efkrdnz.magical.magic.primordial.PrimordialBudget;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialLive;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.PrimordialUnnaming;
import com.efkrdnz.magical.magic.primordial.law.DoomLaw;
import com.efkrdnz.magical.magic.primordial.law.PrimordialLaw;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import com.efkrdnz.magical.magic.primordial.shape.DoomShape;
import com.efkrdnz.magical.magic.primordial.shape.GenesisGrove;
import com.efkrdnz.magical.magic.primordial.shape.GenesisIslands;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.efkrdnz.magical.magic.primordial.shape.SunderShape;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One Primordial cast: the six-second omen, the law, and what it leaves behind. The controller is thin
 * on purpose - it owns the timeline, the caster's root and safety, the scenario mode and the ground
 * work, and hands everything a skill actually does to that skill's {@link PrimordialLaw}.
 *
 * <p>Clients draw a cast from its synced numbers (kind, perk, radius, duration, angle, height) through
 * the skill's pure shape class, which is the same function its law runs on, and from the
 * {@linkplain #groundClock ground clock}: the tick the planned edits have actually reached, so a
 * drawing that must stand where the ground is changing (Doom's void shell) waits for a slow server
 * instead of running ahead of it.
 *
 * <p>A <b>scenario</b> cast ({@code /magical-debug scenario primordial}) is aimed at its caster: they
 * are not exempt, not rooted and not held, so the law can be felt from the receiving end.
 */
public final class PrimordialEntity extends CatastropheEntity {
    public static final int OMEN = PrimordialRules.OMEN;
    /** How long past its end a cast waits at most for a slow server to finish its ground. */
    private static final int GROUND_OVERRUN = 1200;
    private static final ResourceLocation ROOT = ResourceLocation.fromNamespaceAndPath("magical", "primordial_root");

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> PERK = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SCENARIO = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GROUND = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MARK = SynchedEntityData.defineId(PrimordialEntity.class, EntityDataSerializers.INT);

    private MagicSkillResolvedStats stats;
    private PrimordialLaw law;
    private PrimordialTerrain terrain;
    private CompletableFuture<PrimordialEdits> planning;
    private PrimordialEdits edits;
    private boolean released;
    private boolean rooted;
    private DoomShape doom;
    private MovingGround movingGround;
    private GenesisShape genesis;
    private GenesisGrove grove;
    private DeepShape deep;
    private BeforeShape before;
    private boolean movingGroundRead;
    private boolean groundPrepared;

    public PrimordialEntity(EntityType<? extends PrimordialEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Starts a cast at {@code point}: admitted by {@link ApexService}, or null when it refuses. A
     * {@code scenario} cast leaves its caster exposed.
     */
    public static PrimordialEntity create(ServerPlayer owner, MagicSkillDefinition skill, PrimordialRules.Kind kind,
            MagicSkillResolvedStats stats, Vec3 point, ResourceLocation perk, boolean scenario) {
        PrimordialEntity entity = new PrimordialEntity(MagicalEntities.PRIMORDIAL.get(), owner.level());
        entity.bind(owner, skill);
        if (scenario) {
            entity.removeExempt(owner);
        }
        entity.setPos(point);
        entity.stats = stats;
        String variant = SkillPerks.variant(perk);
        int size = stats.tuning().size();
        entity.entityData.set(KIND, kind.ordinal());
        entity.entityData.set(PERK, variant);
        entity.entityData.set(RADIUS, (float) PrimordialRules.radius(kind, variant, size));
        entity.entityData.set(DURATION, PrimordialRules.duration(kind, variant, stats.tuning().duration(), stats.tuning().speed()));
        // A Sunder scenario is cut by somebody facing the caller, so the side that lifts is theirs.
        float yaw = owner.getYRot() + (scenario && kind == PrimordialRules.Kind.SUNDER ? 180.0F : 0.0F);
        entity.entityData.set(ANGLE, yaw * (float) Math.PI / 180.0F);
        entity.entityData.set(HEIGHT, (float) PrimordialRules.height(variant, size, (int) (owner.level().getMaxY() - point.y - 2)));
        entity.entityData.set(SCENARIO, scenario);
        entity.law = entity.makeLaw();
        CatastropheTimeline timeline = new CatastropheTimeline(new CatastropheTimeline.Length("omen", OMEN),
                new CatastropheTimeline.Length("law", entity.law.length()),
                new CatastropheTimeline.Length("aftermath", entity.law.aftermath()));
        ApexCast cast = ApexService.begin(entity, owner, skill, timeline, entity.law.cap());
        if (cast == null) {
            return null;
        }
        entity.terrain = new PrimordialTerrain(owner.serverLevel(), owner, cast.terrain(), entity.law.cap()).custom(entity.law.custom());
        PrimordialUnnaming.register(entity, owner.server);
        PrimordialLive.register(entity, owner.server);
        return entity;
    }

    private PrimordialLaw makeLaw() {
        return switch (kind()) {
            case DOOM -> new DoomLaw(this);
            case DAWN -> new com.efkrdnz.magical.magic.primordial.law.DawnLaw(this);
            case SUNDER -> new com.efkrdnz.magical.magic.primordial.law.SunderLaw(this);
            case GENESIS -> new com.efkrdnz.magical.magic.primordial.law.GenesisLaw(this);
            case THE_DEEP -> new com.efkrdnz.magical.magic.primordial.law.DeepLaw(this);
            case BEFORE -> new com.efkrdnz.magical.magic.primordial.law.BeforeLaw(this);
        };
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(PERK, "");
        builder.define(RADIUS, 40.0F);
        builder.define(DURATION, 400);
        builder.define(ANGLE, 0.0F);
        builder.define(HEIGHT, 90.0F);
        builder.define(SCENARIO, false);
        builder.define(GROUND, -1);
        builder.define(MARK, -1);
    }

    public PrimordialRules.Kind kind() {
        return PrimordialRules.Kind.values()[Math.floorMod(entityData.get(KIND), PrimordialRules.Kind.values().length)];
    }

    public String perk() { return entityData.get(PERK); }
    public double radius() { return entityData.get(RADIUS); }
    public int duration() { return entityData.get(DURATION); }
    public float angle() { return entityData.get(ANGLE); }
    public double height() { return Math.max(1.0D, entityData.get(HEIGHT)); }
    public boolean scenario() { return entityData.get(SCENARIO); }
    /** The entity a Seed star follows, or -1. */
    public int mark() { return entityData.get(MARK); }
    public void setMark(int id) { entityData.set(MARK, id); }

    /**
     * Client scratch, never synced: per star, the law tick this client first saw the ground under it
     * finished, or -1. The renderer holds the void over the ground until then, so a slow server never
     * shows blocks the shell has already swallowed.
     */
    public final int[] groundSeenAt = {-1, -1, -1, -1, -1, -1, -1, -1};

    /** Seen from anywhere the cast is tracked: a star 160 blocks up is a landmark, not a mob. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 768.0D * 768.0D;
    }
    /** The cast's ground writer, for a law that changes a block outside its plan; null on a client. */
    public PrimordialTerrain terrain() { return terrain; }

    /** The server's resolved stats; null on a client. */
    public MagicSkillResolvedStats stats() { return stats; }

    /**
     * The law tick the ground has been changed through: every planned cell due at or before it has
     * been applied. -1 before the plan exists; very large once it is spent.
     */
    public int groundClock() { return entityData.get(GROUND); }

    /** Ticks since the omen ended (negative during it), at this game time. */
    public int ageAt(long gameTime) {
        return tickAt(gameTime) - OMEN;
    }

    public int age() {
        return ageAt(level().getGameTime());
    }

    /** Doom's geometry, built from the synced numbers; the same on both sides. */
    public DoomShape doom() {
        if (doom == null) {
            doom = DoomShape.of(perk(), radius(), duration(), angle());
        }
        return doom;
    }

    /** Genesis's mountain or Spire, built from the synced numbers; the same on both sides. */
    public GenesisShape genesis() {
        if (genesis == null) {
            genesis = GenesisShape.of(perk(), radius(), height(), duration(), angle());
        }
        return genesis;
    }

    /** The Deep's sea, wave or channels, built from the synced numbers; the same on both sides. */
    public DeepShape deep() {
        if (deep == null) {
            deep = DeepShape.of(perk(), radius(), duration(), angle());
        }
        return deep;
    }

    /** Before's dome and its front, built from the synced numbers; the same on both sides. */
    public BeforeShape before() {
        if (before == null) {
            before = BeforeShape.of(perk(), radius(), duration());
        }
        return before;
    }

    /** Genesis's Wildwood grove, built from the synced numbers; the same on both sides. */
    public GenesisGrove grove() {
        if (grove == null) {
            grove = GenesisGrove.of(radius(), duration(), angle());
        }
        return grove;
    }

    /** The ground this cast tears loose and moves as one body (Sunder's slab, Genesis's islands), or null; the same on both sides. */
    public MovingGround movingGround() {
        if (!movingGroundRead) {
            movingGroundRead = true;
            movingGround = switch (kind()) {
                case SUNDER -> SunderShape.of(perk(), radius(), duration(), angle());
                case GENESIS -> "archipelago".equals(perk()) ? GenesisIslands.of(radius(), angle()) : null;
                default -> null;
            };
        }
        return movingGround;
    }

    /** Whether Before's dome takes this body's name: inside it while the law holds, and not its caster. */
    public boolean suppresses(Entity body) {
        if (isRemoved() || kind() != PrimordialRules.Kind.BEFORE || body.level() != level() || exempts(body.getId())) {
            return false;
        }
        BeforeShape shape = before();
        Vec3 at = body.position().subtract(position());
        return shape.holds(age()) && shape.inside(at.x, at.y, at.z);
    }

    /** Whether this cast holds {@code body} safe from its own ground: its caster, standing in its reach. */
    public boolean guards(Entity body) {
        if (isRemoved() || scenario() || owner() != body || !exempts(body.getId())) {
            return false;
        }
        double reach = radius() * 1.5D + 16.0D;
        return body.position().subtract(position()).horizontalDistanceSqr() <= reach * reach;
    }

    @Override
    protected java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> borrowedStillOurs() {
        return law == null ? null : law.stillOurs();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected boolean counterOpen() {
        return timelineTick() < OMEN;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel server) {
            if (reason.shouldDestroy()) {
                // Before the terrain session closes (super.remove stops the cast).
                finishGround();
            }
            unroot();
            PrimordialUnnaming.forget(this, server.getServer());
            PrimordialLive.forget(this, server.getServer());
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = ApexService.cast(this);
        ServerPlayer caster = cast == null ? null : cast.player();
        if (cast == null || law == null || caster == null || !caster.isAlive() || caster.level() != level || caster.hasDisconnected()) {
            discard();
            return;
        }
        int age = age();
        if (age < 0) {
            omen(level, cast, caster, -age);
            if (age >= law.planAt()) {
                // Ground hidden under what the clients already draw may start moving inside the omen.
                if (!groundPrepared) {
                    groundPrepared = true;
                    law.prepareGround(level);
                }
                law.omenTick(level, bodies(cast, caster), age);
                groundWork(level, age);
            }
            return;
        }
        if (!released) {
            released = true;
            unroot();
            cast.counter().expire(this, level.players());
            law.begin(level);
        }
        law.tick(level, bodies(cast, caster), age);
        groundWork(level, age);
        hold(caster);
        int end = law.length() + law.aftermath();
        // A slow server can still be writing ground when the law is over; the cast waits for it rather
        // than end with ground in the air, but never for ever (the rest is finished on removal).
        if (age >= end && (groundSettled() || age >= end + GROUND_OVERRUN)) {
            discard();
        }
    }

    /** Whether every planned cell has been written, or there is nothing to write. */
    private boolean groundSettled() {
        return terrain == null || !terrain.real() || edits != null && edits.done();
    }

    /**
     * Writes at once every planned cell the law must not leave undone - ground in the air, held nowhere
     * but in the law - and drops the rest. Called when the cast ends early or the server stops; a
     * one-off hitch is the price of not losing an island.
     */
    public void finishGround() {
        if (!(level() instanceof ServerLevel) || law == null || terrain == null || !terrain.real()) {
            return;
        }
        if (edits == null && planning != null) {
            // Planned but never picked up: nothing of it has been written yet, so nothing is in the air.
            planning.cancel(false);
            return;
        }
        if (edits == null || edits.done()) {
            return;
        }
        int age = age();
        int written = edits.finish(terrain, payload -> law.finishes(payload, age));
        if (written > 0) {
            com.efkrdnz.magical.MagicalMod.LOGGER.debug("Primordial {} ended early: wrote {} cells of ground in the air", kind(), written);
        }
    }

    private void omen(ServerLevel level, ApexCast cast, ServerPlayer caster, int left) {
        if (!scenario()) {
            root(caster);
        }
        if (left % 20 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.35F);
            List<ServerPlayer> defenders = level.players().stream().filter(player -> player != caster || scenario()).toList();
            cast.counter().offer(this, defenders, position(), left);
        }
    }

    private List<LivingEntity> bodies(ApexCast cast, ServerPlayer caster) {
        AABB box = law.reach();
        List<LivingEntity> bodies = cast.victims(box);
        if (!scenario() || !box.intersects(caster.getBoundingBox()) || bodies.contains(caster)) {
            return bodies;
        }
        List<LivingEntity> withCaller = new ArrayList<>(bodies);
        withCaller.add(caster);
        return withCaller;
    }

    /** Plans the ground when the law asks, off the server thread, then applies what is due within the tick's budget. */
    private void groundWork(ServerLevel level, int age) {
        if (planning == null && age >= law.planAt() && terrain.real()) {
            planning = CompletableFuture.supplyAsync(law.planner(level), Util.backgroundExecutor());
        }
        if (edits == null && planning != null && planning.isDone()) {
            edits = planning.getNow(PrimordialEdits.EMPTY);
        }
        if (!terrain.real()) {
            // Nothing is written in this mode, so the ground is as finished as it will ever be.
            if (groundClock() != Integer.MAX_VALUE / 2) {
                entityData.set(GROUND, Integer.MAX_VALUE / 2);
            }
            return;
        }
        if (edits == null) {
            return;
        }
        long started = PrimordialBudget.now();
        edits.apply(age, terrain, PrimordialBudget::now, PrimordialBudget.deadline());
        PrimordialBudget.spend(PrimordialBudget.now() - started);
        int clock = edits.done() ? Integer.MAX_VALUE / 2 : edits.nextDue() - 1;
        if (clock != groundClock()) {
            entityData.set(GROUND, clock);
        }
    }

    /** The caster's own ground may vanish under them: they float down and the fall is forgiven. */
    private void hold(ServerPlayer caster) {
        if (!guards(caster) || caster.onGround() || caster.getDeltaMovement().y > -0.35D) {
            return;
        }
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false));
        caster.fallDistance = 0.0F;
    }

    private void root(ServerPlayer caster) {
        if (rooted) {
            return;
        }
        rooted = true;
        modifier(caster.getAttribute(Attributes.MOVEMENT_SPEED), true);
        modifier(caster.getAttribute(Attributes.JUMP_STRENGTH), true);
    }

    private void unroot() {
        if (!rooted || !(owner() instanceof LivingEntity caster)) {
            return;
        }
        rooted = false;
        modifier(caster.getAttribute(Attributes.MOVEMENT_SPEED), false);
        modifier(caster.getAttribute(Attributes.JUMP_STRENGTH), false);
    }

    private static void modifier(AttributeInstance attribute, boolean on) {
        if (attribute == null) {
            return;
        }
        if (on) {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(ROOT, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            attribute.removeModifier(ROOT);
        }
    }
}
