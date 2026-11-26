package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexSurface;
import com.efkrdnz.magical.magic.primordial.PrimordialDamage;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.DeepPlan;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Deep on the server. The sea is never placed - a million source blocks is not a spell - so this
 * class is the water: a body under {@link DeepShape}'s surface is in the sea. Its fire goes out, its
 * air runs down as it would under water (and it drowns when that is gone, unless it breathes water),
 * and a mob is slowed, buoyed and drawn toward the heart and down; a player is moved the same way by
 * their own client, and the server only keeps their flight count at nothing. Every
 * {@link DeepShape#TEETH_EVERY} ticks the teeth take the deepest drowning or submerged body: it is
 * marked {@link DeepShape#TEETH_LEAD} ticks ahead so every client can draw the ring closing, then
 * struck for true damage. The Brine Wall carries what its face catches outward instead.
 */
public final class DeepLaw extends PrimordialLaw {
    private static final float TEETH_SLICE = 0.25F;
    private static final float WALL_SLICE = 0.15F;
    /** Net air lost a tick: vanilla gives back 4 a tick to a body whose eyes are dry. */
    private static final int AIR_DRAIN = 5;
    private static final float DROWN = 2.0F;

    private final DeepShape shape;
    private final IntOpenHashSet caught = new IntOpenHashSet();
    private int[] heights;
    private int reach;
    private int ox;
    private int oy;
    private int oz;
    private int marked = -1;

    public DeepLaw(PrimordialEntity cast) {
        super(cast);
        this.shape = DeepShape.of(cast.perk(), cast.radius(), cast.duration(), cast.angle());
        if (shape.wall() && cast.owner() != null && !cast.scenario()) {
            // The wave runs out from its caster; a scenario keeps its aim, so it runs at the caller.
            cast.setPos(cast.owner().getX(), cast.owner().getY(), cast.owner().getZ());
        }
    }

    public DeepShape shape() {
        return shape;
    }

    @Override
    public int length() {
        return shape.length();
    }

    @Override
    public int aftermath() {
        return 60;
    }

    @Override
    public AABB reach() {
        double across = shape.radius() + 4.0D;
        double up = shape.wall() ? DeepShape.WALL_HEIGHT + 8.0D : DeepShape.DEPTH + 8.0D;
        double down = shape.undertow() ? DeepShape.CHANNEL_DEPTH + 10.0D : 24.0D;
        return cast.getBoundingBox().inflate(across, 0.0D, across).expandTowards(0.0D, up, 0.0D).expandTowards(0.0D, -down, 0.0D);
    }

    @Override
    public void begin(ServerLevel level) {
        capture(level);
        Vec3 c = cast.position();
        level.playSound(null, c.x, c.y, c.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 8.0F, 0.4F);
        ApexQuake.shake(level, c, 0.8D, shape.radius() * 1.5D, 40);
    }

    /** Reads the surface the plan builds on: the whole disc for Undertow's channels, the heart for the mound. */
    private void capture(ServerLevel level) {
        BlockPos at = cast.blockPosition();
        ox = at.getX();
        oy = at.getY();
        oz = at.getZ();
        reach = shape.undertow() ? (int) Math.ceil(shape.radius()) : shape.sea() ? DeepShape.BASIN : 0;
        int size = reach * 2 + 1;
        heights = new int[size * size];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = ox + dx;
                int z = oz + dz;
                heights[(dx + reach) * size + dz + reach] = level.hasChunk(x >> 4, z >> 4)
                        ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) : oy;
            }
        }
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        sound(level, age);
        if (age > shape.length()) {
            return;
        }
        for (LivingEntity body : bodies) {
            if (untouched(body)) {
                continue;
            }
            double x = body.getX() - cast.getX();
            double y = body.getY() - cast.getY();
            double z = body.getZ() - cast.getZ();
            if (shape.wall()) {
                wave(body, x, y, z, age);
            }
            if (shape.inSea(x, y, z, age)) {
                submerged(body, x, y, z, age);
            }
        }
        teeth(level, bodies, age);
    }

    /** The caster, and a player the water cannot reach: a spectator, or one in creative. */
    private boolean untouched(LivingEntity body) {
        return cast.exempts(body.getId()) || body instanceof Player player && (player.isSpectator() || player.isCreative());
    }

    private void sound(ServerLevel level, int age) {
        Vec3 c = cast.position();
        if (age % 60 == 0 && age < shape.length()) {
            level.playSound(null, c.x, c.y + shape.level(age), c.z, SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 6.0F, 0.4F);
        }
        if (shape.sea() && age == shape.drainStart()) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.CONDUIT_DEACTIVATE, SoundSource.HOSTILE, 8.0F, 0.4F);
        }
        if (shape.wall() && age <= DeepShape.WALL_TICKS && age % 10 == 0) {
            float a = (float) (age * 0.004D);
            double front = shape.wallFront(age);
            level.playSound(null, c.x + Math.cos(a) * front, c.y, c.z + Math.sin(a) * front, SoundEvents.GENERIC_SPLASH,
                    SoundSource.HOSTILE, 8.0F, 0.4F);
        }
    }

    /** In the sea: fire out, air down, and a mob slowed, buoyed and drawn in. */
    private void submerged(LivingEntity body, double x, double y, double z, int age) {
        body.clearFire();
        double eye = body.getEyeY() - cast.getY();
        if (shape.inSea(x, eye, z, age)) {
            breathe(body);
        }
        body.resetFallDistance();
        if (body instanceof ServerPlayer player) {
            // Their own client moves them; the server must not count the swim as floating.
            ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
            return;
        }
        if (body instanceof Player) {
            return;
        }
        double d = Math.max(0.5D, Math.sqrt(x * x + z * z));
        double pull = shape.current(d, age);
        Vec3 v = body.getDeltaMovement();
        double vy = shape.still() ? Math.min(v.y * 0.6D, -0.02D) : Math.max(-0.2D, v.y * 0.6D + 0.05D - shape.sink());
        body.setDeltaMovement(v.x * 0.72D - x / d * pull, vy, v.z * 0.72D - z / d * pull);
    }

    /** Air runs down under the sea as under water; when it is gone, the body drowns. */
    private static void breathe(LivingEntity body) {
        if (body.canBreatheUnderwater() || body.hasEffect(MobEffects.WATER_BREATHING)
                || (body instanceof Player player && player.getAbilities().invulnerable)) {
            return;
        }
        int air = body.getAirSupply() - AIR_DRAIN;
        if (air <= -20) {
            air = 0;
            body.hurt(body.damageSources().drown(), DROWN);
        }
        body.setAirSupply(air);
    }

    /** The Brine Wall's face: what it catches is struck once and carried out with it. */
    private void wave(LivingEntity body, double x, double y, double z, int age) {
        double d = Math.sqrt(x * x + z * z);
        if (!shape.carries(d, y, age)) {
            return;
        }
        if (caught.add(body.getId())) {
            PrimordialDamage.hurt(cast, body, Math.max(body.getMaxHealth() * WALL_SLICE, cast.stats().damage() * 0.005F));
        }
        body.resetFallDistance();
        if (body instanceof ServerPlayer player) {
            ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
            return;
        }
        double out = Math.max(0.5D, d);
        Vec3 v = body.getDeltaMovement();
        body.setDeltaMovement(x / out * 1.1D + v.x * 0.2D, Math.max(v.y, 0.25D), z / out * 1.1D + v.z * 0.2D);
    }

    /**
     * The teeth: the deepest body that is drowning or in the deepest third is marked ahead, so every
     * client draws the ring closing on it, and struck when the ring shuts.
     */
    private void teeth(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (shape.teethAt(age + DeepShape.TEETH_LEAD)) {
            LivingEntity victim = deepestPrey(bodies, age);
            marked = victim == null ? -1 : victim.getId();
            cast.setMark(marked);
            if (victim != null) {
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ELDER_GUARDIAN_CURSE,
                        SoundSource.HOSTILE, 1.5F, 1.4F);
            }
        }
        if (shape.teethAt(age) && marked >= 0) {
            for (LivingEntity body : bodies) {
                if (body.getId() == marked && body.isAlive() && shape.inSea(body.getX() - cast.getX(),
                        body.getY() - cast.getY(), body.getZ() - cast.getZ(), age)) {
                    bite(level, body);
                }
            }
        }
        if (marked >= 0 && age % DeepShape.TEETH_EVERY == 10) {
            marked = -1;
            cast.setMark(-1);
        }
    }

    private LivingEntity deepestPrey(List<LivingEntity> bodies, int age) {
        LivingEntity best = null;
        for (LivingEntity body : bodies) {
            double x = body.getX() - cast.getX();
            double y = body.getY() - cast.getY();
            double z = body.getZ() - cast.getZ();
            if (untouched(body) || !body.isAlive() || !shape.inSea(x, y, z, age)) {
                continue;
            }
            if ((body.getAirSupply() <= 0 || shape.deepest(y, age)) && (best == null || body.getY() < best.getY())) {
                best = body;
            }
        }
        return best;
    }

    private void bite(ServerLevel level, LivingEntity body) {
        PrimordialDamage.hurt(cast, body, Math.max(body.getMaxHealth() * TEETH_SLICE, cast.stats().damage() * 0.01F));
        level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SKELETON_HURT, SoundSource.HOSTILE, 2.0F, 0.4F);
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, body.getX(), body.getY(), body.getZ(), 30, 0.8D, 0.4D, 0.8D, 0.2D);
    }

    @Override
    public PrimordialTerrain.Custom custom() {
        return (level, pos, standing, arg) -> scour(standing, pos, arg);
    }

    /**
     * What the water does to a surface block: strips it, tears it away, or leaves it wet. Soil goes in
     * patches (DeepPlan.patch), so the scour leaves gullies and the wet ground puddles of mud. A pass
     * that strips soil takes it where the first patch runs high and, on its second pass, only where
     * it runs higher.
     */
    static BlockState scour(BlockState standing, BlockPos pos, int arg) {
        double soil = DeepPlan.patch(pos.getX(), pos.getZ(), 7.0D, 3);
        double wet = DeepPlan.patch(pos.getX(), pos.getZ(), 5.0D, 9);
        boolean strip = arg == DeepPlan.STRIP || arg == DeepPlan.STRIP_DEEP;
        boolean takes = strip && soil > (arg == DeepPlan.STRIP_DEEP ? 0.68D : 0.45D);
        BlockState air = Blocks.AIR.defaultBlockState();
        return switch (ApexSurface.classify(standing)) {
            case PLANT, SNOW -> arg == DeepPlan.WET ? null : air;
            case LEAVES, LOG, STRIPPED_LOG -> arg == DeepPlan.TEAR ? air : null;
            case SAND, DIRT -> takes ? air
                    : arg == DeepPlan.WET && wet > 0.6D && !standing.is(Blocks.SAND) ? Blocks.MUD.defaultBlockState() : null;
            case GRASS -> {
                if (strip) {
                    yield takes ? air : null;
                }
                if (arg == DeepPlan.TEAR) {
                    yield soil > 0.35D ? Blocks.DIRT.defaultBlockState() : null;
                }
                yield wet > 0.6D ? Blocks.MUD.defaultBlockState() : soil > 0.35D ? Blocks.DIRT.defaultBlockState() : null;
            }
            default -> standing.is(Blocks.GRAVEL) && takes ? air : null;
        };
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        if (heights == null) {
            capture(level);
        }
        int[] read = heights;
        int r = reach;
        int size = r * 2 + 1;
        int x0 = ox;
        int y0 = oy;
        int z0 = oz;
        MovingGround.Heights tops = (x, z) -> {
            int dx = x - x0;
            int dz = z - z0;
            return Math.abs(dx) > r || Math.abs(dz) > r ? y0 : read[(dx + r) * size + dz + r];
        };
        int sand = Block.getId(Blocks.SAND.defaultBlockState());
        int gravel = Block.getId(Blocks.GRAVEL.defaultBlockState());
        int cap = cap();
        return () -> DeepPlan.plan(shape, tops, x0, y0, z0, sand, gravel, cap);
    }

    @Override
    public int cap() {
        return 600_000;
    }
}
