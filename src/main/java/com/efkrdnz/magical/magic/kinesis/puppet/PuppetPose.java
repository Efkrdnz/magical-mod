package com.efkrdnz.magical.magic.kinesis.puppet;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.world.phys.Vec3;

/**
 * Where a hand with strings on it is, in its wielder's own frame: x to their right, y up, z the way they look, from the
 * eye. Pure; {@code PuppetPoseTest} pins it.
 *
 * @param home 1 wholly as it stands, 0 wholly in this
 */
public record PuppetPose(Vec3 at, Vec3 palm, Vec3 fingers, Fingers joints, double scale, double home) {
    /** When the finger has gone, of a throw. */
    public static final float THROWN = 3.0F;
    /** With a string on it, and with none. */
    private static final float STRUNG = 0.46F;
    private static final float BARE = 0.16F;
    private static final double GIVES = 0.3D;
    private static final double PULLS = 0.5D;
    /** One finger after the other. */
    private static final float ROLL = 0.55F;

    /** A hand at rest: where that is, and which of its fingers are strung ({@code 1 << finger}). */
    public record Stood(Vec3 at, Vec3 palm, Vec3 fingers, double size, int strung) {}

    /** What its strings are doing to it: which way they draw it, and how hard from 0 to 1. */
    public record Load(Vec3 way, double hard) {
        public static final Load NONE = new Load(Vec3.ZERO, 0.0D);
    }

    /** Every finger as its string has it, with a slow life of its own. */
    public static Fingers resting(int strung, double hard, float age) {
        Fingers joints = Fingers.curl(BARE);
        for (int finger = 0; finger < Strand.FINGERS; finger++) {
            boolean isStrung = (strung & 1 << finger) != 0;
            float idle = 0.06F * (float) Math.sin(age * 0.13F + finger * 1.7F);
            float curl = isStrung ? STRUNG + idle - 0.16F * (float) hard : BARE + idle;
            joints = joints.finger(finger, Fingers.curl(curl), 1.0D);
        }
        return joints;
    }

    /** {@code t} ticks into this; {@code finger} is the one that throws. */
    public static PuppetPose of(PuppetAct act, float t, int finger, Stood stood, Load load, float age, boolean right) {
        return of(act, t, finger, stood, load, age, right, false);
    }

    /** And whether it works a body on its strings, which it does palm down. */
    public static PuppetPose of(PuppetAct act, float t, int finger, Stood stood, Load load, float age, boolean right, boolean working) {
        double side = right ? 1.0D : -1.0D;
        Fingers rest = resting(stood.strung(), load.hard(), age);
        double shake = 0.012D * load.hard();
        Vec3 drawn = stood.at().add(load.way().scale(GIVES * load.hard())).add(shake * Math.sin(age * 5.1D), shake * Math.sin(age * 6.7D + 1.0D), 0.0D);
        PuppetPose plain = new PuppetPose(drawn, stood.palm(), stood.fingers(), rest, stood.size(), 1.0D);
        PuppetPose worked = worked(plain, age, side);
        PuppetPose still = working ? worked : plain;
        return switch (act) {
            case WORK -> mix(plain, worked, smooth(t / PuppetAct.WORK.ticks()));
            case TUG -> tug(t, worked);
            case SLACKEN -> mix(worked, plain, smooth(t / PuppetAct.SLACKEN.ticks()));
            case JERK -> jerk(t, worked, plain);
            case FLICK -> flick(t, finger, still, side);
            case FAN -> fan(t, still, side);
            case REEL -> reel(t, still, 1.0D);
            case PAY_OUT -> reel(t, still, -1.0D);
            case LET_GO -> letGo(t, still);
            case SNAP -> snapped(t, still);
            case CRADLE -> cradle(t, still, side);
            case RAISE -> raise(t, still, side);
            case NONE -> still;
        };
    }

    /**
     * Over what it works, palm down, the fingers out ahead and each going up and down on its own, as a puppeteer's
     * do over the cross.
     */
    public static PuppetPose worked(PuppetPose still, float age, double side) {
        Vec3 at = still.at.add(0.06D * side, 0.12D, 0.25D);
        Fingers joints = Fingers.curl(0.3F);
        for (int finger = 0; finger < Strand.FINGERS; finger++) {
            float lift = 0.22F * (float) Math.sin(age * 0.35F + finger * 1.3F);
            joints = joints.finger(finger, Fingers.curl(0.32F + lift), 1.0D);
        }
        return new PuppetPose(at, new Vec3(0.05D * side, -1.0D, 0.1D).normalize(), new Vec3(0.0D, -0.1D, 1.0D).normalize(), joints, still.scale, 0.0D);
    }

    /** A blow of what it works: every finger snapped down at once. */
    private static PuppetPose tug(float t, PuppetPose worked) {
        double u = Math.sin(Math.PI * clamp(t / PuppetAct.TUG.ticks()));
        return new PuppetPose(worked.at.add(0.0D, -0.1D * u, 0.08D * u), worked.palm, worked.fingers, worked.joints.toward(Fingers.curl(0.85F), u),
                worked.scale, worked.home);
    }

    /** Snatched up and back, then flung down past where it was, and opened. */
    private static PuppetPose jerk(float t, PuppetPose worked, PuppetPose plain) {
        double up = smooth(t / 2.5D);
        double down = smooth((t - 3.0D) / 3.0D);
        double back = smooth((t - 7.0D) / (PuppetAct.JERK.ticks() - 7.0D));
        Vec3 at = worked.at.add(0.0D, 0.4D * up - 0.75D * down, -0.3D * up + 0.4D * down);
        PuppetPose flung = new PuppetPose(at, worked.palm, worked.fingers, worked.joints.toward(Fingers.curl(down > 0.5D ? 0.0F : 0.95F), Math.max(up, down)),
                worked.scale * (1.0D + 0.12D * up), worked.home);
        return mix(flung, plain, back);
    }

    private static PuppetPose mix(PuppetPose a, PuppetPose b, double u) {
        return new PuppetPose(a.at.lerp(b.at, u), unit(a.palm.lerp(b.palm, u), b.palm), unit(a.fingers.lerp(b.fingers, u), b.fingers),
                a.joints.toward(b.joints, u), a.scale + (b.scale - a.scale) * u, a.home + (b.home - a.home) * u);
    }

    private static Vec3 unit(Vec3 v, Vec3 otherwise) {
        return v.lengthSqr() < 1.0E-8D ? otherwise : v.normalize();
    }

    /** Cocked behind the thumb beside the cheek, and let go. */
    private static PuppetPose flick(float t, int finger, PuppetPose still, double side) {
        double in = smooth(t / (THROWN * 0.7D));
        double out = smooth((t - THROWN - 2.0D) / (PuppetAct.FLICK.ticks() - THROWN - 2.0D));
        double u = in * (1.0D - out);
        double went = clamp((t - THROWN + 0.8D) / 0.8D);
        Vec3 cocked = new Vec3(0.5D * side, -0.2D, 0.95D);
        Vec3 at = still.at.lerp(cocked.add(0.0D, 0.05D * went, 0.5D * went), u);
        boolean isInner = finger > 0 && finger < 4;
        Fingers thrown = still.joints.finger(finger, isInner ? Fingers.curl(0.95F) : Fingers.COCKED, 1.0D).finger(4, Fingers.COCKED, 1.0D);
        Fingers gone = still.joints.finger(finger, isInner || finger == 4 ? Fingers.curl(0.0F) : Fingers.FLICKED, 1.0D);
        gone = finger == 4 ? gone : gone.finger(4, Fingers.FLICKED, 1.0D);
        return new PuppetPose(at, new Vec3(-0.35D * side, -0.9D, 0.1D).normalize(), new Vec3(-0.05D * side, 0.18D, 1.0D),
                still.joints.toward(thrown.toward(gone, went), u), still.scale * (1.0D + 0.15D * u), 1.0D - u);
    }

    /** Drawn in across the chest, and swept out with every finger going one after the other. */
    private static PuppetPose fan(float t, PuppetPose still, double side) {
        double in = smooth(t / THROWN);
        double out = smooth((t - THROWN - 5.0D) / (PuppetAct.FAN.ticks() - THROWN - 5.0D));
        double u = in * (1.0D - out);
        double sweep = smooth((t - THROWN + 1.0D) / 4.0D);
        double bulge = Math.sin(Math.PI * sweep);
        Vec3 at = still.at.lerp(new Vec3((0.22D + 0.6D * sweep) * side, -0.3D + 0.08D * bulge, 1.45D + 0.3D * bulge), u);
        Fingers joints = Fingers.curl(0.9F);
        for (int finger = 0; finger < Strand.FINGERS; finger++) {
            joints = joints.finger(finger, Fingers.curl(0.02F), clamp((t - THROWN + 1.0D - finger * ROLL) / 1.2D));
        }
        return new PuppetPose(at, new Vec3(-0.25D * side, -0.45D, 0.85D).normalize(), new Vec3((0.5D * sweep - 0.25D) * side, 0.8D, 0.55D),
                still.joints.toward(joints, u), still.scale * (1.0D + 0.12D * u), 1.0D - u);
    }

    /** A fistful taken far out and drawn to the hip, or let run through it. */
    private static PuppetPose reel(float t, PuppetPose still, double way) {
        double u = Math.sin(Math.PI * clamp(t / PuppetAct.REEL.ticks()));
        double taken = smooth(t / 2.5D) * (1.0D - smooth((t - 6.0D) / 3.0D));
        Vec3 by = new Vec3(0.0D, way > 0.0D ? -0.12D * u + 0.1D * taken : 0.04D * u, -way * PULLS * u);
        Fingers joints = still.joints.toward(Fingers.curl(way > 0.0D ? 0.95F : 0.3F), taken);
        return new PuppetPose(still.at.add(by), still.palm, still.fingers, joints, still.scale, 1.0D);
    }

    private static PuppetPose letGo(float t, PuppetPose still) {
        double u = smooth(t / 2.0D) * (1.0D - smooth((t - 5.0D) / 7.0D));
        Fingers open = new Fingers(-0.12F, 0.0F, -0.12F, 0.0F, 1.1F, 0.0F, 0.0F);
        return new PuppetPose(still.at.add(0.0D, 0.14D * u, -0.1D * u), still.palm, still.fingers, still.joints.toward(open, u),
                still.scale * (1.0D + 0.1D * u), 1.0D);
    }

    /** Thrown back by what was holding it. */
    private static PuppetPose snapped(float t, PuppetPose still) {
        double u = t < 1.0F ? t : Math.exp(-(t - 1.0D) * 0.45D);
        return new PuppetPose(still.at.add(0.0D, 0.08D * u, -0.3D * u), still.palm, still.fingers, still.joints.toward(Fingers.curl(0.05F), u), still.scale, 1.0D);
    }

    /** Brought together before the chest, the fingers spread wide as the web is drawn out between them, and shoved. */
    private static PuppetPose cradle(float t, PuppetPose still, double side) {
        double in = smooth(t / 3.0D);
        double spread = smooth((t - 2.0D) / 2.0D);
        double shove = smooth((t - 4.0D) / 2.0D) * (1.0D - smooth((t - 7.0D) / 3.0D));
        double out = smooth((t - 9.0D) / (PuppetAct.CRADLE.ticks() - 9.0D));
        double u = in * (1.0D - out);
        Vec3 at = still.at.lerp(new Vec3((0.3D + 0.14D * spread) * side, -0.36D, 0.85D + 0.45D * shove), u);
        Fingers wide = new Fingers(-0.18F, 0.0F, -0.18F, 0.0F, 1.2F, 0.0F, 0.0F);
        Fingers joints = Fingers.curl(0.4F).toward(wide, spread);
        return new PuppetPose(at, new Vec3(-side, 0.0D, 0.25D).normalize(), new Vec3(0.15D * side, 0.35D, 0.95D).normalize(),
                still.joints.toward(joints, u), still.scale, 1.0D - u);
    }

    /** Down into the ground as fists, then lifted out of it and up over the head, slowly, as something heavy is. */
    private static PuppetPose raise(float t, PuppetPose still, double side) {
        double down = smooth(t / 6.0D);
        double lift = smooth((t - 10.0D) / 40.0D);
        double out = smooth((t - 52.0D) / (PuppetAct.RAISE.ticks() - 52.0D));
        double strain = 0.02D * Math.sin(t * 2.3D) * (1.0D - out) * lift * (1.0D - lift) * 4.0D;
        Vec3 plunged = new Vec3(0.3D * side, -1.05D, 0.9D);
        Vec3 lifted = new Vec3(0.45D * side, 0.75D, 0.6D);
        Vec3 at = still.at.lerp(plunged.lerp(lifted, lift).add(strain * side, strain, 0.0D), down * (1.0D - out));
        Fingers fist = Fingers.curl(0.95F);
        Vec3 palm = new Vec3(0.0D, -1.0D, 0.15D).normalize().lerp(new Vec3(0.0D, 1.0D, 0.2D).normalize(), lift);
        return new PuppetPose(at, unit(palm, still.palm), new Vec3(0.0D, -0.2D, 1.0D).lerp(new Vec3(0.0D, 1.0D, 0.1D), lift).normalize(),
                still.joints.toward(fist, down * (1.0D - out)), still.scale * (1.0D + 0.2D * lift * (1.0D - out)), 1.0D - down * (1.0D - out));
    }

    private static double smooth(double t) {
        double u = clamp(t);
        return u * u * (3.0D - 2.0D * u);
    }

    private static double clamp(double t) {
        return Math.max(0.0D, Math.min(1.0D, t));
    }
}
