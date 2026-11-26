package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The matter the Primordials throw, made on each client from synced state alone, one client tick at a
 * time. The particle setting is honoured: nothing at Minimal, half at Decreased. Nothing is born
 * within {@link #LENS_CLEARANCE} of the camera, so no Primordial ever paints the lens.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PrimordialFx {
    private static final double LENS_CLEARANCE = 1.6D;

    private PrimordialFx() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused() || !PrimordialCasts.any()) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return;
        }
        Emitter emitter = new Emitter(minecraft, status == ParticleStatus.DECREASED ? 0.5F : 1.0F);
        for (PrimordialEntity cast : PrimordialCasts.live()) {
            if (cast.kind() == PrimordialRules.Kind.DOOM) {
                DoomFx.tick(cast, emitter);
            } else if (cast.kind() == PrimordialRules.Kind.DAWN) {
                DawnFx.tick(cast, emitter);
            } else if (cast.kind() == PrimordialRules.Kind.SUNDER) {
                SunderFx.tick(cast, emitter);
            } else if (cast.kind() == PrimordialRules.Kind.GENESIS) {
                GenesisFx.tick(cast, emitter);
            } else if (cast.kind() == PrimordialRules.Kind.THE_DEEP) {
                DeepFx.tick(cast, emitter);
            } else if (cast.kind() == PrimordialRules.Kind.BEFORE) {
                BeforeFx.tick(cast, emitter);
            }
        }
    }

    /** Throws particles for one tick, thinned by the setting and kept off the lens. */
    static final class Emitter {
        private final Minecraft minecraft;
        private final Vec3 camera;
        final float density;

        Emitter(Minecraft minecraft, float density) {
            this.minecraft = minecraft;
            this.camera = minecraft.gameRenderer.getMainCamera().getPosition();
            this.density = density;
        }

        /** How many of {@code wanted} to throw this tick; a fraction becomes a chance. */
        int count(float wanted) {
            float scaled = wanted * density;
            int whole = (int) scaled;
            return whole + (minecraft.level.random.nextFloat() < scaled - whole ? 1 : 0);
        }

        float random() {
            return minecraft.level.random.nextFloat();
        }

        void emit(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
            if (camera.distanceToSqr(x, y, z) < LENS_CLEARANCE * LENS_CLEARANCE) {
                return;
            }
            minecraft.level.addParticle(options, true, true, x, y, z, vx, vy, vz);
        }
    }
}
