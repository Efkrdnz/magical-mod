package com.efkrdnz.magical.client.fx.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import com.efkrdnz.magical.magic.apex.FinalJudgement;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The sustained matter of a catastrophe, made on each client from synced state rather than sent:
 * Judgement's burning band, Event Horizon's edge, Celestial Meridian's embers, snow and seam. A field a
 * hundred blocks across is far too many particles to send, so each client draws only what is near its own
 * camera - a fixed number of tries a tick, near the camera only - and
 * honours the particle setting and the lens by hand, since {@code createParticle} skips both.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ApexFx {
    private static final double LENS = 2.0D;
    /** Celestial Meridian: matter round the camera, and the seam where the circle passes it, tries a tick. */
    private static final int MERIDIAN_TRIES = 48;
    private static final int SEAM_TRIES = 12;
    /** Frost shards' tint; the options are built at use, since this class loads before the particle registry is bound. */
    private static final int FROST = 0xBFE6FF;
    /** Judgement: how far off a cast is looked for, how near the band must pass, and its tries a tick. */
    private static final double JUDGEMENT_SEEN = 200.0D;
    private static final double BAND_NEAR = 48.0D;
    private static final int BAND_TRIES = 60;
    /** Nearer the camera than this a band's smoke is the small puff, never the large one; nearer than {@link #LENS} there is none. */
    private static final double SMOKE_NEAR = 12.0D;
    /** Event Horizon: the motes marking the field's edge, near this camera only. */
    private static final int HORIZON_TRIES = 40;

    private ApexFx() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return;
        }
        double share = status == ParticleStatus.DECREASED ? 0.5D : 1.0D;
        Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
        boolean firstPerson = minecraft.options.getCameraType() == CameraType.FIRST_PERSON;
        for (CelestialMeridianEntity sphere : level.getEntitiesOfClass(CelestialMeridianEntity.class,
                new AABB(eye, eye).inflate(CelestialMeridianEntity.CLIENT_REACH))) {
            meridian(minecraft, level, sphere, eye, firstPerson, share);
        }
        for (FinalJudgementEntity judgement : level.getEntitiesOfClass(FinalJudgementEntity.class, new AABB(eye, eye).inflate(JUDGEMENT_SEEN))) {
            burnBand(minecraft, level, judgement, eye, firstPerson, share);
        }
        for (EventHorizonEntity well : level.getEntitiesOfClass(EventHorizonEntity.class, new AABB(eye, eye).inflate(EventHorizonEntity.CLIENT_REACH))) {
            horizon(minecraft, level, well, eye, firstPerson, share);
        }
    }

    /**
     * Where Event Horizon's field ends: portal motes on the sphere of its reach R, on the stretch of it
     * within {@link #BAND_NEAR} of this camera, drifting in toward the core, through the Lensing and the
     * Fall. The edge is the only thing on the ground that says where the pull begins.
     */
    private static void horizon(Minecraft minecraft, ClientLevel level, EventHorizonEntity well, Vec3 eye, boolean firstPerson, double share) {
        int t = well.timelineTick();
        if (!well.armed() || t >= EventHorizon.IMPLOSION) {
            return;
        }
        double radius = well.radius();
        Vec3 core = well.position();
        Vec3 toEye = eye.subtract(core);
        double distance = toEye.length();
        if (distance < 1.0E-3D || Math.abs(distance - radius) > BAND_NEAR) {
            return;
        }
        Vec3 facing = toEye.scale(1.0D / distance);
        double half = Math.min(Math.PI, BAND_NEAR / radius);
        RandomSource random = level.getRandom();
        for (int i = 0; i < HORIZON_TRIES * share; i++) {
            Vec3 jitter = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(half * 0.6D);
            Vec3 dir = facing.add(jitter).normalize();
            Vec3 at = core.add(dir.scale(radius));
            if (at.distanceTo(eye) > BAND_NEAR || firstPerson && at.distanceTo(eye) < LENS
                    || at.y < level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z))) {
                continue;
            }
            Vec3 in = dir.scale(-0.08D);
            emit(minecraft, ParticleTypes.REVERSE_PORTAL, at, in.x, in.y, in.z);
        }
    }

    /**
     * Judgement's heat front as it runs out to the rim: flames, smoke and white ash along the ring the
     * front stands on, only on the stretch of it within {@link #BAND_NEAR} of this camera, at most
     * {@link #BAND_TRIES} a tick. The front's radius is the entity's own, from its synced radius and tempo.
     */
    private static void burnBand(Minecraft minecraft, ClientLevel level, FinalJudgementEntity judgement, Vec3 eye, boolean firstPerson, double share) {
        int t = judgement.timelineTick();
        FinalJudgement.Times times = judgement.times();
        if (t < times.impact() || t >= times.sentenceEnd()) {
            return;
        }
        double front = judgement.front(t);
        if (front >= judgement.radius() - 0.5D) {
            return;
        }
        double cx = judgement.getX();
        double cz = judgement.getZ();
        double toEye = Math.hypot(eye.x - cx, eye.z - cz);
        if (Math.abs(toEye - front) > BAND_NEAR + 8.0D) {
            return;
        }
        double bearing = Math.atan2(eye.z - cz, eye.x - cx);
        double half = Math.min(Math.PI, BAND_NEAR / Math.max(1.0D, front));
        RandomSource random = level.getRandom();
        for (int i = 0; i < BAND_TRIES * share; i++) {
            double a = bearing + (random.nextDouble() * 2.0D - 1.0D) * half;
            double r = front + (random.nextDouble() - 0.5D) * 3.0D;
            double x = cx + Math.cos(a) * r;
            double z = cz + Math.sin(a) * r;
            double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + random.nextDouble() * 1.5D;
            Vec3 at = new Vec3(x, y, z);
            double near = at.distanceTo(eye);
            // a third-person camera is a lens too: the dark puffs stay off it whatever the view
            if (near > BAND_NEAR || near < LENS) {
                continue;
            }
            float roll = random.nextFloat();
            ParticleOptions smoke = near < SMOKE_NEAR ? ParticleTypes.SMOKE : ParticleTypes.LARGE_SMOKE;
            ParticleOptions kind = roll < 0.55F ? ParticleTypes.FLAME : roll < 0.85F ? smoke : ParticleTypes.WHITE_ASH;
            emit(minecraft, kind, at, (random.nextDouble() - 0.5D) * 0.02D, 0.04D + random.nextDouble() * 0.08D, (random.nextDouble() - 0.5D) * 0.02D);
        }
    }

    /**
     * Celestial Meridian round this camera: on the Day side embers rising and white ash, on the Night
     * side snow falling and frost shards, and where the turning circle passes within
     * {@link #BAND_NEAR} of the camera a seam of light. Only inside the sphere and in open air, at most
     * {@link #MERIDIAN_TRIES} and {@link #SEAM_TRIES} a tick.
     */
    private static void meridian(Minecraft minecraft, ClientLevel level, CelestialMeridianEntity sphere, Vec3 eye, boolean firstPerson, double share) {
        int t = sphere.timelineTick();
        Vec3 c = sphere.position();
        double radius = sphere.radius();
        if (t >= Meridian.TOTAL || eye.distanceTo(c) > radius + BAND_NEAR) {
            return;
        }
        double angle = sphere.angleAt(t);
        double nx = Math.cos(angle);
        double nz = Math.sin(angle);
        RandomSource random = level.getRandom();
        for (int i = 0; i < MERIDIAN_TRIES * share; i++) {
            Vec3 at = eye.add(random.nextGaussian() * 14.0D, random.nextDouble() * 14.0D - 4.0D, random.nextGaussian() * 14.0D);
            if (!open(level, at, c, radius, eye, firstPerson)) {
                continue;
            }
            boolean day = (at.x - c.x) * nx + (at.z - c.z) * nz > 0.0D;
            float roll = random.nextFloat();
            if (day) {
                emit(minecraft, roll < 0.6F ? ParticleTypes.SMALL_FLAME : ParticleTypes.WHITE_ASH, at,
                        (random.nextDouble() - 0.5D) * 0.02D, 0.02D + random.nextDouble() * 0.04D, (random.nextDouble() - 0.5D) * 0.02D);
            } else {
                emit(minecraft, roll < 0.7F ? ParticleTypes.SNOWFLAKE : new TintedParticleOptions(MagicalParticles.SHARD.get(), FROST, 1.0F), at,
                        (random.nextDouble() - 0.5D) * 0.02D, -0.03D, (random.nextDouble() - 0.5D) * 0.02D);
            }
        }
        // the seam: the circle's plane where it passes near the camera
        double off = (eye.x - c.x) * nx + (eye.z - c.z) * nz;
        if (Math.abs(off) > BAND_NEAR) {
            return;
        }
        Vec3 foot = eye.subtract(nx * off, 0.0D, nz * off);
        for (int i = 0; i < SEAM_TRIES * share; i++) {
            double along = (random.nextDouble() - 0.5D) * 2.0D * BAND_NEAR * 0.6D;
            Vec3 at = foot.add(-nz * along, random.nextDouble() * 16.0D - 4.0D, nx * along);
            if (!open(level, at, c, radius, eye, firstPerson)) {
                continue;
            }
            float roll = random.nextFloat();
            ParticleOptions kind = roll < 0.4F ? ParticleTypes.END_ROD : roll < 0.7F ? ParticleTypes.SMALL_FLAME : ParticleTypes.SNOWFLAKE;
            emit(minecraft, kind, at, nx * 0.02D, 0.01D, nz * 0.02D);
        }
    }

    /** Inside the sphere, off the lens, in air. */
    private static boolean open(ClientLevel level, Vec3 at, Vec3 c, double radius, Vec3 eye, boolean firstPerson) {
        if (at.distanceToSqr(c) > radius * radius || firstPerson && at.distanceTo(eye) < LENS) {
            return false;
        }
        return level.getBlockState(BlockPos.containing(at)).isAir();
    }

    private static void emit(Minecraft minecraft, ParticleOptions kind, Vec3 at, double vx, double vy, double vz) {
        minecraft.particleEngine.createParticle(kind, at.x, at.y, at.z, vx, vy, vz);
    }
}
