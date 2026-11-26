package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.rend.ClientRend.Press;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.rend.SqueezePose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The hands of Space round a domain of their own ({@link SqueezePose}): palm to palm in front of their wielder, with the room between them. */
final class SqueezeRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final Fingers BRACED = new Fingers(0.14F, 0.12F, 0.14F, 0.12F, 0.55F, 0.3F, 0.2F);

    private SqueezeRenderer() {}

    static void draw(Frame frame, Entity wielder, Press press, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own,
            float presence, float age, float partial) {
        SqueezePose pose = SqueezePose.of(press.in + partial, press.since + partial, right, press.open(partial), press.way);
        float yaw = wielder.getViewYRot(partial);
        Vec3 ahead = wielder.getViewVector(partial);
        Vec3 side = ReadyPose.right(yaw);
        Vec3 up = side.cross(ahead);
        Vec3 eye = wielder.getEyePosition(partial);
        double away = pose.home();
        Vec3 at = eye.add(turned(side, up, ahead, pose.at())).lerp(post, away);
        Vec3 palm = turned(side, up, ahead, pose.palm()).lerp(stood.palm(), away).normalize();
        Vec3 fingers = turned(side, up, ahead, pose.fingers()).lerp(stood.fingers(), away);
        float size = (float) (rest * (pose.scale() + (1.0D - pose.scale()) * away));
        Fingers joints = BRACED.toward(Fingers.curl(stood.curl()), (float) away);
        GhostHandRenderer.draw(frame, at, palm, fingers, size, joints, right, presence, age, WHITE);
        RipRenderer.arm(frame, wielder, right, own, at, fingers, size, presence * (float) (1.0D - away), partial);
    }

    private static Vec3 turned(Vec3 side, Vec3 up, Vec3 ahead, Vec3 local) {
        return side.scale(local.x).add(up.scale(local.y)).add(ahead.scale(local.z));
    }
}
