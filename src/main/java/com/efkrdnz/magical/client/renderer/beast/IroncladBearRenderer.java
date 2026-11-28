package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.PlateArmour;
import com.efkrdnz.magical.client.model.beast.IroncladBearModel;
import com.efkrdnz.magical.client.model.beast.IroncladBearRenderState;
import com.efkrdnz.magical.entity.beast.IroncladBearEntity;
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
 * The Ironclad Bear: the supplied keyframe model, its size from the rank's scale attribute, the rank's
 * plates switched by the model and any plate cracked off or thrown left out. The glow is the gauge:
 * eyes, mouth and fin edges at the age's strength, then each plate's crack on its own, dim while the
 * plate is whole and brighter with every crack, red while it is hot; and while the back holds kept
 * magic the seams are drawn again, added, as bright as the back is full.
 */
public class IroncladBearRenderer extends MobRenderer<IroncladBearEntity, IroncladBearRenderState, IroncladBearModel> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/entity/beast/ironclad_bear.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/entity/beast/ironclad_bear_glow.png");
    /** One coat per age, on the same UV (BeastAge order); the Prime's is the base texture. */
    private static final ResourceLocation[] COATS = {
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/ironclad_bear_yearling.png"),
            TEXTURE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/ironclad_bear_grizzled.png")};
    /** A hot plate's crack. */
    private static final int HOT = 0xFF5A30;

    public IroncladBearRenderer(EntityRendererProvider.Context context) {
        super(context, new IroncladBearModel(context.bakeLayer(IroncladBearModel.LAYER_LOCATION)), 0.9F);
        addLayer(new Glow(this));
    }

    @Override
    public IroncladBearRenderState createRenderState() {
        return new IroncladBearRenderState();
    }

    @Override
    public void extractRenderState(IroncladBearEntity bear, IroncladBearRenderState state, float partialTick) {
        super.extractRenderState(bear, state, partialTick);
        state.rank = bear.beastRank().number();
        state.plates = bear.plates();
        state.stored = bear.storedShare();
        BeastAge age = bear.beastAge();
        state.age = age.ordinal();
        state.pace = (float) age.pace();
        state.glow = (float) age.glow();
        state.idle.copyFrom(bear.idle);
        state.run.copyFrom(bear.run);
        state.charge.copyFrom(bear.charge);
        state.swipeLeft.copyFrom(bear.swipeLeft);
        state.swipeRight.copyFrom(bear.swipeRight);
        state.rearSlam.copyFrom(bear.rearSlam);
        state.rearSlamQuick.copyFrom(bear.rearSlamQuick);
        state.chargeWindup.copyFrom(bear.chargeWindup);
        state.stagger.copyFrom(bear.stagger);
        state.brace.copyFrom(bear.brace);
        state.shakeOff.copyFrom(bear.shakeOff);
        state.ironfall.copyFrom(bear.ironfall);
        state.hurt.copyFrom(bear.hurt);
        state.death.copyFrom(bear.death);
    }

    @Override
    public ResourceLocation getTextureLocation(IroncladBearRenderState state) {
        return COATS[Math.floorMod(state.age, COATS.length)];
    }

    @Override
    protected float getShadowRadius(IroncladBearRenderState state) {
        return super.getShadowRadius(state) * state.scale;
    }

    /** The death animation rolls the bear onto its side by itself; vanilla's tilt would add to it. */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    private static int white(float alpha) {
        return (Math.round(Math.min(1.0F, Math.max(0.0F, alpha)) * 255.0F) << 24) | 0xFFFFFF;
    }

    private static int grey(float level) {
        int g = Math.round(Math.min(1.0F, Math.max(0.0F, level)) * 255.0F);
        return 0xFF000000 | (g << 16) | (g << 8) | g;
    }

    private static final class Glow extends RenderLayer<IroncladBearRenderState, IroncladBearModel> {
        Glow(RenderLayerParent<IroncladBearRenderState, IroncladBearModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, IroncladBearRenderState state,
                           float yRot, float xRot) {
            IroncladBearModel model = getParentModel();
            BeastRank rank = BeastRank.of(state.rank);
            float base = Math.min(1.0F, state.glow);
            try {
                // Eyes, mouth and fins at the age's strength.
                model.drawAllButPlates();
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), light, OverlayTexture.NO_OVERLAY, white(base));
                // Each plate's crack: the gauge.
                for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
                    if (!PlateArmour.shows(state.plates, zone, rank)) {
                        continue;
                    }
                    model.drawOnly(model.zone(zone));
                    float alpha = (float) PlateArmour.glow(state.plates, zone) * base;
                    int colour = PlateArmour.hot(state.plates, zone)
                            ? (Math.round(Math.min(1.0F, alpha + 0.3F) * 255.0F) << 24) | HOT
                            : white(alpha);
                    model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), light, OverlayTexture.NO_OVERLAY, colour);
                    if (PlateArmour.failing(state.plates, zone)) {
                        model.renderToBuffer(pose, buffers.getBuffer(RenderType.EYES.apply(GLOW, RenderStateShard.ADDITIVE_TRANSPARENCY)),
                                light, OverlayTexture.NO_OVERLAY, grey(0.9F));
                    }
                }
                // A Grizzled bear's rule is lit past full, and the Ancient's seams light with what its back keeps.
                float extra = Math.max(0.0F, state.glow - 1.0F) + state.stored;
                if (extra > 0.0F) {
                    model.drawAll();
                    model.renderToBuffer(pose, buffers.getBuffer(RenderType.EYES.apply(GLOW, RenderStateShard.ADDITIVE_TRANSPARENCY)),
                            light, OverlayTexture.NO_OVERLAY, grey(extra));
                }
            } finally {
                model.drawAll();
            }
        }
    }
}
