package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.kinesis.ResoundHandsRenderer.Stand;
import com.efkrdnz.magical.client.puppet.ClientPuppets;
import com.efkrdnz.magical.client.puppet.StrandRenderer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.HandShape;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetAct;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetPose;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The hands of a Puppeteer ({@link PuppetPose}), and the weight at the end of each of their strings. */
final class PuppetHandsRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final double WEIGHT = 0.055D;
    /** How big a hand in the sky over a Great Puppet is drawn. */
    private static final float SKY_HAND = 16.0F;
    /** Where the brass is, of the texture. */
    private static final float BRASS = 48.0F / 64.0F;
    private static final float BRASS_TO = 56.0F / 64.0F;

    private PuppetHandsRenderer() {}

    static void draw(Frame frame, Entity wielder, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own, float presence, float age, float partial) {
        int side = right ? HandPair.RIGHT : HandPair.LEFT;
        ClientPuppets.Act act = ClientPuppets.act(wielder.getId(), side);
        Stand stand = Stand.of(wielder, own, partial);
        Vec3 home = post.add(0.0D, Mth.sin(age * 0.09F + (right ? 0.0F : 1.7F)) * 0.02D, 0.0D);
        Vec3 load = ClientPuppets.load(wielder.getId(), side, home, partial);
        double hard = load.length();
        Vec3 way = hard < 1.0E-4D ? Vec3.ZERO : stand.local(stand.eye().add(load.scale(1.0D / hard)));
        PuppetPose pose = PuppetPose.of(act == null ? PuppetAct.NONE : act.act, act == null ? 0.0F : act.age(partial), act == null ? 0 : act.finger,
                new PuppetPose.Stood(stand.local(home), stand.local(stand.eye().add(stood.palm())), stand.local(stand.eye().add(stood.fingers())), rest,
                        ClientPuppets.strung(wielder.getId(), side)), new PuppetPose.Load(way, hard), age, right,
                ClientPuppets.works(wielder.getId(), side));
        Vec3 at = stand.at(pose.at());
        Vec3 palm = stand.way(pose.palm()).lerp(stood.palm(), pose.home()).normalize();
        Vec3 fingers = stand.way(pose.fingers()).lerp(stood.fingers(), pose.home());
        GhostHandRenderer.draw(frame, at, palm, fingers, (float) pose.scale(), pose.joints(), right, presence, age, WHITE);
        Vec3[] tips = new Vec3[Strand.FINGERS];
        for (int finger = 0; finger < tips.length; finger++) {
            tips[finger] = HandShape.tip(finger, right, pose.joints(), at, palm, fingers, pose.scale());
        }
        ClientPuppets.drawn(wielder.getId(), side, tips);
    }

    /** True when there were any. */
    static boolean weights(Frame frame, float partial) {
        boolean isDrawn = false;
        for (StrandRenderer.Weight weight : StrandRenderer.weights(partial)) {
            cube(frame, weight);
            isDrawn = true;
        }
        return isDrawn;
    }

    /** The two hands in the sky over every Great Puppet, palms down and fingers out ahead, as over a cross. */
    static boolean giants(Frame frame, net.minecraft.client.Minecraft minecraft, float partial) {
        boolean isDrawn = false;
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof com.efkrdnz.magical.entity.puppet.GreatPuppetEntity giant) || giant.plan() == null) {
                continue;
            }
            double t = giant.timelineTick() + partial;
            com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Frame at = giant.frame(t);
            int down = giant.downAt();
            float presence = (float) Math.min(1.0D, t / 20.0D) * (down < 0 ? 1.0F : (float) Math.max(0.0D, 1.0D - (t - down) / 30.0D));
            if (presence <= 0.02F) {
                continue;
            }
            Vec3 ahead = new Vec3(0.0D, 0.0D, 1.0D).yRot((float) Math.toRadians(-giant.facing()));
            Vec3 base = giant.getPosition(partial);
            for (boolean left : new boolean[] {true, false}) {
                Vec3 wrist = com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.world(
                        com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.hand(left, at, giant.tall()), base, giant.facing());
                float curl = 0.28F + 0.1F * (float) Math.sin(t * 0.15D + (left ? 0.0D : 1.0D));
                GhostHandRenderer.draw(frame, wrist, new Vec3(0.0D, -1.0D, 0.0D), ahead, SKY_HAND, curl, !left, 0.85F * presence, (float) t * 0.4F);
            }
            isDrawn = true;
        }
        return isDrawn;
    }

    private static void cube(Frame frame, StrandRenderer.Weight weight) {
        Vec3 along = weight.way();
        Vec3 side = along.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(along);
        Vec3 at = weight.at().subtract(frame.camera());
        Vec3 l = along.scale(WEIGHT * 1.7D);
        Vec3 s = side.scale(WEIGHT);
        Vec3 u = up.scale(WEIGHT);
        face(frame, at.add(s), l, u, side);
        face(frame, at.subtract(s), l, u.scale(-1.0D), side.scale(-1.0D));
        face(frame, at.add(u), s, l, up);
        face(frame, at.subtract(u), s.scale(-1.0D), l, up.scale(-1.0D));
        face(frame, at.add(l), s, u.scale(-1.0D), along);
        face(frame, at.subtract(l), s, u, along.scale(-1.0D));
    }

    private static void face(Frame frame, Vec3 at, Vec3 a, Vec3 b, Vec3 normal) {
        corner(frame, at.subtract(a).subtract(b), BRASS, BRASS, normal);
        corner(frame, at.add(a).subtract(b), BRASS_TO, BRASS, normal);
        corner(frame, at.add(a).add(b), BRASS_TO, BRASS_TO, normal);
        corner(frame, at.subtract(a).add(b), BRASS, BRASS_TO, normal);
    }

    private static void corner(Frame frame, Vec3 at, float u, float v, Vec3 normal) {
        PoseStack.Pose pose = frame.pose().last();
        VertexConsumer consumer = frame.consumer();
        consumer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
