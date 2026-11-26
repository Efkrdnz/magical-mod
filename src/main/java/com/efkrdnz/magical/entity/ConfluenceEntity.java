package com.efkrdnz.magical.entity;

import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Anchor for a Confluence: pairs of orbs fall inward on tilted spirals, merge, and sink into a heart
 * that sheds what it takes as a shell and two jets, so it never grows (ConfluenceRenderer, the
 * motion in ConfluenceMotion). {@code /summon magical:confluence ~ ~2 ~ {Size:2}}.
 */
public final class ConfluenceEntity extends EffectAnchorEntity {
    /** The start of a fall with a pair's width and glow, past the jets and the shells (ConfluenceMotion). */
    public static final float REACH = 2.85F;

    /** The dust drawn in from beyond the falls: a pale cyan. */
    private static final int DUST_COLOUR = 0x8CEBFF;
    private static final float DUST_FALL_TICKS = 30.0F;

    public ConfluenceEntity(EntityType<? extends ConfluenceEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected float reach() {
        return REACH;
    }

    /** A thin stream of dust falling in toward the heart from all round, the matter it feeds on. */
    @Override
    protected void clientTick() {
        float size = size();
        if (random.nextFloat() > Math.min(0.8F, 0.25F * size)) {
            return;
        }
        Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
        Vec3 from = direction.scale(REACH * size);
        Vec3 velocity = from.scale(-0.85F / DUST_FALL_TICKS);
        level().addParticle(new TintedParticleOptions(MagicalParticles.MOTE.get(), DUST_COLOUR, 0.45F + 0.2F * Math.min(size, 4.0F)),
                getX() + from.x, getY() + from.y, getZ() + from.z, velocity.x, velocity.y, velocity.z);
    }
}
