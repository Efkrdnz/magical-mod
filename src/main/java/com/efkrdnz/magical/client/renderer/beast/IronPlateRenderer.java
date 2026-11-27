package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.client.model.beast.IroncladBearModel;
import com.efkrdnz.magical.entity.beast.IronPlateEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * One of the Ironclad's plates off its body, drawn as the very plate the bear carries (the model's own
 * part, at the bear's size): a thrown one spins flat like a thrown lid, a fallen one stands edge down
 * where it bit into the ground. Its crack glows as it does on the body.
 */
public class IronPlateRenderer extends EntityRenderer<IronPlateEntity, IronPlateRenderer.State> {
    public static final class State extends EntityRenderState {
        String plate = IronPlateEntity.PLATES[0];
        float size = 1.0F;
        boolean spinning;
        float yaw;
        float spin;
    }

    private final IroncladBearModel model;

    public IronPlateRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new IroncladBearModel(context.bakeLayer(IroncladBearModel.LAYER_LOCATION));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(IronPlateEntity plate, State state, float partialTick) {
        super.extractRenderState(plate, state, partialTick);
        state.plate = IronPlateEntity.PLATES[plate.plate()];
        state.size = plate.size();
        state.spinning = plate.spinning();
        state.yaw = plate.getViewYRot(partialTick);
        state.spin = (plate.tickCount + partialTick) * 47.0F + plate.getId() * 61.0F;
    }

    @Override
    protected AABB getBoundingBoxForCulling(IronPlateEntity plate) {
        return plate.getBoundingBox().inflate(2.0 * plate.size());
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        ModelPart part = model.plate(state.plate);
        PartPose rest = part.storePose();
        boolean visible = part.visible;
        part.loadPose(PartPose.ZERO);
        part.visible = true;
        pose.pushPose();
        pose.translate(0.0, 0.3 * state.size, 0.0);
        pose.scale(state.size, state.size, state.size);
        if (state.spinning) {
            pose.mulPose(Axis.YP.rotationDegrees(state.spin));
            pose.mulPose(Axis.XP.rotationDegrees(12.0F));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-70.0F));
        }
        // Model space is y-down, as every entity model's is.
        pose.scale(-1.0F, -1.0F, 1.0F);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(IroncladBearRenderer.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        part.render(pose, buffers.getBuffer(RenderType.eyes(IroncladBearRenderer.GLOW)), light, OverlayTexture.NO_OVERLAY,
                (Mth.floor(0.8F * 255) << 24) | 0xFFFFFF);
        pose.popPose();
        part.loadPose(rest);
        part.visible = visible;
        super.render(state, pose, buffers, light);
    }
}
