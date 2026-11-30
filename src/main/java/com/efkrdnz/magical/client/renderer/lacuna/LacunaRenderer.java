package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.lacuna.LacunaEntity;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.fx.FxMesh;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The Lacuna as a mage: a robed figure whose face is a hole into a starfield, its eyes and sigils
 * burning, a halo of light behind its head and three small holes in the world turning round it -
 * the same space its arena's sky is made of, through {@code rendertype_lacuna_wall}. Cracks run over
 * the orbs as it is hurt.
 */
public final class LacunaRenderer extends HumanoidMobRenderer<LacunaEntity, LacunaRenderState, LacunaModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/lacuna/lacuna.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/lacuna/lacuna_glow.png");
    private static final int VERTEX = 5;
    private static final int RING_SEGMENTS = 40;

    public LacunaRenderer(EntityRendererProvider.Context context) {
        super(context, new LacunaModel(context.bakeLayer(LacunaModel.LAYER)), 0.6F);
        addLayer(new Glow(this));
    }

    @Override
    public LacunaRenderState createRenderState() {
        return new LacunaRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(LacunaRenderState state) {
        return TEXTURE;
    }

    @Override
    public void extractRenderState(LacunaEntity entity, LacunaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.casting = entity.casting();
        float health = entity.getHealth() / Math.max(1.0F, entity.getMaxHealth());
        state.crack = Mth.clamp((0.75F - health) / 0.75F, 0.0F, 1.0F);
        state.dying = entity.deathTime > 0 ? Mth.clamp((entity.deathTime + partialTick) / 20.0F, 0.0F, 1.0F) : 0.0F;
        state.time = entity.tickCount + partialTick;
        state.bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
    }

    @Override
    public void render(LacunaRenderState state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(state, poseStack, buffer, packedLight);
        float s = state.scale * (1.0F - state.dying);
        if (s <= 0.01F) {
            return;
        }
        int crack = state.dying > 0.0F ? 255 : Math.round(state.crack * 255.0F);
        VertexConsumer glass = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.lacunaGlass());
        // The halo behind the head, turned with the body.
        poseStack.pushPose();
        poseStack.translate(0.0F, 1.72F * s, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.bodyYaw));
        poseStack.translate(0.0F, 0.0F, -0.32F * s);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        ring(poseStack, glass, 0.42F * s, state.time * 1.2F, 0.78F, 1.0F);
        ring(poseStack, glass, 0.42F * s, -state.time * 2.0F, 1.08F, 1.16F);
        poseStack.popPose();
        // Three small holes in the world turning round it at the chest.
        VertexConsumer body = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.lacunaSky());
        float[] mesh = FxMesh.globe(20, 10);
        float r = (state.casting ? 0.26F : 0.2F) * s;
        for (int i = 0; i < 3; i++) {
            float a = state.time * 0.05F + i * Mth.TWO_PI / 3.0F;
            float orbit = (state.casting ? 1.25F : 0.95F) * s;
            float x = Mth.cos(a) * orbit;
            float z = Mth.sin(a) * orbit;
            float y = (1.05F + Mth.sin(state.time * 0.08F + i * 2.1F) * 0.12F) * s;
            Matrix4f pose = poseStack.last().pose();
            for (int k = 0; k + VERTEX <= mesh.length; k += VERTEX) {
                body.addVertex(pose, x + mesh[k] * r, y + mesh[k + 1] * r, z + mesh[k + 2] * r)
                        .setUv(mesh[k + 3], mesh[k + 4])
                        .setColor(0, crack, 255, 255);
            }
        }
    }

    /** A flat ring, tilted and turning; u runs round it, v across it, both windings. */
    private static void ring(PoseStack poseStack, VertexConsumer consumer, float r, float spin, float inner, float outer) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        Matrix4f pose = poseStack.last().pose();
        for (int k = 0; k < RING_SEGMENTS; k++) {
            float a0 = k * Mth.TWO_PI / RING_SEGMENTS;
            float a1 = (k + 1) * Mth.TWO_PI / RING_SEGMENTS;
            float u0 = k / (float) RING_SEGMENTS;
            float u1 = (k + 1) / (float) RING_SEGMENTS;
            vertex(consumer, pose, a0, r * inner, u0, 0.0F);
            vertex(consumer, pose, a0, r * outer, u0, 1.0F);
            vertex(consumer, pose, a1, r * outer, u1, 1.0F);
            vertex(consumer, pose, a1, r * inner, u1, 0.0F);
            vertex(consumer, pose, a1, r * inner, u1, 0.0F);
            vertex(consumer, pose, a1, r * outer, u1, 1.0F);
            vertex(consumer, pose, a0, r * outer, u0, 1.0F);
            vertex(consumer, pose, a0, r * inner, u0, 0.0F);
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, float angle, float radius, float u, float v) {
        consumer.addVertex(pose, Mth.cos(angle) * radius, 0.0F, Mth.sin(angle) * radius).setUv(u, v).setColor(0, 0, 128, 255);
    }

    /** The eyes and the gold sigils, full bright. */
    private static final class Glow extends EyesLayer<LacunaRenderState, LacunaModel> {
        private static final RenderType TYPE = RenderType.eyes(GLOW);

        Glow(RenderLayerParent<LacunaRenderState, LacunaModel> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return TYPE;
        }
    }
}
