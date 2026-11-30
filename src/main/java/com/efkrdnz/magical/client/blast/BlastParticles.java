package com.efkrdnz.magical.client.blast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.efkrdnz.magical.magic.blast.BlastLook.Feature;
import com.efkrdnz.magical.magic.blast.BlastSignature;
import com.efkrdnz.magical.magic.blast.BlastTimeline;
import com.efkrdnz.magical.magic.visual.AccentPlan;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The matter a magical explosion throws, as real particles: the ground it stood on flung out as
 * debris, the attribute's own sparks and embers, the smoke that rolls off the cloud, motes drawn in
 * during an implosion's charge. Light is the shaders' ({@code MagicExplosionRenderer}); this is
 * only what has weight.
 *
 * <p>The particle setting is asked by hand, as {@code SpellAccents} does, because
 * {@code createParticle} skips vanilla's own gate: none at Minimal, every other one at Decreased.
 * Nothing is born within {@link AccentPlan#SPRITE_NEAR_CAMERA} of a first-person lens.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class BlastParticles {
    /** Past this nothing is thrown at all; nearer, less the further away (Emitter.lod). */
    private static final double FARTHEST = 160.0D;
    /** A blast this big throws this many times a two-block blast's matter, at most. */
    private static final float MOST_SCALE = 3.5F;

    private BlastParticles() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }
        List<MagicExplosionEntity> live = MagicExplosionEntity.clientLive();
        if (live.isEmpty()) {
            return;
        }
        Emitter emit = null;
        for (int i = live.size() - 1; i >= 0; i--) {
            MagicExplosionEntity blast = live.get(i);
            if (blast.isRemoved() || blast.level() != level) {
                // A level left without its entities being told: forget what it held.
                live.remove(i);
                continue;
            }
            BlastMemo memo = BlastMemo.of(blast);
            if (emit == null) {
                emit = Emitter.open(minecraft);
                if (emit == null) {
                    return;
                }
            }
            double far = minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(blast.position());
            if (far > FARTHEST + blast.spec().visualSize()) {
                continue;
            }
            emit.lod(far - blast.spec().visualSize());
            tick(emit, blast, memo);
        }
    }

    private static void tick(Emitter emit, MagicExplosionEntity blast, BlastMemo memo) {
        BlastTimeline t = blast.timeline();
        int age = Math.round(blast.age(0.0F));
        MagicAttribute attribute = blast.spec().attribute();
        BlastLook look = BlastLook.of(attribute);
        float size = blast.spec().visualSize();
        float scale = Math.min(MOST_SCALE, t.tempo() * t.tempo());
        Vec3 c = blast.position();
        if (age < 0) {
            if (t.chargeTicks() > 0) {
                gather(emit, c, size, t.charge(age), look, attribute);
            }
            return;
        }
        if (age == 0) {
            bang(emit, c, size, scale, look, attribute, memo);
        } else if (age < 6) {
            embers(emit, c, size, Math.round(4 * scale), look, attribute, 0.6D);
        }
        if (age > 2 && age < t.lifeTicks() * 0.7F && look.smokeDensity() > 0.2F && !t.collapses()
                && emit.random.nextFloat() < 0.5F * look.smokeDensity()) {
            float radius = t.fireballRadius(age);
            Vec3 at = c.add(emit.jitter(radius), t.rise(age) * 0.8D + emit.jitter(radius * 0.5D), emit.jitter(radius));
            emit.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), look.smoke(), 1.2F + 0.4F * size), at, emit.jitter(0.03D), 0.04D, emit.jitter(0.03D));
        }
        sequence(emit, blast, t, age, c, size, scale, look, memo);
    }

    /** What each attribute's own sequence throws while it plays out. */
    private static void sequence(Emitter emit, MagicExplosionEntity blast, BlastTimeline t, int age, Vec3 c, float size, float scale,
                                 BlastLook look, BlastMemo memo) {
        Vec3 floor = Float.isNaN(memo.groundDrop) ? null : c.subtract(0.0D, memo.groundDrop - 0.1D, 0.0D);
        switch (t.signature().kind()) {
            case INFERNO -> {
                // Embers raining out of the cloud once the front has passed, and dust dragged back in by the afterwind.
                if (age > t.shockTicks() && age < t.lifeTicks() * 0.75F) {
                    float radius = t.fireballRadius(age) * 1.6F;
                    double top = t.rise(age) * 1.1D + t.fireballRadius(age) * 0.3D;
                    for (int i = 0; i < Math.round(2 * scale); i++) {
                        Vec3 at = c.add(emit.jitter(radius), top, emit.jitter(radius));
                        emit.emit(i % 3 == 0 ? ParticleTypes.FALLING_LAVA : ParticleTypes.FLAME, at, emit.jitter(0.02D), -0.05D, emit.jitter(0.02D));
                    }
                }
                float wind = t.afterwind(age);
                if (wind > 0.1F && floor != null) {
                    double r = size * 2.5D;
                    for (int i = 0; i < Math.round(3 * scale * wind); i++) {
                        double a = emit.random.nextDouble() * Math.PI * 2.0D;
                        Vec3 at = floor.add(Math.cos(a) * r, 0.2D, Math.sin(a) * r);
                        emit.emit(ParticleTypes.POOF, at, -Math.cos(a) * 0.35D * wind, 0.03D, -Math.sin(a) * 0.35D * wind);
                    }
                }
            }
            case RADIANCE -> {
                // Motes of light drifting up out of the place it struck.
                if (age > 2 && age < t.lifeTicks() * 0.6F) {
                    for (int i = 0; i < Math.round(2 * scale); i++) {
                        Vec3 at = c.add(emit.jitter(size * 2.0D), emit.jitter(size * 0.5D), emit.jitter(size * 2.0D));
                        emit.emit(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON, at, 0.0D, 0.04D + emit.random.nextDouble() * 0.04D, 0.0D);
                    }
                }
            }
            case COLLAPSE -> {
                float k = t.collapse(age);
                if (k > 0.0F && k < 1.0F) {
                    // The ground it is eating and the light it bends, spiralling in.
                    double from = t.cloudRadius(t.collapseStart()) * (1.1D - 0.5D * k);
                    for (int i = 0; i < Math.round((3 + 6 * k) * scale); i++) {
                        double a = emit.random.nextDouble() * Math.PI * 2.0D;
                        Vec3 out = new Vec3(Math.cos(a), emit.jitter(0.3D), Math.sin(a));
                        Vec3 at = c.add(out.scale(from));
                        Vec3 v = out.scale(-from / 14.0D).add(new Vec3(-Math.sin(a), 0.0D, Math.cos(a)).scale(from / 10.0D));
                        ParticleOptions options = (i % 3 == 0 && memo.palette.length > 0)
                                ? new BlockParticleOption(ParticleTypes.BLOCK, memo.palette[emit.random.nextInt(memo.palette.length)])
                                : i % 3 == 1 ? ParticleTypes.REVERSE_PORTAL : new TintedParticleOptions(MagicalParticles.MOTE.get(), look.flame(), 0.8F);
                        emit.emit(options, at, v.x, v.y, v.z);
                    }
                }
                if (age == t.snapAge()) {
                    embers(emit, c, size, Math.round(30 * scale), look, MagicAttribute.DARK, 1.4D);
                }
            }
            case QUAKE -> {
                // The ground torn up in a ring as the front runs out along it.
                if (floor != null && !t.frontDone(age)) {
                    double r = t.groundRadius(age);
                    int count = Math.round(10 * scale);
                    for (int i = 0; i < count; i++) {
                        double a = (i + emit.random.nextDouble()) * Math.PI * 2.0D / count;
                        Vec3 at = floor.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
                        ParticleOptions options = memo.floor != null && memo.palette.length > 0
                                ? new BlockParticleOption(ParticleTypes.BLOCK, memo.palette[i % memo.palette.length]) : ParticleTypes.DUST_PLUME;
                        emit.emit(options, at, Math.cos(a) * 0.1D, 0.45D + emit.random.nextDouble() * 0.35D, Math.sin(a) * 0.1D);
                    }
                }
            }
            case TEMPEST -> {
                // The front: dust thrown along the ground, turned aside as the bodies are.
                if (floor != null && !t.frontDone(age)) {
                    double r = t.groundRadius(age);
                    int count = Math.round(8 * scale);
                    for (int i = 0; i < count; i++) {
                        double a = (i + emit.random.nextDouble()) * Math.PI * 2.0D / count;
                        Vec3 at = floor.add(Math.cos(a) * r, 0.2D, Math.sin(a) * r);
                        double vx = Math.cos(a) - 0.6D * Math.sin(a);
                        double vz = Math.sin(a) + 0.6D * Math.cos(a);
                        ParticleOptions options = i % 3 == 0 && memo.palette.length > 0
                                ? new BlockParticleOption(ParticleTypes.BLOCK, memo.palette[i % memo.palette.length]) : ParticleTypes.POOF;
                        emit.emit(options, at, vx * 0.35D, 0.08D, vz * 0.35D);
                    }
                }
                // The afterwind: a funnel of dust climbing and turning round the heart.
                float wind = t.afterwind(age);
                if (wind > 0.05F && floor != null) {
                    double height = size * 3.0D;
                    for (int i = 0; i < Math.round(5 * scale * wind); i++) {
                        double h = emit.random.nextDouble();
                        double r = size * (0.5D + 1.1D * h);
                        double a = emit.random.nextDouble() * Math.PI * 2.0D;
                        Vec3 at = floor.add(Math.cos(a) * r, h * height, Math.sin(a) * r);
                        double spin = 0.45D * wind;
                        ParticleOptions options = i % 4 == 0 ? ParticleTypes.GUST
                                : new TintedParticleOptions(MagicalParticles.WISP.get(), look.smoke(), 0.9F + 0.3F * size);
                        emit.emit(options, at, -Math.sin(a) * spin, 0.12D + 0.1D * h, Math.cos(a) * spin);
                    }
                }
            }
            case DELUGE -> {
                // Spray off the crest of the wall.
                if (floor != null && t.groundFade(age) > 0.05F) {
                    double r = t.groundRadius(age) * 0.82D;
                    double height = size * (1.3D - 0.9D * Math.min(1.0D, age / t.groundTicks()));
                    for (int i = 0; i < Math.round(8 * scale); i++) {
                        double a = emit.random.nextDouble() * Math.PI * 2.0D;
                        Vec3 at = floor.add(Math.cos(a) * r, height, Math.sin(a) * r);
                        emit.emit(ParticleTypes.SPLASH, at, Math.cos(a) * 0.2D, 0.2D, Math.sin(a) * 0.2D);
                    }
                }
            }
            case HEMORRHAGE, ABYSS -> {
                if (t.lingering(age)) {
                    double r = t.cloudRadius(age);
                    for (int i = 0; i < Math.round(2 * scale); i++) {
                        Vec3 at = c.add(emit.jitter(r), emit.jitter(size * 0.4D), emit.jitter(r));
                        ParticleOptions options = t.signature().kind() == BlastSignature.Kind.HEMORRHAGE
                                ? new DustParticleOptions(look.flame(), 1.2F) : (i % 2 == 0 ? ParticleTypes.SCULK_SOUL : ParticleTypes.SQUID_INK);
                        emit.emit(options, at, emit.jitter(0.01D), -0.01D, emit.jitter(0.01D));
                    }
                }
            }
            case REQUIEM -> {
                if (age > 2 && age < t.lifeTicks() * 0.6F) {
                    Vec3 at = c.add(emit.jitter(size * 1.5D), emit.jitter(size * 0.3D), emit.jitter(size * 1.5D));
                    emit.emit(ParticleTypes.SOUL, at, 0.0D, 0.06D, 0.0D);
                }
            }
            default -> {
            }
        }
    }

    /** An implosion's charge: motes from all round falling in to the heart. */
    private static void gather(Emitter emit, Vec3 c, float size, float charge, BlastLook look, MagicAttribute attribute) {
        int count = 2 + Math.round(4 * charge * Math.min(3.0F, size));
        for (int i = 0; i < count; i++) {
            Vec3 d = emit.direction();
            double from = size * (2.2D + emit.random.nextDouble());
            Vec3 at = c.add(d.scale(from));
            Vec3 v = d.scale(-from / 9.0D);
            ParticleOptions options = attribute == MagicAttribute.SPATIAL ? ParticleTypes.REVERSE_PORTAL
                    : new TintedParticleOptions(MagicalParticles.MOTE.get(), look.flame(), 0.6F + 0.3F * charge);
            emit.emit(options, at, v.x, v.y, v.z);
        }
    }

    /** The bang: debris, sparks, a ring of puffs at the ground, the attribute's own matter. */
    private static void bang(Emitter emit, Vec3 c, float size, float scale, BlastLook look, MagicAttribute attribute, BlastMemo memo) {
        double speed = 0.35D + 0.22D * Math.sqrt(size);
        int debris = Math.round((look.has(Feature.HEAVY_DEBRIS) ? 40 : 18) * scale);
        if (memo.palette.length > 0) {
            for (int i = 0; i < debris; i++) {
                BlockState state = memo.palette[emit.random.nextInt(memo.palette.length)];
                Vec3 d = emit.upward(0.45D);
                double s = speed * (0.6D + 0.9D * emit.random.nextDouble());
                emit.emit(new BlockParticleOption(ParticleTypes.BLOCK, state), c.add(d.scale(size * 0.3D)), d.x * s, d.y * s + 0.15D, d.z * s);
            }
        }
        embers(emit, c, size, Math.round(26 * scale), look, attribute, 1.0D);
        if (!Float.isNaN(memo.groundDrop) && memo.groundDrop < size * 1.5F) {
            Vec3 floor = c.subtract(0.0D, memo.groundDrop - 0.1D, 0.0D);
            int puffs = Math.round(16 * scale);
            double ring = 0.25D + 0.15D * Math.sqrt(size);
            for (int i = 0; i < puffs; i++) {
                double a = i * Math.PI * 2.0D / puffs + emit.random.nextDouble() * 0.3D;
                emit.emit(ParticleTypes.POOF, floor.add(Math.cos(a) * size * 0.4D, 0.0D, Math.sin(a) * size * 0.4D),
                        Math.cos(a) * ring, 0.02D, Math.sin(a) * ring);
            }
            if (memo.floor != null && !memo.floor.isAir()) {
                for (int i = 0; i < puffs; i++) {
                    double a = emit.random.nextDouble() * Math.PI * 2.0D;
                    emit.emit(ParticleTypes.DUST_PLUME, floor.add(Math.cos(a) * size * 0.6D, 0.0D, Math.sin(a) * size * 0.6D),
                            Math.cos(a) * ring * 0.6D, 0.05D, Math.sin(a) * ring * 0.6D);
                }
            }
        }
        if (look.smokeDensity() >= 0.8F && (attribute == MagicAttribute.FIRE || attribute == MagicAttribute.PRIMORDIAL)) {
            for (int i = 0; i < Math.round(3 * scale); i++) {
                emit.emit(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, c.add(emit.jitter(size * 0.5D), 0.0D, emit.jitter(size * 0.5D)), 0.0D, 0.07D, 0.0D);
            }
        }
        if (attribute == MagicAttribute.WATER) {
            for (int i = 0; i < Math.round(40 * scale); i++) {
                Vec3 d = emit.upward(0.6D);
                double s = speed * (0.5D + emit.random.nextDouble());
                emit.emit(ParticleTypes.SPLASH, c.add(d.scale(size * 0.5D)), d.x * s, d.y * s + 0.2D, d.z * s);
            }
        }
    }

    /** The attribute's own sparks, thrown out of the fireball. */
    private static void embers(Emitter emit, Vec3 c, float size, int count, BlastLook look, MagicAttribute attribute, double force) {
        double speed = (0.25D + 0.2D * Math.sqrt(size)) * force;
        for (int i = 0; i < count; i++) {
            Vec3 d = emit.direction();
            double s = speed * (0.4D + 0.9D * emit.random.nextDouble());
            Vec3 at = c.add(d.scale(size * 0.4D * emit.random.nextDouble()));
            emit.emit(spark(attribute, look, i, emit.random), at, d.x * s, d.y * s + 0.05D, d.z * s);
        }
    }

    private static ParticleOptions spark(MagicAttribute attribute, BlastLook look, int i, RandomSource random) {
        boolean alt = (i & 1) == 0;
        return switch (attribute) {
            case ARCANE -> alt ? new TintedParticleOptions(MagicalParticles.RUNE.get(), look.flame(), 1.0F) : ParticleTypes.ELECTRIC_SPARK;
            case FIRE -> alt ? ParticleTypes.FLAME : i % 5 == 0 ? ParticleTypes.LAVA : new TintedParticleOptions(MagicalParticles.MOTE.get(), look.flame(), 0.9F);
            case WATER -> alt ? ParticleTypes.SPLASH : new TintedParticleOptions(MagicalParticles.MOTE.get(), look.flame(), 0.7F);
            case SPATIAL -> alt ? ParticleTypes.REVERSE_PORTAL : new TintedParticleOptions(MagicalParticles.SHARD.get(), look.flame(), 1.0F);
            case SOUL -> alt ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL;
            case DIVINE -> alt ? ParticleTypes.END_ROD : new TintedParticleOptions(MagicalParticles.FEATHER.get(), look.flame(), 1.0F);
            case DARK -> alt ? ParticleTypes.REVERSE_PORTAL : new TintedParticleOptions(MagicalParticles.WISP.get(), look.smoke(), 1.2F);
            case BLOOD -> alt ? new DustParticleOptions(look.flame(), 1.4F) : new TintedParticleOptions(MagicalParticles.SHARD.get(), look.flame(), 0.9F);
            case CHAOS -> new TintedParticleOptions(MagicalParticles.SHARD.get(), alt ? look.flame() : look.rim(), 1.0F);
            case PRIMORDIAL -> alt ? ParticleTypes.DUST_PLUME : new TintedParticleOptions(MagicalParticles.MOTE.get(), look.flame(), 0.9F);
            case ELDRITCH -> alt ? ParticleTypes.SCULK_SOUL : new TintedParticleOptions(MagicalParticles.WISP.get(), look.flame(), 1.0F);
            case SWORD -> alt ? ParticleTypes.CRIT : new TintedParticleOptions(MagicalParticles.SHARD.get(), look.flame(), 1.0F);
            case WIND -> alt ? ParticleTypes.GUST : new TintedParticleOptions(MagicalParticles.WISP.get(), look.smoke(), 1.0F);
        };
    }

    /** One tick's spawning, gated by the particle setting and kept off the lens. */
    private static final class Emitter {
        private final ParticleEngine engine;
        private final RandomSource random;
        private int stride;
        private final int baseStride;
        private final Vec3 lens;
        private int counter;

        private Emitter(ParticleEngine engine, RandomSource random, int stride, Vec3 lens) {
            this.engine = engine;
            this.random = random;
            this.stride = stride;
            this.baseStride = stride;
            this.lens = lens;
        }

        static Emitter open(Minecraft minecraft) {
            ParticleStatus status = minecraft.options.particles().get();
            if (status == ParticleStatus.MINIMAL || minecraft.level == null) {
                return null;
            }
            Vec3 lens = minecraft.options.getCameraType().isFirstPerson() ? minecraft.gameRenderer.getMainCamera().getPosition() : null;
            return new Emitter(minecraft.particleEngine, minecraft.level.random, status == ParticleStatus.DECREASED ? 2 : 1, lens);
        }

        /** Fewer the further away: every one near, half by 48 blocks, a quarter by 96. */
        void lod(double distance) {
            stride = baseStride * (distance < 48.0D ? 1 : distance < 96.0D ? 2 : 4);
        }

        void emit(ParticleOptions options, Vec3 at, double vx, double vy, double vz) {
            if (stride > 1 && (counter++ % stride) != 0) {
                return;
            }
            double near = AccentPlan.SPRITE_NEAR_CAMERA;
            if (lens != null && lens.distanceToSqr(at) < near * near) {
                return;
            }
            Particle particle = engine.createParticle(options, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            if (particle != null) {
                particle.setParticleSpeed(vx, vy, vz);
            }
        }

        double jitter(double amount) {
            return (random.nextDouble() - 0.5D) * 2.0D * amount;
        }

        Vec3 direction() {
            Vec3 d = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
            double length = d.length();
            return length < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : d.scale(1.0D / length);
        }

        /** A direction in the upper half, leaning further up by {@code lift}. */
        Vec3 upward(double lift) {
            Vec3 d = direction();
            return new Vec3(d.x, Math.abs(d.y) + lift, d.z).normalize();
        }
    }
}
