package com.efkrdnz.magical.entity;

import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Anchor for an Unstable Core: a magical altar's heart drawn as shapes that cannot be - a
 * tesseract turning through the fourth dimension, shells passing through each other, a one-sided
 * band, and glitches (UnstableCoreRenderer). Size 1 is about three and a half blocks across, so
 * {@code /summon magical:unstable_core ~ ~2 ~ {Size:3}} hangs a ten-block core.
 */
public final class UnstableCoreEntity extends EffectAnchorEntity {
    /** How far the core reaches at Size 1: the band's outer edge, the farthest thing drawn. */
    public static final float REACH = 1.75F;

    /** The motes the core draws in: a pale violet, the colour of its heart. */
    private static final int MOTE_COLOUR = 0xB89CFF;
    /** Ticks a mote takes to fall from the edge of the core into its heart. */
    private static final float MOTE_FALL_TICKS = 24.0F;

    public UnstableCoreEntity(EntityType<? extends UnstableCoreEntity> type, Level level) {
        super(type, level);
    }

    public static UnstableCoreEntity create(ServerLevel level, double x, double y, double z, float size) {
        UnstableCoreEntity core = new UnstableCoreEntity(MagicalEntities.UNSTABLE_CORE.get(), level);
        core.setPos(x, y, z);
        core.setSize(size);
        return core;
    }

    @Override
    protected float reach() {
        return REACH;
    }

    /** A few motes a second from the edge of the core, falling into its heart. */
    @Override
    protected void clientTick() {
        float size = size();
        if (random.nextFloat() > Math.min(0.9F, 0.3F * size)) {
            return;
        }
        Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
        Vec3 from = direction.scale(REACH * size * 1.25F);
        Vec3 velocity = from.scale(-1.0F / MOTE_FALL_TICKS);
        level().addParticle(new TintedParticleOptions(MagicalParticles.MOTE.get(), MOTE_COLOUR, 0.6F + 0.25F * Math.min(size, 4.0F)),
                getX() + from.x, getY() + from.y, getZ() + from.z, velocity.x, velocity.y, velocity.z);
    }
}
