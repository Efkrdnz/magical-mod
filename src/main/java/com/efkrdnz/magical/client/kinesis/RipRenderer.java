package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.rend.ClientRend;
import com.efkrdnz.magical.client.rend.ClientRend.Fist;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.rend.GateMath.Face;
import com.efkrdnz.magical.magic.kinesis.rend.RipPose;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The hands of Space at an opening ({@link RipPose}), the arms that stretch out behind them, and the fists that come out of cracks. */
final class RipRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final int SEGMENTS = 10;
    private static final float ARM_BOTTOM = 1.0F;
    private static final float ARM_TOP = 20.0F / 64.0F;
    private static final float ARM_WIDE = 0.5F;
    private static final double BEND = 1.4D;
    private static final double ARM_HALF = 0.19D;
    private static final double ARM_DEEP = 0.12D;
    private static final double FIST_REACH = 3.0D;
    private static final float FIST_OUT = 2.5F;
    private static final float FIST_BACK = 5.0F;

    private RipRenderer() {}

    static void draw(Frame frame, Entity wielder, TearEntity tear, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own,
            float presence, float age, float partial) {
        Face face = Face.of(tear.position(), tear.way());
        RipPose pose = pose(tear, local(face, post), right, rest, partial);
        Vec3 at = world(face, pose.at());
        Vec3 palm = turned(face, pose.palm()).lerp(stood.palm(), pose.home()).normalize();
        Vec3 fingers = turned(face, pose.fingers()).lerp(stood.fingers(), pose.home());
        Fingers joints = pose.joints().toward(Fingers.curl(stood.curl()), pose.home());
        GhostHandRenderer.draw(frame, at, palm, fingers, (float) pose.scale(), joints, right, presence, age, WHITE);
        arm(frame, wielder, right, own, at, fingers, (float) pose.scale(), presence * (float) pose.reach(), partial);
    }

    private static RipPose pose(TearEntity tear, Vec3 post, boolean right, float rest, float partial) {
        float since = tear.stateAge(partial);
        double half = half(tear.state() == State.RIPPING ? tear.shownWidth(partial) : tear.fromWidth(),
                tear.state() == State.RIPPING ? tear.shownHeight(partial) : tear.height());
        return switch (tear.state()) {
            case RIPPING -> RipPose.rip(tear.age(partial), half, post, right, rest);
            case SHUTTING -> RipPose.shut(since, half, post, right, rest);
            case CLOSING -> RipPose.recoil(since, half, post, right, rest);
            default -> RipPose.release(since, half, post, right, rest);
        };
    }

    /** How far off its middle the edge is at the height of the hands, which is not the widest of it. */
    private static double half(float width, float height) {
        double v = height < 0.1F ? 0.0D : TearSize.rise(height) / (height * 0.5D);
        return width * 0.5D * Math.pow(Math.max(0.0D, 1.0D - v * v), 0.95D);
    }

    /** True when there was any. */
    static boolean fists(Frame frame, float partial) {
        for (Fist fist : ClientRend.fists()) {
            float t = fist.age + partial;
            float out = t < FIST_OUT ? t / FIST_OUT : t < FIST_BACK ? 1.0F : Math.max(0.0F, 1.0F - (t - FIST_BACK) / (ClientRend.FIST_TICKS - FIST_BACK));
            boolean right = fist.payload.hand() != HandPair.LEFT;
            Vec3 way = fist.payload.way();
            float size = fist.payload.size();
            Vec3 at = fist.payload.at().add(way.scale((out * out * (3.0F - 2.0F * out)) * FIST_REACH - 0.4D * size));
            Face face = Face.of(at, way);
            Vec3 palm = face.up().scale(-0.9D).add(face.right().scale(right ? -0.45D : 0.45D)).normalize();
            GhostHandRenderer.draw(frame, at, palm, way, size, Fingers.curl(0.93F), right, Math.min(1.0F, out * 2.0F), t, WHITE);
            limb(frame, at.subtract(way.scale(0.5D * size)), fist.payload.at(), way.scale(-1.0D), face.right(), size, Math.min(1.0F, out * 2.0F), 0.6F);
        }
        return !ClientRend.fists().isEmpty();
    }

    /** The arm of a hand that is far out: from its wrist to its wielder's shoulder, thinning as it stretches. */
    static void arm(Frame frame, Entity wielder, boolean right, boolean own, Vec3 at, Vec3 fingers, float size, float alpha, float partial) {
        if (alpha <= 0.02F) {
            return;
        }
        float yaw = wielder.getViewYRot(partial);
        Vec3 side = ReadyPose.right(yaw).scale(right ? 1.0D : -1.0D);
        Vec3 look = wielder.getViewVector(partial);
        Vec3 up = ReadyPose.right(yaw).cross(look);
        Vec3 shoulder = own ? wielder.getEyePosition(partial).add(side.scale(0.55D)).add(up.scale(-0.62D)).add(look.scale(0.12D))
                : ReadyPose.shoulder(wielder.getPosition(partial), wielder.getBbHeight(), yaw, right);
        Vec3 wrist = at.subtract(fingers.normalize().scale(0.46D * size));
        if (wrist.distanceToSqr(shoulder) < 0.09D) {
            return;
        }
        // It leaves the wrist the way the hand points, and only then turns for the shoulder.
        Vec3 bend = wrist.subtract(fingers.normalize().scale(Math.min(wrist.distanceTo(shoulder) * 0.42D, BEND * size))).add(side.scale(0.18D)).add(0.0D, -0.12D, 0.0D);
        Vec3 across = fingers.cross(wrist.subtract(frame.camera()));
        across = across.lengthSqr() < 1.0E-6D ? ReadyPose.right(yaw) : across.normalize();
        Vec3[] spine = new Vec3[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = i / (double) SEGMENTS;
            spine[i] = wrist.scale((1.0D - t) * (1.0D - t)).add(bend.scale(2.0D * t * (1.0D - t))).add(shoulder.scale(t * t));
        }
        tube(frame, spine, across, size, alpha, 0.4F);
    }

    /** An arm that is only as long as its hand has come. */
    static void trail(Frame frame, Vec3 at, Vec3 end, Vec3 fingers, Vec3 across, float size, float alpha) {
        Vec3 way = fingers.normalize();
        limb(frame, at.subtract(way.scale(0.46D * size)), end, way.scale(-1.0D), across, size, alpha, 0.25F);
    }

    private static void limb(Frame frame, Vec3 wrist, Vec3 end, Vec3 way, Vec3 across, float size, float alpha, float thin) {
        if (wrist.subtract(end).dot(way) > -0.05D) {
            return;
        }
        Vec3[] spine = new Vec3[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            spine[i] = wrist.lerp(end, i / (double) SEGMENTS);
        }
        tube(frame, spine, across, size, alpha, thin);
    }

    private static void tube(Frame frame, Vec3[] spine, Vec3 across, float size, float alpha, float thin) {
        for (int i = 0; i < SEGMENTS; i++) {
            float t0 = i / (float) SEGMENTS;
            float t1 = (i + 1) / (float) SEGMENTS;
            Vec3 along = spine[i + 1].subtract(spine[i]);
            Vec3 other = along.cross(across);
            other = other.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : other.normalize();
            Vec3 wide0 = across.scale(size * ARM_HALF * Mth.lerp(t0, 1.0F, thin));
            Vec3 wide1 = across.scale(size * ARM_HALF * Mth.lerp(t1, 1.0F, thin));
            Vec3 deep0 = other.scale(size * ARM_DEEP * Mth.lerp(t0, 1.0F, thin));
            Vec3 deep1 = other.scale(size * ARM_DEEP * Mth.lerp(t1, 1.0F, thin));
            float a0 = alpha * GhostHandRenderer.nearFade(spine[i].distanceTo(frame.camera()), size * 0.8F);
            float a1 = alpha * GhostHandRenderer.nearFade(spine[i + 1].distanceTo(frame.camera()), size * 0.8F);
            for (int face = 0; face < 4; face++) {
                Vec3 c0 = corner(spine[i], wide0, deep0, face);
                Vec3 d0 = corner(spine[i], wide0, deep0, face + 1);
                Vec3 c1 = corner(spine[i + 1], wide1, deep1, face);
                Vec3 d1 = corner(spine[i + 1], wide1, deep1, face + 1);
                Vec3 normal = face % 2 == 0 ? other.scale(face == 0 ? 1.0D : -1.0D) : across.scale(face == 1 ? -1.0D : 1.0D);
                float u0 = ARM_WIDE * face / 4.0F;
                float u1 = ARM_WIDE * (face + 1) / 4.0F;
                float v0 = Mth.lerp(t0, ARM_TOP, ARM_BOTTOM);
                float v1 = Mth.lerp(t1, ARM_TOP, ARM_BOTTOM);
                vertex(frame, c0, u0, v0, a0, normal);
                vertex(frame, d0, u1, v0, a0, normal);
                vertex(frame, d1, u1, v1, a1, normal);
                vertex(frame, c1, u0, v1, a1, normal);
            }
        }
    }

    private static Vec3 corner(Vec3 at, Vec3 wide, Vec3 deep, int i) {
        return switch (i % 4) {
            case 0 -> at.add(wide).add(deep);
            case 1 -> at.subtract(wide).add(deep);
            case 2 -> at.subtract(wide).subtract(deep);
            default -> at.add(wide).subtract(deep);
        };
    }

    private static void vertex(Frame frame, Vec3 at, float u, float v, float alpha, Vec3 normal) {
        PoseStack.Pose pose = frame.pose().last();
        VertexConsumer consumer = frame.consumer();
        Vec3 camera = frame.camera();
        consumer.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z))
                .setColor(255, 255, 255, Mth.clamp((int) (alpha * 255.0F), 4, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private static Vec3 local(Face face, Vec3 at) {
        Vec3 off = at.subtract(face.at());
        return new Vec3(off.dot(face.right()), off.dot(face.up()), off.dot(face.normal()));
    }

    private static Vec3 world(Face face, Vec3 local) {
        return face.at().add(turned(face, local));
    }

    private static Vec3 turned(Face face, Vec3 local) {
        return face.right().scale(local.x).add(face.up().scale(local.y)).add(face.normal().scale(local.z));
    }
}
