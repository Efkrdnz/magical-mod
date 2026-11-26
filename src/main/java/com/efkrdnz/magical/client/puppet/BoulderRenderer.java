package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.entity.puppet.BoulderEntity;
import com.efkrdnz.magical.magic.kinesis.puppet.BoulderCells;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** A lump of the blocks it was made of, packed into a ball from the middle out, turning as it rolls. */
public final class BoulderRenderer extends EntityRenderer<BoulderEntity, BoulderRenderer.BoulderState> {
    public static final class BoulderState extends EntityRenderState {
        private List<BlockState> states = List.of();
        private float radius;
        private float roll;
        private float yaw;
        private boolean isHung;
        private float age;
    }

    private final BlockRenderDispatcher blocks;

    public BoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.6F;
    }

    @Override
    public BoulderState createRenderState() {
        return new BoulderState();
    }

    @Override
    public void extractRenderState(BoulderEntity boulder, BoulderState state, float partial) {
        super.extractRenderState(boulder, state, partial);
        state.states = boulder.states();
        state.radius = boulder.radius();
        state.roll = Mth.lerp(partial, boulder.rollO, boulder.roll);
        state.yaw = (float) Math.toDegrees(Math.atan2(-boulder.getDeltaMovement().x, boulder.getDeltaMovement().z));
        state.isHung = boulder.isHung();
        state.age = boulder.tickCount + partial;
    }

    @Override
    protected float getShadowRadius(BoulderState state) {
        return state.radius * 0.9F;
    }

    @Override
    public void render(BoulderState state, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0D, state.radius, 0.0D);
        if (state.isHung) {
            // It turns a little on its string.
            pose.mulPose(Axis.YP.rotationDegrees(state.age * 1.5F));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(state.age * 0.08F) * 4.0F));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
            pose.mulPose(Axis.XP.rotation(state.roll));
        }
        List<int[]> cells = BoulderCells.of(state.states.size());
        float scale = BoulderCells.scale(state.states.size(), state.radius);
        for (int i = 0; i < cells.size() && i < state.states.size(); i++) {
            BlockState block = state.states.get(i);
            if (block.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            int[] cell = cells.get(i);
            pose.pushPose();
            pose.scale(scale, scale, scale);
            pose.translate(cell[0] - 0.5D, cell[1] - 0.5D, cell[2] - 0.5D);
            blocks.renderSingleBlock(block, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(state, pose, buffers, light);
    }
}
