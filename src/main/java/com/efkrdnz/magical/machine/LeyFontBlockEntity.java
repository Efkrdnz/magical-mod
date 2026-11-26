package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.machine.core.LeyFont;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Ley Font's well. It asks whether another font crowds it now and then, not every pulse. */
public final class LeyFontBlockEntity extends BlockEntity implements ManaNode {
    private static final int CROWD_EVERY = 200;

    private boolean crowded;
    private long crowdAsked = Long.MIN_VALUE;

    public LeyFontBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.LEY_FONT.get(), pos, state);
    }

    public boolean crowded() {
        if (level != null && level.getGameTime() - crowdAsked >= CROWD_EVERY) {
            crowdAsked = level.getGameTime();
            crowded = false;
            int reach = LeyFont.CROWD_REACH;
            for (BlockPos near : BlockPos.betweenClosed(worldPosition.offset(-reach, -reach, -reach), worldPosition.offset(reach, reach, reach))) {
                // Never loads a chunk to look: a font across an unloaded border is not counted until it is here.
                if (!near.equals(worldPosition) && level.isLoaded(near) && level.getBlockState(near).getBlock() instanceof LeyFontBlock) {
                    crowded = true;
                    break;
                }
            }
        }
        return crowded;
    }

    /** What it draws each pulse where it stands now. */
    public int drawnEachPulse() {
        if (level == null) {
            return 0;
        }
        boolean night = !level.dimensionType().hasFixedTime() && !level.isDay();
        return LeyFont.drawn(night, level.canSeeSky(worldPosition.above()), crowded());
    }

    void serverTick() {
        if (level != null && level.getGameTime() % LeyFont.PULSE_TICKS == 0L) {
            ManaNetwork.give(level, worldPosition, drawnEachPulse());
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ManaNetwork.changed();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ManaNetwork.changed();
    }
}
