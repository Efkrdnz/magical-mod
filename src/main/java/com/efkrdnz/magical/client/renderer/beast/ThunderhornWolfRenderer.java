package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.model.beast.ThunderhornWolfModel;
import com.efkrdnz.magical.client.model.beast.ThunderhornWolfRenderState;
import com.efkrdnz.magical.entity.beast.ThunderhornWolfEntity;
import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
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
    /** One coat per age, on the same UV (BeastAge order); the Prime's is the base texture. */
    private static final ResourceLocation[] COATS = {
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/thunderhorn_wolf_yearling.png"),
            TEXTURE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/beast/thunderhorn_wolf_grizzled.png")};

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
        com.efkrdnz.magical.beast.BeastAge age = wolf.beastAge();
        state.age = age.ordinal();
        state.pace = (float) age.pace();
        state.glow = (float) age.glow();
        state.aura = (float) ThunderhornRules.aura(wolf.beastRank(), wolf.charges());
        state.auraSeed = wolf.getId();
        state.auraTime = wolf.level().getGameTime();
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
    public void render(ThunderhornWolfRenderState state, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(state, pose, buffers, light);
        if (state.aura > 0.0F && state.deathTime <= 0.0F) {
            aura(state, pose, buffers);
        }
    }

    /**
     * Arcs crackling between points on a shell round the body, their number, length and brightness
     * all the rank's aura times how lit the horns are. Each arc lives a few ticks on its own clock, so
     * the crackle never pulses in step; from the Apex some reach down to strike the ground.
     */
    private static void aura(ThunderhornWolfRenderState state, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        VertexConsumer out = buffers.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
        float yaw = state.bodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 side = new Vec3(forward.z, 0, -forward.x);
        double length = state.boundingBoxWidth * 1.05;
        double width = state.boundingBoxWidth * 0.45;
        double height = state.boundingBoxHeight * 0.5;
        Vec3 centre = new Vec3(0, state.boundingBoxHeight * 0.55, 0);
        int arcs = Math.max(1, Math.round(state.aura * 7));
        float size = state.boundingBoxHeight;
        for (int i = 0; i < arcs; i++) {
            int life = 3 + (i % 3);
            long cycle = (state.auraTime + i * 7L) / life;
            long seed = state.auraSeed * 7919L + i * 104729L + cycle * 31L;
            // Not every arc is lit every cycle: the weaker the aura, the fewer.
            if ((JaggedLightning.hash(seed, 99) * 0.5 + 0.5) > 0.35 + 0.65 * state.aura) {
                continue;
            }
            Vec3 a = shell(seed, 0, centre, forward, side, length, width, height);
            Vec3 b;
            boolean grounded = state.aura >= 0.9F && i % 3 == 0;
            if (grounded) {
                double spread = state.boundingBoxWidth * 1.4;
                b = new Vec3(JaggedLightning.hash(seed, 11) * spread, 0.02, JaggedLightning.hash(seed, 12) * spread);
            } else {
                b = a.lerp(shell(seed, 5, centre, forward, side, length, width, height), 0.55 + 0.45 * state.aura);
            }
            float alpha = (float) (0.7 + 0.3 * state.aura) * (0.85F + 0.15F * (float) JaggedLightning.hash(seed, 21));
            JaggedLightning.draw(pose, out, a, b, eye, seed, 0.14 * size,
                    0.16F * size, 0.035F * size, ThunderArcRenderer.GLOW, ThunderArcRenderer.CORE, alpha);
        }
    }

    /** A point on an ellipsoid round the body: long along its facing, a hand clear of the hide. */
    private static Vec3 shell(long seed, int salt, Vec3 centre, Vec3 forward, Vec3 side,
                              double length, double width, double height) {
        double u = JaggedLightning.hash(seed, salt) * Math.PI;
        double v = JaggedLightning.hash(seed, salt + 1) * Math.PI * 0.5;
        double c = Math.cos(v);
        return centre.add(forward.scale(Math.cos(u) * c * length))
                .add(side.scale(Math.sin(u) * c * width))
                .add(0, Math.sin(v) * height, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(ThunderhornWolfRenderState state) {
        return COATS[Math.floorMod(state.age, COATS.length)];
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
                // The glow is as strong as the rule: a Yearling's fainter, a Grizzled's lit past full
                // by a second, added pass.
                float base = Math.min(1.0F, state.glow);
                int alpha = Math.round(base * 255.0F);
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), light, OverlayTexture.NO_OVERLAY,
                        (alpha << 24) | 0xFFFFFF);
                float extra = state.glow - 1.0F;
                if (extra > 0.0F) {
                    int grey = Math.round(Math.min(1.0F, extra) * 255.0F);
                    model.renderToBuffer(pose, buffers.getBuffer(RenderType.EYES.apply(GLOW, net.minecraft.client.renderer.RenderStateShard.ADDITIVE_TRANSPARENCY)),
                            light, OverlayTexture.NO_OVERLAY, 0xFF000000 | (grey << 16) | (grey << 8) | grey);
                }
            } finally {
                model.unlightHorns();
            }
        }
    }
}
