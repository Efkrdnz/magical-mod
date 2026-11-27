package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.client.model.beast.AshmaneLionModel;
import com.efkrdnz.magical.client.model.beast.AshmaneLionRenderState;
import com.efkrdnz.magical.entity.beast.AshmaneLionEntity;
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
 * The Ashmane Lion: the supplied keyframe model, its size from the rank's scale attribute, the
 * rank's parts and the mane's collars switched by the model (the mane is the gauge), the Apex in
 * its white mane, and the glow - eyes, flames, the ember tips - drawn full bright at the age's
 * strength, a Grizzled lion's lit past full by a second, added pass.
 */
public class AshmaneLionRenderer extends MobRenderer<AshmaneLionEntity, AshmaneLionRenderState, AshmaneLionModel> {
    /** One coat per age (BeastAge order), for the sandy lion and for the white-maned Apex. */
    private static final ResourceLocation[] COATS = {tex("ashmane_lion_yearling"), AshmaneLionModel.TEXTURE, tex("ashmane_lion_grizzled")};
    private static final ResourceLocation[] APEX_COATS = {tex("ashmane_lion_apex_yearling"), AshmaneLionModel.TEXTURE_APEX,
            tex("ashmane_lion_apex_grizzled")};

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/" + name + ".png");
    }

    public AshmaneLionRenderer(EntityRendererProvider.Context context) {
        super(context, new AshmaneLionModel(context.bakeLayer(AshmaneLionModel.LAYER_LOCATION)), 0.7F);
        addLayer(new Glow(this));
    }

    @Override
    public AshmaneLionRenderState createRenderState() {
        return new AshmaneLionRenderState();
    }

    @Override
    public void extractRenderState(AshmaneLionEntity lion, AshmaneLionRenderState state, float partialTick) {
        super.extractRenderState(lion, state, partialTick);
        state.rank = lion.beastRank().number();
        // The Blaze Rush: the whole body in its own fire, as vanilla draws a burning one.
        state.displayFireAnimation |= lion.isRushing();
        state.mane = lion.maneLevel();
        BeastAge age = lion.beastAge();
        state.age = age.ordinal();
        state.pace = (float) age.pace();
        state.glow = (float) age.glow();
        state.idle.copyFrom(lion.idle);
        state.stalk.copyFrom(lion.stalk);
        state.run.copyFrom(lion.run);
        state.swipeLeft.copyFrom(lion.swipeLeft);
        state.swipeRight.copyFrom(lion.swipeRight);
        state.spitEmber.copyFrom(lion.spitEmber);
        state.roar.copyFrom(lion.roar);
        state.leapWindup.copyFrom(lion.leapWindup);
        state.leap.copyFrom(lion.leap);
        state.answerFire.copyFrom(lion.answerFire);
        state.doused.copyFrom(lion.doused);
        state.sunRoar.copyFrom(lion.sunRoar);
        state.hurt.copyFrom(lion.hurt);
        state.death.copyFrom(lion.death);
    }

    @Override
    public ResourceLocation getTextureLocation(AshmaneLionRenderState state) {
        ResourceLocation[] coats = state.rank >= 5 ? APEX_COATS : COATS;
        return coats[Math.floorMod(state.age, coats.length)];
    }

    @Override
    protected float getShadowRadius(AshmaneLionRenderState state) {
        return super.getShadowRadius(state) * state.scale;
    }

    /** The death animation falls over by itself; vanilla's tilt would add to it. */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    private static final class Glow extends RenderLayer<AshmaneLionRenderState, AshmaneLionModel> {
        Glow(RenderLayerParent<AshmaneLionRenderState, AshmaneLionModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AshmaneLionRenderState state, float yRot, float xRot) {
            ResourceLocation glow = AshmaneLionModel.glow(state.rank);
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
