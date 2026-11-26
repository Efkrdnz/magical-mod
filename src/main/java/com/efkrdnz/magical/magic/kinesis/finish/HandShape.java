package com.efkrdnz.magical.magic.kinesis.finish;

import net.minecraft.world.phys.Vec3;

/**
 * The bones of the hand {@code GhostHandModel} draws, in sixteenths: its palm facing -z, its fingers up, forefinger to
 * little finger and then the thumb. Pure; {@code HandShapeTest} pins it.
 */
public final class HandShape {
    public static final int FINGERS = 4;
    public static final int THUMB = 4;
    public static final float[] FINGER_X = {-3.3F, -1.1F, 1.1F, 3.3F};
    public static final int[] NEAR_LENGTH = {4, 5, 5, 4};
    public static final int[] TIP_LENGTH = {3, 4, 3, 3};
    public static final float KNUCKLE_Y = 4.2F;
    public static final float SPREAD = 0.045F;
    public static final float THUMB_X = -3.6F;
    public static final float THUMB_Y = -2.5F;
    public static final float THUMB_Z = -0.6F;
    public static final int THUMB_NEAR = 4;
    public static final int THUMB_TIP = 3;
    private static final double SIXTEENTH = 1.0D / 16.0D;

    private HandShape() {}

    /** The end of a finger, in blocks, of a hand of size 1; {@code side} is -1 for a left hand. */
    public static Vec3 tip(int finger, float side, Fingers joints, float closed) {
        boolean isThumb = finger == THUMB;
        double x = (isThumb ? THUMB_X : FINGER_X[finger]) * side;
        double lean = isThumb ? joints.thumbOut() * side : -FINGER_X[finger] * side * SPREAD * (1.0F - closed);
        double bend = -(isThumb ? joints.thumb() : joints.near(finger));
        double more = -(isThumb ? joints.thumbTip() : joints.tip(finger));
        double near = isThumb ? THUMB_NEAR : NEAR_LENGTH[finger];
        double far = isThumb ? THUMB_TIP : TIP_LENGTH[finger];
        // Up its near half and then up its tip, each bent about x, and all of it leant about z.
        double y = near * Math.cos(bend) + far * Math.cos(bend + more);
        double z = near * Math.sin(bend) + far * Math.sin(bend + more);
        return new Vec3(x - y * Math.sin(lean), (isThumb ? THUMB_Y : KNUCKLE_Y) + y * Math.cos(lean), (isThumb ? THUMB_Z : 0.0F) + z).scale(SIXTEENTH);
    }

    /** The same of a hand as it stands in the world. */
    public static Vec3 tip(int finger, boolean isRight, Fingers joints, Vec3 at, Vec3 palm, Vec3 fingers, double size) {
        Vec3 z = palm.scale(-1.0D).normalize();
        Vec3 y = fingers.subtract(z.scale(fingers.dot(z)));
        y = y.lengthSqr() < 1.0E-5D ? new Vec3(0.0D, 0.0D, 1.0D) : y.normalize();
        Vec3 x = y.cross(z);
        Vec3 tip = tip(finger, isRight ? 1.0F : -1.0F, joints, joints.closed()).scale(size);
        return at.add(x.scale(tip.x)).add(y.scale(tip.y)).add(z.scale(tip.z));
    }
}
