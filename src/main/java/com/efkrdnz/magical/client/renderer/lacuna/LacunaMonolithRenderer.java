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

/** A monolith is drawn as the one real block it is; to a shrunk eye that is the whole of the effect. */
public final class LacunaMonolithRenderer extends EntityRenderer<LacunaMonolithEntity, LacunaMonolithRenderer.State> {

    public LacunaMonolithRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LacunaMonolithEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.block = entity.block();
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state.block, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    public static final class State extends EntityRenderState {
        private BlockState block = Blocks.OBSIDIAN.defaultBlockState();
    }
}
