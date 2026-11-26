package com.efkrdnz.magical.magic.kinesis.sound;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.world.phys.Vec3;

/**
 * Where a hand of Sound is while it makes one, in its wielder's own frame: x to their right, y up, z the way they look,
 * from the eye. Pure; {@code SoundPoseTest} pins it.
 *
 * @param home    1 wholly at its post, 0 wholly in this
 * @param tremble how hard it is ringing
 */
public record SoundPose(Vec3 at, Vec3 palm, Vec3 fingers, Fingers joints, double scale, double home, double tremble) {
    /** Where a hand that plays is held. */
    private static final Vec3 RAISED = new Vec3(0.58D, -0.2D, 1.25D);
    private static final Vec3 UPRIGHT = new Vec3(0.0D, 0.85D, 0.5D);
    private static final double BIG = 1.25D;
    private static final double BIGGER = 1.5D;
    private static final double RINGS_FOR = 0.35D;
    private static final double HARD = 0.045D;
    private static final double DOWN = -0.26D;
    private static final double AHEAD = 1.5D;

    /** What it is drawn with: its post, how big it is there, how long it has, and whether it is held up between notes. */
    public record Frame(Vec3 post, double rest, float total, boolean playing) {}

    /** One hand, {@code t} ticks into it. */
    public static SoundPose of(SoundGesture gesture, float t, Frame frame, boolean right) {
        double side = right ? 1.0D : -1.0D;
        Vec3 raised = new Vec3(RAISED.x * side, RAISED.y, RAISED.z);
        float lands = Math.max(1.0F, gesture.lands());
        double in = frame.playing() ? 1.0D : smooth(t / (lands * 0.8F));
        double out = frame.playing() ? 0.0D : smooth((t - lands - 2.0F) / Math.max(2.0F, frame.total() - lands - 2.0F));
        double up = gesture == SoundGesture.NONE ? 1.0D - smooth(t / gesture.total()) : in * (1.0D - out);
        double ring = t < lands || gesture == SoundGesture.NONE ? 0.0D : HARD * Math.exp(-(t - lands) * RINGS_FOR);
        Vec3 at = frame.post().lerp(raised.add(moved(gesture, t, lands, side)), up);
        double scale = frame.rest() * (1.0D + (BIG - 1.0D) * up);
        return new SoundPose(at, palm(gesture, side), fingers(gesture, t, lands), joints(gesture, t, lands), scale, 1.0D - up, ring);
    }

    /** What the gesture itself moves a raised hand by. */
    private static Vec3 moved(SoundGesture gesture, float t, float lands, double side) {
        double back = t < lands ? Math.sin(Math.PI * 0.5D * t / lands) : 0.0D;
        double struck = t < lands ? 0.0D : Math.exp(-(t - lands) * 0.55D);
        return switch (gesture) {
            case SNAP -> new Vec3(0.0D, -0.05D * back + 0.1D * struck, 0.12D * struck);
            case SLAP -> new Vec3(-0.12D * side * struck, 0.0D, -0.3D * back + 0.75D * struck);
            case KNOCK -> new Vec3(-0.08D * side, 0.05D, -0.18D * back + 0.4D * struck * Math.abs(Math.cos((t - lands) * 1.2D)));
            case FLICK -> new Vec3(-0.1D * side, 0.02D, 0.12D * struck);
            case PLUCK -> new Vec3(-0.1D * side, 0.04D + 0.16D * struck, -0.28D * back + 0.1D * struck);
            default -> Vec3.ZERO;
        };
    }

    private static Vec3 palm(SoundGesture gesture, double side) {
        return switch (gesture) {
            case SLAP -> new Vec3(-0.1D * side, 0.0D, 1.0D).normalize();
            case KNOCK -> new Vec3(-0.45D * side, -0.9D, 0.0D).normalize();
            case FLICK -> new Vec3(-0.75D * side, -0.6D, 0.1D).normalize();
            case PLUCK -> new Vec3(-side, -0.1D, 0.15D).normalize();
            default -> new Vec3(-0.95D * side, 0.0D, -0.3D).normalize();
        };
    }

    private static Vec3 fingers(SoundGesture gesture, float t, float lands) {
        double struck = t < lands ? 0.0D : Math.exp(-(t - lands) * 0.4D);
        return switch (gesture) {
            case SNAP -> new Vec3(0.0D, 1.0D - 0.35D * struck, 0.25D + 0.7D * struck);
            case SLAP -> new Vec3(0.0D, 1.0D, 0.0D);
            case KNOCK -> new Vec3(0.0D, 0.1D, 1.0D);
            case FLICK, PLUCK -> new Vec3(0.0D, 0.35D, 1.0D);
            default -> new Vec3(0.0D, 1.0D, 0.3D);
        };
    }

    private static Fingers joints(SoundGesture gesture, float t, float lands) {
        float went = t < lands - 0.6F ? 0.0F : Math.min(1.0F, (t - lands + 0.6F) / 0.6F);
        return switch (gesture) {
            case SNAP -> Fingers.SNAP_READY.toward(Fingers.SNAPPED, went);
            case SLAP -> Fingers.curl(0.04F);
            case KNOCK -> Fingers.curl(0.93F);
            case FLICK -> Fingers.COCKED.toward(Fingers.FLICKED, went);
            case PLUCK -> Fingers.PINCH_SHUT.toward(Fingers.PINCH_OPEN, went);
            default -> Fingers.curl(0.2F);
        };
    }

    // ---- both ----

    /** Drawn apart round nothing, palms to each other. */
    public static SoundPose draw(float t, Vec3 post, double rest, boolean right) {
        double side = right ? 1.0D : -1.0D;
        double u = smooth(t / Feedback.APART);
        Vec3 at = post.lerp(new Vec3(apart(0.0D) * side, DOWN, AHEAD), u);
        return new SoundPose(at, new Vec3(-side, 0.0D, 0.0D), UPRIGHT, Fingers.curl(0.16F), rest * (1.0D + (BIGGER - 1.0D) * u), 1.0D - u, 0.0D);
    }

    /** With a sound between them, {@code t} ticks since it began. */
    public static SoundPose ring(float t, double rest, boolean right) {
        double side = right ? 1.0D : -1.0D;
        double charge = Feedback.charge(t);
        double strain = Feedback.strain(t);
        double near = Math.max(0.0D, Feedback.across(t) * side - 0.6D) / 0.4D;
        double shake = 0.004D + 0.03D * charge * charge + 0.05D * strain;
        Vec3 at = new Vec3((apart(charge) + 0.07D * near * (0.4D + charge)) * side + shake * Math.sin(t * 7.1D + side),
                DOWN + shake * Math.cos(t * 8.3D + side), AHEAD + shake * Math.sin(t * 5.9D));
        return new SoundPose(at, new Vec3(-side, 0.0D, 0.0D), UPRIGHT, Fingers.curl((float) (0.16D + 0.12D * charge)), rest * BIGGER, 0.0D,
                0.4D * HARD * charge + HARD * strain);
    }

    /** Together: from where they were with this much in it. */
    public static SoundPose clap(float t, Vec3 post, double rest, double charge, boolean right) {
        double side = right ? 1.0D : -1.0D;
        float lands = SoundGesture.CLAP.lands();
        double in = Math.min(1.0D, t / lands);
        double out = smooth((t - lands - 4.0F) / Math.max(3.0F, SoundGesture.CLAP.total() - lands - 4.0F));
        // Thrown back off each other by what they made.
        double off = t < lands ? 0.0D : 0.35D * (0.4D + charge) * (1.0D - Math.exp(-(t - lands) * 0.5D));
        Vec3 open = new Vec3(apart(charge) * side, DOWN, AHEAD);
        Vec3 shut = new Vec3(0.1D * rest * side, DOWN, AHEAD + 0.35D);
        Vec3 at = open.lerp(shut, in * in).add(off * side, off * 0.3D, -off * 0.6D).lerp(post, out);
        return new SoundPose(at, new Vec3(-side, 0.0D, 0.0D), UPRIGHT, Fingers.curl(0.06F), rest * (BIGGER + (1.0D - BIGGER) * out), out,
                t < lands ? 0.0D : HARD * (1.0D + charge) * Math.exp(-(t - lands) * 0.25D));
    }

    /** How far each palm is from the middle. */
    public static double apart(double charge) {
        return 0.56D + 0.3D * charge;
    }

    /** Where the sound between them is. */
    public static Vec3 between(double t) {
        double charge = Feedback.charge(t);
        return new Vec3(Feedback.across(t) * (apart(charge) - 0.22D - 0.1D * charge), DOWN + 0.12D, AHEAD);
    }

    private static double smooth(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, t));
        return u * u * (3.0D - 2.0D * u);
    }
}
