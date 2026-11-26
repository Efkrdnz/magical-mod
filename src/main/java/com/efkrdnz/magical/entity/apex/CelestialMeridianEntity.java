package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexSurface;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.DiscRings;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.efkrdnz.magical.magic.apex.RimeGauge;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Celestial Meridian, the cast: a sphere of radius R round a centre anywhere in the air, split by a
 * turning vertical great circle into a Day half that burns and a Night half that freezes.
 *
 * <p>Every body inside the sphere is on one side of the circle or the other. Day pulses burn it and
 * stack Scorch, Night pulses and its own movement fill its Rime ({@link RimeGauge}) until it is Frozen;
 * and as the circle sweeps over a body it is hit by the crossing - Quench into the Night, Thaw into the
 * Day, Shatter if it was Frozen. A Solstice (a sneaking cast) never turns: its Day faces the caster's
 * look, both halves bite half again as hard, and nobody crosses. Numbers are {@link Meridian}.
 *
 * <p>The ground is written where the circle passes: a column entering the Day is burnt
 * ({@link ApexSurface#burnColumn}, first giving back any ice and snow this cast laid there), a column
 * entering the Night is chilled ({@link ApexSurface#chillColumn}). A Solstice writes each half once,
 * in a wave out from the centre. The land ends half scorched and half frozen, split where the sun
 * stood last.
 *
 * <p>Synced: the start (in the base), R, the angle the circle started at, the tempo and the Solstice.
 * Never saved: a restart ends the cast, and the slows it set are transient.
 */
public class CelestialMeridianEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(CelestialMeridianEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> THETA = SynchedEntityData.defineId(CelestialMeridianEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(CelestialMeridianEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SOLSTICE = SynchedEntityData.defineId(CelestialMeridianEntity.class, EntityDataSerializers.BOOLEAN);

    /** The slow the rime sets, and the root of the Frozen: transient modifiers on movement speed. */
    public static final ResourceLocation RIME_SLOW = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "meridian_rime");
    public static final ResourceLocation FROZEN_ROOT = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "meridian_frozen");
    /** How far a client looks for a sphere round its own camera, and how far off one is drawn. */
    public static final double CLIENT_REACH = Meridian.RADIUS_MAX + 48.0D;
    public static final double RENDER_DISTANCE = 512.0D;
    /** Bodies are found again this often; between scans the list is reused. */
    public static final int SCAN_INTERVAL = 2;

    private float damage;
    private long seed;
    private List<LivingEntity> bodies = List.of();
    private final Map<UUID, Boolean> sides = new HashMap<>();
    private final Map<UUID, Integer> crossedAt = new HashMap<>();
    private final Map<UUID, Integer> frozenUntil = new HashMap<>();
    private final Map<UUID, Vec3> lastAt = new HashMap<>();
    private final Map<UUID, Double> slowed = new HashMap<>();
    private final Map<UUID, LivingEntity> held = new HashMap<>();
    /** Ice and snow this cast laid, by column, so the next Day there gives exactly those back. */
    private final Map<Long, List<BlockPos>> laid = new HashMap<>();
    private long leadAt = Long.MIN_VALUE;
    private long trailAt = Long.MIN_VALUE;
    private int waveAt;
    /** Every column the ground passes have read, for tests. */
    private int columnsRead;

    public CelestialMeridianEntity(EntityType<? extends CelestialMeridianEntity> type, Level level) {
        super(type, level);
    }

    /**
     * A cast round {@code centre}, already {@code startTick} ticks into its timeline (zero from a cast;
     * a game test starts it later), its circle starting at {@code theta0}. Null when {@link ApexService}
     * refuses it; the caster has already been told why.
     */
    public static CelestialMeridianEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 centre,
            boolean solstice, double theta0, int startTick) {
        CelestialMeridianEntity meridian = new CelestialMeridianEntity(MagicalEntities.CELESTIAL_MERIDIAN.get(), caster.serverLevel());
        meridian.setPos(centre.x, centre.y, centre.z);
        double radius = Meridian.castRadius(ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        meridian.damage = stats.damage();
        meridian.seed = caster.getRandom().nextLong();
        meridian.entityData.set(RADIUS, (float) radius);
        meridian.entityData.set(THETA, (float) theta0);
        meridian.entityData.set(TEMPO, (float) ApexScale.tempo(stats.tuning().speed()));
        meridian.entityData.set(SOLSTICE, solstice);
        meridian.bind(caster, stats.definition());
        meridian.startAt(caster.serverLevel().getGameTime() - Math.max(0, startTick));
        if (ApexService.begin(meridian, caster, stats.definition(), Meridian.TIMELINE, Meridian.editCap(radius)) == null) {
            return null;
        }
        int rings = Mth.ceil(radius);
        ApexService.prepare(() -> {
            Meridian.Bearings.of(rings);
            DiscRings.of(rings);
        });
        return meridian;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, (float) Meridian.RADIUS_BASE);
        builder.define(THETA, 0.0F);
        builder.define(TEMPO, 1.0F);
        builder.define(SOLSTICE, false);
    }

    public double radius() {
        return entityData.get(RADIUS);
    }

    public double theta0() {
        return entityData.get(THETA);
    }

    public double tempo() {
        return entityData.get(TEMPO);
    }

    public boolean solstice() {
        return entityData.get(SOLSTICE);
    }

    /** The circle's angle at a moment of the timeline, partial ticks allowed. */
    public double angleAt(double tick) {
        return Meridian.angle(theta0(), tempo(), tick, solstice());
    }

    /** True when a point lies inside the sphere on its Day side at a tick. */
    public boolean dayAt(Vec3 point, double tick) {
        return Meridian.day(point.x - getX(), point.z - getZ(), angleAt(tick));
    }

    // ------------------------------------------------------------------ the tick

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = ApexService.cast(this);
        if (cast == null || !(owner() instanceof ServerPlayer caster) || caster.level() != level) {
            discard();
            return;
        }
        int t = timelineTick();
        if (t >= Meridian.TOTAL) {
            discard();
            return;
        }
        if (t % SCAN_INTERVAL == 0 || tickCount == 1) {
            scan(cast);
        }
        bodies(level, cast, caster, t);
        if (t >= Meridian.COUNTER_FROM && t <= Meridian.COUNTER_UNTIL) {
            offerCounter(cast, t);
        }
        ground(level, cast.terrain(), t);
        sound(level, t);
    }

    private AABB field() {
        return new AABB(position(), position()).inflate(radius());
    }

    /** The cast's one capped scan: the caster, what they own, allies and the acquitted are never in it. */
    private void scan(ApexCast cast) {
        double reach = radius() * radius();
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity body : cast.victims(field())) {
            if (body.getBoundingBox().getCenter().distanceToSqr(position()) <= reach) {
                found.add(body);
            }
        }
        for (LivingEntity before : List.copyOf(held.values())) {
            if (!found.contains(before)) {
                let(before);
            }
        }
        bodies = found;
    }

    // ------------------------------------------------------------------ bodies

    private void bodies(ServerLevel level, ApexCast cast, ServerPlayer caster, int t) {
        if (!Meridian.turning(t)) {
            return;
        }
        boolean solstice = solstice();
        double angle = angleAt(t);
        for (LivingEntity body : bodies) {
            if (!body.isAlive() || body.level() != level) {
                continue;
            }
            UUID id = body.getUUID();
            held.put(id, body);
            Vec3 centre = body.getBoundingBox().getCenter();
            boolean day = Meridian.day(centre.x - getX(), centre.z - getZ(), angle);
            Boolean before = sides.put(id, day);
            if (!solstice && before != null && before != day) {
                cross(level, cast, caster, body, day, t);
            }
            Vec3 now = body.position();
            Vec3 last = lastAt.put(id, now);
            if (frozen(cast, body, t)) {
                continue;
            }
            float rime = cast.rime().getOrDefault(id, 0.0F);
            double moved = day || last == null ? 0.0D : now.distanceTo(last);
            double next = RimeGauge.step(rime, moved, day);
            if (Meridian.pulseAt(t)) {
                if (day) {
                    burn(cast, caster, body, solstice);
                } else {
                    next = Math.min(RimeGauge.MAX, next + Meridian.rimePulse(solstice));
                }
            }
            cast.rime().put(id, (float) next);
            if (!day && RimeGauge.frozen(next)) {
                freeze(level, body, t);
                continue;
            }
            slow(body, RimeGauge.slow(next));
            body.setTicksFrozen(RimeGauge.overlayTicks(next));
        }
    }

    /** True while a body is Frozen; lets it go, rime spent, the tick its eighty run out. */
    private boolean frozen(ApexCast cast, LivingEntity body, int t) {
        Integer until = frozenUntil.get(body.getUUID());
        if (until == null) {
            return false;
        }
        if (t < until) {
            body.setTicksFrozen(RimeGauge.overlayTicks(RimeGauge.MAX));
            return true;
        }
        frozenUntil.remove(body.getUUID());
        cast.rime().put(body.getUUID(), 0.0F);
        slow(body, 0.0D);
        return false;
    }

    /** A Day pulse: weather, so a raised ward turns it aside; Scorch stacks and the body catches fire. */
    private void burn(ApexCast cast, ServerPlayer caster, LivingEntity body, boolean solstice) {
        int scorch = (int) (float) cast.scorch().getOrDefault(body.getUUID(), 0.0F);
        double amount = Meridian.dayPulse(damage, scorch, solstice);
        if (body.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            amount *= 0.5D;
        }
        strike(body, caster, (float) amount, false);
        cast.scorch().put(body.getUUID(), (float) Math.min(Meridian.SCORCH_CAP, scorch + 1));
        body.setRemainingFireTicks(Math.max(body.getRemainingFireTicks(), Meridian.DAY_FIRE_TICKS));
    }

    private void freeze(ServerLevel level, LivingEntity body, int t) {
        frozenUntil.put(body.getUUID(), t + RimeGauge.FROZEN_TICKS);
        slow(body, 1.0D);
        body.setTicksFrozen(RimeGauge.overlayTicks(RimeGauge.MAX));
        level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.4F, 0.8F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, body.getX(), body.getY() + 1.0D, body.getZ(), 30, 0.7D, 0.9D, 0.7D, 0.05D);
    }

    /**
     * The circle has swept over a body: Shatter if it was Frozen, else Quench going into the Night or
     * Thaw coming into the Day. One hit a body every {@link Meridian#CROSSING_GAP} ticks; the scorch or
     * the rime it carried is spent either way.
     */
    private void cross(ServerLevel level, ApexCast cast, ServerPlayer caster, LivingEntity body, boolean intoDay, int t) {
        UUID id = body.getUUID();
        Integer last = crossedAt.get(id);
        boolean hits = last == null || t - last >= Meridian.CROSSING_GAP;
        double amount;
        if (frozenUntil.remove(id) != null) {
            amount = Meridian.shatter(damage);
            cast.rime().put(id, 0.0F);
            slow(body, 0.0D);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.7F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    body.getX(), body.getY() + body.getBbHeight() * 0.5D, body.getZ(), 24, 0.6D, 0.8D, 0.6D, 0.1D);
        } else if (intoDay) {
            amount = Meridian.thaw(damage, cast.rime().getOrDefault(id, 0.0F));
            cast.rime().put(id, 0.0F);
        } else {
            amount = Meridian.quench(damage, (int) (float) cast.scorch().getOrDefault(id, 0.0F));
            cast.scorch().remove(id);
            body.clearFire();
        }
        if (!hits) {
            return;
        }
        crossedAt.put(id, t);
        strike(body, caster, (float) amount, true);
        if (body instanceof ServerPlayer player) {
            ApexQuake.shake(level, player.position(), Meridian.CROSSING_QUAKE, 1.0D, Meridian.CROSSING_QUAKE_TICKS);
        }
    }

    /** The rime's slow, or the Frozen's root at a share of one: a transient modifier, never saved. */
    private void slow(LivingEntity body, double share) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        Double applied = slowed.get(body.getUUID());
        if (applied != null && Math.abs(applied - share) < 0.01D) {
            return;
        }
        slowed.put(body.getUUID(), share);
        speed.removeModifier(FROZEN_ROOT);
        speed.removeModifier(RIME_SLOW);
        if (share <= 0.0D) {
            return;
        }
        speed.addOrUpdateTransientModifier(new AttributeModifier(share >= 1.0D ? FROZEN_ROOT : RIME_SLOW,
                -Math.min(1.0D, share), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Lets a body go: its slows off, its side and its clocks forgotten. */
    private void let(LivingEntity body) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(RIME_SLOW);
            speed.removeModifier(FROZEN_ROOT);
        }
        UUID id = body.getUUID();
        held.remove(id);
        sides.remove(id);
        lastAt.remove(id);
        slowed.remove(id);
        frozenUntil.remove(id);
    }

    /** Clears the hurt cooldown first, so a crossing in the same tick as a pulse still lands. */
    private void strike(LivingEntity body, ServerPlayer caster, float amount, boolean attributed) {
        if (amount <= 0.0F || !body.isAlive()) {
            return;
        }
        body.invulnerableTime = 0;
        if (attributed) {
            MagicDamageService.hurt(body, damageSources().indirectMagic(this, caster), amount, skillId());
        } else {
            // weather comes from the caster alone, or Apex.skillOf would read the cast off the sphere
            MagicDamageService.hurt(body, damageSources().indirectMagic(caster, caster), amount);
        }
    }

    // ------------------------------------------------------------------ the counter

    private void offerCounter(ApexCast cast, int t) {
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : bodies) {
            if (body instanceof ServerPlayer player) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position(), Meridian.COUNTER_UNTIL - t);
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        return t >= Meridian.COUNTER_FROM && t < Meridian.COUNTER_UNTIL;
    }

    // ------------------------------------------------------------------ the ground

    /**
     * Where the circle passed since the last tick: its leading edge carries columns into the Day, its
     * trailing edge into the Night, at most {@link Meridian#COLUMN_VISITS} a tick between them; what
     * the budget could not reach waits for the next tick. A Solstice writes its wave instead.
     */
    private void ground(ServerLevel level, ApexTerrain terrain, int t) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC || t < Meridian.DAWN_END) {
            return;
        }
        if (solstice()) {
            wave(level, terrain, t);
            return;
        }
        Meridian.Bearings bearings = Meridian.Bearings.of(Mth.ceil(radius()));
        double angle = angleAt(t);
        long lead = bearings.unitsAt(angle + Math.PI * 0.5D);
        long trail = bearings.unitsAt(angle - Math.PI * 0.5D);
        if (leadAt == Long.MIN_VALUE) {
            leadAt = lead;
            trailAt = trail;
            return;
        }
        BlockPos centre = blockPosition();
        int visits = 0;
        while (visits < Meridian.COLUMN_VISITS && terrain.canSpend() && (leadAt < lead || trailAt < trail)) {
            if (leadAt < lead) {
                pass(level, terrain, centre.getX() + bearings.dx(leadAt), centre.getZ() + bearings.dz(leadAt), true);
                leadAt++;
                visits++;
                columnsRead++;
            }
            if (trailAt < trail && visits < Meridian.COLUMN_VISITS) {
                pass(level, terrain, centre.getX() + bearings.dx(trailAt), centre.getZ() + bearings.dz(trailAt), false);
                trailAt++;
                visits++;
                columnsRead++;
            }
        }
    }

    /** A Solstice's ground: each half once, ring by ring out from the centre as the wave runs. */
    private void wave(ServerLevel level, ApexTerrain terrain, int t) {
        double radius = radius();
        DiscRings rings = DiscRings.of(Mth.ceil(radius));
        int due = rings.indexAt(Meridian.solsticeFront(radius, t));
        BlockPos centre = blockPosition();
        double angle = theta0();
        int visits = 0;
        while (waveAt < due && visits < Meridian.COLUMN_VISITS && terrain.canSpend()) {
            int dx = rings.dx(waveAt);
            int dz = rings.dz(waveAt);
            waveAt++;
            visits++;
            columnsRead++;
            pass(level, terrain, centre.getX() + dx, centre.getZ() + dz, Meridian.day(dx + 0.5D, dz + 0.5D, angle));
        }
    }

    /** For tests: how many columns of the disc the ground passes have read. */
    public int columnsRead() {
        return columnsRead;
    }

    /** One column carried into the Day (burnt, after giving back what this cast froze there) or the Night (chilled). */
    private void pass(ServerLevel level, ApexTerrain terrain, int x, int z, boolean day) {
        if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
            return;
        }
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        double distance = position().distanceTo(new Vec3(x + 0.5D, top + 0.5D, z + 0.5D));
        double ratio = distance / radius();
        if (ratio >= 1.0D) {
            return;
        }
        long column = BlockPos.asLong(x, 0, z);
        if (day) {
            thawColumn(terrain, level, column);
            ApexSurface.burnColumn(terrain, level, x, z, Meridian.heat(ratio), seed, 0.0D, pos -> { });
        } else {
            ApexSurface.chillColumn(terrain, level, x, z, Meridian.cold(ratio), seed,
                    pos -> laid.computeIfAbsent(column, key -> new ArrayList<>()).add(pos));
        }
    }

    /** Gives back the ice and snow this cast laid in a column, and only those. */
    private void thawColumn(ApexTerrain terrain, ServerLevel level, long column) {
        List<BlockPos> ours = laid.remove(column);
        if (ours == null) {
            return;
        }
        for (BlockPos pos : ours) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.ICE)) {
                terrain.melt(pos);
            } else if (state.is(Blocks.SNOW)) {
                terrain.carve(pos);
            }
        }
    }

    // ------------------------------------------------------------------ sound

    private void sound(ServerLevel level, int t) {
        Vec3 at = position();
        if (t == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 6.0F, 0.6F);
        }
        if (t == Meridian.DAWN_END) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 6.0F, 0.7F);
        }
        if (Meridian.turning(t) && (t - Meridian.DAWN_END) % 40 == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 5.0F, 0.6F);
        }
        if (t == Meridian.TURNING_END) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 6.0F, 0.6F);
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel) {
            for (LivingEntity body : List.copyOf(held.values())) {
                let(body);
            }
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

    /** For tests: whether a body is Frozen now. */
    public boolean isFrozen(LivingEntity body) {
        return frozenUntil.containsKey(body.getUUID());
    }
}
