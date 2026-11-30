package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.boss.lacuna.LacunaMonolithEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A monolith is drawn as the blocks it is made of, a pillar of them. */
public final class LacunaMonolithRenderer extends EntityRenderer<LacunaMonolithEntity, LacunaMonolithRenderer.State> {

    public LacunaMonolithRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.8F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LacunaMonolithEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.block = entity.block();
        state.width = entity.width();
        state.height = entity.height();
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Only the blocks on its skin are drawn: the inside of a pillar is never seen.
        var blocks = Minecraft.getInstance().getBlockRenderer();
        float half = state.width * 0.5F;
        for (int y = 0; y < state.height; y++) {
            for (int x = 0; x < state.width; x++) {
                for (int z = 0; z < state.width; z++) {
                    boolean skin = x == 0 || z == 0 || x == state.width - 1 || z == state.width - 1 || y == 0 || y == state.height - 1;
                    if (!skin) {
                        continue;
                    }
                    poseStack.pushPose();
                    poseStack.translate(x - half, y, z - half);
                    blocks.renderSingleBlock(state.block, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
                    poseStack.popPose();
                }
            }
        }
        super.render(state, poseStack, buffer, packedLight);
    }

    public static final class State extends EntityRenderState {
        private BlockState block = Blocks.OBSIDIAN.defaultBlockState();
        private int width = 1;
        private int height = 1;
    }
}
