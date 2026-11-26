package com.efkrdnz.magical.client.renderer.rift;

import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.RiftShardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws a Rift Shard, rebuilt every frame from {@link ShardGeometry} in a unit shard scaled by the
 * entity's Size. Two passes. The bodies - the shard and its three splinters - are opaque facets on
 * {@code riftShard()}, each carrying its normal in the colour and its triangle corner in the UV,
 * and the shader paints a prism read off the screen through them. Then the coronas on
 * {@code riftCorona()}, additive: for every crystal the edges that are its silhouette from this eye
 * get a fin grown outward from them in the plane the eye sees, so the outline flows off whatever
 * the outline is, and walking round it hands the corona from one loop of edges to the next. Every
 * position is in the pose's frame, so the eye there is the pose's inverse applied to the origin.
 */
public final class RiftShardRenderer extends EntityRenderer<RiftShardEntity, RiftShardRenderer.State> {
    private static final int[] SHARD_CORONA = {140, 205, 255};
    private static final int[] SPLINTER_CORONA = {255, 140, 225};

    private static final Vector3f WAIST = new Vector3f(0.0F, ShardGeometry.WAIST, 0.0F);

    public RiftShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(RiftShardEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return entity.shouldRender(cameraX, cameraY, cameraZ) && frustum.isVisible(entity.cullingBounds());
    }

    @Override
    public void extractRenderState(RiftShardEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.size();
        state.time = (entity.level().getGameTime() % 240000L) + partialTick;
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = state.time;
        poseStack.pushPose();
        poseStack.scale(state.size, state.size, state.size);
        poseStack.translate(0.0F, ShardGeometry.BOB * (float) Math.sin(time * 0.05F), 0.0F);
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());

        Crystal[] crystals = new Crystal[1 + ShardGeometry.SPLINTERS];
        Quaternionf turn = new Quaternionf().rotateY(time * 0.012F).rotateZ(0.12F * (float) Math.sin(time * 0.017F));
        crystals[0] = Crystal.of(turn, 1.0F, new Vector3f(), 0.0F, ShardGeometry.FIN, SHARD_CORONA, 1.0F);
        for (int i = 0; i < ShardGeometry.SPLINTERS; i++) {
            float angle = time * 0.03F + i * (float) (Math.PI * 2.0 / ShardGeometry.SPLINTERS);
            Vector3f at = new Vector3f(
                    (float) Math.cos(angle) * ShardGeometry.SPLINTER_ORBIT,
                    ShardGeometry.SPLINTER_RISE * (float) Math.sin(angle * 2.0F + i),
                    (float) Math.sin(angle) * ShardGeometry.SPLINTER_ORBIT);
            Quaternionf spin = new Quaternionf().rotateXYZ(time * 0.05F + i, time * 0.037F + i * 2.0F, time * 0.021F);
            crystals[1 + i] = Crystal.of(spin, ShardGeometry.SPLINTER_SCALE, at, 1.0F, ShardGeometry.SPLINTER_FIN, SPLINTER_CORONA, 0.8F);
        }

        // Every body before any corona: two render types, so one buffer is finished before the next is asked for.
        VertexConsumer body = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.riftShard());
        for (Crystal crystal : crystals) {
            crystal.body(body, pose);
        }
        VertexConsumer corona = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.riftCorona());
        for (Crystal crystal : crystals) {
            crystal.corona(corona, pose, eye);
        }
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    /** One crystal placed in the shard's frame: its corners, its centre, and how its corona looks. */
    private record Crystal(Vector3f[] corners, Vector3f centre, float splinter, float fin, int[] rgb, float strength) {
        static Crystal of(Quaternionf turn, float scale, Vector3f at, float splinter, float fin, int[] rgb, float strength) {
            Vector3f[] corners = new Vector3f[ShardGeometry.VERTICES.length];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = turn.transform(new Vector3f(ShardGeometry.VERTICES[i])).mul(scale).add(at);
            }
            Vector3f centre = turn.transform(new Vector3f(WAIST)).mul(scale).add(at);
            return new Crystal(corners, centre, splinter, fin, rgb, strength);
        }

        /** Each facet as a quad with its last corner doubled, wound outward, its normal in the colour. */
        void body(VertexConsumer out, Matrix4f pose) {
            int flag = Math.round(splinter * 255.0F);
            for (int[] face : ShardGeometry.FACES) {
                Vector3f n = ShardGeometry.normal(corners, face).normalize();
                int r = Math.round(n.x * 127.5F + 127.5F);
                int g = Math.round(n.y * 127.5F + 127.5F);
                int b = Math.round(n.z * 127.5F + 127.5F);
                Vector3f a = corners[face[0]];
                Vector3f c1 = corners[face[1]];
                Vector3f c2 = corners[face[2]];
                out.addVertex(pose, a.x, a.y, a.z).setUv(0.0F, 0.0F).setColor(r, g, b, flag);
                out.addVertex(pose, c1.x, c1.y, c1.z).setUv(1.0F, 0.0F).setColor(r, g, b, flag);
                out.addVertex(pose, c2.x, c2.y, c2.z).setUv(0.0F, 1.0F).setColor(r, g, b, flag);
                out.addVertex(pose, c2.x, c2.y, c2.z).setUv(0.0F, 1.0F).setColor(r, g, b, flag);
            }
        }

        /** A fin out of every silhouette edge, u the angle round the outline, v 0 at the edge to 1 at the tip. */
        void corona(VertexConsumer out, Matrix4f pose, Vector3f eye) {
            List<int[]> loop = ShardGeometry.silhouette(corners, eye);
            int alpha = Math.round(255.0F * strength);
            for (int[] edge : loop) {
                Vector3f a = corners[edge[0]];
                Vector3f b = corners[edge[1]];
                Vector3f outA = ShardGeometry.outward(a, centre, eye).mul(fin);
                Vector3f outB = ShardGeometry.outward(b, centre, eye).mul(fin);
                float angleA = ShardGeometry.screenAngle(a, centre, eye);
                float angleB = ShardGeometry.screenAngle(b, centre, eye);
                // One fin must not run the long way round: keep its two angles within half a turn.
                if (angleB - angleA > Math.PI) {
                    angleB -= (float) (Math.PI * 2.0);
                } else if (angleA - angleB > Math.PI) {
                    angleB += (float) (Math.PI * 2.0);
                }
                Vector3f tipA = new Vector3f(a).add(outA);
                Vector3f tipB = new Vector3f(b).add(outB);
                out.addVertex(pose, a.x, a.y, a.z).setUv(angleA, 0.0F).setColor(rgb[0], rgb[1], rgb[2], alpha);
                out.addVertex(pose, b.x, b.y, b.z).setUv(angleB, 0.0F).setColor(rgb[0], rgb[1], rgb[2], alpha);
                out.addVertex(pose, tipB.x, tipB.y, tipB.z).setUv(angleB, 1.0F).setColor(rgb[0], rgb[1], rgb[2], alpha);
                out.addVertex(pose, tipA.x, tipA.y, tipA.z).setUv(angleA, 1.0F).setColor(rgb[0], rgb[1], rgb[2], alpha);
            }
        }
    }

    public static final class State extends EntityRenderState {
        private float size = RiftShardEntity.DEFAULT_SIZE;
        private float time;
    }
}
