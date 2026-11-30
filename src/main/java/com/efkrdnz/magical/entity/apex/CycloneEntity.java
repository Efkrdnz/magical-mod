package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexCracks;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.apex.DiscRings;
import com.efkrdnz.magical.magic.apex.ErosionPlan;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.primordial.CycloneFeed;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.water.CycloneSkill;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.network.CycloneDebrisPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Cyclone: the controller of the whole cast, standing on the storm's foot.
 *
 * <p>FORMING is the held cast: while the caster holds the key the storm gathers (the foot follows the
 * crosshair for the first part of it, then locks, and the counter is offered at the touchdown); a key
 * let go, a caster gone, silenced or asleep unravels it in {@link Cyclone#DISPEL_TICKS} and leaves the
 * short cooldown, the mana spent. FORMED lasts {@link Cyclone#LIFE}: it goes where the caster looks,
 * wears every block near it through an {@link ErosionPlan} (no roof is shelter), throws what it tears
 * round its wall and back down far out, pulls, lifts and flings bodies, and eats spells.
 *
 * <p>Like Event Horizon it runs on two machines: mobs are moved here, players by their own client
 * ({@code client/apex/CycloneClient}) with the same {@link Cyclone#pull}; the server keeps the damage.
 * Never saved.
 */
public class CycloneEntity extends CatastropheEntity {
    public static final byte FORMING = 0;
    public static final byte FORMED = 1;
    public static final byte DISPELLING = 2;

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> PHASE_AT = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPIN = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ZONE = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TOP = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STACKS = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FED = SynchedEntityData.defineId(CycloneEntity.class, EntityDataSerializers.INT);

    public static final double RENDER_DISTANCE = 384.0D;
    /** How far a client looks for a storm round its own player: the widest pull and a margin. */
    public static final double CLIENT_REACH = Cyclone.PULL_R * ApexScale.RADIUS_CEILING + 2.0D;
    /** The land a BORROWED cast tore and threw comes back this long after it ends. */
    public static final int SCAR_TICKS = 600;
    private static final int STEER_EVERY = 5;
    private static final int LAND_EVERY = 10;
    private static final int ROAR_EVERY = 30;
    private static final int ORBIT_CHECK_EVERY = 2;
    private static final int ORBIT_HIT_EVERY = 10;
    private static final int FLING_EVERY = 20;
    private static final int CRUMBS_EVERY = 4;
    private static final int TEAR_SOUNDS_PER_TICK = 2;
    private static final int DEBRIS_SEND_EVERY = 2;
    private static final double MAX_EXPOSURE_TICKS = 20.0D;
    private static final double BLEND = 0.45D;
    private static final double STRIKE_REACH = 1.5D;
    private static final double GATE_MARGIN = 0.5D;
    private static final double WANDER = 0.035D;
    private static final int MET_MEMORY = 16;
    private static final float CRIMSON_HEAL = 0.2F;
    private static final double AIR_DRAG = 0.91D;
    private static final double AIR_DRAG_VERTICAL = 0.98D;

    private float damage;
    /** Infused: its element is kept whatever its owner feeds it ({@link #infuse}). */
    private boolean fixed;
    private double targetX;
    private double targetZ;
    private long seed;
    private int columnAt;
    private int torn;
    private int placed;
    private int launches;
    private int tearSounds;
    private int crumbs;
    private long peakTickNanos;
    private final ErosionPlan erosion = new ErosionPlan();
    private final List<BlockPos> touched = new ArrayList<>();
    private final List<Cyclone.Debris> debris = new ArrayList<>();
    private final List<Cyclone.Debris> fresh = new ArrayList<>();
    private final List<Integer> met = new ArrayList<>();
    private final Map<UUID, Integer> flungAt = new HashMap<>();
    private final Map<UUID, Integer> orbitHitAt = new HashMap<>();

    public CycloneEntity(EntityType<? extends CycloneEntity> type, Level level) {
        super(type, level);
    }

    /** A storm forming at {@code foot}; null when {@link ApexService} refuses it (the caster was told). */
    public static CycloneEntity create(LivingEntity caster, MagicSkillResolvedStats stats, Vec3 foot) {
        ServerLevel level = (ServerLevel) caster.level();
        CycloneEntity storm = new CycloneEntity(MagicalEntities.CYCLONE.get(), level);
        storm.setPos(foot.x, foot.y, foot.z);
        storm.damage = stats.damage();
        int speed = stats.tuning().speed();
        double zone = Cyclone.zoneScale(ApexScale.sizeFactor(stats.damage(), stats.definition().baseDamage()));
        storm.entityData.set(CHARGE, Cyclone.chargeTicks(speed));
        storm.entityData.set(SPIN, (float) Cyclone.spin(speed));
        storm.entityData.set(ZONE, (float) zone);
        storm.entityData.set(TOP, Cyclone.top(level.getMaxY()));
        storm.targetX = foot.x;
        storm.targetZ = foot.z;
        storm.seed = caster.getRandom().nextLong();
        storm.bind(caster, stats.definition());
        if (ApexService.begin(storm, caster, stats.definition(), Cyclone.TIMELINE, Cyclone.TORN_CAP + Cyclone.PLACED_CAP) == null) {
            return null;
        }
        int rings = Mth.ceil(Cyclone.SHEAR_R * zone);
        ApexService.prepare(() -> DiscRings.of(rings));
        return storm;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(PHASE, FORMING);
        builder.define(PHASE_AT, 0);
        builder.define(CHARGE, Cyclone.BASE_CHARGE);
        builder.define(SPIN, (float) Cyclone.W0);
        builder.define(ZONE, 1.0F);
        builder.define(TOP, 256);
        builder.define(ELEMENT, StormElement.DUST.ordinal());
        builder.define(STACKS, 0);
        builder.define(FED, -100);
    }

    // ------------------------------------------------------------------ synced reads

    public byte phase() { return entityData.get(PHASE); }
    /** The timeline tick the current phase began (forming at 0). */
    public int phaseAt() { return entityData.get(PHASE_AT); }
    public int chargeTicks() { return entityData.get(CHARGE); }
    public double spin() { return entityData.get(SPIN); }
    public double zone() { return entityData.get(ZONE); }
    public int top() { return entityData.get(TOP); }
    public int fedTick() { return entityData.get(FED); }

    /** From the foot to the top of the world. */
    public double height() {
        return Math.max(1.0D, top() - getY());
    }

    public CycloneFeed.State state() {
        StormElement[] all = StormElement.values();
        int ordinal = entityData.get(ELEMENT);
        StormElement element = ordinal >= 0 && ordinal < all.length ? all[ordinal] : StormElement.DUST;
        return element == StormElement.DUST ? CycloneFeed.State.CALM : new CycloneFeed.State(element, entityData.get(STACKS));
    }

    /** For tests: blocks torn and placed so far, and pieces in the air. */
    public int torn() { return torn; }
    public int placed() { return placed; }
    public int inFlight() { return debris.size(); }
    /** For the perf test: the slowest server tick this storm has taken, in nanoseconds. */
    public long peakTickNanos() { return peakTickNanos; }

    /** For tests: skips the rest of the charge and touches down now. */
    public void formNow() {
        if (level() instanceof ServerLevel level && phase() == FORMING) {
            form(level, timelineTick());
        }
    }

    /**
     * The foot a forming storm follows: under the crosshair for a player, under what a creature
     * hunts for a creature (null, and it stays put, when it hunts nothing or there is no ground).
     */
    private static Vec3 aimFoot(ServerLevel level, LivingEntity caster) {
        if (caster instanceof ServerPlayer player) {
            return CycloneSkill.aimFoot(player);
        }
        if (caster instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != null && mob.getTarget().isAlive()) {
            BlockPos floor = PrimordialService.floor(level, mob.getTarget().position(), 3, 16);
            return floor == null ? null : Vec3.atBottomCenterOf(floor.above());
        }
        return null;
    }

    /**
     * Makes the storm of an element from the start and keeps it so (a titan's third attribute): its
     * owner's spells still feed it, but only deepen that element, never change or cleanse it.
     */
    public void infuse(StormElement element, int stacks) {
        fixed = element != StormElement.DUST;
        write(element == StormElement.DUST ? CycloneFeed.State.CALM
                : new CycloneFeed.State(element, Math.max(1, Math.min(CycloneFeed.MAX_STACKS, stacks))));
    }

    private void write(CycloneFeed.State state) {
        entityData.set(ELEMENT, state.element().ordinal());
        entityData.set(STACKS, state.stacks());
        entityData.set(FED, timelineTick());
    }

    private void setPhase(byte phase, int t) {
        entityData.set(PHASE, phase);
        entityData.set(PHASE_AT, t);
    }

    // ------------------------------------------------------------------ the tick

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = ApexService.cast(this);
        if (cast == null) {
            discard();
            return;
        }
        LivingEntity caster = cast.caster();
        int t = timelineTick();
        launches = 0;
        tearSounds = 0;
        long start = System.nanoTime();
        switch (phase()) {
            case FORMING -> forming(level, cast, caster, t);
            case FORMED -> formed(level, cast, caster, t);
            default -> dispelling(level, caster, t);
        }
        peakTickNanos = Math.max(peakTickNanos, System.nanoTime() - start);
    }

    private static boolean here(LivingEntity caster, ServerLevel level) {
        return caster.isAlive() && !caster.isRemoved() && caster.level() == level;
    }

    private void forming(ServerLevel level, ApexCast cast, LivingEntity caster, int t) {
        int charge = chargeTicks();
        // a player holds the key; a creature (a golem titan) holds it for as long as it stands
        boolean let = t >= Cyclone.GRACE && caster instanceof ServerPlayer player && !HoldService.isHeldSkill(player, definition().id());
        boolean stopped = MagicStatusService.has(caster, MagicStatus.SILENCED) || MagicStatusService.has(caster, MagicStatus.ASLEEP);
        if (!here(caster, level) || let || stopped) {
            dispel(level, t);
            return;
        }
        if (t < charge * Cyclone.FOLLOW_SHARE && t % 2 == 0) {
            Vec3 foot = aimFoot(level, caster);
            if (foot != null) {
                setPos(foot.x, foot.y, foot.z);
                targetX = foot.x;
                targetZ = foot.z;
            }
        }
        if (t >= charge * (1.0D - Cyclone.COUNTER_SHARE)) {
            offerCounter(cast, t, charge);
        }
        if (t % 10 == 0) {
            level.playSound(null, getX(), getY() + 4.0D, getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS,
                    2.5F, (float) (0.4D + 0.8D * t / Math.max(1, charge)));
        }
        if (t >= charge) {
            form(level, t);
        }
    }

    private void offerCounter(ApexCast cast, int t, int charge) {
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : cast.victims(zoneBox())) {
            if (body instanceof ServerPlayer player) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position(), Math.max(1, charge - t));
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        int charge = chargeTicks();
        return phase() == FORMING && t >= charge * (1.0D - Cyclone.COUNTER_SHARE) && t < charge;
    }

    private void form(ServerLevel level, int t) {
        setPhase(FORMED, t);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 6.0F, 0.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 5.0F, 0.4F);
        ApexQuake.shake(level, position(), 0.6D, 96.0D, 30);
    }

    private void dispel(ServerLevel level, int t) {
        setPhase(DISPELLING, t);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, getX(), getY() + 4.0D, getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.5F, 1.2F);
    }

    private void dispelling(ServerLevel level, LivingEntity caster, int t) {
        if (t < phaseAt() + Cyclone.DISPEL_TICKS) {
            return;
        }
        if (here(caster, level) && caster instanceof ServerPlayer player) {
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            state.setSkillCooldown(definition().id(), Cyclone.DISPEL_COOLDOWN);
        }
        discard();
    }

    private void formed(ServerLevel level, ApexCast cast, LivingEntity caster, int t) {
        int age = t - phaseAt();
        if (age >= Cyclone.LIFE) {
            level.playSound(null, getX(), getY() + 4.0D, getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 3.0F, 1.4F);
            discard();
            return;
        }
        if (here(caster, level) && age % STEER_EVERY == 0) {
            steer(level, caster);
        }
        drift(level, age);
        if (age % LAND_EVERY == 0) {
            CycloneFeed.State now = state();
            CycloneFeed.State landed = CycloneFeed.land(now, CycloneSkill.ground(level, blockPosition()));
            if (landed != now) {
                write(landed);
                CycloneSkill.fedCue(level, landed, position().add(0.0D, 1.0D, 0.0D));
            }
        }
        gate(level, caster);
        bodies(level, cast, caster, age);
        terrain(level, cast.terrain(), t);
        debris(level, cast, caster, t);
        if (age % Cyclone.lightningEvery(state().stacks()) == 0) {
            lightning(level);
        }
        if (age % ROAR_EVERY == 0) {
            level.playSound(null, getX(), getY() + 6.0D, getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 5.0F,
                    0.4F + 0.05F * state().stacks());
        }
        if (age % DEBRIS_SEND_EVERY == 0) {
            sendDebris();
        }
    }

    // ------------------------------------------------------------------ steering

    /** Where the owner looks is where the storm goes; an owner who left keeps the last heading. */
    private void steer(ServerLevel level, LivingEntity caster) {
        if (!(caster instanceof Player) && caster instanceof net.minecraft.world.entity.Mob mob) {
            // a creature steers at what it hunts, and lets the storm wander when it hunts nothing
            LivingEntity prey = mob.getTarget();
            if (prey != null && prey.isAlive() && prey.level() == level) {
                targetX = prey.getX();
                targetZ = prey.getZ();
            }
            return;
        }
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(Cyclone.STEER_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, caster));
        Vec3 target = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
        targetX = target.x;
        targetZ = target.z;
    }

    private void drift(ServerLevel level, int age) {
        double dx = targetX - getX();
        double dz = targetZ - getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double step = Math.min(dist, Cyclone.DRIFT);
        double nx = getX();
        double nz = getZ();
        if (dist > 1.0E-3D) {
            nx += dx / dist * step;
            nz += dz / dist * step;
        }
        // a storm never stands still: a slow wander round wherever it is going
        double wander = age * 0.11D + (seed & 0xFFFF);
        nx += Math.cos(wander) * WANDER;
        nz += Math.sin(wander * 1.3D) * WANDER;
        BlockPos floor = PrimordialService.floor(level, new Vec3(nx, getY(), nz), 3, 8);
        double ny = floor != null ? floor.getY() + 1.0D : Math.max(level.getMinY() + 1.0D, getY() - 0.3D);
        setPos(nx, ny, nz);
    }

    // ------------------------------------------------------------------ the gate

    /** Swallow or dispel whatever magic is thrown into the funnel. */
    private void gate(ServerLevel level, LivingEntity caster) {
        double height = height();
        double r = Cyclone.CROWN_R + GATE_MARGIN;
        AABB box = new AABB(getX() - r, getY() - 1.0D, getZ() - r, getX() + r, getY() + height, getZ() + r);
        CycloneFeed.State state = state();
        for (Entity e : Bodies.around(level, this, box, e -> !(e instanceof LivingEntity) && !(e instanceof CatastropheEntity)
                && e.isAlive() && PrimordialService.spellLike(e))) {
            if (e.isRemoved()) {
                continue;
            }
            double dx = e.getX() - getX();
            double dy = e.getY() - getY();
            double dz = e.getZ() - getZ();
            double wall = Cyclone.radiusAt(Math.max(0.0D, dy), height) + GATE_MARGIN;
            if (dy < -1.0D || dy > height || dx * dx + dz * dz > wall * wall) {
                continue;
            }
            PrimordialService.Caught caught = PrimordialService.read(e);
            if (caught == null || !PrimordialService.inFlight(e, caught.owner())) {
                continue;
            }
            if (PrimordialService.sameOwner(caught.owner(), caster)) {
                if (!caught.magic()) {
                    continue; // the owner's own arrows fly through
                }
                StormElement fed = StormElement.fed(caught.skill().school(), caught.skill().id().getPath(), caught.frost());
                PrimordialService.quell(e);
                if (fixed && fed != state.element()) {
                    continue; // swallowed, but an infused storm keeps what it was made of
                }
                state = CycloneFeed.swallow(state, fed);
                write(state);
                CycloneSkill.fedCue(level, state, e.position());
                CycloneSkill.tell(caster, state);
            } else if (!caught.magic() && e instanceof Projectile projectile) {
                // a real arrow or trident is somebody's item: thrown back out once, and the storm
                // owner's after, so it flies through on the way out
                if (remember(e.getId())) {
                    MagicCounterService.spawnClash(level, e.position(), 0xFFFFFF, state.element().color());
                    projectile.deflect(ProjectileDeflection.REVERSE, this, caster, false);
                }
            } else {
                int incoming = caught.skill() != null ? caught.skill().color() : 0xFFFFFF;
                MagicCounterService.spawnClash(level, e.position(), incoming, state.element().color());
                PrimordialService.quell(e);
            }
        }
    }

    /** True the first time this storm meets that entity. */
    private boolean remember(int id) {
        if (met.contains(id)) {
            return false;
        }
        if (met.size() >= MET_MEMORY) {
            met.remove(0);
        }
        met.add(id);
        return true;
    }

    // ------------------------------------------------------------------ bodies

    /** The pull's whole volume, snapped so the cast's five-tick body scan is reused while the foot drifts. */
    private AABB zoneBox() {
        double r = Cyclone.PULL_R * zone() + 4.0D;
        double cx = Math.floor(getX() / 4.0D) * 4.0D;
        double cz = Math.floor(getZ() / 4.0D) * 4.0D;
        double cy = Math.floor(getY() / 4.0D) * 4.0D;
        return new AABB(cx - r, cy - Cyclone.BELOW_FOOT - 4.0D, cz - r, cx + r, Math.max(cy + 1.0D, top()), cz + r);
    }

    private static final int WIND = com.efkrdnz.magical.magic.physics.SpellNature.WIND.bit();

    private void bodies(ServerLevel level, ApexCast cast, LivingEntity caster, int age) {
        double height = height();
        double zone = zone();
        double pullR = Cyclone.PULL_R * zone;
        double shearR = Cyclone.SHEAR_R * zone;
        CycloneFeed.State state = state();
        StormElement element = state.element();
        float potency = CycloneFeed.potency(state.stacks());
        float base = damage * element.damage() * potency;
        boolean pulse = age % Cyclone.PULSE == 0;
        boolean rooted = false;
        for (LivingEntity body : cast.victims(zoneBox())) {
            if (!body.isAlive() || body.level() != level || spared(body)) {
                continue;
            }
            // Wind is air: a body in a vacuum is neither pulled nor flung nor torn.
            if (com.efkrdnz.magical.magic.physics.SpaceMagic.onBody(body, caster, WIND) <= 0.0D) {
                continue;
            }
            double dx = body.getX() - getX();
            double dy = body.getY() - getY();
            double dz = body.getZ() - getZ();
            double r = Math.sqrt(dx * dx + dz * dz);
            if (r > pullR || dy < -Cyclone.BELOW_FOOT) {
                continue;
            }
            double eye = Cyclone.radiusAt(Math.max(0.0D, dy), height) * zone + Cyclone.MAW_MARGIN;
            boolean inEye = r <= eye;
            boolean holdable = !body.getType().is(Tags.EntityTypes.BOSSES);
            if (holdable && inEye && Cyclone.inThrowBand(dy)) {
                Integer last = flungAt.get(body.getUUID());
                if (last == null || age - last >= FLING_EVERY) {
                    flungAt.put(body.getUUID(), age);
                    if (!(body instanceof Player)) {
                        double[] f = Cyclone.fling(dx, dz);
                        body.setDeltaMovement(f[0], f[1], f[2]);
                        body.hasImpulse = true;
                    }
                    strike(level, caster, body, (float) (base * Cyclone.FLING_SHARE));
                }
            } else if (holdable && !(body instanceof Player)) {
                double[] want = Cyclone.pull(dx, dy, dz, zone);
                Vec3 v = body.getDeltaMovement();
                double vy = want[1] > 0.0D ? Math.max(v.y, want[1]) : v.y;
                body.setDeltaMovement(v.x + (want[0] - v.x) * BLEND, vy, v.z + (want[2] - v.z) * BLEND);
                body.hasImpulse = true;
                carryIfWillless(body);
            }
            if (inEye) {
                body.resetFallDistance();
            }
            if (!pulse) {
                continue;
            }
            if (inEye) {
                float dealt = base * (float) Cyclone.EYE_SHARE;
                if (element == StormElement.RADIANT && body.getType().is(EntityTypeTags.UNDEAD)) {
                    dealt *= 2.0F;
                }
                strike(level, caster, body, dealt);
                rooted = touch(body, caster, element, state.stacks(), potency, dealt, rooted);
            } else if (r <= shearR) {
                strike(level, caster, body, base * (float) Cyclone.SHEAR_SHARE);
            }
        }
    }

    private boolean spared(LivingEntity body) {
        return body instanceof Player player && (player.isSpectator() || exempts(player.getId()));
    }

    /** What the element does to a body in the eye; returns whether Deep has rooted one this pulse. */
    private boolean touch(LivingEntity body, LivingEntity caster, StormElement element, int stacks, float potency, float dealt, boolean rooted) {
        int ticks = Math.round(60 * potency);
        switch (element) {
            case EMBER -> body.igniteForSeconds(3.0F * potency);
            case TIDE -> {
                body.clearFire();
                body.setAirSupply(Math.max(-19, body.getAirSupply() - Math.round(60 * potency)));
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0));
            }
            case FROST -> {
                body.setTicksFrozen(Math.min(body.getTicksRequiredToFreeze() + 80, body.getTicksFrozen() + Math.round(50 * potency)));
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
            }
            case RADIANT -> body.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0));
            case BLIGHT -> body.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, Math.max(0, stacks - 1)));
            case CRIMSON -> {
                if (caster.isAlive()) {
                    caster.heal(dealt * CRIMSON_HEAL);
                }
            }
            case ARCANE -> {
                for (MobEffectInstance effect : List.copyOf(body.getActiveEffects())) {
                    if (effect.getEffect().value().isBeneficial()) {
                        body.removeEffect(effect.getEffect());
                    }
                }
            }
            case DEEP -> {
                if (!rooted) {
                    MagicStatusService.apply(body, MagicStatus.ROOTED, Math.round(20 * potency), skillId(), caster);
                    return true;
                }
            }
            default -> {
            }
        }
        return rooted;
    }

    /** Clears the hurt cooldown first, so two of the storm's hits in one tick both land. */
    private void strike(ServerLevel level, LivingEntity caster, LivingEntity body, float amount) {
        if (amount <= 0.0F || !body.isAlive()) {
            return;
        }
        body.invulnerableTime = 0;
        SkillTargets.hurt(level, caster, body, amount, skillId());
    }

    /** A mob with no AI never spends a velocity written on it, so it is carried here (see Event Horizon). */
    private static void carryIfWillless(LivingEntity body) {
        if (body.isControlledByLocalInstance() || body.getControllingPassenger() != null) {
            return;
        }
        Vec3 v = body.getDeltaMovement();
        body.move(MoverType.SELF, v);
        body.setDeltaMovement(v.x * AIR_DRAG, v.y * AIR_DRAG_VERTICAL, v.z * AIR_DRAG);
    }

    // ------------------------------------------------------------------ terrain

    /**
     * The next columns of the shear disc round the current foot are worn: the maw (inside the funnel
     * and a margin) every solid block down to below the foot at the axis and three deep at its rim,
     * the shear band the top of the ground and four under it, wearing less toward its edge. Exposure
     * is the time since the column was last read, so the wear rate does not depend on the disc's size.
     * Worn-through cells are carved nearest the top first, so roofs go first.
     */
    private void terrain(ServerLevel level, ApexTerrain terrain, int t) {
        double shearR = Cyclone.SHEAR_R * zone();
        DiscRings rings = DiscRings.of(Mth.ceil(shearR));
        int n = rings.size();
        double cycle = Math.min(MAX_EXPOSURE_TICKS, n / (double) Cyclone.COLUMNS_PER_TICK);
        BlockPos foot = blockPosition();
        double height = height();
        touched.clear();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < Cyclone.COLUMNS_PER_TICK; i++) {
            int k = columnAt;
            columnAt = (columnAt + 1) % n;
            int dx = rings.dx(k);
            int dz = rings.dz(k);
            double r = Math.sqrt((double) dx * dx + (double) dz * dz);
            if (r > shearR) {
                continue;
            }
            int x = foot.getX() + dx;
            int z = foot.getZ() + dz;
            pos.set(x, foot.getY(), z);
            if (!level.isLoaded(pos)) {
                continue;
            }
            int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            double maw = Cyclone.radiusAt(Math.max(0.0D, surface - foot.getY()), height) + Cyclone.MAW_MARGIN;
            int bottom;
            double rate;
            if (r <= maw) {
                double f = r / maw;
                bottom = (int) Math.round(Mth.lerp(f, foot.getY() - Cyclone.BELOW_FOOT, surface - Cyclone.MAW_RIM_DEPTH + 1));
                rate = 1.0D;
            } else {
                double f = (r - maw) / Math.max(1.0D, shearR - maw);
                bottom = surface - Cyclone.SHEAR_WEAR_DEPTH;
                rate = Mth.lerp(f, 1.0D, Cyclone.SHEAR_EDGE_EXPOSURE);
            }
            double exposure = rate * cycle;
            for (int y = surface; y >= bottom && y >= level.getMinY(); y--) {
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity()) {
                    continue;
                }
                float hardness = state.getDestroySpeed(level, pos);
                if (hardness < 0.0F) {
                    continue;
                }
                BlockPos at = pos.immutable();
                if (!erosion.contains(at)) {
                    erosion.add(at, hardness, (surface - y) + r * 0.01D);
                }
                erosion.expose(at, exposure);
                if (touched.size() < ApexCracks.PER_CAST_PER_TICK) {
                    touched.add(at);
                }
            }
        }
        for (BlockPos at : touched) {
            ErosionPlan.Cell cell = erosion.get(at);
            if (cell != null && cell.integrity() > 0.0D) {
                terrain.crack(at, cell.crackStage());
            }
        }
        erosion.advance(Cyclone.TEARS_PER_TICK, cell -> {
            if (torn >= Cyclone.TORN_CAP || !terrain.canSpend()) {
                return ErosionPlan.Result.WAIT;
            }
            BlockPos at = cell.pos();
            BlockState before = level.getBlockState(at);
            if (before.isAir() || !before.getFluidState().isEmpty()) {
                return ErosionPlan.Result.CHANGED;
            }
            if (!terrain.carve(at)) {
                return ErosionPlan.Result.REFUSED;
            }
            torn++;
            tore(level, at, before, t);
            return ErosionPlan.Result.CHANGED;
        });
    }

    /** A torn block joins the storm's wall when there is room, else it is crumbs. */
    private void tore(ServerLevel level, BlockPos at, BlockState state, int t) {
        if (tearSounds++ < TEAR_SOUNDS_PER_TICK) {
            level.playSound(null, at, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        if (debris.size() < Cyclone.ORBIT_BUFFER && launches < Cyclone.ORBIT_LAUNCHES_PER_TICK) {
            launches++;
            double h0 = Math.max(0.0D, at.getY() - getY());
            Cyclone.Debris piece = new Cyclone.Debris(Block.getId(state), t, random.nextInt(),
                    (float) Cyclone.radiusAt(h0, height()), (float) h0);
            debris.add(piece);
            fresh.add(piece);
            return;
        }
        if (++crumbs % CRUMBS_EVERY == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D,
                    8, 0.4D, 0.4D, 0.4D, 0.2D);
        }
    }

    // ------------------------------------------------------------------ debris

    private void debris(ServerLevel level, ApexCast cast, LivingEntity caster, int t) {
        double spin = spin();
        int landed = 0;
        Iterator<Cyclone.Debris> it = debris.iterator();
        while (it.hasNext() && landed < Cyclone.LANDINGS_PER_TICK) {
            Cyclone.Debris piece = it.next();
            Cyclone.Landing landing = Cyclone.landing(piece, spin);
            if (landing.tick() > t) {
                continue;
            }
            it.remove();
            landed++;
            land(level, cast, caster, piece, landing);
        }
        if (t % ORBIT_CHECK_EVERY == 0 && !debris.isEmpty()) {
            orbitStrikes(level, cast, caster, t, spin);
        }
    }

    private void land(ServerLevel level, ApexCast cast, LivingEntity caster, Cyclone.Debris piece, Cyclone.Landing landing) {
        int x = Mth.floor(getX() + landing.x());
        int z = Mth.floor(getZ() + landing.z());
        BlockPos at = new BlockPos(x, getBlockY(), z);
        if (!level.isLoaded(at)) {
            return;
        }
        at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        BlockState state = Block.stateById(piece.stateId());
        BlockState there = level.getBlockState(at);
        Vec3 centre = Vec3.atCenterOf(at);
        boolean free = (there.isAir() || there.canBeReplaced()) && !there.hasBlockEntity()
                && Bodies.of(level, LivingEntity.class, new AABB(at)).isEmpty();
        if (!state.isAir() && free && placed < Cyclone.PLACED_CAP && cast.terrain().place(at, state)) {
            placed++;
            level.playSound(null, at, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        } else {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? there : state),
                    centre.x, centre.y, centre.z, 12, 0.4D, 0.3D, 0.4D, 0.2D);
            level.sendParticles(ParticleTypes.EXPLOSION, centre.x, centre.y, centre.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        CycloneFeed.State storm = state();
        if (storm.element() == StormElement.EMBER) {
            level.sendParticles(ParticleTypes.FLAME, centre.x, centre.y, centre.z, 10, 0.4D, 0.4D, 0.4D, 0.05D);
        }
        float amount = damage * storm.element().damage() * CycloneFeed.potency(storm.stacks()) * (float) Cyclone.LANDING_SHARE;
        for (LivingEntity body : cast.victims(zoneBox())) {
            if (!spared(body) && body.getBoundingBox().getCenter().distanceToSqr(centre) <= STRIKE_REACH * STRIKE_REACH) {
                strike(level, caster, body, amount);
            }
        }
    }

    /** Bodies a piece in the wall passes through are struck, each at most once in {@link #ORBIT_HIT_EVERY}. */
    private void orbitStrikes(ServerLevel level, ApexCast cast, LivingEntity caster, int t, double spin) {
        CycloneFeed.State storm = state();
        float amount = damage * storm.element().damage() * CycloneFeed.potency(storm.stacks()) * (float) Cyclone.ORBIT_SHARE;
        List<LivingEntity> bodies = cast.victims(zoneBox());
        if (bodies.isEmpty()) {
            return;
        }
        for (Cyclone.Debris piece : debris) {
            double[] p = Cyclone.debrisPos(piece, t, spin);
            Vec3 at = new Vec3(getX() + p[0], getY() + p[1], getZ() + p[2]);
            for (LivingEntity body : bodies) {
                if (spared(body) || body.getBoundingBox().getCenter().distanceToSqr(at) > STRIKE_REACH * STRIKE_REACH) {
                    continue;
                }
                Integer last = orbitHitAt.get(body.getUUID());
                if (last == null || t - last >= ORBIT_HIT_EVERY) {
                    orbitHitAt.put(body.getUUID(), t);
                    strike(level, caster, body, amount);
                }
            }
        }
    }

    /** The pieces torn since the last send, to every player tracking the storm. */
    private void sendDebris() {
        if (fresh.isEmpty()) {
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntity(this, CycloneDebrisPayload.of(getId(), fresh));
        fresh.clear();
    }

    private void lightning(ServerLevel level) {
        double a = random.nextDouble() * Math.PI * 2.0D;
        double r = random.nextDouble() * Cyclone.FOOT_R * 2.0D;
        int x = Mth.floor(getX() + Math.cos(a) * r);
        int z = Mth.floor(getZ() + Math.sin(a) * r);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt == null) {
            return;
        }
        bolt.moveTo(x + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5D);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected int borrowedScarTicks() {
        return SCAR_TICKS;
    }

    /** Foot to top of the world, crown wide: what the renderer culls against. */
    public AABB cullingBox() {
        double r = Cyclone.CROWN_R + 8.0D;
        return new AABB(getX() - r, getY() - Cyclone.BELOW_FOOT, getZ() - r, getX() + r, Math.max(getY() + 1.0D, top()), getZ() + r);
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }
}
