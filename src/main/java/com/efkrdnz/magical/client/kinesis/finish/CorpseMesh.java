package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Staging;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The faces of one body as they were on the tick it was struck down, to be moved about a corner at a time. */
final class CorpseMesh {
    /** Above this many faces nothing is cut smaller. */
    private static final int FACE_LIMIT = 3000;
    /** And of all the bodies of one finisher together. */
    private static final int GROUP_LIMIT = 6000;
    private static final double GRAIN = 0.15D;
    private static final int GRAIN_LIMIT = 5;
    /** Of a trunk that is to have a hole in it. */
    private static final double FINE = 0.085D;
    private static final int FINE_LIMIT = 16;
    /** Of many, each is cut this much coarser. */
    private static final double CROWD = 1.7D;
    private static final int CROWDED = 3;

    /**
     * One face.
     *
     * @param anchor null for one that bends corner by corner, else the middle of the stiff part it is of
     * @param part   which box of the model it is of, -1 for none
     * @param pivot  where a limb joins the body, null for what is not one
     * @param limb   which of the body's limbs it is of, -1 for none
     * @param isOwn  of the body itself, not of something worn or held
     */
    record Face(RenderType type, Vec3[] at, float[] u, float[] v, int color, int light, Vec3 normal, boolean isHead, Vec3 anchor, int part, Vec3 pivot, int limb, boolean isOwn) {
        Vec3 middle() {
            return at[0].add(at[1]).add(at[2]).add(at[3]).scale(0.25D);
        }

        /** What it is judged by when a body is parted. */
        Vec3 judged() {
            return anchor == null ? middle() : anchor;
        }

        /** And when the seam goes down the head as well, where only a limb is wholly of one side. */
        Vec3 sided() {
            return isHead ? middle() : judged();
        }

        /** Of no stiff part any more. */
        Face loose() {
            return with(at, normal, null, pivot);
        }

        Face ofLimb(int which) {
            return new Face(type, at, u, v, color, light, normal, isHead, anchor, part, pivot, which, isOwn);
        }

        private Face with(Vec3[] at, Vec3 normal, Vec3 anchor, Vec3 pivot) {
            return new Face(type, at, u, v, color, light, normal, isHead, anchor, part, pivot, limb, isOwn);
        }

        Face staged(Staging staging) {
            Face moved = moved(staging::place);
            return with(moved.at, staging.way(normal), moved.anchor, moved.pivot);
        }

        Face moved(Function<Vec3, Vec3> move) {
            Vec3[] to = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                to[i] = move.apply(at[i]);
            }
            return with(to, normal, anchor == null ? null : move.apply(anchor), pivot == null ? null : move.apply(pivot));
        }

        Face turned(double yaw) {
            Vec3[] to = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                to[i] = Anatomy.turned(at[i], yaw);
            }
            return with(to, Anatomy.turned(normal, yaw), anchor == null ? null : Anatomy.turned(anchor, yaw), pivot == null ? null : Anatomy.turned(pivot, yaw));
        }
    }

    final List<Face> faces;
    final Anatomy anatomy;
    /** Which way it faced when it was read, in radians. */
    final double yaw;

    CorpseMesh(List<Face> faces, Anatomy anatomy, double yaw) {
        this.faces = List.copyOf(faces);
        this.anatomy = anatomy;
        this.yaw = yaw;
    }

    /** Set on the stage, and cut as fine as what is to be done to it, and to how many, asks. */
    CorpseMesh staged(Finisher finisher, Staging staging, int count) {
        List<Face> staged = new ArrayList<>();
        boolean isBent = switch (finisher) {
            // Flattening is the same all over, so it needs no grain.
            case RIP, DRAW, FLICK, TOSS, FLATTEN, SNAP, CLUB, SHEATHE, QUARTER, SEVER, DICE, CHOP, KNOCKOFF, CRUSH -> false;
            // And of one that is taken apart the pieces are there already, unless it has none.
            case REND, CLICK, WHIRL, UNSTRUNG -> anatomy.isBare();
            default -> true;
        };
        boolean isHeads = finisher == Finisher.POP || finisher == Finisher.KNOCK;
        boolean isHoled = finisher == Finisher.PIERCE || finisher == Finisher.BORE || finisher == Finisher.SPEAR;
        // A bite is out of all of it, the head and the arms as well: everything is cut fine, so its edge is round.
        boolean isBitten = finisher == Finisher.BLOWOUT;
        double grain = isHoled || isBitten ? FINE : count > CROWDED ? GRAIN * CROWD : GRAIN;
        int most = Math.min(FACE_LIMIT, GROUP_LIMIT / Math.max(1, count));
        for (int i = 0; i < faces.size(); i++) {
            Face face = faces.get(i).staged(staging);
            // Of one that only loses its head, only the head, and of one with a hole only what the hole may be in.
            boolean isCut = isBent && (!isHeads || face.isHead) && (!isHoled || !face.isHead && face.limb < 0);
            if (isCut && staged.size() + (faces.size() - i) < most) {
                cut(face, staged, grain, isHoled || isBitten ? FINE_LIMIT : GRAIN_LIMIT);
            } else {
                staged.add(face);
            }
        }
        return new CorpseMesh(staged, staging.placed(anatomy), yaw);
    }

    CorpseMesh only(Predicate<Face> which) {
        return new CorpseMesh(faces.stream().filter(which).toList(), anatomy, yaw);
    }

    private static void cut(Face face, List<Face> to, double grain, int limit) {
        int across = grains(Math.max(face.at[0].distanceTo(face.at[1]), face.at[3].distanceTo(face.at[2])), grain, limit);
        int down = grains(Math.max(face.at[1].distanceTo(face.at[2]), face.at[0].distanceTo(face.at[3])), grain, limit);
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < down; j++) {
                double[] s = {i / (double) across, (i + 1) / (double) across, (i + 1) / (double) across, i / (double) across};
                double[] t = {j / (double) down, j / (double) down, (j + 1) / (double) down, (j + 1) / (double) down};
                Vec3[] at = new Vec3[4];
                float[] u = new float[4];
                float[] v = new float[4];
                for (int k = 0; k < 4; k++) {
                    at[k] = face.at[0].lerp(face.at[1], s[k]).lerp(face.at[3].lerp(face.at[2], s[k]), t[k]);
                    u[k] = (float) mix(mix(face.u[0], face.u[1], s[k]), mix(face.u[3], face.u[2], s[k]), t[k]);
                    v[k] = (float) mix(mix(face.v[0], face.v[1], s[k]), mix(face.v[3], face.v[2], s[k]), t[k]);
                }
                to.add(new Face(face.type, at, u, v, face.color, face.light, face.normal, face.isHead, face.anchor, face.part, face.pivot, face.limb, face.isOwn));
            }
        }
    }

    private static int grains(double length, double grain, int limit) {
        return Math.max(1, Math.min(limit, (int) Math.ceil(length / grain)));
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Where a corner goes. */
    interface Bend {
        Vec3 at(Face face, Vec3 corner);
    }

    /** {@code light} is the light where it is now; what was drawn glowing still glows. */
    void draw(PoseStack pose, MultiBufferSource buffers, int light, Bend bend) {
        PoseStack.Pose last = pose.last();
        RenderType type = null;
        VertexConsumer consumer = null;
        Vector3f turned = new Vector3f();
        for (Face face : faces) {
            if (face.type != type) {
                type = face.type;
                consumer = buffers.getBuffer(type);
            }
            Vec3 normal = normal(face, bend);
            last.transformNormal((float) normal.x, (float) normal.y, (float) normal.z, turned);
            int lit = face.light == LightTexture.FULL_BRIGHT ? face.light : light;
            for (int i = 0; i < 4; i++) {
                Vec3 corner = bend == null ? face.at[i] : bend.at(face, face.at[i]);
                consumer.addVertex(last, (float) corner.x, (float) corner.y, (float) corner.z).setColor(face.color).setUv(face.u[i], face.v[i])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(turned.x, turned.y, turned.z);
            }
        }
    }

    private static Vec3 normal(Face face, Bend bend) {
        if (bend == null) {
            return face.normal;
        }
        Vec3 middle = face.middle();
        Vec3 out = bend.at(face, middle.add(face.normal.scale(0.02D))).subtract(bend.at(face, middle));
        return out.lengthSqr() < 1.0E-10D ? face.normal : out.normalize();
    }
}
