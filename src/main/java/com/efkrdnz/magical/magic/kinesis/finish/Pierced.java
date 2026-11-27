package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A fist through the chest of something big, out of its back and out again by the hole it has made. Piece 1
 * is what was in the way of it. Pure; {@code PiercedTest} pins it.
 */
final class Pierced {
    private static final Vec3 SIDE = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 AWAY = new Vec3(0.0D, 0.0D, 1.0D);
    /** Of the lesser side of a chest. */
    private static final double HOLE = 0.37D;
    private static final double LEAST = 0.18D;
    private static final double MOST = 0.75D;
    /** Of a hand, half of it across when it is shut. */
    private static final double FIST = 0.27D;
    private static final double KNUCKLES = 0.36D;
    private static final double STRIKES = 1.6D;
    /** Radians it is turned from its wielder, who would see nothing past the fist. */
    private static final double TURNED = 0.62D;

    private final FinishShow show;
    private final AABB chest;

    Pierced(FinishShow show) {
        this.show = show;
        this.chest = show.body.torso();
    }

    double radius() {
        return Math.max(LEAST, Math.min(MOST, Math.min(chest.getXsize(), chest.getYsize()) * HOLE));
    }

    /** The middle of the hole. */
    Vec3 middle() {
        return chest.getCenter().add(0.0D, chest.getYsize() * 0.02D, 0.0D);
    }

    double deep() {
        return chest.getZsize();
    }

    /** How far it is turned, its chest to the fist; and back again, to be seen through. */
    double turned(double t) {
        return aside(t) * (1.0D - smooth((show.after(t) - (stays() + 1.0D)) / 2.5D));
    }

    private double aside(double t) {
        return TURNED * smooth(show.work(t) / 0.5D);
    }

    private double stays() {
        return isOne() ? 1.6D : 3.2D;
    }

    /** One fist and no other hand on it: a hand alone, or a punch of Mayhem's. */
    private boolean isOne() {
        return show.grip == Grip.ONE || show.grip == Grip.FIST;
    }

    private Vec3 about(Vec3 point, double angle) {
        return FinishShow.about(point, middle(), FinishShow.UP, angle);
    }

    /** A direction of the body, as it is turned. */
    Vec3 way(Vec3 way, double t) {
        return FinishShow.about(way, Vec3.ZERO, FinishShow.UP, turned(t));
    }

    /** Whether a point of the trunk is in the way. */
    boolean isPlug(Vec3 point) {
        Vec3 d = point.subtract(middle());
        return d.x * d.x + d.y * d.y < radius() * radius();
    }

    double released(int piece) {
        return piece == 1 ? 0.0D : isOne() ? 6.5D : 10.5D;
    }

    double leave() {
        return isOne() ? 6.0D : 10.0D;
    }

    /** How far it has been driven back. */
    private double driven(double t) {
        double since = show.after(t);
        return 0.3D * FinishShow.easeOut(since / 1.3D) * (1.0D - 0.6D * smooth((since - 2.5D) / 5.0D));
    }

    private double whipped(double t) {
        double since = show.after(t);
        return FinishShow.easeOut(since / 1.6D) * (1.0D - 0.65D * smooth((since - 2.0D) / 5.0D));
    }

    Vec3 bend(Vec3 point, boolean isHead, int limb, double t) {
        Vec3 to = point;
        double whipped = whipped(t);
        if (whipped > 0.0D && isHead) {
            to = FinishShow.about(to, show.ownNeck(), SIDE, -0.6D * whipped);
        } else if (whipped > 0.0D && limb >= 0 && limb < show.body.limbs().size()) {
            to = FinishShow.about(to, show.body.limbs().get(limb).joint(), SIDE, 0.55D * whipped);
        }
        return about(to.add(0.0D, 0.0D, driven(t)), turned(t));
    }

    Hand hand(boolean isRight, double t) {
        boolean isFist = isRight || isOne();
        Hand hand = isFist ? fist(t) : held(t);
        // The fist goes out the way it came in, whichever way the body is turned after.
        double angle = isFist ? aside(t) : turned(t);
        return new Hand(about(hand.at(), angle), FinishShow.about(hand.palm(), Vec3.ZERO, FinishShow.UP, angle),
                FinishShow.about(hand.fingers(), Vec3.ZERO, FinishShow.UP, angle), hand.size(), hand.joints());
    }

    private Hand fist(double t) {
        double size = radius() * 0.92D / FIST;
        double ready = chest.minZ - size * KNUCKLES - Math.max(0.3D, size * 0.3D);
        double drawn = ready - (0.2D + 0.25D * size) * smooth(show.work(t) / 0.75D) + (show.work(t) < 1.0D ? Math.sin(t * 3.7D) * 0.015D * show.work(t) : 0.0D);
        double through = chest.maxZ + size * 0.35D;
        double strike = t - (show.grip.climax() - STRIKES);
        double z = strike <= 0.0D ? drawn : Together.rush(drawn, chest.minZ, strike / STRIKES);
        double since = show.after(t);
        if (since > 0.0D) {
            z = since < stays() ? chest.minZ + (through - chest.minZ) * FinishShow.easeOut(since / 1.2D) : Together.mix(through, ready - size * 1.2D, (since - stays()) / 3.0D);
        }
        Vec3 middle = middle();
        return new Hand(new Vec3(middle.x, middle.y, z), new Vec3(0.0D, -1.0D, 0.0D), AWAY, size, Fingers.curl((float) smooth(t / show.grab())));
    }

    /** The other has it by the side. */
    private Hand held(double t) {
        double size = Math.max(0.5D, Math.min(2.2D, chest.getYsize() * 0.9D));
        Vec3 at = new Vec3(show.body.whole().maxX + size * 0.08D, chest.minY + chest.getYsize() * 0.3D, chest.getCenter().z - size * 0.16D + driven(t));
        double shut = t >= show.released(0) ? 1.0D - smooth((t - show.released(0)) / 2.0D) : smooth(t / show.grab());
        return new Hand(at, new Vec3(-1.0D, 0.0D, 0.0D), AWAY, size, Fingers.curl(0.1F + 0.42F * (float) shut));
    }
}
