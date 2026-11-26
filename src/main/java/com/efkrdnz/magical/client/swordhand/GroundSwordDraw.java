package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.magic.kinesis.steel.BlockSword;
import com.efkrdnz.magical.magic.kinesis.steel.BlockSword.Cell;
import com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** The ground as a sword, block by block ({@link BlockSword}). */
final class GroundSwordDraw {
    private static final Map<BlockSword, boolean[]> SEEN = new IdentityHashMap<>();

    private GroundSwordDraw() {}

    /** With the hand at the origin, across it, along it and through it. */
    static void draw(PoseStack pose, MultiBufferSource buffers, DrawnSword drawn, float length, int light) {
        BlockSword sword = drawn.blocks();
        List<Cell> cells = sword.cells();
        boolean[] seen = SEEN.computeIfAbsent(sword, GroundSwordDraw::seen);
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        float scale = (float) (length / sword.blade() * BlockSword.SCALE);
        pose.pushPose();
        pose.scale(scale, scale, scale);
        pose.translate(-0.5D, -sword.held(), -0.5D);
        for (int i = 0; i < Math.min(cells.size(), drawn.states().size()); i++) {
            BlockState state = Block.stateById(drawn.states().get(i));
            if (!seen[i] && state.canOcclude() || state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            Cell cell = cells.get(i);
            pose.pushPose();
            pose.translate(cell.x(), cell.y(), cell.z());
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Which of them are not shut in by six others. */
    private static boolean[] seen(BlockSword sword) {
        Set<Cell> all = new HashSet<>(sword.cells());
        boolean[] seen = new boolean[sword.cells().size()];
        for (int i = 0; i < seen.length; i++) {
            Cell c = sword.cells().get(i);
            seen[i] = !(all.contains(new Cell(c.x() + 1, c.y(), c.z())) && all.contains(new Cell(c.x() - 1, c.y(), c.z()))
                    && all.contains(new Cell(c.x(), c.y() + 1, c.z())) && all.contains(new Cell(c.x(), c.y() - 1, c.z()))
                    && all.contains(new Cell(c.x(), c.y(), c.z() + 1)) && all.contains(new Cell(c.x(), c.y(), c.z() - 1)));
        }
        return seen;
    }
}
