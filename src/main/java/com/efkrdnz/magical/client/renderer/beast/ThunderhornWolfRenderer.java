package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.model.beast.ThunderhornWolfModel;
import com.efkrdnz.magical.client.model.beast.ThunderhornWolfRenderState;
import com.efkrdnz.magical.entity.beast.ThunderhornWolfEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Thunderhorn Wolf: the supplied keyframe model, its size from the rank's scale attribute (vanilla
 * applies it), the rank's horns and ornaments switched by the model, and the glow drawn as a second
 * full-bright pass in which only the lit levels of the horns show - the gauge is read off the horns.
 */
public class ThunderhornWolfRenderer extends MobRenderer<ThunderhornWolfEntity, ThunderhornWolfRenderState, ThunderhornWolfModel> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/entity/beast/thunderhorn_wolf.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/entity/beast/thunderhorn_wolf_glow.png");

    public ThunderhornWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new ThunderhornWolfModel(context.bakeLayer(ThunderhornWolfModel.LAYER_LOCATION)), 0.6F);
        addLayer(new Glow(this));
    }

    @Override
    public ThunderhornWolfRenderState createRenderState() {
        return new ThunderhornWolfRenderState();
    }

    @Override
    public void extractRenderState(ThunderhornWolfEntity wolf, ThunderhornWolfRenderState state, float partialTick) {
        super.extractRenderState(wolf, state, partialTick);
        state.rank = wolf.beastRank().number();
        state.charges = wolf.charges();
        state.idle.copyFrom(wolf.idle);
        state.run.copyFrom(wolf.run);
        state.bite.copyFrom(wolf.bite);
        state.spitBolt.copyFrom(wolf.spitBolt);
        state.callStrike.copyFrom(wolf.callStrike);
        state.dashWindup.copyFrom(wolf.dashWindup);
        state.dash.copyFrom(wolf.dash);
        state.dodgeLeft.copyFrom(wolf.dodgeLeft);
        state.dodgeRight.copyFrom(wolf.dodgeRight);
        state.overcharge.copyFrom(wolf.overcharge);
        state.hurt.copyFrom(wolf.hurt);
        state.death.copyFrom(wolf.death);
    }

    @Override
    public ResourceLocation getTextureLocation(ThunderhornWolfRenderState state) {
        return TEXTURE;
    }

    @Override
    protected float getShadowRadius(ThunderhornWolfRenderState state) {
        return super.getShadowRadius(state) * state.scale;
    }

    /** The death animation rolls the wolf onto its side by itself; vanilla's tilt would add to it. */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    /** Eyes, cracks and crystals always; of the horns, only what is lit. */
    private static final class Glow extends RenderLayer<ThunderhornWolfRenderState, ThunderhornWolfModel> {
        Glow(RenderLayerParent<ThunderhornWolfRenderState, ThunderhornWolfModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ThunderhornWolfRenderState state,
                           float yRot, float xRot) {
            ThunderhornWolfModel model = getParentModel();
            model.lightHorns(state.rank, state.charges);
            try {
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), light, OverlayTexture.NO_OVERLAY);
            } finally {
                model.unlightHorns();
            }
        }
    }
}
