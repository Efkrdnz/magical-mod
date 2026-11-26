package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.AgeLedger;
import com.efkrdnz.magical.magic.apex.ApexAging;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexDecay;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexSurface;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.DiscRings;
import com.efkrdnz.magical.magic.apex.TenThousandYears;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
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
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ten Thousand Years, the cast: four waves of age leave the aimed point one after another and run out
 * to the rim slower than a sprint. Each wave takes one step of age off the ground it crosses
 * ({@link ApexSurface#decayColumn}: stone to cobble to gravel to sand, never air) and, from every
 * body it catches, a slice of max health ({@link ApexAging}) and a hit. A body standing on ground
 * this cast already turned to dust is spared - there is nothing left to take - and a body that
 * outruns a wave is never caught by it. Numbers are {@link TenThousandYears}.
 *
 * <p>Synced: the start (in the base), R and the tempo; the renderer works out every front from those.
 * Never saved: a restart ends the cast, and the slices it took are transient and given back.
 */
public class TenThousandYearsEntity extends CatastropheEntity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(TenThousandYearsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(TenThousandYearsEntity.class, EntityDataSerializers.FLOAT);

    public static final double RENDER_DISTANCE = 512.0D;
    /** Bodies are found again this often; between scans the list is reused. */
    public static final int SCAN_INTERVAL = 2;
    /** Dust thrown along the fronts a tick, crack overlays laid a tick and in all. */
    public static final int PARTICLES_PER_TICK = 40;
    public static final int CRACKS_PER_TICK = 6;
    public static final int CRACK_CAP = 1500;
    private static final int CRACK_QUEUE = 256;
    /** The launch's quake: strength, reach as a share of R, ticks. */
    public static final double LAUNCH_QUAKE = 0.3D;
    public static final double LAUNCH_QUAKE_REACH = 1.2D;
    public static final int LAUNCH_QUAKE_TICKS = 20;

    private float damage;
    private long seed;
    private AgeLedger ledger = new AgeLedger(0);
    private final int[] waveIndex = new int[TenThousandYears.WAVES];
    private List<LivingEntity> bodies = List.of();
    private final Map<UUID, Integer> struck = new HashMap<>();
    private final Map<UUID, Integer> slices = new HashMap<>();
    private final ArrayDeque<BlockPos> crackQueue = new ArrayDeque<>();
    private int cracksLaid;
    private int columnsRead;
    private TenThousandYears.Times times;

    public TenThousandYearsEntity(EntityType<? extends TenThousandYearsEntity> type, Level level) {
        super(type, level);
    }

    /**
     * A cast laid on {@code centre}, already {@code startTick} ticks into its timeline (zero from a
     * cast; a game test may start it later). Null when {@link ApexService} refuses it; the caster has
     * already been told why.
     */
    public static TenThousandYearsEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 centre, int startTick) {
        TenThousandYearsEntity ages = new TenThousandYearsEntity(MagicalEntities.TEN_THOUSAND_YEARS.get(), caster.serverLevel());
        ages.setPos(centre.x, centre.y, centre.z);
        double radius = TenThousandYears.castRadius(ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        double tempo = ApexScale.tempo(stats.tuning().speed());
        ages.damage = stats.damage();
        ages.seed = caster.getRandom().nextLong();
        ages.entityData.set(RADIUS, (float) radius);
        ages.entityData.set(TEMPO, (float) tempo);
        ages.ledger = new AgeLedger(Mth.ceil(radius));
        ages.bind(caster, stats.definition());
        ages.startAt(caster.serverLevel().getGameTime() - Math.max(0, startTick));
        TenThousandYears.Times times = ages.times();
        if (ApexService.begin(ages, caster, stats.definition(), times.timeline(), TenThousandYears.editCap(radius)) == null) {
            return null;
        }
        int rings = Mth.ceil(radius);
        ApexService.prepare(() -> DiscRings.of(rings));
        return ages;
    }

    @Override
    protected void defineCatastropheData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, (float) TenThousandYears.RADIUS_BASE);
        builder.define(TEMPO, 1.0F);
    }

    public double radius() {
        return entityData.get(RADIUS);
    }

    public double tempo() {
        return entityData.get(TEMPO);
    }

    /** The cast's clock, from the synced radius and tempo; both sides read the same one. */
    public TenThousandYears.Times times() {
        double radius = radius();
        double tempo = tempo();
        if (times == null || times.radius() != radius || times.tempo() != Math.max(0.01D, tempo)) {
            times = TenThousandYears.times(tempo, radius);
        }
        return times;
    }

    /** For tests: the columns the waves have read. */
    public int columnsRead() {
        return columnsRead;
    }

    /** For tests: the slices this cast took from a body. */
    public int slicesTaken(UUID body) {
        return slices.getOrDefault(body, 0);
    }

    /** For tests: whether the ground under a column was turned to dust by this cast. */
    public boolean spares(BlockPos column) {
        return ledger.spares(column.getX() - blockPosition().getX(), column.getZ() - blockPosition().getZ());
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
        TenThousandYears.Times clock = times();
        if (t >= clock.total()) {
            discard();
            return;
        }
        if (t % SCAN_INTERVAL == 0 || tickCount == 1) {
            scan(cast);
        }
        if (t >= TenThousandYears.COUNTER_FROM && t <= TenThousandYears.COUNTER_UNTIL) {
            offerCounter(cast, t);
        }
        launches(level, clock, t);
        ground(level, cast.terrain(), clock, t);
        bodies(caster, clock, t);
        dust(level, clock, t);
        cracks(cast.terrain());
    }

    private AABB field() {
        double r = radius();
        return new AABB(getX() - r, getY() - TenThousandYears.BAND_BELOW, getZ() - r,
                getX() + r, getY() + TenThousandYears.BAND_ABOVE, getZ() + r);
    }

    private void scan(ApexCast cast) {
        double r2 = radius() * radius();
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity body : cast.victims(field())) {
            double dx = body.getX() - getX();
            double dz = body.getZ() - getZ();
            if (dx * dx + dz * dz < r2) {
                found.add(body);
            }
        }
        bodies = found;
    }

    private void launches(ServerLevel level, TenThousandYears.Times clock, int t) {
        Vec3 at = position();
        if (t == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 5.0F, 0.5F);
        }
        for (int k = 0; k < TenThousandYears.WAVES; k++) {
            if (t == clock.launch(k)) {
                ApexQuake.shake(level, at, LAUNCH_QUAKE, LAUNCH_QUAKE_REACH * radius(), LAUNCH_QUAKE_TICKS);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 6.0F, 0.5F - 0.05F * k);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 4.0F, 0.6F);
            }
        }
    }

    // ------------------------------------------------------------------ the ground

    /**
     * Every wave, oldest first, ages the columns its front has crossed since the last tick, at most
     * {@link TenThousandYears#COLUMN_VISITS} read and {@link TenThousandYears#STEP_CAP} changed a tick
     * and only while the budget lasts; what is left waits for the next tick. While it is the only
     * catastrophe on the server it may spend the whole server bucket.
     */
    private void ground(ServerLevel level, ApexTerrain terrain, TenThousandYears.Times clock, int t) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        terrain.perTick(ApexService.liveCount(level.getServer()) <= 1 ? MagicalConfig.APEX_BLOCKS_PER_TICK.get() : ApexTerrain.PER_CAST_PER_TICK);
        double radius = radius();
        DiscRings rings = DiscRings.of(Mth.ceil(radius));
        BlockPos centre = blockPosition();
        int visits = 0;
        int steps = 0;
        for (int k = 0; k < TenThousandYears.WAVES; k++) {
            double front = castPerk().equals("one_wave") && k > 0 ? -1 : clock.front(k, t);
            if (front < 0.0D) {
                continue;
            }
            int due = rings.indexAt(front);
            while (waveIndex[k] < due && visits < TenThousandYears.COLUMN_VISITS && steps < TenThousandYears.STEP_CAP && terrain.canSpend()) {
                int dx = rings.dx(waveIndex[k]);
                int dz = rings.dz(waveIndex[k]);
                waveIndex[k]++;
                visits++;
                if (dx * dx + dz * dz >= radius * radius || ledger.skip(dx, dz)
                        || !TenThousandYears.ages(dx, dz, k, radius, seed)) {
                    continue;
                }
                int x = centre.getX() + dx;
                int z = centre.getZ() + dz;
                int packed = ApexSurface.decayColumn(terrain, level, x, z, pos -> { });
                if (castPerk().equals("one_wave")) {
                    for (int stage = 1; stage < 4 && terrain.canSpend(); stage++)
                        packed = ApexSurface.decayColumn(terrain, level, x, z, pos -> { });
                }
                columnsRead++;
                steps += ApexDecay.edits(packed);
                ApexDecay.Ground g = ApexDecay.ground(packed);
                ledger.record(dx, dz, g);
                if ((g == ApexDecay.Ground.AGED || g == ApexDecay.Ground.ENDED) && cracksLaid < CRACK_CAP) {
                    if (crackQueue.size() >= CRACK_QUEUE) {
                        crackQueue.pollFirst();
                    }
                    crackQueue.addLast(new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z));
                }
            }
        }
    }

    private void cracks(ApexTerrain terrain) {
        BlockPos centre = blockPosition();
        for (int i = 0; i < CRACKS_PER_TICK && cracksLaid < CRACK_CAP && !crackQueue.isEmpty(); i++) {
            BlockPos pos = crackQueue.pollFirst();
            int steps = ledger.steps(pos.getX() - centre.getX(), pos.getZ() - centre.getZ());
            terrain.crack(pos, Math.min(9, 2 + steps * 2));
            cracksLaid++;
        }
    }

    // ------------------------------------------------------------------ bodies

    /** A body caught by a front is aged once by that wave, unless the ground under it is already dust this cast made. */
    private void bodies(ServerPlayer caster, TenThousandYears.Times clock, int t) {
        double radius = radius();
        BlockPos centre = blockPosition();
        for (LivingEntity body : bodies) {
            if (!body.isAlive() || body.level() != level()) {
                continue;
            }
            double d = Math.sqrt(Mth.square(body.getX() - getX()) + Mth.square(body.getZ() - getZ()));
            if (d >= radius) {
                continue;
            }
            UUID id = body.getUUID();
            int mask = struck.getOrDefault(id, 0);
            for (int k = 0; k < TenThousandYears.WAVES; k++) {
                if ((mask & (1 << k)) != 0 || (castPerk().equals("one_wave") && k > 0) || !TenThousandYears.caught(clock.front(k, t), d)) {
                    continue;
                }
                mask |= 1 << k;
                BlockPos foot = body.blockPosition();
                if (ledger.spares(foot.getX() - centre.getX(), foot.getZ() - centre.getZ())) {
                    continue;
                }
                if (castPerk().equals("one_wave")) {
                    for (int stage = 0; stage < 4; stage++) age(caster, body, d / radius);
                } else age(caster, body, d / radius);
            }
            struck.put(id, mask);
        }
    }

    private void age(ServerPlayer caster, LivingEntity body, double s) {
        UUID id = body.getUUID();
        int taken = Math.min(TenThousandYears.MAX_SLICES, slices.getOrDefault(id, 0) + 1);
        slices.put(id, taken);
        ApexAging.take(getUUID(), body, taken);
        if (body instanceof AgeableMob mob && mob.isBaby()) {
            mob.setAge(0);
        }
        body.invulnerableTime = 0;
        MagicDamageService.hurt(body, damageSources().indirectMagic(this, caster), (float) TenThousandYears.waveHit(damage, s), skillId());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WHITE_ASH, body.getX(), body.getY() + body.getBbHeight() * 0.5D, body.getZ(),
                    16, 0.4D, 0.6D, 0.4D, 0.02D);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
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
        cast.counter().offer(this, defenders, position(), TenThousandYears.COUNTER_UNTIL - t);
    }

    @Override
    protected boolean counterOpen() {
        int t = timelineTick();
        return t >= TenThousandYears.COUNTER_FROM && t < TenThousandYears.COUNTER_UNTIL;
    }

    // ------------------------------------------------------------------ matter

    /** Dust plumes and ash along each running front, at most {@link #PARTICLES_PER_TICK} a tick shared between them. */
    private void dust(ServerLevel level, TenThousandYears.Times clock, int t) {
        double radius = radius();
        int running = 0;
        for (int k = 0; k < TenThousandYears.WAVES; k++) {
            double front = clock.front(k, t);
            if (front > 0.0D && front < radius) {
                running++;
            }
        }
        if (running == 0 || t % 2 != 0) {
            return;
        }
        int each = PARTICLES_PER_TICK / running;
        for (int k = 0; k < TenThousandYears.WAVES; k++) {
            double front = clock.front(k, t);
            if (front <= 0.0D || front >= radius) {
                continue;
            }
            int count = Math.max(4, Math.min(each, (int) (front * 0.6D)));
            double phase = (seed & 1023) / 1023.0D + k * 0.37D + t * 0.013D;
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2.0D * (i + phase) / count;
                int x = Mth.floor(getX() + Math.cos(a) * front);
                int z = Mth.floor(getZ() + Math.sin(a) * front);
                if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                    continue;
                }
                double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 0.2D;
                level.sendParticles(i % 3 == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.DUST_PLUME,
                        x + 0.5D, y, z + 0.5D, 1, 0.3D, 0.2D, 0.3D, 0.01D);
            }
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel) {
            ApexAging.releaseAll(getUUID());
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
