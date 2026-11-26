package com.efkrdnz.magical.client.kinesis.finish;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A layer that draws nothing: while a body is being recorded it walks the posed model and writes down where
 * every box of it is and what its part is called. That is all this mod knows of any model, vanilla's or
 * another mod's.
 */
final class CorpseProbe<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private static final float PX = 1.0F / 16.0F;
    /** Blocks what a part turns on may be off the box of it. */
    private static final float JOINT_OFF = 0.16F;
    private static final Set<EntityRenderer<?, ?>> PROBED = Collections.newSetFromMap(new WeakHashMap<>());
    private static List<Box> found;

    /** One box of a model: its part, and itself in a frame of its own (in blocks). */
    record Box(String path, Matrix4f pose, Matrix4f inverse, Vector3f min, Vector3f max) {
        /** The middle of the side of it that is nearest to {@code place}. */
        Vector3f nearestSide(Vector3f place) {
            Vector3f best = middle();
            float least = Float.MAX_VALUE;
            for (int axis = 0; axis < 3; axis++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vector3f side = new Vector3f(min).add(max).mul(0.5F);
                    side.setComponent(axis, sign < 0 ? min.get(axis) : max.get(axis));
                    pose.transformPosition(side);
                    if (side.distanceSquared(place) < least) {
                        least = side.distanceSquared(place);
                        best = side;
                    }
                }
            }
            return best;
        }

        /** Where it meets a body that is about {@code centre}: what its part turns on, when that is on it at all. */
        Vector3f joint(Vector3f centre) {
            float off = 0.0F;
            for (int axis = 0; axis < 3; axis++) {
                float gap = Math.max(0.0F, Math.max(min.get(axis), -max.get(axis)));
                off += gap * gap;
            }
            return off < JOINT_OFF * JOINT_OFF ? pose.transformPosition(new Vector3f()) : nearestSide(centre);
        }

        Vector3f middle() {
            return pose.transformPosition(new Vector3f(min).add(max).mul(0.5F));
        }

        float volume() {
            Vector3f size = new Vector3f(max).sub(min);
            return size.x * size.y * size.z;
        }

        /** The least it is across. */
        float thick() {
            Vector3f size = new Vector3f(max).sub(min);
            return size.get(size.minComponent()) * pose.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).length();
        }
    }

    private CorpseProbe(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    /** Render through {@code drawing}, and say what boxes the model of {@code renderer} had as it did. */
    static List<Box> during(EntityRenderer<?, ?> renderer, Runnable drawing) {
        if (renderer instanceof LivingEntityRenderer<?, ?, ?> living && PROBED.add(renderer)) {
            attach(living);
        }
        List<Box> boxes = new ArrayList<>();
        found = boxes;
        try {
            drawing.run();
        } finally {
            found = null;
        }
        return boxes;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void attach(LivingEntityRenderer renderer) {
        renderer.addLayer(new CorpseProbe(renderer));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, S state, float yRot, float xRot) {
        if (found != null) {
            List<Box> boxes = found;
            getParentModel().root().visit(pose, (at, path, index, cube) -> boxes.add(box(at, path, cube)));
        }
    }

    /** Off its faces, which know how far a box was inflated. */
    private static Box box(PoseStack.Pose at, String path, ModelPart.Cube cube) {
        Vector3f min = new Vector3f(cube.minX, cube.minY, cube.minZ);
        Vector3f max = new Vector3f(cube.maxX, cube.maxY, cube.maxZ);
        for (ModelPart.Polygon face : cube.polygons) {
            for (ModelPart.Vertex corner : face.vertices()) {
                min.min(corner.pos());
                max.max(corner.pos());
            }
        }
        Matrix4f pose = new Matrix4f(at.pose());
        return new Box(path, pose, new Matrix4f(pose).invert(), min.mul(PX), max.mul(PX));
    }
}
