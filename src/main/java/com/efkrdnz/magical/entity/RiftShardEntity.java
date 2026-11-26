package com.efkrdnz.magical.entity;

import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Anchor for a Rift Shard: a crystal with a screen-locked prism inside and a corona that grows
 * outward from its silhouette, whichever edges that is from where it is seen, with three splinters
 * orbiting it (RiftShardRenderer). {@code /summon magical:rift_shard ~ ~2 ~ {Size:2}}.
 */
public final class RiftShardEntity extends EffectAnchorEntity {
    /** The tip of the corona off the top apex, the farthest thing drawn (ShardGeometry.REACH). */
    public static final float REACH = 2.2F;

    /** The glints that drift up off it: a pale ice blue. */
    private static final int GLINT_COLOUR = 0x9FDFFF;

    public RiftShardEntity(EntityType<? extends RiftShardEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected float reach() {
        return REACH;
    }

    /** Now and then a glint lifts off the crystal and drifts up. */
    @Override
    protected void clientTick() {
        float size = size();
        if (random.nextFloat() > Math.min(0.6F, 0.15F * size)) {
            return;
        }
        double angle = random.nextDouble() * Math.PI * 2.0;
        double r = 0.45 * size * random.nextDouble();
        double y = (random.nextDouble() * 1.6 - 0.6) * size;
        level().addParticle(new TintedParticleOptions(MagicalParticles.MOTE.get(), GLINT_COLOUR, 0.5F + 0.2F * Math.min(size, 4.0F)),
                getX() + Math.cos(angle) * r, getY() + y, getZ() + Math.sin(angle) * r,
                0.0, 0.015 * size, 0.0);
    }
}
