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
 * The Lacuna's arena. While it is made it is a cloud - shells of mist inward from the wall, seen
 * from either side - which clears once the room is ready. From inside the wall is then the sky of
 * another world, read off the view ray alone so it has no parallax and lies at infinity however near
 * the wall is, and opaque so nothing of the world outside is seen; from outside it is glass. All
 * through {@code rendertype_lacuna_wall}, the cloud as vertex blue 64.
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
        state.formed = entity.formed();
        state.cloud = entity.cloud(partialTick);
        state.crack = entity.crack();
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Matrix4f pose = poseStack.last().pose();
        if (state.formed) {
            VertexConsumer consumer = DeferredWorldShaders.buffer(buffer,
                    state.inside ? MagicalRenderTypes.lacunaSky() : MagicalRenderTypes.lacunaGlass());
            float[] mesh = state.inside ? FxMesh.globeInverted(SEGMENTS, RINGS) : FxMesh.globe(SEGMENTS, RINGS);
            int red = state.inside ? 255 : 0;
            int crack = Math.round(state.crack * 255.0F);
            shell(consumer, pose, mesh, state.radius, red, crack, 0, 255);
        }
        if (state.cloud > 0.0F) {
            // The cloud the arena is made in: shells of it, inward from the wall, seen from either side.
            VertexConsumer cloud = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.lacunaGlass());
            int alpha = Math.round(state.cloud * 235.0F);
            float grow = state.formed ? 1.0F : Math.min(1.0F, 0.35F + state.cloud * 0.65F);
            for (float k : CLOUD_SHELLS) {
                float r = state.radius * k * grow;
                shell(cloud, pose, FxMesh.globe(SEGMENTS / 2, RINGS / 2), r, 0, 0, 64, alpha);
                shell(cloud, pose, FxMesh.globeInverted(SEGMENTS / 2, RINGS / 2), r, 0, 0, 64, alpha);
            }
        }
        super.render(state, poseStack, buffer, packedLight);
    }

    private static final float[] CLOUD_SHELLS = {1.0F, 0.82F, 0.62F, 0.4F};

    private static void shell(VertexConsumer consumer, Matrix4f pose, float[] mesh, float radius, int red, int green, int blue, int alpha) {
        for (int i = 0; i + VERTEX <= mesh.length; i += VERTEX) {
            consumer.addVertex(pose, mesh[i] * radius, mesh[i + 1] * radius, mesh[i + 2] * radius)
                    .setUv(mesh[i + 3], mesh[i + 4])
                    .setColor(red, green, blue, alpha);
        }
    }

    public static final class State extends EntityRenderState {
        private float radius;
        private boolean inside;
        private boolean formed;
        private float cloud;
        private float crack;
    }
}
