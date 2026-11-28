package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.client.model.beast.RimeplumeOwlModel;
import com.efkrdnz.magical.client.model.beast.RimeplumeOwlRenderState;
import com.efkrdnz.magical.entity.beast.RimeplumeOwlEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Rimeplume Owl: the supplied keyframe model, its size from the rank's scale attribute, the rank's
 * ice switched by the model, the Apex in its whiteout, and the head turned by the gauge - the head's
 * own yaw against the body, which the owl sets and nothing else moves. The glow (the slit eyes, the
 * false eyes on the wings, every piece of ice) is drawn full bright at the age's strength.
 */
public class RimeplumeOwlRenderer extends MobRenderer<RimeplumeOwlEntity, RimeplumeOwlRenderState, RimeplumeOwlModel> {
    /** One coat per age (BeastAge order), for the slate owl and for the Apex's whiteout. */
    private static final ResourceLocation[] COATS = {tex("rimeplume_owl_yearling"), RimeplumeOwlModel.TEXTURE, tex("rimeplume_owl_grizzled")};
    private static final ResourceLocation[] APEX_COATS = {tex("rimeplume_owl_apex_yearling"), RimeplumeOwlModel.TEXTURE_APEX,
            tex("rimeplume_owl_apex_grizzled")};

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/" + name + ".png");
    }

    public RimeplumeOwlRenderer(EntityRendererProvider.Context context) {
        super(context, new RimeplumeOwlModel(context.bakeLayer(RimeplumeOwlModel.LAYER_LOCATION)), 0.5F);
        addLayer(new Glow(this));
    }

    @Override
    public RimeplumeOwlRenderState createRenderState() {
        return new RimeplumeOwlRenderState();
    }

    @Override
    public void extractRenderState(RimeplumeOwlEntity owl, RimeplumeOwlRenderState state, float partialTick) {
        super.extractRenderState(owl, state, partialTick);
        state.rank = owl.beastRank().number();
        // The gauge: the head's yaw against the body, which vanilla already interpolates.
        state.gaze = state.yRot;
        BeastAge age = owl.beastAge();
        state.age = age.ordinal();
        state.pace = (float) age.pace();
        state.glow = (float) age.glow();
        state.idle.copyFrom(owl.idle);
        state.fly.copyFrom(owl.fly);
        state.glide.copyFrom(owl.glide);
        state.stare.copyFrom(owl.stare);
        state.swoop.copyFrom(owl.swoop);
        state.quillVolley.copyFrom(owl.quillVolley);
        state.headSnap.copyFrom(owl.headSnap);
        state.wingEyes.copyFrom(owl.wingEyes);
        state.screech.copyFrom(owl.screech);
        state.rake.copyFrom(owl.rake);
        state.takeoff.copyFrom(owl.takeoff);
        state.land.copyFrom(owl.land);
        state.deadStillness.copyFrom(owl.deadStillness);
        state.hurt.copyFrom(owl.hurt);
        state.death.copyFrom(owl.death);
    }

    @Override
    public ResourceLocation getTextureLocation(RimeplumeOwlRenderState state) {
        ResourceLocation[] coats = state.rank >= 5 ? APEX_COATS : COATS;
        return coats[Math.floorMod(state.age, coats.length)];
    }

    @Override
    protected float getShadowRadius(RimeplumeOwlRenderState state) {
        return super.getShadowRadius(state) * state.scale;
    }

    /** The death animation falls over by itself; vanilla's tilt would add to it. */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    private static final class Glow extends RenderLayer<RimeplumeOwlRenderState, RimeplumeOwlModel> {
        Glow(RenderLayerParent<RimeplumeOwlRenderState, RimeplumeOwlModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, RimeplumeOwlRenderState state, float yRot, float xRot) {
            ResourceLocation glow = RimeplumeOwlModel.glow(state.rank);
            int alpha = Math.round(Math.min(1.0F, state.glow) * 255.0F);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glow)), light, OverlayTexture.NO_OVERLAY,
                    (alpha << 24) | 0xFFFFFF);
            float extra = state.glow - 1.0F;
            if (extra > 0.0F) {
                int grey = Math.round(Math.min(1.0F, extra) * 255.0F);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.EYES.apply(glow, RenderStateShard.ADDITIVE_TRANSPARENCY)),
                        light, OverlayTexture.NO_OVERLAY, 0xFF000000 | (grey << 16) | (grey << 8) | grey);
            }
        }
    }
}
