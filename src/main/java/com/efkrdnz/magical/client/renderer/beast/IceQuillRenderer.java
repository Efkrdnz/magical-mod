package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.entity.beast.IceQuillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/**
 * An ice quill: a long thin sliver of real ice along its flight, full bright like the model's ice;
 * stuck in the ground it stands at the angle it struck and shrinks away in its last second.
 */
public class IceQuillRenderer extends EntityRenderer<IceQuillEntity, IceQuillRenderer.State> {
    public static final class State extends EntityRenderState {
        float yRot;
        float xRot;
        float fade = 1.0F;
    }

    private final BlockRenderDispatcher blocks;

    public IceQuillRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(IceQuillEntity quill, State state, float partialTick) {
        super.extractRenderState(quill, state, partialTick);
        state.yRot = Mth.rotLerp(partialTick, quill.yRotO, quill.getYRot());
        state.xRot = Mth.lerp(partialTick, quill.xRotO, quill.getXRot());
        state.fade = quill.stuck() ? Mth.clamp((RimeplumeRules.SHARD_TICKS - quill.stuckAge() - partialTick) / 20.0F, 0.0F, 1.0F) : 1.0F;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        if (state.fade <= 0.0F) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(state.yRot));
        pose.mulPose(Axis.XP.rotationDegrees(-state.xRot));
        float w = 0.14F * state.fade;
        float l = 0.9F * (0.4F + 0.6F * state.fade);
        pose.scale(w, w, l);
        pose.translate(-0.5F, -0.5F, -0.8F);
        blocks.renderSingleBlock(Blocks.PACKED_ICE.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(state, pose, buffers, light);
    }
}
