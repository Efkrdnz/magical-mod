package com.efkrdnz.magical.client.blast;

import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.blast.BlastCrater;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a client learns about a blast the first time it sees it, before the bang changes the ground:
 * how far below the centre the floor is (for the rings and the dust skirt), and which blocks lie
 * where the crater will be, so the debris thrown is the ground that was really there.
 */
public final class BlastMemo {
    private static final int SAMPLES = 40;
    private static final int PALETTE = 12;

    /** Blocks from the centre down to the floor; NaN when there is none near enough to matter. */
    public final float groundDrop;
    /** The face struck under the centre, or null. */
    public final BlockState floor;
    public final BlockState[] palette;
    /** Whether the viewer's eye was walled off from the centre, and the game tick that was asked at: one ray a tick, not a frame. */
    private long hiddenAt = Long.MIN_VALUE;
    private boolean hidden;

    private BlastMemo(float groundDrop, BlockState floor, BlockState[] palette) {
        this.groundDrop = groundDrop;
        this.floor = floor;
        this.palette = palette;
    }

    public static BlastMemo of(MagicExplosionEntity blast) {
        Object memo = blast.clientMemo;
        if (memo instanceof BlastMemo known) {
            return known;
        }
        BlastMemo made = read(blast);
        blast.clientMemo = made;
        return made;
    }

    /** Whether a wall stands between {@code eye} and the blast, asked at most once a game tick. */
    public boolean hidden(MagicExplosionEntity blast, Vec3 eye, net.minecraft.world.entity.Entity viewer) {
        long now = blast.level().getGameTime();
        if (now != hiddenAt) {
            hiddenAt = now;
            hidden = blast.level().clip(new ClipContext(eye, blast.position(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                    viewer)).getType() == HitResult.Type.BLOCK;
        }
        return hidden;
    }

    private static BlastMemo read(MagicExplosionEntity blast) {
        Level level = blast.level();
        BlastSpec spec = blast.spec();
        Vec3 centre = blast.position();
        double reach = spec.visualSize() * 1.6D + 2.0D;
        BlockHitResult hit = level.clip(new ClipContext(centre, centre.subtract(0.0D, reach, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, blast));
        float drop = Float.NaN;
        BlockState floor = null;
        if (hit.getType() == HitResult.Type.BLOCK) {
            drop = (float) (centre.y - hit.getLocation().y);
            floor = level.getBlockState(hit.getBlockPos());
        }
        List<BlockState> palette = new ArrayList<>();
        float crater = BlastCrater.reach(spec.effectiveDestruction());
        RandomSource random = RandomSource.create(blast.seed());
        double sampleReach = Math.max(1.5D, crater);
        for (int i = 0; i < SAMPLES && palette.size() < PALETTE; i++) {
            double x = (random.nextDouble() * 2.0D - 1.0D) * sampleReach;
            double y = (random.nextDouble() * 2.0D - 1.0D) * sampleReach;
            double z = (random.nextDouble() * 2.0D - 1.0D) * sampleReach;
            if (x * x + y * y + z * z > sampleReach * sampleReach) {
                continue;
            }
            BlockState state = level.getBlockState(BlockPos.containing(centre.add(x, y, z)));
            if (!state.isAir() && state.getRenderShape() == RenderShape.MODEL && state.getFluidState().isEmpty()) {
                palette.add(state);
            }
        }
        if (palette.isEmpty() && floor != null && floor.getRenderShape() == RenderShape.MODEL) {
            palette.add(floor);
        }
        return new BlastMemo(drop, floor, palette.toArray(new BlockState[0]));
    }
}
