package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.soul.ClientSouls;
import com.efkrdnz.magical.client.soul.ClientSouls.Claw;
import com.efkrdnz.magical.client.soul.ClientSouls.Pull;
import com.efkrdnz.magical.client.soul.ClientSouls.Spares;
import com.efkrdnz.magical.client.soul.ClientSouls.Vow;
import com.efkrdnz.magical.client.soul.ClientSpirits;
import com.efkrdnz.magical.client.soul.SoulLayer;
import com.efkrdnz.magical.client.soul.SoulRenderer.Look;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity.State;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.soul.Cord;
import com.efkrdnz.magical.magic.kinesis.soul.LeavePose;
import com.efkrdnz.magical.magic.kinesis.soul.PullPose;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.magic.kinesis.soul.SpareHands;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The hands of Soul: in somebody's chest, in their own wielder's, the ones that are to spare, and the ones at the far end of a vow. */
public final class ReapHandsRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final float SPARE_SIZE = 0.44F;
    private static final float CLAW_OUT = 4.0F;
    private static final float VOW_IN = 2.0F;
    private static final float VOW_HOLDS = 8.0F;
    private static final float CROSS_FROM = 8.0F;
    private static final float CROSS_TO = 30.0F;
    private static final float INTO_FROM = 4.0F;
    private static final float INTO_TO = 20.0F;

    private ReapHandsRenderer() {}

    /** True when this hand is at somebody, and so has been drawn here. */
    static boolean draw(Frame frame, Entity wielder, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own, float presence, float age, float partial) {
        float drawing = ClientSpirits.drawing(wielder.getId(), partial);
        if (drawing >= 0.0F) {
            leave(frame, wielder, drawing, right, post, stood, rest, own, presence, age, partial);
            return true;
        }
        Pull pull = ClientSouls.pull(wielder.getId(), right ? HandPair.RIGHT : HandPair.LEFT);
        if (pull == null) {
            return false;
        }
        PullPose pose = pose(pull, wielder, post, rest, partial);
        Vec3 palm = pose.palm().lerp(stood.palm(), pose.home()).normalize();
        Vec3 fingers = pose.fingers().lerp(stood.fingers(), pose.home());
        Fingers joints = pose.joints().toward(Fingers.curl(stood.curl()), pose.home());
        GhostHandRenderer.draw(frame, pose.at(), palm, fingers, (float) pose.scale(), joints, right, presence, age, WHITE);
        RipRenderer.arm(frame, wielder, right, own, pose.at(), fingers, (float) pose.scale(), presence * (float) pose.arm(), partial);
        return true;
    }

    private static PullPose pose(Pull pull, Entity wielder, Vec3 post, float rest, float partial) {
        if (pull.hasLetGo()) {
            return PullPose.letGo(pull.letGo(partial), post, pull.from(), rest);
        }
        PulledSoulEntity soul = pull.soul();
        float t = soul.stateAge(partial);
        if (soul.state() == State.MISSED) {
            return PullPose.miss(t, post, soul.getPosition(partial), rest);
        }
        LivingEntity body = soul.body();
        if (soul.state() == State.REACHING) {
            Vec3 chest = body == null ? soul.chest(partial) : body.getPosition(partial).add(0.0D, body.getBbHeight() * SoulMath.CHEST, 0.0D);
            return PullPose.reach(t, post, near(chest, post, body), rest);
        }
        Vec3 chest = soul.chest(partial);
        double strain = body == null ? 0.0D : Cord.strain(chest.distanceTo(body.position().add(0.0D, body.getBbHeight() * SoulMath.CHEST, 0.0D)));
        return PullPose.hold(t, post, chest, strain, rest);
    }

    /** The face of a wide chest, not the middle of it: what goes in is the fingers. */
    private static Vec3 near(Vec3 chest, Vec3 post, LivingEntity body) {
        double deep = body == null ? 0.0D : Math.max(0.0D, body.getBbWidth() * 0.5D - 0.3D);
        Vec3 back = post.subtract(chest);
        return back.lengthSqr() < 1.0E-6D ? chest : chest.add(back.normalize().scale(Math.min(deep, back.length() * 0.5D)));
    }

    // ---- into their own ----

    private static void leave(Frame frame, Entity wielder, float t, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own,
            float presence, float age, float partial) {
        Vec3 look = own ? wielder.getViewVector(partial) : Vec3.directionFromRotation(0.0F, wielder.getViewYRot(partial));
        Vec3 side = ReadyPose.right(wielder.getViewYRot(partial));
        Vec3 up = side.cross(look);
        Vec3 chest = own ? wielder.getEyePosition(partial).add(up.scale(-0.42D)).add(look.scale(0.12D))
                : wielder.getPosition(partial).add(0.0D, wielder.getBbHeight() * SoulMath.CHEST, 0.0D);
        Vec3 off = post.subtract(chest);
        LeavePose pose = LeavePose.of(t, new Vec3(off.dot(side), off.dot(up), off.dot(look)), right, rest);
        Vec3 at = chest.add(side.scale(pose.at().x)).add(up.scale(pose.at().y)).add(look.scale(pose.at().z));
        Vec3 palm = side.scale(pose.palm().x).add(up.scale(pose.palm().y)).add(look.scale(pose.palm().z)).lerp(stood.palm(), pose.home()).normalize();
        Vec3 fingers = side.scale(pose.fingers().x).add(up.scale(pose.fingers().y)).add(look.scale(pose.fingers().z)).lerp(stood.fingers(), pose.home());
        GhostHandRenderer.draw(frame, at, palm, fingers, (float) pose.scale(), pose.joints().toward(Fingers.curl(stood.curl()), pose.home()), right,
                presence, age, WHITE);
    }

    // ---- the rest of them ----

    /** The hands to spare and those of a vow; true when there were any. */
    static boolean others(Frame frame, Minecraft minecraft, float partial) {
        boolean drawn = false;
        for (Map.Entry<Integer, Spares> entry : ClientSouls.spares().entrySet()) {
            Entity wielder = minecraft.level.getEntity(entry.getKey());
            if (wielder != null) {
                spares(frame, minecraft, wielder, entry.getValue(), partial);
                drawn = true;
            }
        }
        for (Vow vow : ClientSouls.vows()) {
            vow(frame, vow, partial);
            drawn = true;
        }
        return drawn;
    }

    private static void spares(Frame frame, Minecraft minecraft, Entity wielder, Spares spares, float partial) {
        boolean own = wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        ClientReadyHands.Shown ready = ClientReadyHands.of(wielder.getId());
        boolean stands = ready != null && ready.payload.out() && GhostHandRenderer.Look.of(wielder.getId()) == GhostHandRenderer.Look.SPIRIT;
        float yaw = ready == null ? wielder.getViewYRot(partial) : ready.yaw(partial);
        Vec3 look = own ? wielder.getViewVector(partial) : ReadyPose.look(yaw, 0.0F);
        Vec3 side = ReadyPose.right(own ? wielder.getViewYRot(partial) : yaw);
        Vec3 up = side.cross(look);
        Vec3 chest = own ? wielder.getEyePosition(partial) : wielder.getPosition(partial).add(0.0D, wielder.getBbHeight() * SoulMath.CHEST, 0.0D);
        for (int i = 0; i < spares.count; i++) {
            Vec3 place = SpareHands.place(i, spares.count);
            boolean right = place.x >= 0.0D;
            float sway = (wielder.tickCount + partial) * 0.07F + i * 1.9F;
            // Its wielder sees them at the edge of the eye, where they would be behind them.
            Vec3 home = own ? chest.add(side.scale(place.x * 1.15D)).add(up.scale(place.y * 0.72D + 0.06D * Mth.sin(sway))).add(look.scale(1.5D))
                    : chest.add(side.scale(place.x + 0.05D * Mth.cos(sway))).add(up.scale(place.y + 0.06D * Mth.sin(sway))).add(look.scale(place.z));
            Vec3 outward = side.scale(place.x).add(up.scale(place.y)).normalize();
            float alpha = (stands ? 0.9F : 0.5F) * (i == spares.count - 1 ? Mth.clamp((spares.age + partial) / 12.0F, 0.0F, 1.0F) : 1.0F);
            float size = own ? SPARE_SIZE * 0.8F : SPARE_SIZE;
            Claw claw = ClientSouls.claw(wielder.getId(), i);
            if (claw != null && minecraft.level.getEntity(claw.payload.target()) instanceof LivingEntity target) {
                claw(frame, wielder, claw, target, home, look, outward, right, size, partial);
                continue;
            }
            Vec3 palm = look.scale(0.85D).add(outward.scale(-0.4D)).normalize();
            GhostHandRenderer.draw(frame, home, palm, outward.add(look.scale(0.35D)), size,
                    Fingers.CLAWED.toward(Fingers.curl(0.25F), 0.5D + 0.4D * Mth.sin(sway * 1.3F)), right, alpha, wielder.tickCount + partial + i * 13.0F, WHITE);
        }
    }

    /** Out, across, and back. */
    private static void claw(Frame frame, Entity wielder, Claw claw, LivingEntity target, Vec3 home, Vec3 look, Vec3 outward, boolean right, float size, float partial) {
        float t = claw.age + partial;
        Vec3 chest = target.getPosition(partial).add(0.0D, target.getBbHeight() * SoulMath.CHEST, 0.0D);
        Vec3 way = chest.subtract(home).normalize();
        Vec3 across = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        across = across.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize().scale(right ? 1.0D : -1.0D);
        float out = t < CLAW_OUT ? (t / CLAW_OUT) * (t / CLAW_OUT) : Math.max(0.0F, 1.0F - (t - CLAW_OUT) / (ClientSouls.CLAW_TICKS - CLAW_OUT));
        // Wide of it on the way, over it as it lands.
        double swipe = t < CLAW_OUT ? 0.9D * Math.sin(Math.PI * t / CLAW_OUT) + 0.45D * (1.0D - t / CLAW_OUT) : -0.6D * Math.min(1.0D, (t - CLAW_OUT) / 2.0F);
        Vec3 met = chest.subtract(way.scale(target.getBbWidth() * 0.5D + 0.05D));
        Vec3 at = home.lerp(met, out).add(across.scale(swipe * size * 1.6D * out));
        Vec3 palm = way.scale(0.7D).add(across.scale(-0.7D)).normalize().lerp(look, 1.0D - out).normalize();
        Vec3 fingers = outward.lerp(way.add(0.0D, 0.35D, 0.0D), out);
        GhostHandRenderer.draw(frame, at, palm, fingers, size * (1.0F + 0.6F * out), Fingers.CLAWED, right, 1.0F, t, WHITE);
        RipRenderer.trail(frame, at, home, fingers, across, size * (1.0F + 0.6F * out), 0.75F * out);
    }

    /** A palm, between the blow and whoever it was for. */
    private static void vow(Frame frame, Vow vow, float partial) {
        float t = vow.age + partial;
        float in = Mth.clamp(t / VOW_IN, 0.0F, 1.0F);
        float alpha = in * Mth.clamp(1.0F - (t - VOW_HOLDS) / (ClientSouls.VOW_TICKS - VOW_HOLDS), 0.0F, 1.0F);
        Vec3 way = vow.payload.way();
        Vec3 side = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        boolean both = vow.payload.hand() == HandPair.BOTH;
        for (int hand : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            if ((vow.payload.hand() & hand) != 0) {
                boolean right = hand == HandPair.RIGHT;
                Vec3 at = vow.payload.at().add(side.scale(both ? right ? 0.36D : -0.36D : 0.0D)).add(way.scale(-0.5D * (1.0D - in) - 0.06D * Math.sin(t)));
                GhostHandRenderer.draw(frame, at, way, new Vec3(0.0D, 1.0D, 0.0D), 0.85F, Fingers.curl(0.05F), right, alpha, t, WHITE);
            }
        }
    }

    // ---- souls that are in hands ----

    /** What crosses between two bodies that are held, and what goes into held ground; true when anything did. */
    public static boolean souls(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean drawn = false;
        for (ClientKinesisHands.Shown shown : ClientKinesisHands.all()) {
            float t = shown.phaseAge + partial;
            if (shown.fading >= 0 || shown.phase() != Phase.EXCHANGE && shown.phase() != Phase.ANIMATE) {
                continue;
            }
            List<LivingEntity> bodies = new ArrayList<>();
            for (int id : shown.payload.held()) {
                if (minecraft.level.getEntity(id) instanceof LivingEntity body) {
                    bodies.add(body);
                }
            }
            if (shown.phase() == Phase.EXCHANGE && bodies.size() >= 2) {
                cross(pose, buffers, camera, bodies.get(0), bodies.get(1), t, partial);
                cross(pose, buffers, camera, bodies.get(1), bodies.get(0), t, partial);
                drawn = true;
            } else if (shown.phase() == Phase.ANIMATE && !bodies.isEmpty()) {
                into(pose, buffers, camera, bodies.get(0), shown.lastMass.lerp(shown.mass, partial), t, partial);
                drawn = true;
            }
        }
        return drawn;
    }

    private static void cross(PoseStack pose, MultiBufferSource buffers, Vec3 camera, LivingEntity from, LivingEntity to, float t, float partial) {
        float u = Mth.clamp((t - CROSS_FROM) / (CROSS_TO - CROSS_FROM), 0.0F, 1.0F);
        if (u <= 0.0F) {
            return;
        }
        float eased = u * u * (3.0F - 2.0F * u);
        Vec3 a = from.getPosition(partial);
        Vec3 b = to.getPosition(partial);
        Vec3 side = b.subtract(a).cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? Vec3.ZERO : side.normalize();
        // Each passes on its own right, so they go round one another.
        Vec3 at = a.lerp(b, eased).add(side.scale(0.9D * Math.sin(Math.PI * eased))).add(0.0D, 0.5D * Math.sin(Math.PI * eased), 0.0D);
        Vec3 held = eased < 0.5F ? a : b;
        Vec3 toward = held.add(0.0D, (eased < 0.5F ? from : to).getBbHeight() * SoulMath.CHEST, 0.0D).subtract(camera);
        float alpha = Mth.clamp(u * 5.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - u) * 6.0F, 0.0F, 1.0F);
        float yaw = (float) Math.toDegrees(Mth.atan2(b.z - a.z, b.x - a.x)) - 90.0F;
        SoulLayer.draw(pose, buffers, camera, from, at, new Look(yaw, t, 1.0F, 0.15F, 0.0F, alpha, toward), partial);
    }

    private static void into(PoseStack pose, MultiBufferSource buffers, Vec3 camera, LivingEntity from, Vec3 mass, float t, float partial) {
        float u = Mth.clamp((t - INTO_FROM) / (INTO_TO - INTO_FROM), 0.0F, 1.0F);
        if (u <= 0.0F || u >= 1.0F) {
            return;
        }
        float eased = u * u;
        Vec3 a = from.getPosition(partial);
        Vec3 at = a.lerp(mass.subtract(0.0D, from.getBbHeight() * 0.5D, 0.0D), eased).add(0.0D, 0.7D * Math.sin(Math.PI * eased), 0.0D);
        float alpha = Mth.clamp(u * 5.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - u) * 4.0F, 0.0F, 1.0F);
        SoulLayer.draw(pose, buffers, camera, from, at, new Look(t * 20.0F, t, 1.0F, 0.3F * u, 0.0F, alpha,
                (eased < 0.5F ? a.add(0.0D, from.getBbHeight() * SoulMath.CHEST, 0.0D) : mass).subtract(camera)), partial);
    }
}
