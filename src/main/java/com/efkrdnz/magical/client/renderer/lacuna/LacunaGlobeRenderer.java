package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.boss.lacuna.LacunaGlobeEntity;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.fx.FxMesh;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Lacuna's globe. From inside its wall is the sky of another world, read off the view ray alone
 * so it has no parallax and lies at infinity however near the wall is, and opaque so nothing of the
 * world outside - which would be eight times too big - is seen. From outside it is glass round a
 * world in miniature. Both through {@code rendertype_lacuna_wall}.
 */
public final class LacunaGlobeRenderer extends EntityRenderer<LacunaGlobeEntity, LacunaGlobeRenderer.State> {
    private static final int SEGMENTS = 64;
    private static final int RINGS = 32;
    private static final int VERTEX = 5;

    public LacunaGlobeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(LacunaGlobeEntity entity) {
        double reach = entity.radius() + 1.0D;
        return new AABB(entity.getX() - reach, entity.getY() - reach, entity.getZ() - reach,
                entity.getX() + reach, entity.getY() + reach, entity.getZ() + reach);
    }

    @Override
    public void extractRenderState(LacunaGlobeEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.radius = entity.radius();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        state.inside = camera.distanceToSqr(entity.getX(), entity.getY(), entity.getZ()) < state.radius * state.radius;
        state.opacity = Math.min(1.0F, (entity.tickCount + partialTick) / 20.0F);
        state.crack = entity.crack();
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer consumer = DeferredWorldShaders.buffer(buffer,
                state.inside ? MagicalRenderTypes.lacunaSky() : MagicalRenderTypes.lacunaGlass());
        float[] mesh = state.inside ? FxMesh.globeInverted(SEGMENTS, RINGS) : FxMesh.globe(SEGMENTS, RINGS);
        Matrix4f pose = poseStack.last().pose();
        int red = state.inside ? 255 : 0;
        int alpha = Math.round(state.opacity * 255.0F);
        int crack = Math.round(state.crack * 255.0F);
        for (int i = 0; i + VERTEX <= mesh.length; i += VERTEX) {
            consumer.addVertex(pose, mesh[i] * state.radius, mesh[i + 1] * state.radius, mesh[i + 2] * state.radius)
                    .setUv(mesh[i + 3], mesh[i + 4])
                    .setColor(red, crack, 0, alpha);
        }
        super.render(state, poseStack, buffer, packedLight);
    }

    public static final class State extends EntityRenderState {
        private float radius;
        private boolean inside;
        private float opacity;
        private float crack;
    }
}
