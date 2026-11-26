package com.efkrdnz.magical.magic.kinesis.soul;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.world.phys.Vec3;

/**
 * The two hands as they take their own wielder: in the wielder's frame, x to their right, y up, z ahead,
 * from the chest. They swing out, turn, and go in from both sides, and then haul up and out. Pure;
 * {@code LeavePoseTest} pins it.
 */
public record LeavePose(Vec3 at, Vec3 palm, Vec3 fingers, Fingers joints, double scale, double home) {
    /** Ticks of it before the wielder is out. */
    public static final int TICKS = 20;
    private static final float ROUND = 6.0F;
    private static final float IN = 9.0F;
    private static final Fingers GRIP = new Fingers(1.1F, 1.15F, 1.1F, 1.15F, 0.3F, 0.8F, 0.8F);

    /** {@code t} ticks since both were down; {@code post} is where the hand stands, in this frame. */
    public static LeavePose of(float t, Vec3 post, boolean rightHand, double rest) {
        double side = rightHand ? 1.0D : -1.0D;
        Vec3 wide = new Vec3(side * 0.95D, 0.25D, 1.25D);
        Vec3 in = new Vec3(side * 0.2D, 0.05D, 0.42D);
        Vec3 palm = new Vec3(-side * 0.35D, 0.0D, -1.0D).normalize();
        Vec3 fingers = new Vec3(-side * 0.35D, 0.55D, 0.0D).normalize();
        double big = rest * 1.25D;
        if (t < ROUND) {
            double u = smooth(t / ROUND);
            return new LeavePose(post.lerp(wide, u), palm, fingers, Fingers.CLAWED, rest + (big - rest) * u, 1.0D - u);
        }
        if (t < IN) {
            double u = (t - ROUND) / (IN - ROUND);
            return new LeavePose(wide.lerp(in, u * u), palm, fingers, Fingers.CLAWED, big, 0.0D);
        }
        double u = smooth((t - IN) / (TICKS - IN));
        double shake = 0.03D * u;
        Vec3 hauled = in.add(new Vec3(side * 0.12D, 0.22D, 0.75D).scale(u * u));
        return new LeavePose(hauled.add(shake * Math.sin(t * 4.1D), shake * Math.cos(t * 5.3D), 0.0D), palm, fingers,
                Fingers.CLAWED.toward(GRIP, u * 3.0D), big, 0.0D);
    }

    private static double smooth(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, t));
        return u * u * (3.0D - 2.0D * u);
    }
}
