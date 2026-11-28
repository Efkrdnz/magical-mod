package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.entity.beast.FrostShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * A body frozen solid: a block of real ice (translucent, as the block draws itself) a little bigger
 * than the body's box, set on its feet. It snaps up in two ticks and goes when the entity does.
 */
public class FrostShellRenderer extends EntityRenderer<FrostShellEntity, FrostShellRenderer.State> {
    public static final class State extends EntityRenderState {
        float width = 1.0F;
        float height = 2.0F;
        float grow = 1.0F;
    }

    private final BlockRenderDispatcher blocks;

    public FrostShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FrostShellEntity shell, State state, float partialTick) {
        super.extractRenderState(shell, state, partialTick);
        Entity body = shell.body();
        if (body != null) {
            state.width = body.getBbWidth() + 0.3F;
            state.height = body.getBbHeight() + 0.25F;
        }
        state.grow = Mth.clamp((shell.age() + partialTick) / 2.0F, 0.0F, 1.0F);
    }

    @Override
    protected AABB getBoundingBoxForCulling(FrostShellEntity shell) {
        return shell.getBoundingBox().inflate(3.0);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float w = state.width * state.grow;
        pose.scale(w, state.height * state.grow, w);
        pose.translate(-0.5F, -0.02F, -0.5F);
        blocks.renderSingleBlock(Blocks.ICE.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(state, pose, buffers, light);
    }
}
