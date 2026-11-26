package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.ClientReadyHands.Blow;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.entity.rend.AirCrackEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.magic.kinesis.Brawl;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.SlamPoint;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.StrikePose;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A hand in the middle of a blow: {@link StrikePose}, turned the way its wielder looks this frame. */
final class StrikeRenderer {
    /** Half a hand, so the heel of a fist and not its middle is on the ground. */
    private static final double HEEL = 0.3D;
    /** A fist of Rend lands close, so it is no bigger than its wielder can see past. */
    private static final double GLASS_FIST = 0.5D;
    private static final double SOUL_REACH = 16.0D;

    private StrikeRenderer() {}

    /** {@code stood} and {@code post} are how and where the hand would be if it were not striking. */
    static void draw(Frame frame, Minecraft minecraft, Entity wielder, Blow blow, boolean right, Vec3 post, ReadyPose stood,
            float rest, float alpha, float age, float partial) {
        float yaw = wielder.getViewYRot(partial);
        // A wielder coming down stands on their hands, wherever they look.
        boolean isUnder = blow.strike == Strike.PLUNGE || blow.strike == Strike.CRASH;
        float pitch = isUnder ? 0.0F : wielder.getViewXRot(partial);
        Vec3 look = ReadyPose.look(yaw, pitch);
        Vec3 side = ReadyPose.right(yaw);
        Vec3 up = side.cross(look);
        Vec3 eye = wielder.getEyePosition(partial);
        double hand = Brawl.hand(blow.rung, blow.size);
        double reach = Brawl.reach(blow.rung, blow.size);
        GhostHandRenderer.Look made = GhostHandRenderer.Look.of(wielder.getId());
        boolean isGlass = made != GhostHandRenderer.Look.GHOST;
        if (isGlass && blow.strike == Strike.PUNCH) {
            hand *= GLASS_FIST;
            reach = made == GhostHandRenderer.Look.SPIRIT ? soul(minecraft, eye, look, reach)
                    : broken(minecraft, wielder, eye, look, reach, Brawl.width(blow.rung, blow.size));
        }
        Vec3 mark = mark(minecraft, wielder, blow.strike, eye, look, reach, partial).add(0.0D, isUnder ? 0.0D : hand * HEEL, 0.0D);
        StrikePose pose = StrikePose.of(blow.strike, blow.age + partial,
                new StrikePose.Frame(local(post.subtract(eye), side, up, look), local(mark.subtract(eye), side, up, look), hand, reach, rest, blow.total), right);
        Vec3 at = eye.add(side.scale(pose.at().x)).add(up.scale(pose.at().y)).add(look.scale(pose.at().z));
        Vec3 palm = stood.palm().lerp(turned(pose.palm(), side, up, look), pose.weight()).normalize();
        Vec3 fingers = stood.fingers().lerp(turned(pose.fingers(), side, up, look), pose.weight());
        float curl = (float) (stood.curl() + (pose.curl() - stood.curl()) * pose.weight());
        GhostHandRenderer.draw(frame, at, palm, fingers, (float) pose.scale(), curl, right, alpha, age);
        if (isGlass) {
            boolean own = wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
            RipRenderer.arm(frame, wielder, right, own, at, fingers, (float) pose.scale(), alpha * (float) pose.weight(), partial);
        }
    }

    /** How far a fist of Rend goes: to the first body or crack in its way, else only as far as it breaks the air. */
    private static double broken(Minecraft minecraft, Entity wielder, Vec3 eye, Vec3 look, double reach, double width) {
        double nearest = Math.min(reach, CrackService.AIR + width * 0.5D);
        boolean isMet = false;
        for (Entity entity : Bodies.around(minecraft.level, wielder, wielder.getBoundingBox().inflate(reach + 2.0D),
                entity -> entity instanceof AirCrackEntity || entity instanceof LivingEntity body && body.isAlive())) {
            if (Brawl.straight(entity.getBoundingBox(), eye, look, reach, width * 0.5D)) {
                double along = entity.getBoundingBox().getCenter().subtract(eye).dot(look);
                nearest = isMet ? Math.min(nearest, along) : along;
                isMet = true;
            }
        }
        return Math.max(1.2D, nearest);
    }

    /** A fist of Reap goes as far as the soul it is for. */
    private static double soul(Minecraft minecraft, Vec3 eye, Vec3 look, double reach) {
        double nearest = reach;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof PulledSoulEntity soul && soul.state().isOut() && Brawl.straight(soul.getBoundingBox(), eye, look, SOUL_REACH, 0.7D)) {
                nearest = Math.min(nearest, soul.chest(1.0F).subtract(eye).dot(look));
            }
        }
        return Math.max(1.2D, nearest);
    }

    private static Vec3 mark(Minecraft minecraft, Entity wielder, Strike strike, Vec3 eye, Vec3 look, double reach, float partial) {
        return switch (strike) {
            case SLAM -> SlamPoint.of(minecraft.level, wielder, eye, look, reach);
            case PLUNGE, CRASH -> wielder.getPosition(partial);
            default -> eye;
        };
    }

    private static Vec3 local(Vec3 way, Vec3 side, Vec3 up, Vec3 look) {
        return new Vec3(way.dot(side), way.dot(up), way.dot(look));
    }

    private static Vec3 turned(Vec3 local, Vec3 side, Vec3 up, Vec3 look) {
        return side.scale(local.x).add(up.scale(local.y)).add(look.scale(local.z));
    }
}
