package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.efkrdnz.magical.client.kinesis.finish.CorpseProbe.Box;
import com.efkrdnz.magical.client.kinesis.finish.CorpseRecorder.Corner;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.PartNames;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.slf4j.Logger;

/** Takes a body off its renderer: its faces, which box of its model each is of, and from that what is its head. */
final class CorpseReader {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Blocks a face may be off a box and still be the box's own; worn things are further. */
    private static final float OWN = 0.035F;

    private CorpseReader() {}

    /** The body in {@link Anatomy}'s frame. One whose renderer will not be asked has no faces and a plain box of a shape. */
    static CorpseMesh read(LivingEntity body, float partial) {
        try {
            return read(body, Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body), partial);
        } catch (RuntimeException | LinkageError failed) {
            LOGGER.warn("A finisher could not record {}", body.getType(), failed);
            return new CorpseMesh(List.of(), Anatomy.box(body.getBbWidth(), body.getBbHeight()), Math.toRadians(body.getVisualRotationYInDegrees()));
        }
    }

    private static <T extends Entity, S extends EntityRenderState> CorpseMesh read(LivingEntity body, EntityRenderer<T, S> renderer, float partial) {
        @SuppressWarnings("unchecked")
        S state = renderer.createRenderState((T) body, partial);
        state.nameTag = null;
        state.leashState = null;
        state.displayFireAnimation = false;
        float yaw = body.getVisualRotationYInDegrees();
        if (state instanceof LivingEntityRenderState living) {
            living.hasRedOverlay = false;
            living.deathTime = 0.0F;
            living.isFullyFrozen = false;
            // Not in the middle of a step.
            living.walkAnimationSpeed *= 0.2F;
            yaw = living.bodyRot;
        }
        CorpseRecorder recorder = new CorpseRecorder();
        int light = renderer.getPackedLightCoords(unchecked(body), partial);
        List<Box> boxes = CorpseProbe.during(renderer, () -> renderer.render(state, new PoseStack(), recorder, light));
        return mesh(recorder, boxes, Math.toRadians(yaw), body);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> T unchecked(LivingEntity body) {
        return (T) body;
    }

    private static CorpseMesh mesh(CorpseRecorder recorder, List<Box> boxes, double yaw, LivingEntity body) {
        int best = PartNames.NO_HEAD;
        for (Box box : boxes) {
            best = Math.min(best, PartNames.headTier(box.path()));
        }
        boolean[] heads = new boolean[boxes.size()];
        for (int i = 0; i < heads.length && best != PartNames.NO_HEAD; i++) {
            heads[i] = PartNames.isFace(boxes.get(i).path()) || PartNames.headTier(boxes.get(i).path()) == best;
        }
        List<Face> faces = new ArrayList<>();
        Measure measure = new Measure();
        Map<Integer, Vec3> middles = new HashMap<>();
        Map<Integer, Vec3> pivots = new HashMap<>();
        Vector3f centre = centre(boxes);
        CorpseLimbs limbs = new CorpseLimbs(boxes, heads, centre, yaw);
        for (Map.Entry<RenderType, List<Corner>> drawn : recorder.drawn().entrySet()) {
            List<Corner> corners = drawn.getValue();
            for (int i = 0; i + 3 < corners.size(); i += 4) {
                Corner[] four = {corners.get(i), corners.get(i + 1), corners.get(i + 2), corners.get(i + 3)};
                Vector3f normal = normal(four);
                float[] off = new float[1];
                int part = nearest(boxes, four, normal, off);
                boolean isHead = part >= 0 && heads[part];
                int limb = limbs.of(part);
                boolean isLimb = limb >= 0;
                Vec3 anchor = isHead || isLimb ? middles.computeIfAbsent(part, at -> canonical(boxes.get(at).middle(), yaw)) : null;
                Vec3 pivot = isLimb ? pivots.computeIfAbsent(part, at -> canonical(boxes.get(at).joint(centre), yaw)) : null;
                Face face = face(drawn.getKey(), four, normal, yaw, isHead, anchor, part, pivot, part >= 0 && off[0] < OWN).ofLimb(limb);
                faces.add(face);
                if (part >= 0 && off[0] < OWN) {
                    limbs.drawn(limb);
                    measure.add(face, boxes.get(part).path(), isHead, isLimb);
                } else if (part < 0) {
                    measure.whole = Measure.with(measure.whole, face);
                }
            }
        }
        return new CorpseMesh(faces.stream().map(face -> face.ofLimb(limbs.kept(face.limb()))).toList(), measure.anatomy(body).with(limbs.kept()), yaw);
    }

    /** The shape of a body, off the faces that are really there. */
    private static final class Measure {
        private AABB whole;
        private AABB core;
        private AABB head;
        private AABB trimmedHead;
        private final Map<String, AABB> trunk = new HashMap<>();

        private void add(Face face, String path, boolean isHead, boolean isLimb) {
            whole = with(whole, face);
            if (isHead) {
                trimmedHead = with(trimmedHead, face);
                if (!PartNames.isTrimming(path) && !PartNames.isFace(path)) {
                    head = with(head, face);
                    core = with(core, face);
                }
            } else if (!isLimb) {
                core = with(core, face);
                trunk.put(path, with(trunk.get(path), face));
            }
        }

        private Anatomy anatomy(LivingEntity body) {
            if (whole == null) {
                return Anatomy.box(body.getBbWidth(), body.getBbHeight());
            }
            AABB torso = null;
            for (AABB part : trunk.values()) {
                if (torso == null || volume(part) > volume(torso)) {
                    torso = part;
                }
            }
            return Anatomy.measured(whole, core == null ? whole : core, torso, head == null ? trimmedHead : head);
        }

        private static double volume(AABB box) {
            return (box.getXsize() + 0.01D) * (box.getYsize() + 0.01D) * (box.getZsize() + 0.01D);
        }

        private static AABB with(AABB box, Face face) {
            AABB grown = box;
            for (Vec3 at : face.at()) {
                AABB point = new AABB(at, at);
                grown = grown == null ? point : grown.minmax(point);
            }
            return grown;
        }
    }

    /** The middle of the biggest box that is not a limb. */
    private static Vector3f centre(List<Box> boxes) {
        Vector3f centre = new Vector3f();
        float most = 0.0F;
        for (Box box : boxes) {
            float volume = box.volume();
            if (volume > most && !PartNames.isLimb(box.path()) && PartNames.headTier(box.path()) > 0) {
                most = volume;
                centre = box.middle();
            }
        }
        return centre;
    }

    private static Face face(RenderType type, Corner[] four, Vector3f normal, double yaw, boolean isHead, Vec3 anchor, int part, Vec3 pivot, boolean isOwn) {
        Vec3[] at = new Vec3[4];
        float[] u = new float[4];
        float[] v = new float[4];
        for (int i = 0; i < 4; i++) {
            at[i] = canonical(new Vector3f(four[i].x, four[i].y, four[i].z), yaw);
            u[i] = four[i].u;
            v[i] = four[i].v;
        }
        return new Face(type, at, u, v, four[0].color, four[0].light, canonical(normal, yaw), isHead, anchor, part, pivot, -1, isOwn);
    }

    private static Vec3 canonical(Vector3f p, double yaw) {
        return CorpseLimbs.canonical(p, yaw);
    }

    private static Vector3f normal(Corner[] four) {
        Vector3f given = new Vector3f(four[0].nx, four[0].ny, four[0].nz);
        return given.lengthSquared() < 1.0E-4F ? new Vector3f(0.0F, 1.0F, 0.0F) : given.normalize();
    }

    /**
     * The box a face lies on: the one with a side that looks the same way and is nearest to it. Being inside
     * a box is not enough - the top of a breastplate is inside the head over it.
     */
    private static int nearest(List<Box> boxes, Corner[] four, Vector3f normal, float[] off) {
        Vector3f middle = new Vector3f();
        for (Corner corner : four) {
            middle.add(corner.x * 0.25F, corner.y * 0.25F, corner.z * 0.25F);
        }
        int best = -1;
        float least = Float.MAX_VALUE;
        Vector3f at = new Vector3f();
        Vector3f way = new Vector3f();
        for (int i = 0; i < boxes.size(); i++) {
            Box box = boxes.get(i);
            float scale = box.pose().transformDirection(way.set(1.0F, 0.0F, 0.0F)).length();
            box.inverse().transformPosition(middle, at);
            box.inverse().transformDirection(normal, way);
            float away = distance(box, at, way) * scale;
            if (away < least) {
                least = away;
                best = i;
            }
        }
        off[0] = least;
        return best;
    }

    private static float distance(Box box, Vector3f at, Vector3f way) {
        int axis = Math.abs(way.x) >= Math.abs(way.y) && Math.abs(way.x) >= Math.abs(way.z) ? 0 : Math.abs(way.y) >= Math.abs(way.z) ? 1 : 2;
        float side = way.get(axis) > 0.0F ? box.max().get(axis) : box.min().get(axis);
        float sum = (at.get(axis) - side) * (at.get(axis) - side);
        for (int other = 0; other < 3; other++) {
            if (other != axis) {
                float over = Math.max(0.0F, Math.max(box.min().get(other) - at.get(other), at.get(other) - box.max().get(other)));
                sum += over * over;
            }
        }
        return (float) Math.sqrt(sum);
    }
}
