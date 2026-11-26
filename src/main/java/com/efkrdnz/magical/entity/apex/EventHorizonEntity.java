package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexGravity;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexSurface;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.DiscRings;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import com.efkrdnz.magical.magic.apex.FallLedger;
import com.efkrdnz.magical.magic.apex.GravityWell;
import com.efkrdnz.magical.magic.apex.MassCodec;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Event Horizon's core: the place gravity points at, and the controller of the whole cast.
 *
 * <p>The well runs on two machines, as the Space laws do. The server moves what it owns - mobs,
 * items, arrows - with {@link GravityWell} every tick, cuts every body's gravity attribute through
 * {@link ApexGravity}, zeroes their vanilla fall distance and bills the fall itself through
 * {@link FallLedger}; it never writes a player's velocity, because it cannot deliver one. Each client
 * finds this entity round its own player ({@code client/apex/EventHorizonClient}) and pulls that player
 * with the same function, and throws them at the Implosion.
 *
 * <p>The rest of the cast is the server's: the bite that eats the ground nearest first round the core,
 * the strip that runs out to the field's reach R taking leaves, plants and the top of the ground, both
 * through the cast's {@link ApexTerrain}; the masses of eaten blocks that fly into the core, the pin on
 * the core, the quakes and the Implosion. Numbers are {@link EventHorizon}. A well spawned by
 * {@code /magical apex well} is never bound to a cast: it pulls and nothing else, over a field of 40.
 *
 * <p>Synced: the start (in the base), the tick the Settle begins, whether it is armed (a cast that
 * implodes), the reach R and the tempo. The core is the entity's own position. Never saved: a restart
 * ends the well, and the gravity it cut is transient.
 */
public class EventHorizonEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Integer> SETTLE = SynchedEntityData.defineId(EventHorizonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(EventHorizonEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(EventHorizonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(EventHorizonEntity.class, EntityDataSerializers.FLOAT);
    private static final byte ARMED = 1;

    /** How far a client looks for a core round its own player: the widest field and a margin. */
    public static final double CLIENT_REACH = EventHorizon.RADIUS_MAX + 2.0D;
    /** How far off the core is drawn at all. */
    public static final double RENDER_DISTANCE = 512.0D;
    /** Bodies and loose things are found again this often; between scans the lists are reused. */
    public static final int SCAN_INTERVAL = 5;
    /** At most this many bodies, and as many loose things, nearest the core first. */
    public static final int MAX_BODIES = 64;
    public static final int MAX_LOOSE = 64;
    /** The land a BORROWED cast ate comes back this long after it ends. */
    public static final int SCAR_TICKS = 600;
    /** Cells of the bite looked at in one tick, eaten or not. */
    public static final int CHECKS_PER_TICK = 4096;
    /** Masses that may leave for the core at once, each from its own patch of what was eaten. */
    private static final int MASSES_PER_LAUNCH = 3;
    /** The strip leaves the columns within this of the caster standing. */
    private static final double FOOTING = 1.5D;
    /** Eaten blocks that throw crumbs, and that play their own break sound, in one tick. */
    private static final int CRUMBS_PER_TICK = 16;
    private static final int SOUNDS_PER_TICK = 2;
    /** Vanilla's drag on a body in the air, sideways and up and down. */
    private static final double AIR_DRAG = 0.91D;
    private static final double AIR_DRAG_VERTICAL = 0.98D;


    private boolean debug;
    private float damage;
    private boolean eats;
    private int appetiteAt;
    private int stripAt;
    private long seed;
    private List<LivingEntity> bodies = List.of();
    private List<Entity> loose = List.of();
    private final Map<UUID, FallLedger.Track> falls = new HashMap<>();
    private final Map<UUID, Integer> pinnedSince = new HashMap<>();
    private final List<Swallowed> swallowed = new ArrayList<>();
    /** Client: this client has already thrown its own player at the Implosion. */
    public boolean thrownHere;

    private record Swallowed(BlockPos pos, BlockState state) {}

    public EventHorizonEntity(EntityType<? extends EventHorizonEntity> type, Level level) {
        super(type, level);
    }

    /**
     * A cast whose core is {@code core}; {@code grounded} when it was aimed at a block, and an
     * airborne core eats only when the ground is within the appetite's reach below it. Null when
     * {@link ApexService} refuses it; the caster has already been told why.
     */
    public static EventHorizonEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 core, boolean grounded) {
        EventHorizonEntity well = new EventHorizonEntity(MagicalEntities.EVENT_HORIZON.get(), caster.serverLevel());
        well.setPos(core.x, core.y, core.z);
        double radius = EventHorizon.castRadius(ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        well.damage = stats.damage();
        well.seed = EventHorizon.testSeed != 0L ? EventHorizon.testSeed : caster.getRandom().nextLong();
        well.eats = grounded || groundWithin(caster.serverLevel(), core, EventHorizon.BITE_BELOW);
        well.entityData.set(SETTLE, GravityWell.SETTLE_START);
        well.entityData.set(FLAGS, ARMED);
        well.entityData.set(RADIUS, (float) radius);
        well.entityData.set(TEMPO, (float) ApexScale.tempo(stats.tuning().speed()));
        well.bind(caster, stats.definition());
        if (well.castPerk().equals("lens") || well.castPerk().equals("inversion")) well.eats = false;
        if (ApexService.begin(well, caster, stats.definition(), EventHorizon.TIMELINE, EventHorizon.editCap(radius)) == null) {
            return null;
        }
        int rings = Mth.ceil(radius);
        ApexService.prepare(() -> {
            DiscRings.of(rings);
            EventHorizon.biteCells();
        });
        return well;
    }

    /**
     * A bare well at {@code core}, whose Fall lasts {@code fall} ticks; {@code fromFall} starts it at
     * the Fall rather than at the Lensing. No cast: it pulls over a field of 40, and harms and eats nothing.
     */
    public static EventHorizonEntity create(ServerLevel level, Vec3 core, int fall, boolean fromFall) {
        EventHorizonEntity well = new EventHorizonEntity(MagicalEntities.EVENT_HORIZON.get(), level);
        well.setPos(core.x, core.y, core.z);
        well.debug = true;
        long now = level.getGameTime();
        well.startAt(fromFall ? now - GravityWell.FALL_START : now);
        well.entityData.set(SETTLE, GravityWell.FALL_START + Math.max(1, fall));
        return well;
    }

    private static boolean groundWithin(ServerLevel level, Vec3 core, double depth) {
        BlockPos.MutableBlockPos at = BlockPos.containing(core).mutable();
        for (int i = 0; i <= depth; i++) {
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && !state.canBeReplaced()) {
                return true;
            }
            at.move(0, -1, 0);
        }
        return false;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(SETTLE, GravityWell.SETTLE_START);
        builder.define(FLAGS, (byte) 0);
        builder.define(RADIUS, (float) GravityWell.FADE_RADIUS);
        builder.define(TEMPO, 1.0F);
    }

    /** The field's reach R: the tuned one for a cast, 40 for a bare well. */
    public double radius() {
        return entityData.get(RADIUS);
    }

    public double tempo() {
        return entityData.get(TEMPO);
    }

    /** The core that pins, from R. */
    public double coreRadius() {
        return GravityWell.coreRadius(radius());
    }

    public double implosionRadius() {
        return EventHorizon.implosionRadius(radius());
    }

    public int settleStart() {
        return entityData.get(SETTLE);
    }

    public int endTick() {
        return settleStart() + GravityWell.SETTLE_TICKS;
    }

    /** True for a cast, which implodes; a bare debug well only pulls. */
    public boolean armed() {
        return (entityData.get(FLAGS) & ARMED) != 0;
    }

    /** The well's strength at a game time: nothing in the Lensing, all of it in the Fall, ramping out in the Settle. */
    public double strengthAt(long gameTime) {
        return GravityWell.strength(tickAt(gameTime), settleStart());
    }

    /** True while a body reaching the core is held on it: the Lensing and the Fall, never after the Implosion. */
    public boolean pinsAt(long gameTime) {
        return tickAt(gameTime) < settleStart();
    }

    /** Blocks eaten so far (server). */
    public int eaten() {
        ApexCast cast = ApexService.cast(this);
        return cast == null ? 0 : cast.terrain().changed();
    }

    /**
     * Moves one body by the well, on whichever machine owns its velocity: the server for a mob or a
     * loose thing, the player's own client for a player. Pinned on the core once it gets there,
     * until the Implosion lets go.
     */
    public void pull(Entity body, double strength, boolean pins) {
        if (castPerk().equals("lens")) {
            if (strength > 0 && body.distanceToSqr(this) < radius() * radius())
                body.setDeltaMovement(body.getDeltaMovement().add(0, Math.min(0.09, strength * 0.3), 0));
            return;
        }
        if (castPerk().equals("inversion")) {
            Vec3 out = body.position().subtract(position()).normalize().scale(Math.min(0.12, strength * 0.3));
            body.setDeltaMovement(body.getDeltaMovement().add(out));
            return;
        }
        if (strength <= 0.0D) {
            return;
        }
        Vec3 centre = body.getBoundingBox().getCenter();
        Vec3 core = position();
        double dx = core.x - centre.x;
        double dy = core.y - centre.y;
        double dz = core.z - centre.z;
        Vec3 v = body.getDeltaMovement();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (pins && GravityWell.pinned(distance, coreRadius())) {
            double[] held = GravityWell.pin(dx, dy, dz, v.x, v.y, v.z);
            body.setDeltaMovement(held[0], held[1], held[2]);
            return;
        }
        double[] a = GravityWell.acceleration(dx, dy, dz, v.x, v.y, v.z, strength, radius(), tempo());
        double lift = 0.0D;
        if (!(body instanceof LivingEntity)) {
            // A loose thing has no gravity attribute to cut, so the well takes its own fall back here.
            lift = body.getGravity() * GravityWell.gravityCut(distance, strength, radius());
        }
        body.setDeltaMovement(v.x + a[0], v.y + a[1] + lift, v.z + a[2]);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = debug ? null : ApexService.cast(this);
        ServerPlayer caster = null;
        if (!debug) {
            if (cast == null || !(owner() instanceof ServerPlayer owner) || owner.level() != level) {
                discard();
                return;
            }
            caster = owner;
        }
        long now = level.getGameTime();
        int t = tickAt(now);
        if (t >= endTick()) {
            for (LivingEntity body : bodies) {
                body.resetFallDistance();
            }
            discard();
            return;
        }
        if (t % SCAN_INTERVAL == 0 || tickCount == 1) {
            scan(level, cast);
        }
        double strength = strengthAt(now);
        boolean pins = pinsAt(now);
        move(level, caster, t, strength, pins);
        if (caster == null) {
            return;
        }
        if (t < EventHorizon.LENSING_END) {
            lensing(level, t);
        }
        offerCounter(cast, t);
        if (t == EventHorizon.IMPLOSION) {
            implode(level, caster, cast);
        }
        if (t > EventHorizon.LENSING_END && t < EventHorizon.IMPLOSION) {
            if (eats) {
                appetite(level, cast.terrain(), t);
            }
            strip(level, cast.terrain(), caster, t);
            if ((t - EventHorizon.LENSING_END) % EventHorizon.RUMBLE_EVERY == 0) {
                ApexQuake.shake(level, position(), EventHorizon.RUMBLE, radius(), EventHorizon.RUMBLE_EVERY);
            }
        }
        if (t % EventHorizon.MASS_EVERY == 0) {
            launchMass(level, caster);
        }
        sound(level, t);
    }

    // ------------------------------------------------------------------ the field

    private void move(ServerLevel level, ServerPlayer caster, int t, double strength, boolean pins) {
        Vec3 core = position();
        for (LivingEntity body : bodies) {
            if (!body.isAlive() || body.level() != level) {
                continue;
            }
            double distance = body.getBoundingBox().getCenter().distanceTo(core);
            ApexGravity.hold(getUUID(), body, GravityWell.gravityCut(distance, strength, radius()));
            if (GravityWell.blend(distance, radius()) > 0.0D && strength > 0.0D) {
                body.resetFallDistance();
            }
            // A player's motion is their own client's to make; the server never writes it.
            if (!(body instanceof Player)) {
                pull(body, strength, pins);
                body.hasImpulse = true;
                carryIfWillless(body);
            }
            if (caster != null && strength > 0.0D) {
                consequences(caster, body, t, distance, pins);
            }
        }
        for (Entity thing : loose) {
            if (thing.isAlive() && thing.level() == level && !thing.onGround()) {
                pull(thing, strength, pins);
                thing.hasImpulse = true;
            }
        }
    }

    /** The fall billed on landing, and the core's bite on whatever reaches it. */
    private void consequences(ServerPlayer caster, LivingEntity body, int t, double distance, boolean pins) {
        boolean onCore = pins && GravityWell.pinned(distance, coreRadius());
        boolean touching = onCore || body.onGround() || body.horizontalCollision || body.verticalCollision;
        double closed = falls.computeIfAbsent(body.getUUID(), id -> new FallLedger.Track()).step(distance, touching);
        if (closed > 0.0D) {
            strike(body, caster, (float) FallLedger.damage(closed, damage), true);
        }
        if (!onCore) {
            pinnedSince.remove(body.getUUID());
            return;
        }
        Integer since = pinnedSince.get(body.getUUID());
        if (since == null) {
            pinnedSince.put(body.getUUID(), t);
            strike(body, caster, (float) EventHorizon.corePin(damage), true);
        } else if ((t - since) % EventHorizon.CORE_EVERY == 0 && t > since) {
            strike(body, caster, (float) EventHorizon.coreTick(damage), true);
        }
    }

    /**
     * A body that runs no physics of its own is moved here. In 1.21.4 a mob with no AI never calls
     * {@code travel} ({@code isControlledByLocalInstance} is its {@code isEffectiveAi}), so a velocity
     * written on it is never spent and a NoAI husk would hang beside the core untouched. It is
     * carried by its velocity and given vanilla's air drag, which is all the falling it would do.
     */
    private static void carryIfWillless(LivingEntity body) {
        if (body.isControlledByLocalInstance() || body.getControllingPassenger() != null) {
            return;
        }
        Vec3 v = body.getDeltaMovement();
        body.move(MoverType.SELF, v);
        body.setDeltaMovement(v.x * AIR_DRAG, v.y * AIR_DRAG_VERTICAL, v.z * AIR_DRAG);
    }

    /**
     * Bodies from the cast's one capped scan (the caster, what they own, the acquitted and allies are
     * never in it) or, for a bare well, every body in the field; loose things from one box query.
     * A body that left is let go.
     */
    private void scan(ServerLevel level, ApexCast cast) {
        Vec3 core = position();
        AABB field = new AABB(core, core).inflate(radius());
        double reach = radius() * radius();
        List<LivingEntity> foundBodies = new ArrayList<>();
        List<Entity> foundLoose = new ArrayList<>();
        if (cast != null) {
            for (LivingEntity body : cast.victims(field)) {
                if (body.getBoundingBox().getCenter().distanceToSqr(core) <= reach && !spared(body)) {
                    foundBodies.add(body);
                }
            }
        }
        for (Entity entity : Bodies.around(level, this, field)) {
            if (entity.getBoundingBox().getCenter().distanceToSqr(core) > reach) {
                continue;
            }
            if (entity instanceof LivingEntity living) {
                if (cast == null && !spared(living)) {
                    foundBodies.add(living);
                }
            } else if (entity instanceof ItemEntity || entity instanceof Projectile || entity instanceof FallingBlockEntity) {
                foundLoose.add(entity);
            }
        }
        Comparator<Entity> nearest = Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(core));
        foundBodies.sort(nearest);
        foundLoose.sort(nearest);
        if (foundBodies.size() > MAX_BODIES) {
            foundBodies = new ArrayList<>(foundBodies.subList(0, MAX_BODIES));
        }
        if (foundLoose.size() > MAX_LOOSE) {
            foundLoose = new ArrayList<>(foundLoose.subList(0, MAX_LOOSE));
        }
        for (LivingEntity before : bodies) {
            if (!foundBodies.contains(before)) {
                ApexGravity.release(getUUID(), before);
                falls.remove(before.getUUID());
                pinnedSince.remove(before.getUUID());
            }
        }
        bodies = foundBodies;
        loose = foundLoose;
    }

    private boolean spared(LivingEntity living) {
        if (living instanceof Player player) {
            return player.isSpectator() || player.getAbilities().flying || exempts(player.getId());
        }
        return false;
    }

    // ------------------------------------------------------------------ the Lensing

    /** Dust and portal motes drift in toward the core; nothing pulls yet. */
    private void lensing(ServerLevel level, int t) {
        if (t % 2 != 0) {
            return;
        }
        Vec3 core = position();
        for (int i = 0; i < 6; i++) {
            double reach = 6.0D + random.nextDouble() * 10.0D;
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6D, random.nextGaussian()).normalize();
            Vec3 at = core.add(dir.scale(reach));
            Vec3 in = dir.scale(-0.12D - 0.1D * t / EventHorizon.LENSING_END);
            level.sendParticles(i % 2 == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.DUST_PLUME,
                    at.x, at.y, at.z, 0, in.x, in.y, in.z, 1.0D);
        }
    }

    private void offerCounter(ApexCast cast, int t) {
        if (t < EventHorizon.COUNTER_FROM || t > EventHorizon.COUNTER_UNTIL) {
            return;
        }
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : bodies) {
            if (body instanceof ServerPlayer player) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position(), EventHorizon.COUNTER_UNTIL - t);
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        return t >= EventHorizon.COUNTER_FROM && t < EventHorizon.COUNTER_UNTIL;
    }

    // ------------------------------------------------------------------ the Implosion

    /**
     * Everything within {@link #implosionRadius} is hit and thrown out; mobs here, players by their own
     * client. The ground shakes out to 1.6 R, and what the strip had not reached is counted as dropped.
     */
    private void implode(ServerLevel level, ServerPlayer caster, ApexCast cast) {
        Vec3 core = position();
        float amount = (float) EventHorizon.implosion(damage, cast.terrain().changed(), EventHorizon.editCap(radius()));
        ApexQuake.shake(level, core, EventHorizon.QUAKE_IMPLOSION, EventHorizon.QUAKE_IMPLOSION_REACH * radius(),
                EventHorizon.QUAKE_IMPLOSION_TICKS);
        if (cast.terrain().mode() != ApexTerrainMode.COSMETIC) {
            ApexService.noteDropped(level.getServer(), Math.max(0, DiscRings.of(Mth.ceil(radius())).size() - stripAt));
        }
        double reach = implosionRadius();
        for (LivingEntity body : bodies) {
            Vec3 off = body.getBoundingBox().getCenter().subtract(core);
            if (!body.isAlive() || off.length() > reach) {
                continue;
            }
            strike(body, caster, amount, true);
            if (!(body instanceof Player)) {
                double[] v = EventHorizon.throwVelocity(off.x, off.y, off.z);
                body.setDeltaMovement(v[0], v[1], v[2]);
                body.hasImpulse = true;
            }
        }
        pinnedSince.clear();
        level.sendParticles(ParticleTypes.SONIC_BOOM, core.x, core.y, core.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        for (int i = 0; i < 48; i++) {
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            level.sendParticles(ParticleTypes.POOF, core.x + dir.x, core.y + dir.y, core.z + dir.z, 0, dir.x, dir.y, dir.z, 0.6D);
        }
    }

    /** Clears the hurt cooldown first, so a landing and the core's bite in one tick both land. */
    private void strike(LivingEntity body, ServerPlayer caster, float amount, boolean attributed) {
        if (amount <= 0.0F || !body.isAlive()) {
            return;
        }
        body.invulnerableTime = 0;
        if (attributed) {
            MagicDamageService.hurt(body, damageSources().indirectMagic(this, caster), amount, skillId());
        } else {
            // weather comes from the caster alone, or Apex.skillOf would read the core off it
            MagicDamageService.hurt(body, damageSources().indirectMagic(caster, caster), amount);
        }
    }

    // ------------------------------------------------------------------ the appetite

    /**
     * Every block inside the crater, in the order {@link EventHorizon#biteReach} grows it, whatever its
     * hardness, and at most {@link EventHorizon#BITE_EDITS_PER_TICK} a tick so the strip keeps its share
     * of the budget. A refusal stands; a tick with no budget left waits on the same cell. Nothing
     * outside the crater is ever carved in three dimensions: past its rim the strip takes only the top
     * of the ground.
     */
    private void appetite(ServerLevel level, ApexTerrain terrain, int t) {
        BlockPos core = BlockPos.containing(position());
        int[] cells = EventHorizon.biteCells();
        float[] reaches = EventHorizon.biteReaches();
        double reach = EventHorizon.appetite(t);
        int checks = 0;
        int bitten = 0;
        int at = appetiteAt;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (at < reaches.length && checks < CHECKS_PER_TICK && bitten < EventHorizon.BITE_EDITS_PER_TICK) {
            if (reaches[at] > reach) {
                break;
            }
            int x = cells[at * 3];
            int y = cells[at * 3 + 1];
            int z = cells[at * 3 + 2];
            checks++;
            pos.set(core.getX() + x, core.getY() + y, core.getZ() + z);
            if (!level.isLoaded(pos)) {
                at++;
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                at++;
                continue;
            }
            if (!terrain.canSpend()) {
                break;
            }
            if (terrain.carve(pos)) {
                swallow(level, pos.immutable(), state);
                bitten++;
            }
            at++;
        }
        appetiteAt = at;
    }

    /**
     * The strip, outward ring by ring from the core with the front: every column inside the front not
     * yet read is stripped toward the core ({@link ApexSurface#stripColumn}), at most
     * {@link EventHorizon#COLUMN_VISITS} a tick and only while the budget lasts. Inside the crater a
     * core that bites leaves the columns to the bite, which already takes them whole, and the ground the
     * caster stands on is never stripped, or the cast would drop its own caster into the hole.
     */
    private void strip(ServerLevel level, ApexTerrain terrain, ServerPlayer caster, int t) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        double radius = radius();
        DiscRings rings = DiscRings.of(Mth.ceil(radius));
        int due = rings.indexAt(EventHorizon.front(radius, tempo(), t));
        BlockPos centre = blockPosition();
        Vec3 core = position();
        double inner = eats ? EventHorizon.CRATER_RADIUS : -1.0D;
        double footX = caster.getX() - (centre.getX() + 0.5D);
        double footZ = caster.getZ() - (centre.getZ() + 0.5D);
        int visits = 0;
        while (stripAt < due && visits < EventHorizon.COLUMN_VISITS && terrain.canSpend()) {
            int dx = rings.dx(stripAt);
            int dz = rings.dz(stripAt);
            stripAt++;
            double r = Math.sqrt((double) dx * dx + (double) dz * dz);
            if (r >= radius || r < inner || Math.abs(dx - footX) <= FOOTING && Math.abs(dz - footZ) <= FOOTING) {
                continue;
            }
            visits++;
            if (castPerk().equals("lens")) continue;
            if (castPerk().equals("inversion")) {
                if (r >= radius * 0.45 && r <= radius * 0.55) {
                    int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX() + dx, centre.getZ() + dz) - 1;
                    for (int depth = 0; depth < 4 && terrain.canSpend(); depth++)
                        terrain.carve(new BlockPos(centre.getX() + dx, y - depth, centre.getZ() + dz));
                }
                continue;
            }
            ApexSurface.stripColumn(terrain, level, centre.getX() + dx, centre.getZ() + dz, core, radius, eats, seed,
                    (pos, state) -> swallow(level, pos, state));
        }
    }

    /** For tests: how many columns of the disc the strip has read. */
    public int columnsRead() {
        return stripAt;
    }

    private void swallow(ServerLevel level, BlockPos pos, BlockState state) {
        swallowed.add(new Swallowed(pos, state));
        int index = swallowed.size();
        if (index <= CRUMBS_PER_TICK * EventHorizon.MASS_EVERY) {
            Vec3 in = position().subtract(Vec3.atCenterOf(pos)).normalize().scale(0.3D);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    0, in.x, in.y, in.z, 1.0D);
        }
        if (index <= SOUNDS_PER_TICK) {
            level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.6F, 0.5F);
        }
    }

    // ------------------------------------------------------------------ the masses

    /**
     * What was eaten since the last launch leaves for the core in up to {@link #MASSES_PER_LAUNCH}
     * masses: the first block not yet carried is a mass's origin and every other one that fits in the
     * codec's reach rides with it, 48 at most; what is left after the last mass was crumbs.
     */
    private void launchMass(ServerLevel level, ServerPlayer caster) {
        for (int i = 0; i < MASSES_PER_LAUNCH && !swallowed.isEmpty(); i++) {
            launchOne(level, caster);
        }
        swallowed.clear();
    }

    private void launchOne(ServerLevel level, ServerPlayer caster) {
        BlockPos origin = swallowed.get(0).pos();
        List<BlockState> states = new ArrayList<>();
        List<int[]> offsets = new ArrayList<>();
        var rest = swallowed.iterator();
        while (rest.hasNext()) {
            Swallowed each = rest.next();
            int dx = each.pos().getX() - origin.getX();
            int dy = each.pos().getY() - origin.getY();
            int dz = each.pos().getZ() - origin.getZ();
            if (dx < -8 || dx > 7 || dy < -8 || dy > 7 || dz < -8 || dz > 7) {
                continue;
            }
            rest.remove();
            if (states.size() < MassCodec.MAX_BLOCKS) {
                states.add(each.state());
                offsets.add(new int[] {dx, dy, dz});
            }
        }
        Vec3 from = Vec3.atBottomCenterOf(origin);
        SpellEffectEntity mass = SpellEffectEntity.create(level, definition(), null, caster, from, EventHorizon.MASS_FLIGHT,
                1.0F, position().subtract(from).normalize(), random.nextInt(64));
        // a child of the controller: never offers a counter of its own
        mass.setMode((byte) 2);
        mass.serverData().putDouble("Fx", from.x);
        mass.serverData().putDouble("Fy", from.y);
        mass.serverData().putDouble("Fz", from.z);
        mass.serverData().putDouble("Cx", getX());
        mass.serverData().putDouble("Cy", getY());
        mass.serverData().putDouble("Cz", getZ());
        PrimordialService.carry(mass, states, offsets, 1.0F, 6.0F, false);
        level.addFreshEntity(mass);
    }

    // ------------------------------------------------------------------ sound

    private void sound(ServerLevel level, int t) {
        if (t == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 3.0F, 0.5F);
        }
        if (t < EventHorizon.LENSING_END && t % 20 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 3.0F, 0.6F);
        }
        if (t >= EventHorizon.LENSING_END && t < EventHorizon.IMPLOSION && (t - EventHorizon.LENSING_END) % 40 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 4.0F, 0.5F);
        }
        if (t == EventHorizon.IMPLOSION) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 5.0F, 0.7F);
        }
        if (t == EventHorizon.IMPLOSION + 10) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 5.0F, 0.6F);
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected int borrowedScarTicks() {
        return SCAR_TICKS;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel) {
            ApexGravity.releaseAll(getUUID());
        }
        super.remove(reason);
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
