package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialDamage;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.DawnShape;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dawn on the server. The sun stands where {@link DawnShape} says; a body with a clear line to it
 * gathers Exposure - fire past {@link #IGNITE_AT}, then a slice of its health every
 * {@link #HURT_EVERY} ticks that grows with the Exposure - and loses it again in the shade. Shade is
 * the only shelter and the light eats it: the block between a sheltered body and the sun, found from
 * the sun side so a roof goes from the outside in, is burned away every {@link #EAT_EVERY} ticks.
 * Black Sun turns it over: the shade burns, the light shelters, and nothing is eaten.
 *
 * <p>The ground is planned by the shape as heat steps per surface column, in rings out from the foot
 * of the sun; each step asks here whether the column is lit at that moment (a march along the
 * heightmap toward the sun) and takes one step of {@link DawnBurn} if it is.
 */
public final class DawnLaw extends PrimordialLaw {
    private static final float GAIN = 3.0F;
    private static final float COOL = 2.0F;
    private static final float FULL = 100.0F;
    private static final float IGNITE_AT = 30.0F;
    private static final int HURT_EVERY = 10;
    /** The share of a body's health one hurt takes at full Exposure. */
    private static final float SLICE = 0.06F;
    private static final int EAT_EVERY = 5;
    /** A march toward the sun stops looking once it is this far above where it began. */
    private static final double MARCH_CAP = 96.0D;

    private final DawnShape shape;
    private final Int2FloatOpenHashMap exposure = new Int2FloatOpenHashMap();
    private final Int2IntOpenHashMap nextEat = new Int2IntOpenHashMap();
    private int age;

    public DawnLaw(PrimordialEntity cast) {
        super(cast);
        this.shape = DawnShape.of(cast.perk(), cast.radius(), cast.duration());
    }

    @Override
    public int length() {
        return shape.length();
    }

    @Override
    public int aftermath() {
        return DawnShape.FADE_TICKS + 40;
    }

    @Override
    public AABB reach() {
        double across = shape.radius() + 4.0D;
        return cast.getBoundingBox().inflate(across, 0.0D, across).expandTowards(0.0D, DawnShape.PEAK + 8.0D, 0.0D)
                .expandTowards(0.0D, -48.0D, 0.0D);
    }

    /** Where the sun stands at law tick {@code t}. */
    public Vec3 sunAt(double t) {
        return cast.position().add(shape.sunX(t), shape.sunY(t), shape.sunZ(t));
    }

    @Override
    public void begin(ServerLevel level) {
        Vec3 at = cast.position();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 6.0F, 0.4F);
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        this.age = age;
        double intensity = shape.intensity(age);
        if (intensity <= 0.0D) {
            return;
        }
        Vec3 sun = sunAt(age);
        if (age % 40 == 0) {
            level.playSound(null, cast.getX(), cast.getY(), cast.getZ(), SoundEvents.BLAZE_BURN, SoundSource.HOSTILE,
                    4.0F + 4.0F * (float) intensity, 0.4F);
        }
        if (age % 2 != 0) {
            return;
        }
        double reach = shape.radius() + 2.0D;
        int natures = com.efkrdnz.magical.magic.physics.SpaceMagic.naturesOf(cast);
        for (LivingEntity body : bodies) {
            if (Math.hypot(body.getX() - cast.getX(), body.getZ() - cast.getZ()) > reach) {
                continue;
            }
            BlockHitResult hit = level.clip(new ClipContext(sun, body.getEyePosition(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, body));
            boolean lit = hit.getType() == HitResult.Type.MISS;
            // No air, no heat: a body in a vacuum is not touched by the sun at all (the Black Sun is not heat).
            boolean insulated = com.efkrdnz.magical.magic.physics.SpaceMagic.onBody(body, cast.owner(), natures) <= 0.0D;
            boolean harmed = shape.black() != lit && !insulated;
            expose(level, body, harmed, intensity, age);
            if (!lit && !insulated && !shape.black() && hit.getType() == HitResult.Type.BLOCK) {
                eat(level, body, hit.getBlockPos(), age);
            }
        }
    }

    private void expose(ServerLevel level, LivingEntity body, boolean harmed, double intensity, int age) {
        int id = body.getId();
        float was = exposure.get(id);
        float now = harmed ? Math.min(FULL, was + GAIN * (float) intensity) : Math.max(0.0F, was - COOL);
        exposure.put(id, now);
        if (!harmed || now < IGNITE_AT) {
            return;
        }
        body.igniteForSeconds(3.0F);
        if (age % HURT_EVERY == 0) {
            float scale = Mth.clamp(1.0F + cast.stats().tuning().damage() * 0.05F, 0.5F, 2.0F);
            float amount = body.getMaxHealth() * SLICE * (now / FULL) * (float) intensity * scale;
            PrimordialDamage.hurt(cast, body, Math.max(1.0F, Math.max(amount, cast.stats().damage() * 0.08F * (now / FULL))));
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.7F);
        }
    }

    /** The light takes the block between a sheltered body and the sun, outside first. */
    private void eat(ServerLevel level, LivingEntity body, BlockPos pos, int age) {
        int id = body.getId();
        if (nextEat.getOrDefault(id, Integer.MIN_VALUE) > age || cast.terrain() == null) {
            return;
        }
        nextEat.put(id, age + EAT_EVERY);
        if (level.getBlockState(pos).isAir()) {
            return;
        }
        int before = cast.terrain().changed();
        cast.terrain().write(pos.asLong(), PrimordialCell.erase());
        if (cast.terrain().changed() > before || !cast.terrain().real()) {
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 8, 0.35D, 0.35D, 0.35D, 0.02D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 3, 0.3D, 0.2D, 0.3D, 0.01D);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.8F, 0.6F);
        }
    }

    @Override
    public PrimordialTerrain.Custom custom() {
        return (level, pos, standing, stage) -> lit(level, pos) ? DawnBurn.next(level, pos, standing) : null;
    }

    /** Whether the top of the block at {@code pos} sees the sun: a march along the heightmap toward it. */
    private boolean lit(ServerLevel level, BlockPos pos) {
        Vec3 sun = sunAt(age);
        double fx = pos.getX() + 0.5D;
        double fy = pos.getY() + 1.0D;
        double fz = pos.getZ() + 0.5D;
        double dx = sun.x - fx;
        double dy = sun.y - fy;
        double dz = sun.z - fz;
        if (dy <= 0.0D) {
            return false;
        }
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat < 0.5D) {
            return true;
        }
        double rise = dy / flat;
        double ux = dx / flat;
        double uz = dz / flat;
        for (double s = 1.0D; s < flat; s += 1.0D) {
            double y = fy + s * rise;
            if (y > fy + MARCH_CAP) {
                return true;
            }
            int x = Mth.floor(fx + ux * s);
            int z = Mth.floor(fz + uz * s);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                return true;
            }
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) > y) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        BlockPos at = cast.blockPosition();
        int cap = cap();
        return () -> shape.plan(at.getX(), at.getZ(), cap);
    }

    @Override
    public int cap() {
        return 400_000;
    }
}
