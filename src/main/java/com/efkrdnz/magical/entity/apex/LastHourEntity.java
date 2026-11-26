package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.MagicalConfig;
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
import com.efkrdnz.magical.magic.apex.LastHour;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalParticles;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Last Hour, the cast: a clock face of radius R burned into the land round the aimed point,
 * twelve sectors round a quiet hub. A minute hand sweeps it three times, each turn faster, and every
 * sector it reaches erupts - a hit on every body standing in it and a scorch on its ground, never a
 * hole. Then the bell tolls three times and the hour strikes: everything in the hub and in every
 * sector but the one the hour hand points at. Numbers and the clock are {@link LastHour}.
 *
 * <p>Synced: the start (in the base), R, the tempo and the angle XII faces; the renderer draws both
 * hands from those. Never saved: a restart ends the cast.
 */
public class LastHourEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(LastHourEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(LastHourEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> THETA = SynchedEntityData.defineId(LastHourEntity.class, EntityDataSerializers.FLOAT);

    public static final double RENDER_DISTANCE = 512.0D;
    public static final int SCAN_INTERVAL = 2;
    /** An eruption throws a mob up this much. */
    public static final double ERUPTION_LIFT = 0.35D;
    /** The three tolls before the stroke, this many ticks apart. */
    public static final int TOLL_GAP = 10;
    /** The brass of the dial, and the red of the struck sectors at the tolling. */
    public static final int BRASS = 0xDDB84A;
    public static final int WARNING = 0xE0402A;

    private float damage;
    private long seed;
    private List<LivingEntity> bodies = List.of();
    private int stampIndex;
    /** Columns waiting to be scorched: dx, dz and the heat in thousandths, packed. */
    private final LongArrayFIFOQueue scorchQueue = new LongArrayFIFOQueue();
    private final Map<UUID, Integer> hits = new HashMap<>();
    private int columnsRead;
    private LastHour.Times times;

    public LastHourEntity(EntityType<? extends LastHourEntity> type, Level level) {
        super(type, level);
    }

    /**
     * A dial laid on {@code centre} with XII toward {@code theta0}, already {@code startTick} ticks
     * into its timeline (zero from a cast). Null when {@link ApexService} refuses it.
     */
    public static LastHourEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 centre, double theta0, int startTick) {
        LastHourEntity hour = new LastHourEntity(MagicalEntities.LAST_HOUR.get(), caster.serverLevel());
        hour.setPos(centre.x, centre.y, centre.z);
        double radius = LastHour.castRadius(ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        hour.damage = stats.damage();
        hour.seed = caster.getRandom().nextLong();
        hour.entityData.set(RADIUS, (float) radius);
        hour.entityData.set(TEMPO, (float) ApexScale.tempo(stats.tuning().speed()));
        hour.entityData.set(THETA, (float) theta0);
        hour.bind(caster, stats.definition());
        hour.startAt(caster.serverLevel().getGameTime() - Math.max(0, startTick));
        if (ApexService.begin(hour, caster, stats.definition(), hour.times().timeline(), LastHour.editCap(radius)) == null) {
            return null;
        }
        int rings = Mth.ceil(radius);
        ApexService.prepare(() -> {
            DiscRings.of(rings + 1);
            Meridian.Bearings.of(rings);
        });
        return hour;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, (float) LastHour.RADIUS_BASE);
        builder.define(TEMPO, 1.0F);
        builder.define(THETA, 0.0F);
    }

    public double radius() {
        return entityData.get(RADIUS);
    }

    public double tempo() {
        return entityData.get(TEMPO);
    }

    public double theta0() {
        return entityData.get(THETA);
    }

    public double hub() {
        return LastHour.hub(radius());
    }

    public LastHour.Times times() {
        double tempo = Math.max(0.01D, tempo());
        if (times == null || times.tempo() != tempo) {
            times = LastHour.times(tempo);
        }
        return times;
    }

    /** For tests: the columns the scorch and the stamp have burned. */
    public int columnsRead() {
        return columnsRead;
    }

    /** For tests: how many times the clock has struck a body. */
    public int hitsOn(UUID body) {
        return hits.getOrDefault(body, 0);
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
        LastHour.Times clock = times();
        if (t >= clock.total()) {
            discard();
            return;
        }
        if (t % SCAN_INTERVAL == 0 || tickCount == 1) {
            bodies = cast.victims(field());
        }
        if (t >= LastHour.COUNTER_FROM && t <= LastHour.COUNTER_UNTIL) {
            offerCounter(cast, t);
        }
        ApexTerrain terrain = cast.terrain();
        if (terrain.mode() != ApexTerrainMode.COSMETIC) {
            terrain.perTick(ApexService.liveCount(level.getServer()) <= 1 ? MagicalConfig.APEX_BLOCKS_PER_TICK.get() : ApexTerrain.PER_CAST_PER_TICK);
        }
        stamp(level, terrain);
        int sector = LastHour.eruptionAt(clock, t);
        if (sector >= 0) {
            erupt(level, caster, sector, LastHour.turnAt(clock, t));
        }
        tolling(level, clock, t);
        if (t == clock.stroke()) {
            stroke(level, cast, caster);
        }
        scorch(level, terrain);
        sound(level, clock, t);
    }

    private AABB field() {
        double r = radius();
        return new AABB(getX() - r, getY() - LastHour.BAND_BELOW, getZ() - r, getX() + r, getY() + LastHour.BAND_ABOVE, getZ() + r);
    }

    // ------------------------------------------------------------------ the dial

    /** The dial's lines burned outward from the hub at the winding, {@link LastHour#STAMP_CHECKS} columns tested a tick. */
    private void stamp(ServerLevel level, ApexTerrain terrain) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        double radius = radius();
        double hub = hub();
        double theta0 = theta0();
        DiscRings rings = DiscRings.of(Mth.ceil(radius) + 1);
        BlockPos centre = blockPosition();
        int checks = 0;
        while (stampIndex < rings.size() && checks < LastHour.STAMP_CHECKS && terrain.canSpend()) {
            int dx = rings.dx(stampIndex);
            int dz = rings.dz(stampIndex);
            stampIndex++;
            checks++;
            if (LastHour.onDialLine(dx, dz, radius, hub, theta0)) {
                ApexSurface.burnColumn(terrain, level, centre.getX() + dx, centre.getZ() + dz, LastHour.LINE_HEAT, seed,
                        LastHour.LINE_CERTAINTY, pos -> { });
                columnsRead++;
            }
        }
    }

    /** The scorch queue, oldest first, {@link LastHour#COLUMN_VISITS} columns a tick while the budget lasts. */
    private void scorch(ServerLevel level, ApexTerrain terrain) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            scorchQueue.clear();
            return;
        }
        BlockPos centre = blockPosition();
        int visits = 0;
        while (!scorchQueue.isEmpty() && visits < LastHour.COLUMN_VISITS && terrain.canSpend()) {
            long packed = scorchQueue.dequeueLong();
            int dx = (int) ((packed >>> 32) & 0xFFFF) - 32768;
            int dz = (int) ((packed >>> 16) & 0xFFFF) - 32768;
            double heat = (packed & 0xFFFF) / 1000.0D;
            visits++;
            columnsRead++;
            ApexSurface.burnColumn(terrain, level, centre.getX() + dx, centre.getZ() + dz, heat, seed, 0.0D, pos -> { });
        }
    }

    private void queue(int dx, int dz, double heat) {
        long h = Math.max(0, Math.min(0xFFFF, (int) Math.round(heat * 1000.0D)));
        scorchQueue.enqueue(((long) (dx + 32768) << 32) | ((long) (dz + 32768) << 16) | h);
    }

    /** Every column of a sector outside the hub, by bearing. */
    private void queueSector(int sector, double heat) {
        double radius = radius();
        double hub = hub();
        double centre = theta0() + sector * LastHour.SECTOR;
        Meridian.Bearings bearings = Meridian.Bearings.of(Mth.ceil(radius));
        long from = bearings.unitsAt(centre - LastHour.SECTOR * 0.5D);
        long to = bearings.unitsAt(centre + LastHour.SECTOR * 0.5D);
        for (long unit = from; unit < to; unit++) {
            int dx = bearings.dx(unit);
            int dz = bearings.dz(unit);
            double r = Math.sqrt((double) dx * dx + (double) dz * dz);
            if (LastHour.inRing(r, hub, radius)) {
                queue(dx, dz, heat);
            }
        }
    }

    private void queueHub(double heat) {
        double hub = hub();
        DiscRings rings = DiscRings.of(Mth.ceil(hub));
        for (int i = 0; i < rings.size(); i++) {
            int dx = rings.dx(i);
            int dz = rings.dz(i);
            if (dx * dx + dz * dz < hub * hub) {
                queue(dx, dz, heat);
            }
        }
    }

    // ------------------------------------------------------------------ the hand

    /** Sector of a body, or -1 for one in the hub or outside the dial. */
    private int sectorOfBody(LivingEntity body) {
        double dx = body.getX() - getX();
        double dz = body.getZ() - getZ();
        double r = Math.sqrt(dx * dx + dz * dz);
        if (!LastHour.inRing(r, hub(), radius())) {
            return -1;
        }
        return LastHour.sectorOf(dx, dz, theta0());
    }

    private void erupt(ServerLevel level, ServerPlayer caster, int sector, int turn) {
        for (LivingEntity body : bodies) {
            if (!body.isAlive() || body.level() != level || sectorOfBody(body) != sector) {
                continue;
            }
            strike(body, caster, (float) LastHour.eruption(damage));
            if (!(body instanceof ServerPlayer)) {
                body.setDeltaMovement(body.getDeltaMovement().add(0.0D, ERUPTION_LIFT, 0.0D));
                body.hurtMarked = true;
            }
        }
        queueSector(sector, LastHour.turnHeat(turn));
        double angle = theta0() + sector * LastHour.SECTOR;
        double mid = (hub() + radius()) * 0.5D;
        Vec3 at = new Vec3(getX() + Math.cos(angle) * mid, getY(), getZ() + Math.sin(angle) * mid);
        ApexQuake.shake(level, at, LastHour.QUAKE_ERUPTION, radius() * 0.6D, 10);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3.0F, 0.8F + 0.1F * turn);
        sectorMatter(level, sector, 24, new TintedParticleOptions(MagicalParticles.RUNE.get(), BRASS, 1.4F));
        sectorMatter(level, sector, 16, ParticleTypes.LAVA);
    }

    /** Matter scattered over a sector's ground. */
    private void sectorMatter(ServerLevel level, int sector, int count, ParticleOptions matter) {
        double centre = theta0() + sector * LastHour.SECTOR;
        double hub = hub();
        double radius = radius();
        Scatter random = new Scatter(seed ^ ((long) sector << 20) ^ level.getGameTime());
        for (int i = 0; i < count; i++) {
            double a = centre + (random.next() - 0.5D) * LastHour.SECTOR;
            double r = hub + (radius - hub) * Math.sqrt(random.next());
            int x = Mth.floor(getX() + Math.cos(a) * r);
            int z = Mth.floor(getZ() + Math.sin(a) * r);
            if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                continue;
            }
            double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 0.3D;
            level.sendParticles(matter, x + 0.5D, y, z + 0.5D, 1, 0.3D, 0.4D, 0.3D, 0.05D);
        }
    }

    /** Three tolls, the safe sector shown in brass and the rest in red. */
    private void tolling(ServerLevel level, LastHour.Times clock, int t) {
        int since = t - clock.tollFrom();
        if (since < 0 || since >= LastHour.TOLLING || since % (castPerk().equals("midnight") ? 2 : TOLL_GAP) != 0) {
            return;
        }
        Vec3 at = position();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 10.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 6.0F, 0.5F);
        ApexQuake.shake(level, at, 0.15D, radius(), 8);
        for (int s = 0; s < LastHour.SECTORS; s++) {
            if (s == LastHour.strokeSafe()) {
                sectorMatter(level, s, 40, new TintedParticleOptions(MagicalParticles.MOTE.get(), BRASS, 2.0F));
            } else {
                sectorMatter(level, s, 10, new DustParticleOptions(WARNING, 2.0F));
            }
        }
    }

    /** The stroke of the hour: everything in the hub and in every sector but the hour's own. */
    private void stroke(ServerLevel level, ApexCast cast, ServerPlayer caster) {
        double hub = hub();
        double radius = radius();
        for (LivingEntity body : cast.victims(field())) {
            if (!body.isAlive() || body.level() != level) {
                continue;
            }
            double dx = body.getX() - getX();
            double dz = body.getZ() - getZ();
            double r = Math.sqrt(dx * dx + dz * dz);
            if (r > radius) {
                continue;
            }
            if ((castPerk().equals("midnight") || LastHour.strokeStrikes(LastHour.sectorOf(dx, dz, theta0()), r < hub))) {
                strike(body, caster, (float) LastHour.stroke(damage));
            }
        }
        for (int s = 0; s < LastHour.SECTORS; s++) {
            if (castPerk().equals("midnight") || s != LastHour.strokeSafe()) {
                queueSector(s, LastHour.STROKE_HEAT);
                sectorMatter(level, s, 12, ParticleTypes.EXPLOSION);
            }
        }
        queueHub(LastHour.STROKE_HEAT);
        Vec3 at = position();
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        ApexQuake.shake(level, at, LastHour.QUAKE_STROKE, 1.6D * radius, 30);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 10.0F, 0.5F);
    }

    private void strike(LivingEntity body, ServerPlayer caster, float amount) {
        if (amount <= 0.0F || !body.isAlive()) {
            return;
        }
        body.invulnerableTime = 0;
        MagicDamageService.hurt(body, damageSources().indirectMagic(this, caster), amount, skillId());
        hits.merge(body.getUUID(), 1, Integer::sum);
    }

    // ------------------------------------------------------------------ the counter

    private void offerCounter(ApexCast cast, int t) {
        List<ServerPlayer> defenders = new ArrayList<>();
        double r2 = radius() * radius();
        for (LivingEntity body : bodies) {
            if (body instanceof ServerPlayer player && Mth.square(player.getX() - getX()) + Mth.square(player.getZ() - getZ()) <= r2) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position(), LastHour.COUNTER_UNTIL - t);
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        return t >= LastHour.COUNTER_FROM && t < LastHour.COUNTER_UNTIL;
    }

    // ------------------------------------------------------------------ sound

    private void sound(ServerLevel level, LastHour.Times clock, int t) {
        Vec3 at = position();
        if (t == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 6.0F, 0.5F);
        }
        int turn = LastHour.turnAt(clock, t);
        // the clockwork ticks faster each turn: twice a sector
        if (turn >= 0) {
            int step = Math.max(2, clock.turnTicks()[turn] / (LastHour.SECTORS * 2));
            if ((t - clock.turnStart()[turn]) % step == 0) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 3.0F, 0.6F);
            }
        }
    }

    // ------------------------------------------------------------------ lifecycle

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

    /** A small deterministic sequence in [0, 1), so matter falls the same way for a seed and tick. */
    private static final class Scatter {
        private long state;

        private Scatter(long seed) {
            this.state = seed * 0x9E3779B97F4A7C15L + 1L;
        }

        private double next() {
            state ^= state << 13;
            state ^= state >>> 7;
            state ^= state << 17;
            return (state >>> 11) * 0x1.0p-53;
        }
    }
}
