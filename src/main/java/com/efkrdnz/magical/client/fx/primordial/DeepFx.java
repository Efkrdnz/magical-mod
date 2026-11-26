package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DeepRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Deep as matter, thrown round the viewer where it can be seen: the ground bubbling as the sea
 * wells up, spray breaking over the rim, bubbles rising and silt drifting in the water itself; the
 * Brine Wall throwing spray off its crest; Undertow's channels seething.
 */
final class DeepFx {
    private static final int BUBBLE = 0xCFEFF5;
    private static final int SILT = 0x6FA0A8;
    /** How far round the viewer the water's own matter is thrown. */
    private static final double NEAR = 14.0D;
    /** How far along the rim from the viewer the spray is thrown. */
    private static final double RIM_NEAR = 60.0D;

    private DeepFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        DeepShape shape = cast.deep();
        float t = DeepRenderer.time(cast, 0.0F);
        if (t < 0.0F || t > shape.length()) {
            return;
        }
        Vec3 origin = cast.position();
        Vec3 viewer = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        switch (shape.mode()) {
            case SEA, STILL -> {
                if (t < DeepShape.RISE_TICKS) {
                    welling(shape, t, origin, viewer, out);
                }
                if (!shape.still()) {
                    rim(shape, t, origin, viewer, out);
                }
                water(shape, t, origin, viewer, out);
            }
            case WALL -> crest(shape, t, origin, viewer, out);
            case UNDERTOW -> {
                water(shape, t, origin, viewer, out);
                seethe(shape, t, origin, viewer, out);
            }
        }
    }

    /** The rise: the ground bubbling and spitting round the viewer as the water comes up through it. */
    private static void welling(DeepShape shape, float t, Vec3 origin, Vec3 viewer, PrimordialFx.Emitter out) {
        int n = out.count(10.0F * (1.0F - t / DeepShape.RISE_TICKS));
        double level = shape.level(t);
        for (int i = 0; i < n; i++) {
            double x = viewer.x + (out.random() - 0.5D) * 40.0D;
            double z = viewer.z + (out.random() - 0.5D) * 40.0D;
            if (Math.hypot(x - origin.x, z - origin.z) > shape.radius()) {
                continue;
            }
            out.emit(ParticleTypes.SPLASH, x, origin.y + level + 0.1D, z, 0.0D, 0.25D, 0.0D);
        }
    }

    /** Spray breaking over the rim, along the stretch of it nearest the viewer. */
    private static void rim(DeepShape shape, float t, Vec3 origin, Vec3 viewer, PrimordialFx.Emitter out) {
        double extent = shape.extent(t);
        double bearing = Math.atan2(viewer.z - origin.z, viewer.x - origin.x);
        double span = Math.min(Math.PI, RIM_NEAR / Math.max(1.0D, extent));
        int n = out.count(8.0F);
        for (int i = 0; i < n; i++) {
            double a = bearing + (out.random() - 0.5D) * 2.0D * span;
            double x = Math.cos(a) * extent;
            double z = Math.sin(a) * extent;
            double y = shape.surface(x, z, t);
            out.emit(ParticleTypes.SPLASH, origin.x + x, origin.y + y, origin.z + z, Math.cos(a) * 0.1D, 0.3D, Math.sin(a) * 0.1D);
            if (out.random() < 0.3F) {
                out.emit(ParticleTypes.FALLING_WATER, origin.x + x * 1.01D, origin.y + y - out.random() * 6.0D, origin.z + z * 1.01D,
                        0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Bubbles rising and silt drifting through the water round the viewer. */
    private static void water(DeepShape shape, float t, Vec3 origin, Vec3 viewer, PrimordialFx.Emitter out) {
        int n = out.count(7.0F);
        for (int i = 0; i < n; i++) {
            double x = viewer.x + (out.random() - 0.5D) * 2.0D * NEAR;
            double y = viewer.y + (out.random() - 0.5D) * NEAR;
            double z = viewer.z + (out.random() - 0.5D) * 2.0D * NEAR;
            if (!shape.inSea(x - origin.x, y - origin.y, z - origin.z, t)) {
                continue;
            }
            if (out.random() < 0.45F) {
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), BUBBLE, 0.25F + out.random() * 0.3F),
                        x, y, z, 0.0D, 0.06D + out.random() * 0.06D, 0.0D);
            } else {
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), SILT, 0.2F + out.random() * 0.2F),
                        x, y, z, (out.random() - 0.5D) * 0.01D, -0.004D, (out.random() - 0.5D) * 0.01D);
            }
        }
    }

    /** The Brine Wall: spray thrown up off its crest and flung out ahead of it, near the viewer. */
    private static void crest(DeepShape shape, float t, Vec3 origin, Vec3 viewer, PrimordialFx.Emitter out) {
        double height = shape.wallHeight(t);
        if (height < 1.0D) {
            return;
        }
        double front = shape.wallFront(t);
        double bearing = Math.atan2(viewer.z - origin.z, viewer.x - origin.x);
        double span = Math.min(Math.PI, RIM_NEAR / Math.max(1.0D, front));
        int n = out.count(16.0F);
        for (int i = 0; i < n; i++) {
            double a = bearing + (out.random() - 0.5D) * 2.0D * span;
            double ca = Math.cos(a);
            double sa = Math.sin(a);
            double y = height * (0.75D + 0.3D * out.random());
            double r = front + height * 0.15D;
            double push = 0.25D + 0.35D * out.random();
            out.emit(ParticleTypes.CLOUD, origin.x + ca * r, origin.y + y, origin.z + sa * r, ca * push, 0.1D, sa * push);
            if (out.random() < 0.5F) {
                out.emit(ParticleTypes.SPLASH, origin.x + ca * (front + 1.0D), origin.y + 0.5D, origin.z + sa * (front + 1.0D),
                        ca * 0.3D, 0.4D, sa * 0.3D);
            }
        }
    }

    /** Undertow: the channels round the viewer seething, bubbles breaking at the water's face. */
    private static void seethe(DeepShape shape, float t, Vec3 origin, Vec3 viewer, PrimordialFx.Emitter out) {
        int n = out.count(12.0F);
        double y = origin.y + DeepShape.CHANNEL_LEVEL + 0.1D;
        for (int i = 0; i < n; i++) {
            double x = viewer.x + (out.random() - 0.5D) * 48.0D;
            double z = viewer.z + (out.random() - 0.5D) * 48.0D;
            if (!shape.channels().open(Mth.floor(x - origin.x), Mth.floor(z - origin.z), t, shape.length())) {
                continue;
            }
            out.emit(out.random() < 0.6F ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, x, y, z, 0.0D, 0.05D, 0.0D);
        }
    }
}
