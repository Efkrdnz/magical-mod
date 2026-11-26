package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.apex.CatastropheTimeline;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ascension, Telekinesis at Tier 5: everything loose for a hundred blocks round the aimed point -
 * bodies, dropped items, and a skin of the ground torn up column by column - rises into the sky and
 * hangs there until the caster chooses with empty hands: a Clench brings it all down at once (a Drop),
 * a Clap drives it together into the middle of the sky; choosing nothing is a Drop when the hang runs
 * out. What hurts is the landing.
 *
 * <p>The phases are a {@link CatastropheTimeline}: GATHER (the counter is offered, the ground
 * trembles), RISE (the skin is torn and everything climbs), HANG (the wait for the choice), and a
 * TAIL after the release in which landings are struck. Bodies are found only through the cast's
 * victims; every block goes through the cast's {@link ApexTerrain} in its mode, and COSMETIC lifts
 * bodies and items alone. Never saved: a restart ends it and the borrowed ground heals.</p>
 */
public class AscensionEntity extends CatastropheEntity implements KinesisService.SecondPress {
    public static final double AIM_RANGE = 64.0D;
    public static final double RADIUS_BASE = 100.0D;
    public static final int GATHER = 40;
    public static final int RISE = 60;
    public static final int TAIL = 80;
    /** Ground blocks the skin may hold, and how many are torn a tick. */
    public static final int BLOCK_CAP = 600;
    public static final int TEAR_PER_TICK = 24;
    /** Dropped items swept up at most. */
    public static final int ITEM_CAP = 128;
    /** How high things climb: a floor and a spread above it. */
    public static final double ALTITUDE = 18.0D;
    public static final double ALTITUDE_SPREAD = 16.0D;
    /** Shares of the damage a Drop and a Clap land with. */
    public static final float DROP_SHARE = 0.30F;
    public static final float CLAP_SHARE = 0.35F;
    /** How near the middle of the sky a body has to come for the Clap to be what hits it. */
    private static final double CLAP_REACH = 5.0D;
    /** The fastest a motion packet carries a player. */
    private static final double CLAP_SPEED = 3.9D;
    /** Game tests only: a radius to cast at instead of the tuned one (0 = off). */
    public static double testRadius = 0.0D;

    private double radius = RADIUS_BASE;
    private double tempo = 1.0D;
    private float damage;
    private int hang;
    private CatastropheTimeline timeline;
    private final Map<UUID, Lifted> lifted = new HashMap<>();
    private final Map<UUID, Float> falling = new HashMap<>();
    private int blocksTorn;
    private int released = -1;
    private boolean clapped;

    /** One thing in the air: where it stood, how high it goes, and its hold if it is a body. */
    private record Lifted(Entity entity, Vec3 base, double altitude, double phase, HeldEntityService.Hold hold) {}

    public AscensionEntity(EntityType<? extends AscensionEntity> type, Level level) {
        super(type, level);
    }

    /** A cast laid on {@code centre}; null when {@link ApexService} refuses it (the caster has been told). */
    public static AscensionEntity create(ServerPlayer caster, MagicSkillResolvedStats stats, Vec3 centre) {
        AscensionEntity ascension = new AscensionEntity(MagicalEntities.ASCENSION.get(), caster.serverLevel());
        ascension.setPos(centre.x, centre.y, centre.z);
        ascension.radius = testRadius > 0.0D ? testRadius
                : ApexScale.radius(RADIUS_BASE, ApexScale.sizeFactor(stats.size(), stats.definition().baseSize()));
        ascension.tempo = ApexScale.tempo(stats.tuning().speed());
        ascension.damage = stats.damage();
        ascension.hang = Math.max(40, (int) Math.round((stats.durationTicks() - GATHER - RISE) / ascension.tempo));
        ascension.timeline = new CatastropheTimeline(
                new CatastropheTimeline.Length("gather", ticks(GATHER, ascension.tempo)),
                new CatastropheTimeline.Length("rise", ticks(RISE, ascension.tempo)),
                new CatastropheTimeline.Length("hang", ascension.hang),
                new CatastropheTimeline.Length("tail", TAIL));
        ascension.bind(caster, stats.definition());
        ascension.startAt(caster.serverLevel().getGameTime());
        if (ApexService.begin(ascension, caster, stats.definition(), ascension.timeline, BLOCK_CAP) == null) {
            return null;
        }
        return ascension;
    }

    private static int ticks(int base, double tempo) {
        return Math.max(1, (int) Math.round(base / Math.max(0.01D, tempo)));
    }

    private int gatherEnd() {
        return ticks(GATHER, tempo);
    }

    private int riseEnd() {
        return gatherEnd() + ticks(RISE, tempo);
    }

    private int hangEnd() {
        return riseEnd() + hang;
    }

    @Override
    protected boolean counterOpen() {
        return timelineTick() < gatherEnd();
    }

    @Override
    protected int borrowedScarTicks() {
        return 1200;
    }

    @Override
    protected java.util.function.Predicate<BlockState> borrowedStillOurs() {
        return BlockState::isAir;
    }

    // ------------------------------------------------------------------ the tick

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ApexCast cast = ApexService.cast(this);
        if (cast == null || timeline == null || !(owner() instanceof ServerPlayer caster) || caster.level() != level) {
            letGo(false);
            discard();
            return;
        }
        int t = timelineTick();
        if (released >= 0) {
            landings(level, caster);
            if (t - released > TAIL || (falling.isEmpty() && t - released > 10)) {
                discard();
            }
            return;
        }
        if (t < gatherEnd()) {
            gather(level, cast, t);
        } else if (t < riseEnd()) {
            rise(level, cast, caster, t);
        } else if (t >= hangEnd()) {
            press(false);
            return;
        }
        hold(t);
        if (t % 6 == 0) {
            haze(level);
        }
    }

    private AABB field() {
        return new AABB(getX() - radius, getY() - 8.0D, getZ() - radius, getX() + radius, getY() + 48.0D, getZ() + radius);
    }

    private boolean inside(Vec3 at) {
        double dx = at.x - getX();
        double dz = at.z - getZ();
        return dx * dx + dz * dz <= radius * radius;
    }

    private void gather(ServerLevel level, ApexCast cast, int t) {
        if (t == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4.0F, 0.5F);
            ApexQuake.shake(level, position(), 0.25D, radius * 1.2D, gatherEnd());
        }
        List<ServerPlayer> defenders = new ArrayList<>();
        for (LivingEntity body : cast.victims(field())) {
            if (body instanceof ServerPlayer player && inside(player.position())) {
                defenders.add(player);
            }
        }
        cast.counter().offer(this, defenders, position(), gatherEnd() - t);
        // The ground starts to let go: motes rise from it across the whole disc.
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = Math.sqrt(random.nextDouble()) * radius;
            double x = getX() + Math.cos(angle) * r;
            double z = getZ() + Math.sin(angle) * r;
            double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 0.2D, z, 1, 0.0D, 0.1D, 0.0D, 0.04D);
        }
    }

    private void rise(ServerLevel level, ApexCast cast, ServerPlayer caster, int t) {
        if (t == gatherEnd()) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 4.0F, 0.4F);
        }
        if (t % 2 == 0) {
            for (LivingEntity body : cast.victims(field())) {
                if (body != caster && !exempts(body.getId()) && inside(body.position()) && !KinesisService.spared(caster, body)) {
                    take(body);
                }
            }
            for (ItemEntity item : TelekinesisApex.itemsIn(level, field(), ITEM_CAP)) {
                if (inside(item.position())) {
                    take(item);
                }
            }
        }
        skin(level, cast.terrain());
    }

    /** Tear a share of surface blocks a tick, more of them near the middle, all through the session. */
    private void skin(ServerLevel level, ApexTerrain terrain) {
        if (terrain.mode() == ApexTerrainMode.COSMETIC) {
            return;
        }
        int torn = 0;
        for (int tries = 0; tries < TEAR_PER_TICK * 3 && torn < TEAR_PER_TICK && blocksTorn < BLOCK_CAP && terrain.canSpend(); tries++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            // r = R * u^2 crowds the samples toward the middle without leaving the rim bare.
            double u = random.nextDouble();
            double r = radius * u * u;
            int x = Mth.floor(getX() + Math.cos(angle) * r);
            int z = Mth.floor(getZ() + Math.sin(angle) * r);
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (!level.isLoaded(top)) {
                continue;
            }
            FallingBlockEntity block = KinesisService.liftOut(terrain, level, top, KinesisLadder.RUNGS - 1);
            if (block == null) {
                continue;
            }
            block.setHurtsEntities(2.0F, 40);
            take(block);
            blocksTorn++;
            torn++;
        }
    }

    private void take(Entity entity) {
        if (lifted.containsKey(entity.getUUID())) {
            return;
        }
        HeldEntityService.Hold hold = null;
        if (entity instanceof ServerPlayer) {
            hold = null;
        } else if (entity instanceof LivingEntity living) {
            hold = HeldEntityService.hold(living, living.position(), Integer.MAX_VALUE / 2, true, owner(), KinesisService.HOLD_TAG);
        } else {
            entity.setNoGravity(true);
        }
        double altitude = ALTITUDE + random.nextDouble() * ALTITUDE_SPREAD;
        lifted.put(entity.getUUID(), new Lifted(entity, entity.position(), altitude, random.nextDouble() * Math.PI * 2.0D, hold));
        if (entity instanceof FallingBlockEntity) {
            ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ((FallingBlockEntity) entity).getBlockState()),
                    entity.getX(), entity.getY(), entity.getZ(), 6, 0.3D, 0.2D, 0.3D, 0.05D);
        }
    }

    /** Everything climbs over a second and a half toward its altitude, then sways where it hangs. */
    private void hold(int t) {
        double climb = 0.035D * tempo;
        for (Lifted up : lifted.values()) {
            Entity entity = up.entity();
            if (!entity.isAlive()) {
                continue;
            }
            double target = up.base().y + up.altitude();
            double y = Math.min(target, entity.getY() + Math.max(0.15D, (target - entity.getY()) * climb * 3.0D));
            double sway = Math.sin(t * 0.05D + up.phase()) * 0.4D;
            Vec3 at = new Vec3(up.base().x + sway, y, up.base().z + Math.cos(t * 0.04D + up.phase()) * 0.4D);
            if (up.hold() != null) {
                if (HeldEntityService.get(entity) == up.hold()) {
                    up.hold().position = at;
                }
            } else if (entity instanceof FallingBlockEntity block) {
                KinesisService.pin(block, at);
            } else if (entity instanceof ServerPlayer player) {
                KinesisService.tether(player, at);
            } else {
                entity.setPos(at.x, at.y, at.z);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.hurtMarked = true;
            }
            KinesisService.keepAloft(entity);
        }
    }

    private void haze(ServerLevel level) {
        int shown = 0;
        for (Lifted up : lifted.values()) {
            if (shown++ > 40) {
                break;
            }
            Entity entity = up.entity();
            level.sendParticles(ParticleTypes.WHITE_ASH, entity.getX(), entity.getY() - 0.4D, entity.getZ(), 2, 0.4D, 0.2D, 0.4D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ the choice

    @Override
    public boolean live() {
        return isAlive() && released < 0;
    }

    /** The choice, or the hang running out: a Drop, or all of it driven {@code together}. */
    @Override
    public void press(boolean together) {
        if (released >= 0 || !(level() instanceof ServerLevel level)) {
            return;
        }
        released = timelineTick();
        clapped = together;
        float share = together ? CLAP_SHARE : DROP_SHARE;
        for (Lifted up : lifted.values()) {
            Entity entity = up.entity();
            if (!entity.isAlive()) {
                continue;
            }
            Vec3 velocity;
            if (together) {
                Vec3 in = middle().subtract(entity.position());
                velocity = in.scale(0.1D);
                velocity = velocity.length() > CLAP_SPEED ? velocity.normalize().scale(CLAP_SPEED) : velocity;
            } else {
                velocity = new Vec3(0.0D, -3.2D, 0.0D);
            }
            release(up);
            if (entity instanceof FallingBlockEntity block) {
                KinesisService.loose(block, velocity);
            } else {
                KinesisService.impel(entity, velocity);
            }
            if (entity instanceof LivingEntity) {
                falling.put(entity.getUUID(), damage * share);
            }
        }
        lifted.clear();
        level.playSound(null, getX(), getY() + 20.0D, getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
        ApexQuake.shake(level, position(), 0.45D, radius * 1.2D, 30);
    }

    private Vec3 middle() {
        return position().add(0.0D, ALTITUDE + ALTITUDE_SPREAD * 0.5D, 0.0D);
    }

    private void release(Lifted up) {
        Entity entity = up.entity();
        if (up.hold() != null && HeldEntityService.get(entity) == up.hold()) {
            HeldEntityService.release(entity);
        } else if (!(entity instanceof FallingBlockEntity)) {
            entity.setNoGravity(false);
        }
    }

    /** After the choice: a body that lands is struck once, with its share; then it is free. */
    private void landings(ServerLevel level, ServerPlayer caster) {
        falling.entrySet().removeIf(entry -> {
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity body) || !body.isAlive()) {
                return true;
            }
            boolean met = clapped && body.position().distanceTo(middle()) < CLAP_REACH;
            if (!body.onGround() && !met) {
                return false;
            }
            SkillTargets.hurt(level, caster, body, entry.getValue(), definition(), false);
            level.sendParticles(ParticleTypes.EXPLOSION, body.getX(), body.getY() + 0.2D, body.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            return true;
        });
    }

    /** Never leave a hold behind: whatever is still up comes down where it is. */
    private void letGo(boolean struck) {
        for (Lifted up : lifted.values()) {
            if (up.entity().isAlive()) {
                release(up);
                if (up.entity() instanceof FallingBlockEntity block) {
                    KinesisService.loose(block, Vec3.ZERO);
                }
            }
        }
        lifted.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            letGo(false);
        }
        super.remove(reason);
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    /** For tests: things in the air now, and blocks torn so far. */
    public int liftedCount() {
        return lifted.size();
    }

    public int blocksTorn() {
        return blocksTorn;
    }

    public double radius() {
        return radius;
    }
}
