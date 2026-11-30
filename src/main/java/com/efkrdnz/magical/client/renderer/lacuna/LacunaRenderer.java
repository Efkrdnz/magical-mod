package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.boss.lacuna.LacunaEntity;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.fx.FxMesh;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * The Lacuna is a hole in the world: a sphere through which another, darker space is seen - read off
 * the view ray, so it lies at infinity behind its own skin - with a burning rim, and two rings of
 * light turning round it. Cracks open across it as it is hurt. All through the globe's own
 * {@code rendertype_lacuna_wall}, told apart by the vertex blue: 255 the body, 128 a ring.
 */
public final class LacunaRenderer extends EntityRenderer<LacunaEntity, LacunaRenderer.State> {
    private static final int VERTEX = 5;
    private static final int RING_SEGMENTS = 48;

    public LacunaRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(LacunaEntity entity) {
        return entity.getBoundingBox().inflate(entity.getBbWidth() * 1.2D);
    }

    @Override
    public void extractRenderState(LacunaEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.radius = entity.getBbWidth() * 0.5F;
        state.time = entity.tickCount + partialTick;
        float health = entity.getHealth() / Math.max(1.0F, entity.getMaxHealth());
        state.crack = Mth.clamp((0.75F - health) / 0.75F, 0.0F, 1.0F);
        state.dying = entity.deathTime > 0 ? Mth.clamp((entity.deathTime + partialTick) / 20.0F, 0.0F, 1.0F) : 0.0F;
        state.hurt = entity.hurtTime > 0;
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float r = state.radius * (1.0F - state.dying);
        if (r <= 0.01F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, state.radius, 0.0F);
        Matrix4f pose = poseStack.last().pose();
        int crack = state.dying > 0.0F ? 255 : Math.round(state.crack * 255.0F);
        VertexConsumer body = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.lacunaSky());
        float[] mesh = FxMesh.globe(32, 16);
        int red = state.hurt ? 64 : 0;
        for (int i = 0; i + VERTEX <= mesh.length; i += VERTEX) {
            body.addVertex(pose, mesh[i] * r, mesh[i + 1] * r, mesh[i + 2] * r)
                    .setUv(mesh[i + 3], mesh[i + 4])
                    .setColor(red, crack, 255, 255);
        }
        VertexConsumer glass = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.lacunaGlass());
        ring(poseStack, glass, r, state.time * 0.9F, 22.0F, 1.25F, 1.95F);
        ring(poseStack, glass, r, -state.time * 1.4F, -61.0F, 1.55F, 1.75F);
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    /** A flat ring round the body, tilted and turning; u runs round it, v across it. */
    private static void ring(PoseStack poseStack, VertexConsumer consumer, float r, float spin, float tilt, float inner, float outer) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(tilt));
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        Matrix4f pose = poseStack.last().pose();
        for (int s = 0; s < RING_SEGMENTS; s++) {
            float a0 = s * Mth.TWO_PI / RING_SEGMENTS;
            float a1 = (s + 1) * Mth.TWO_PI / RING_SEGMENTS;
            float u0 = s / (float) RING_SEGMENTS;
            float u1 = (s + 1) / (float) RING_SEGMENTS;
            vertex(consumer, pose, a0, r * inner, u0, 0.0F);
            vertex(consumer, pose, a0, r * outer, u0, 1.0F);
            vertex(consumer, pose, a1, r * outer, u1, 1.0F);
            vertex(consumer, pose, a1, r * inner, u1, 0.0F);
            // The glass culls back faces and a ring is flat, so its far side is wound the other way.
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

    public static final class State extends EntityRenderState {
        private float radius;
        private float time;
        private float crack;
        private float dying;
        private boolean hurt;
    }
}
