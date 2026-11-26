package com.efkrdnz.magical.client.fx.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.particle.TintedSpriteParticle;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.primordial.CycloneFeed;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.magic.skill.water.CycloneSkill;
import com.efkrdnz.magical.magic.visual.AccentPlan;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The Cyclone's matter, thrown on each client from the storm's synced state: wisps riding the wall
 * at the funnel's own radius, the ground's dust and campfire smoke dragged round the foot, and the
 * element's own particle, all denser with every stack it was fed (x1, x1.5, x2, x2.5). The light of
 * it is the renderer's; this is only what it carries. Honours the particle setting and keeps off a
 * first-person lens the way {@code SpellAccents} does.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class CycloneFx {
    private static final double MAX_DISTANCE = 160.0D;
    /** Wisps are thrown no higher than this above the foot: past it the renderer carries the wall. */
    private static final double WISP_CEILING = 120.0D;
    private static final int DUST_TINT = 0x9C8C6A;
    private static final int DUST_DARK = 0x6B5E48;
    private static final float[] DENSITY = {1.0F, 1.5F, 2.0F, 2.5F};

    private CycloneFx() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Vec3 lens = minecraft.options.getCameraType().isFirstPerson() ? camera : null;
        int stride = status == ParticleStatus.DECREASED ? 2 : 1;
        for (CycloneEntity storm : level.getEntitiesOfClass(CycloneEntity.class, new AABB(camera, camera).inflate(MAX_DISTANCE, 512.0D, MAX_DISTANCE))) {
            emit(minecraft.particleEngine, level.random, stride, lens, storm);
        }
    }

    private static void emit(ParticleEngine engine, RandomSource random, int stride, Vec3 lens, CycloneEntity storm) {
        CycloneFeed.State state = storm.state();
        StormElement element = state.element();
        int t = storm.timelineTick();
        double height = storm.height();
        double shown;
        float density = DENSITY[Math.max(0, Math.min(3, state.stacks()))];
        if (storm.phase() == CycloneEntity.FORMING) {
            shown = height * Math.min(1.0D, t / (double) Math.max(1, storm.chargeTicks()));
            density *= 0.5F;
        } else if (storm.phase() == CycloneEntity.DISPELLING) {
            shown = height * Math.max(0.0D, 1.0D - (t - storm.phaseAt()) / (double) Cyclone.DISPEL_TICKS);
            density *= 0.3F;
        } else {
            shown = height;
        }
        Vec3 foot = storm.position();
        double spin = storm.spin();
        int tint = element == StormElement.DUST ? DUST_TINT : element.color();
        double ceiling = Math.min(shown, WISP_CEILING);
        int wall = (int) (40 * density);
        for (int i = 0; i < wall; i += stride) {
            double h = ceiling * Math.pow(random.nextDouble(), 0.8D);
            double r = Cyclone.radiusAt(h, height) * (0.92D + 0.16D * random.nextDouble());
            double a = random.nextDouble() * Math.PI * 2.0D;
            double speed = r * spin * 1.2D;
            int colour = i % 3 == 0 ? DUST_DARK : (i & 3) == 1 ? DUST_TINT : tint;
            float size = (float) (1.2D + 1.2D * random.nextDouble() + 2.0D * h / Math.max(1.0D, ceiling));
            emit(engine, lens, new TintedParticleOptions(MagicalParticles.WISP.get(), colour, size),
                    foot.x + Math.cos(a) * r, foot.y + h, foot.z + Math.sin(a) * r,
                    -Math.sin(a) * speed, 0.05D + 0.08D * random.nextDouble(), Math.cos(a) * speed);
        }
        // the skirt: the ground's dust and smoke dragged round the foot, wider than the funnel
        int skirt = (int) (8 * density);
        for (int i = 0; i < skirt; i += stride) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            double r = Cyclone.FOOT_R * (1.0D + 0.8D * random.nextDouble());
            ParticleOptions puff = (i & 1) == 0 ? ParticleTypes.DUST_PLUME : ParticleTypes.CAMPFIRE_COSY_SMOKE;
            emit(engine, lens, puff, foot.x + Math.cos(a) * r, foot.y + 0.3D + random.nextDouble(), foot.z + Math.sin(a) * r,
                    -Math.sin(a) * 0.35D - Math.cos(a) * 0.05D, 0.04D, Math.cos(a) * 0.35D - Math.sin(a) * 0.05D);
        }
        ParticleOptions matter = CycloneSkill.matter(element);
        int bits = (int) ((element == StormElement.DUST ? 3 : 8) * density);
        for (int i = 0; i < bits; i += stride) {
            double h = ceiling * random.nextDouble();
            double r = Cyclone.radiusAt(h, height) * 0.9D;
            double a = random.nextDouble() * Math.PI * 2.0D;
            emit(engine, lens, matter, foot.x + Math.cos(a) * r, foot.y + h, foot.z + Math.sin(a) * r,
                    -Math.sin(a) * 0.3D, 0.05D, Math.cos(a) * 0.3D);
        }
        int sinceFed = t - storm.fedTick();
        if (sinceFed >= 0 && sinceFed < 6) {
            for (int i = 0; i < 24; i += stride) {
                double h = ceiling * random.nextDouble();
                double a = random.nextDouble() * Math.PI * 2.0D;
                double r = Cyclone.radiusAt(h, height);
                emit(engine, lens, new TintedParticleOptions(MagicalParticles.MOTE.get(), element.color(), 1.6F),
                        foot.x + Math.cos(a) * r, foot.y + h, foot.z + Math.sin(a) * r, Math.cos(a) * 0.2D, 0.1D, Math.sin(a) * 0.2D);
            }
        }
    }

    private static void emit(ParticleEngine engine, Vec3 lens, ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
        if (lens != null && lens.distanceToSqr(x, y, z) < AccentPlan.SPRITE_NEAR_CAMERA * AccentPlan.SPRITE_NEAR_CAMERA) {
            return;
        }
        Particle particle = engine.createParticle(options, x, y, z, 0.0D, 0.0D, 0.0D);
        if (particle != null && !(particle instanceof TintedSpriteParticle && vx == 0.0D && vy == 0.0D && vz == 0.0D)) {
            particle.setParticleSpeed(vx, vy, vz);
        }
    }
}
