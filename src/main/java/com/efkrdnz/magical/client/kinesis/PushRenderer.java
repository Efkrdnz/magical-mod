package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.client.rend.ClientRend;
import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Shown;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.rend.RendPush;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The hands of the Rend Hold: flat behind what they hold, shoving it through an opening and reaching after it, their arms stretched out behind. */
final class PushRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final float SETTLE = 4.0F;
    private static final double SMALLEST = 0.9D;
    private static final double LARGEST = 8.0D;
    private static final Fingers FLAT = new Fingers(0.06F, 0.05F, 0.06F, 0.05F, 0.30F, 0.25F, 0.15F);
    private static final Fingers REACHING = new Fingers(0.22F, 0.2F, 0.22F, 0.2F, 0.75F, 0.2F, 0.1F);

    /** What is pushed: where it was as they began, which way, and how far from its middle it reaches. */
    record Push(Vec3 from, Vec3 way, double half) {}

    private PushRenderer() {}

    static void draw(Frame frame, Entity wielder, Shown shown, boolean own, float presence, float partial) {
        Push push = shown.push;
        if (push == null) {
            return;
        }
        float t = Mth.clamp(shown.phaseAge + partial - RendPush.LAG, 0.0F, RendPush.DONE);
        double far = push.half() * 2.0D + 0.7D;
        Vec3 way = push.way();
        Vec3 across = way.cross(UP);
        across = across.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize();
        Vec3 up = across.cross(way);
        double size = Mth.clamp(push.half() * 1.5D, SMALLEST, LARGEST);
        float settled = Mth.clamp(t / SETTLE, 0.0F, 1.0F);
        settled = settled * settled * (3.0F - 2.0F * settled);
        double follow = RendPush.follow(t);
        Vec3 middle = push.from().add(way.scale(RendPush.along(t, far) + follow * 0.7D * size));
        float shake = t > 2.0F && t < RendPush.THROUGH ? 0.02F : 0.0F;
        TearEntity near = mouth(wielder, push.from(), null);
        TearEntity there = mouth(wielder, push.from(), near);
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            if ((shown.payload.hands() & side) == 0) {
                continue;
            }
            boolean right = side == HandPair.RIGHT;
            double out = right ? 1.0D : -1.0D;
            // From the sides, where they held it, to behind it.
            double aside = Mth.lerp(settled, push.half() + 0.15D * size, 0.36D * size);
            double behind = Mth.lerp(settled, 0.0D, push.half() * 0.75D + 0.16D * size);
            Vec3 at = middle.add(across.scale(out * (aside + shake * size * Math.sin(t * 4.1D + out)))).subtract(way.scale(behind))
                    .add(up.scale(-0.10D * size + shake * size * Math.cos(t * 5.3D)));
            Vec3 palm = across.scale(-out).lerp(way, settled).add(way.scale(0.01D)).normalize();
            Vec3 fingers = up.add(across.scale(out * 0.35D * settled)).add(way.scale(0.35D * follow)).normalize();
            // As far as it is through, it is not here, and where the other mouth is it comes out.
            double in = near == null ? -size : at.subtract(near.position()).dot(way);
            float here = (float) Mth.clamp(1.0D - in / (0.4D * size), 0.0D, 1.0D);
            Fingers joints = FLAT.toward(REACHING, (float) follow);
            if (here > 0.02F) {
                GhostHandRenderer.draw(frame, at, palm, fingers, (float) size, joints, right, presence * here, shown.age + partial, WHITE);
            }
            float beyond = there == null ? 0.0F : (float) Mth.clamp(in / (0.4D * size), 0.0D, 1.0D);
            if (beyond > 0.02F) {
                GhostHandRenderer.draw(frame, there.position().add(at.subtract(near.position())), palm, fingers, (float) size, joints, right,
                        presence * beyond, shown.age + partial, WHITE);
            }
            RipRenderer.arm(frame, wielder, right, own, at.subtract(way.scale(Math.max(0.0D, in))), fingers, (float) size, presence * settled, partial);
        }
    }

    /** The mouth of this wielder nearest to what is pushed, which is the one it goes into; or, but for that one, the other. */
    private static TearEntity mouth(Entity wielder, Vec3 from, TearEntity but) {
        TearEntity best = null;
        for (TearEntity tear : ClientRend.tears()) {
            if (tear != but && tear.ownerId() == wielder.getId() && tear.state() == TearEntity.State.MOUTH && !tear.isRemoved()
                    && (best == null || tear.distanceToSqr(from) < best.distanceToSqr(from))) {
                best = tear;
            }
        }
        return best;
    }
}
