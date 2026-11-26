package com.efkrdnz.magical.magic.kinesis.rend;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.world.phys.Vec3;

/**
 * Where a hand is that opens the air, in the opening's own frame: x to its right, y up, z the way through,
 * from the place the hands go in. It draws back, dives with the fingers together, is buried to the wrist,
 * hooks the edge and pulls, shaking, as far out as the opening has come; let go of, it is flung wide and
 * comes home. Pure; {@code RipPoseTest} pins it.
 *
 * @param scale how big the hand is
 * @param home  1 wholly at its post, 0 wholly in this: how far palm and fingers are the post's own
 * @param reach 0 to 1, how much of the arm behind it is seen
 */
public record RipPose(Vec3 at, Vec3 palm, Vec3 fingers, Fingers joints, double scale, double home, double reach) {
    /** The tick the fingertips are through. */
    public static final float STRUCK = 4.0F;
    private static final float DRAWN = 2.6F;
    /** Where the middle of the hand is, in its own size: the fingers are through and the knuckles are not. */
    private static final double DEEP = -0.40D;
    private static final double THROUGH = 0.02D;
    /** How much bigger than at its post a hand is that has work to do. */
    private static final double BIG = 1.4D;
    private static final double GROWS = 0.34D;
    private static final double MOST = 6.0D;
    private static final float FLUNG = 3.0F;
    private static final float HOMING = 11.0F;
    private static final float FLOWN = 4.0F;

    /** The fingers straight and together: a blade. */
    private static final Fingers BLADE = new Fingers(0.04F, 0.04F, 0.04F, 0.04F, -0.25F, 0.6F, 0.3F);
    /** Bent back over an edge. */
    private static final Fingers HOOK = new Fingers(0.75F, 1.05F, 0.75F, 1.05F, 0.55F, 0.3F, 0.5F);
    private static final Fingers FLAT = new Fingers(0.08F, 0.05F, 0.08F, 0.05F, 0.35F, 0.2F, 0.15F);
    private static final Fingers SPREAD = new Fingers(0.2F, 0.2F, 0.2F, 0.2F, 0.9F, 0.3F, 0.2F);

    /**
     * Going in, and pulling.
     *
     * @param t    ticks since both buttons were down
     * @param half how far from the middle the edge is
     * @param post where the hand stands when it does nothing
     */
    public static RipPose rip(float t, double half, Vec3 post, boolean rightHand, double rest) {
        double side = rightHand ? 1.0D : -1.0D;
        double big = big(half, rest);
        Vec3 drawn = new Vec3(side * 0.42D, 0.1D, -1.5D);
        Vec3 in = new Vec3(side * 0.16D, 0.0D, THROUGH * big);
        Vec3 out = new Vec3(side, 0.0D, 0.0D);
        Vec3 ahead = new Vec3(0.0D, 0.0D, 1.0D);
        if (t < DRAWN) {
            double u = smooth(t / DRAWN);
            return new RipPose(post.lerp(drawn, u), out, ahead, BLADE, rest + (big - rest) * u, 1.0D - u, u);
        }
        if (t < STRUCK) {
            double u = (t - DRAWN) / (STRUCK - DRAWN);
            return new RipPose(drawn.lerp(in, u * u), out, ahead, BLADE, big, 0.0D, 1.0D);
        }
        // Stopped dead by it, and then it starts to give.
        double jolt = Math.exp(-(t - STRUCK) * 0.9D);
        double hooked = smooth((t - STRUCK) / 3.5F);
        double heave = Math.sin(t * 0.42D) * 0.5D + 0.5D;
        double strain = Math.min(1.0D, (t - STRUCK) / 14.0D);
        double shake = strain * (0.012D + 0.006D * half);
        double x = Math.max(0.16D, half + 0.04D + heave * 0.05D * strain * Math.min(2.0D, half));
        Vec3 at = new Vec3(side * (x + shake * Math.sin(t * 4.7D)),
                shake * Math.cos(t * 5.9D) - 0.05D * strain * heave, (THROUGH + (DEEP - THROUGH) * hooked) * big + 0.14D * jolt);
        Vec3 fingers = new Vec3(side * 0.30D * hooked, 0.10D * hooked, 1.0D).normalize();
        return new RipPose(at, out, fingers, BLADE.toward(HOOK, (float) hooked), big, 0.0D, 1.0D);
    }

    /** Let go of, with something to show for it: flung wide, and home. */
    public static RipPose release(float t, double half, Vec3 post, boolean rightHand, double rest) {
        double side = rightHand ? 1.0D : -1.0D;
        double big = big(half, rest);
        Vec3 from = new Vec3(side * (half + 0.04D), 0.0D, DEEP * big);
        Vec3 wide = new Vec3(side * (half * 1.2D + 0.55D), 0.25D, -0.35D);
        Vec3 palm = new Vec3(side, 0.0D, -0.35D).normalize();
        Vec3 fingers = new Vec3(side * 0.5D, 0.6D, 0.6D).normalize();
        if (t < FLUNG) {
            double u = 1.0D - Math.pow(1.0D - t / FLUNG, 3.0D);
            return new RipPose(from.lerp(wide, u), palm, fingers, HOOK.toward(SPREAD, (float) u), big, 0.0D, 1.0D);
        }
        return homeward(t, wide, post, palm, fingers, SPREAD, big, rest);
    }

    /** It would not go: thrown back out of it. */
    public static RipPose recoil(float t, double half, Vec3 post, boolean rightHand, double rest) {
        double side = rightHand ? 1.0D : -1.0D;
        Vec3 from = new Vec3(side * (half + 0.1D), 0.0D, DEEP * rest);
        Vec3 back = new Vec3(side * 0.7D, -0.1D, -1.2D);
        Vec3 palm = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 fingers = new Vec3(0.0D, 1.0D, 0.1D);
        double big = big(half, rest);
        if (t < FLUNG) {
            double u = 1.0D - Math.pow(1.0D - t / FLUNG, 2.0D);
            return new RipPose(from.lerp(back, u), palm, fingers, HOOK.toward(SPREAD, (float) u), big + (rest - big) * u, 0.0D, 1.0D - u);
        }
        return homeward(t, back, post, palm, fingers, SPREAD, rest, rest);
    }

    /** Both of them to its edges, and together. */
    public static RipPose shut(float t, double half, Vec3 post, boolean rightHand, double rest) {
        double side = rightHand ? 1.0D : -1.0D;
        double big = rest * (BIG + 0.45D * Math.min(MOST, half));
        Vec3 beside = new Vec3(side * (half + 0.6D * big), 0.0D, 0.0D);
        Vec3 met = new Vec3(side * 0.13D * big, 0.0D, 0.0D);
        Vec3 palm = new Vec3(-side, 0.0D, 0.0D);
        Vec3 fingers = new Vec3(0.0D, 1.0D, 0.0D);
        if (t < FLOWN) {
            double u = smooth(t / FLOWN);
            return new RipPose(post.lerp(beside, u), palm, fingers, FLAT, rest + (big - rest) * u, 1.0D - u, u);
        }
        if (t < 9.0F) {
            double u = Math.min(1.0D, (t - FLOWN) / 3.0D);
            return new RipPose(beside.lerp(met, u * u * u), palm, fingers, FLAT, big, 0.0D, 1.0D);
        }
        double u = smooth((t - 9.0F) / 5.0F);
        return new RipPose(met.lerp(post, u), palm, fingers, FLAT, big + (rest - big) * u, u, 1.0D - u);
    }

    private static double big(double half, double rest) {
        return rest * (BIG + GROWS * Math.min(MOST, half));
    }

    private static RipPose homeward(float t, Vec3 from, Vec3 post, Vec3 palm, Vec3 fingers, Fingers joints, double big, double rest) {
        double u = smooth((t - FLUNG) / (HOMING - FLUNG));
        return new RipPose(from.lerp(post, u), palm, fingers, joints, big + (rest - big) * u, u, 1.0D - u);
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
