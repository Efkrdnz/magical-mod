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
        state.beam = owl.beam();
        if (state.beam != 0) {
            net.minecraft.world.phys.Vec3 end = owl.beamEnd(owl.beamYaw(), owl.beamReach());
            state.beamEnd = end.subtract(state.x, state.y, state.z);
            state.beamTime = owl.level().getGameTime();
        }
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

    /** Ice-blue glow and a white core, the colours of the model's own ice. */
    private static final int BEAM_GLOW = 0x8FD6FF;
    private static final int BEAM_CORE = 0xF2FCFF;

    @Override
    public void render(RimeplumeOwlRenderState state, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(state, pose, buffers, light);
        if (state.beam != 0 && state.deathTime <= 0.0F) {
            beam(state, pose, buffers);
        }
    }

    /**
     * The Glacial Gaze: a straight beam from the owl's eyes to where it meets the ground - a faint
     * thread while it aims, then a white-hot core in an ice-blue sheath that shivers a little.
     */
    private static void beam(RimeplumeOwlRenderState state, PoseStack pose, MultiBufferSource buffers) {
        net.minecraft.world.phys.Vec3 camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        net.minecraft.world.phys.Vec3 eye = camera.subtract(state.x, state.y, state.z);
        com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(0, state.eyeHeight, 0);
        float size = Math.max(0.6F, state.scale);
        if (state.beam == RimeplumeOwlEntity.BEAM_AIM) {
            JaggedLightning.draw(pose, out, from, state.beamEnd, eye, state.beamTime, 0.0, 0.12F * size, 0.03F * size,
                    BEAM_GLOW, BEAM_CORE, 0.55F);
            return;
        }
        long seed = state.beamTime / 2;
        JaggedLightning.draw(pose, out, from, state.beamEnd, eye, seed, 0.03 * size, 0.42F * size, 0.13F * size, BEAM_GLOW, BEAM_CORE, 1.0F);
        JaggedLightning.draw(pose, out, from, state.beamEnd, eye, seed + 7, 0.1 * size, 0.18F * size, 0.04F * size, BEAM_GLOW, BEAM_CORE, 0.6F);
        // A splash of light where it meets the ground.
        for (int i = 0; i < 5; i++) {
            double a = JaggedLightning.hash(seed, i) * Math.PI;
            net.minecraft.world.phys.Vec3 tip = state.beamEnd.add(Math.cos(a) * 0.8 * size, 0.3 + 0.5 * Math.abs(JaggedLightning.hash(seed, i + 9)), Math.sin(a) * 0.8 * size);
            JaggedLightning.draw(pose, out, state.beamEnd, tip, eye, seed + i, 0.05, 0.18F * size, 0.04F * size, BEAM_GLOW, BEAM_CORE, 0.8F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RimeplumeOwlRenderState state) {
        ResourceLocation[] coats = state.rank >= 5 ? APEX_COATS : COATS;
        return coats[Math.floorMod(state.age, coats.length)];
    }

    /** A beam reaches far past the owl's own box: it is drawn while any of it is in view. */
    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(RimeplumeOwlEntity owl) {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling(owl);
        return owl.beam() != 0 ? box.inflate(owl.beamReach() + 2.0) : box;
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
