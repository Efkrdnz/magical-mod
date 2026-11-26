package com.efkrdnz.magical.client.renderer;

import com.efkrdnz.magical.block.NebulaVeilBlockEntity;
import com.efkrdnz.magical.block.VeilFaces;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws every face of a Nebula Veil that something could see, on the veil shader. A face against
 * another veil or any full block is skipped, so a wall of veil is one window and not a grid of
 * tiles; each drawn face carries its normal in the vertex colour and, in the alpha, which of its
 * edges stop at something that is not more visible veil, where the shader lights the rim.
 */
public final class NebulaVeilRenderer implements BlockEntityRenderer<NebulaVeilBlockEntity> {
    /** As far as the End Gateway's beam is drawn, so a veiled arch reads from across a build. */
    private static final int VIEW_DISTANCE = 256;

    public NebulaVeilRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void render(NebulaVeilBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = blockEntity.getBlockPos();
        BlockState state = blockEntity.getBlockState();
        Matrix4f pose = poseStack.last().pose();
        VertexConsumer consumer = null;
        for (Direction face : Direction.values()) {
            if (!faceShows(level, pos, state, face)) {
                continue;
            }
            if (consumer == null) {
                consumer = DeferredWorldShaders.buffer(bufferSource, MagicalRenderTypes.nebulaVeil());
            }
            Direction u = VeilFaces.uAxis(face);
            Direction v = VeilFaces.vAxis(face);
            int mask = VeilFaces.edgeMask(
                    edgeOpen(level, pos, face, u.getOpposite()),
                    edgeOpen(level, pos, face, u),
                    edgeOpen(level, pos, face, v.getOpposite()),
                    edgeOpen(level, pos, face, v));
            int[] normal = VeilFaces.encodeNormal(face);
            for (int n = 0; n < 4; n++) {
                int i = VeilFaces.drawOrder(face, n);
                Vector3f corner = VeilFaces.corner(face, i);
                consumer.addVertex(pose, corner.x, corner.y, corner.z)
                        .setUv(VeilFaces.cornerU(i), VeilFaces.cornerV(i))
                        .setColor(normal[0], normal[1], normal[2], mask);
            }
        }
    }

    private static boolean faceShows(Level level, BlockPos pos, BlockState state, Direction face) {
        BlockPos beside = pos.relative(face);
        return Block.shouldRenderFace(level, pos, state, level.getBlockState(beside), face);
    }

    /** An edge is open unless the window runs on past it: more veil beside, showing the same face. */
    private static boolean edgeOpen(Level level, BlockPos pos, Direction face, Direction across) {
        BlockPos next = pos.relative(across);
        BlockState nextState = level.getBlockState(next);
        if (!nextState.is(MagicalBlocks.NEBULA_VEIL.get())) {
            return true;
        }
        return !faceShows(level, next, nextState, face);
    }
}
