package com.efkrdnz.magical.client.renderer.unstable;

import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.UnstableCoreEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws an Unstable Core, rebuilt every frame from {@link CoreGeometry} in a unit core scaled by
 * the entity's Size, all on one additive render type. Four layers that each contradict the others:
 * a tesseract turning through the fourth dimension (faint faces, glowing edges, a spark at every
 * corner), two icosahedral shells turning on different axes that pass through each other - the
 * inner one now and then swells past the outer - and a one-sided band orbiting the lot. When
 * {@link CoreGeometry#glitch} fires, a red and a cyan ghost of the whole core are drawn out of
 * place and out of time beside it. Edges are ribbons turned to the eye, so a line reads as a line
 * from any side. The shader tells the four kinds of quad apart by where their UV starts
 * ({@code rendertype_unstable_core.fsh}).
 */
public final class UnstableCoreRenderer extends EntityRenderer<UnstableCoreEntity, UnstableCoreRenderer.State> {
    // Where each kind of quad's UV starts; the shader reads the kind off it.
    private static final float EDGE = 0.0F;
    private static final float FACE = 2.0F;
    private static final float NODE = 4.0F;
    private static final float STRIP = 6.0F;

    private static final int[] HEART = {150, 100, 255};
    private static final int[] HEART_EDGE = {205, 180, 255};
    private static final int[] INNER_SHELL = {90, 220, 255};
    private static final int[] OUTER_SHELL = {235, 110, 255};
    private static final int[] BAND = {255, 190, 125};
    private static final int[] GHOST_RED = {255, 60, 80};
    private static final int[] GHOST_CYAN = {40, 230, 255};

    private static final float EDGE_WIDTH = 0.045F;
    private static final float SHELL_WIDTH = 0.026F;
    private static final float NODE_SIZE = 0.09F;
    /** Half the side of the soft light at the centre of the heart. */
    private static final float HEART_BLOOM = 0.75F;
    private static final float BAND_RADIUS = 1.4F;
    private static final float BAND_WIDTH = 0.34F;
    private static final int BAND_SEGMENTS = 96;
    /** A ghost is drawn this many ticks ahead or behind the core, so it is the wrong shape too. */
    private static final float GHOST_TIME = 11.0F;
    private static final float GHOST_SHIFT = 0.16F;

    private static final Vector3f INNER_AXIS = new Vector3f(0.3F, 1.0F, 0.2F).normalize();
    private static final Vector3f OUTER_AXIS = new Vector3f(-0.6F, 0.4F, 0.7F).normalize();

    public UnstableCoreRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(UnstableCoreEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return entity.shouldRender(cameraX, cameraY, cameraZ) && frustum.isVisible(entity.cullingBounds());
    }

    @Override
    public void extractRenderState(UnstableCoreEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.size();
        state.time = (entity.level().getGameTime() % 240000L) + partialTick;
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = state.time;
        // It never quite holds still: a tremble on top of its size.
        float tremble = 1.0F + 0.012F * (float) Math.sin(time * 1.7F) + 0.008F * (float) Math.sin(time * 2.9F + 1.3F);
        poseStack.pushPose();
        poseStack.scale(state.size * tremble, state.size * tremble, state.size * tremble);
        Matrix4f pose = poseStack.last().pose();
        // The pose carries the camera-relative offset, so the eye is its inverse applied to the origin.
        Vector3f eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());
        VertexConsumer out = DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.unstableCore());

        float glitch = CoreGeometry.glitch(time);
        if (glitch > 0.0F) {
            Vector3f shift = ghostShift(time).mul(GHOST_SHIFT * glitch);
            new Core(out, pose, eye, time + GHOST_TIME, shift, GHOST_RED, 0.75F * glitch).draw();
            new Core(out, pose, eye, time - GHOST_TIME, shift.negate(new Vector3f()), GHOST_CYAN, 0.75F * glitch).draw();
        }
        new Core(out, pose, eye, time, new Vector3f(), null, 1.0F - 0.4F * glitch).draw();
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    /** The direction one glitch throws its ghosts, fixed for that glitch, different for the next. */
    private static Vector3f ghostShift(float time) {
        int window = (int) Math.floor(time / 60.0F);
        float yaw = CoreGeometry.hash(window * 7 + 3) * (float) Math.PI * 2.0F;
        float pitch = (CoreGeometry.hash(window * 7 + 5) - 0.5F) * 1.2F;
        return new Vector3f((float) (Math.cos(yaw) * Math.cos(pitch)), (float) Math.sin(pitch), (float) (Math.sin(yaw) * Math.cos(pitch)));
    }

    /** One drawing of the whole core at a moment, moved by {@code shift}, in its own colours or all in {@code tint}. */
    private record Core(VertexConsumer out, Matrix4f pose, Vector3f eye, float time, Vector3f shift, int[] tint, float alpha) {
        void draw() {
            heart();
            shells();
            band();
        }

        private void heart() {
            Vector3f[] corners = CoreGeometry.tesseract(time);
            for (Vector3f corner : corners) {
                corner.add(shift);
            }
            for (int[] face : CoreGeometry.TESSERACT_FACES) {
                quad(corners[face[0]], corners[face[1]], corners[face[2]], corners[face[3]], FACE, colour(HEART), 0.13F);
            }
            for (int[] edge : CoreGeometry.TESSERACT_EDGES) {
                ribbon(corners[edge[0]], corners[edge[1]], EDGE_WIDTH, colour(HEART_EDGE), 0.9F);
            }
            for (Vector3f corner : corners) {
                node(corner, NODE_SIZE, colour(HEART_EDGE), 1.0F);
            }
            // A bloom at the centre, breathing slowly, so the heart is a light and not only a drawing.
            float breath = 0.85F + 0.15F * (float) Math.sin(time * 0.07F);
            node(new Vector3f(shift), HEART_BLOOM * breath, colour(HEART), 0.55F);
        }

        private void shells() {
            // The inner shell swells past the outer one for a few seconds now and then.
            float swell = (float) Math.pow(Math.max(0.0, Math.sin(time * 0.0123)), 3.0);
            float inner = 0.8F + 0.42F * swell;
            float outer = 1.0F + 0.03F * (float) Math.sin(time * 0.05F);
            shell(new Quaternionf().rotateAxis(time * 0.019F, INNER_AXIS), inner, colour(INNER_SHELL), 0.6F);
            shell(new Quaternionf().rotateAxis(-time * 0.013F, OUTER_AXIS), outer, colour(OUTER_SHELL), 0.5F);
        }

        private void shell(Quaternionf turn, float radius, int[] rgb, float strength) {
            Vector3f[] corners = new Vector3f[CoreGeometry.ICOSAHEDRON.length];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = turn.transform(new Vector3f(CoreGeometry.ICOSAHEDRON[i])).mul(radius).add(shift);
            }
            for (int[] edge : CoreGeometry.ICOSAHEDRON_EDGES) {
                ribbon(corners[edge[0]], corners[edge[1]], SHELL_WIDTH, rgb, strength);
            }
        }

        private void band() {
            Quaternionf turn = new Quaternionf().rotateY(time * 0.006F).rotateX(0.62F + 0.2F * (float) Math.sin(time * 0.009F));
            float flow = time * 0.02F;
            int[] rgb = colour(BAND);
            for (int i = 0; i < BAND_SEGMENTS; i++) {
                float u0 = (float) (Math.PI * 2.0 * i / BAND_SEGMENTS) + flow;
                float u1 = (float) (Math.PI * 2.0 * (i + 1) / BAND_SEGMENTS) + flow;
                Vector3f a = place(turn, CoreGeometry.mobius(u0, -1.0F, BAND_RADIUS, BAND_WIDTH));
                Vector3f b = place(turn, CoreGeometry.mobius(u1, -1.0F, BAND_RADIUS, BAND_WIDTH));
                Vector3f c = place(turn, CoreGeometry.mobius(u1, 1.0F, BAND_RADIUS, BAND_WIDTH));
                Vector3f d = place(turn, CoreGeometry.mobius(u0, 1.0F, BAND_RADIUS, BAND_WIDTH));
                float along0 = i / (float) BAND_SEGMENTS;
                float along1 = (i + 1) / (float) BAND_SEGMENTS;
                vertex(a, STRIP + along0, 0.0F, rgb, 0.45F);
                vertex(b, STRIP + along1, 0.0F, rgb, 0.45F);
                vertex(c, STRIP + along1, 1.0F, rgb, 0.45F);
                vertex(d, STRIP + along0, 1.0F, rgb, 0.45F);
            }
        }

        private Vector3f place(Quaternionf turn, Vector3f point) {
            return turn.transform(point).add(shift);
        }

        /** A line from {@code a} to {@code b}, as a ribbon {@code width} wide turned to face the eye. */
        private void ribbon(Vector3f a, Vector3f b, float width, int[] rgb, float strength) {
            Vector3f along = new Vector3f(b).sub(a);
            Vector3f toEye = new Vector3f(eye).sub(a).sub(new Vector3f(along).mul(0.5F));
            Vector3f side = along.cross(toEye, new Vector3f());
            if (side.lengthSquared() < 1.0E-10F) {
                return;
            }
            side.normalize(width);
            vertex(new Vector3f(a).sub(side), EDGE, 0.0F, rgb, strength);
            vertex(new Vector3f(b).sub(side), EDGE + 1.0F, 0.0F, rgb, strength);
            vertex(new Vector3f(b).add(side), EDGE + 1.0F, 1.0F, rgb, strength);
            vertex(new Vector3f(a).add(side), EDGE, 1.0F, rgb, strength);
        }

        /** A square spark at {@code at}, turned to face the eye. */
        private void node(Vector3f at, float size, int[] rgb, float strength) {
            Vector3f toEye = new Vector3f(eye).sub(at);
            if (toEye.lengthSquared() < 1.0E-10F) {
                return;
            }
            toEye.normalize();
            Vector3f helper = Math.abs(toEye.y) < 0.99F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
            Vector3f right = helper.cross(toEye, new Vector3f()).normalize(size);
            Vector3f up = toEye.cross(right, new Vector3f()).normalize(size);
            vertex(new Vector3f(at).sub(right).sub(up), NODE, 0.0F, rgb, strength);
            vertex(new Vector3f(at).add(right).sub(up), NODE + 1.0F, 0.0F, rgb, strength);
            vertex(new Vector3f(at).add(right).add(up), NODE + 1.0F, 1.0F, rgb, strength);
            vertex(new Vector3f(at).sub(right).add(up), NODE, 1.0F, rgb, strength);
        }

        private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float kind, int[] rgb, float strength) {
            vertex(a, kind, 0.0F, rgb, strength);
            vertex(b, kind + 1.0F, 0.0F, rgb, strength);
            vertex(c, kind + 1.0F, 1.0F, rgb, strength);
            vertex(d, kind, 1.0F, rgb, strength);
        }

        private void vertex(Vector3f at, float u, float v, int[] rgb, float strength) {
            int a = Math.round(255.0F * Math.min(1.0F, strength * alpha));
            out.addVertex(pose, at.x, at.y, at.z).setUv(u, v).setColor(rgb[0], rgb[1], rgb[2], a);
        }

        private int[] colour(int[] own) {
            return tint != null ? tint : own;
        }
    }

    public static final class State extends EntityRenderState {
        private float size = UnstableCoreEntity.DEFAULT_SIZE;
        private float time;
    }
}
