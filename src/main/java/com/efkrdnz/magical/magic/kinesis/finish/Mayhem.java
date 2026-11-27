package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.easeOut;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import com.efkrdnz.magical.magic.kinesis.finish.FinishHands.Hand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The finishers of Mayhem, but for the fist through something broad (that is {@link Pierced}, at a punch's speed): the
 * blow that kills is all of it, done to the body where it stood, and over by the time the hand that dealt it is home.
 * A chop through the neck, a fist an inch from the face, a punch too big for what it meets, four fingers through the
 * chest, two palms, two fists. Measured off the body like every other; pure. {@code MayhemTest} pins it.
 */
final class Mayhem {
    private static final Vec3 UP = FinishShow.UP;
    private static final Vec3 DOWN = new Vec3(0.0D, -1.0D, 0.0D);
    private static final Vec3 AWAY = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 SIDE = new Vec3(1.0D, 0.0D, 0.0D);
    /** Of a fist's size, from its middle to its knuckles. */
    private static final double KNUCKLES = 0.36D;
    /** Ticks before the death a blow is on its way. */
    private static final double RUSH = 1.2D;
    /** Of the crater: what is left of the trunk under it, as a share of the trunk. */
    private static final double LEFT_OF_TRUNK = 0.25D;
    private static final double GROWN = 1.03D;
    /** Ticks a body is carried on four fingers before it is thrown off them. */
    private static final double CARRIED = 9.0D;

    private final FinishShow show;
    private final Anatomy body;
    /** 1 when the right hand dealt it and goes from the wielder's right to their left, -1 for the left. */
    private final int way;
    private final Vec3 crater;
    private final double craterRadius;

    Mayhem(FinishShow show) {
        this.show = show;
        this.body = show.body;
        this.way = show.hands == HandPair.LEFT ? -1 : 1;
        if (show.finisher == Finisher.BLOWOUT) {
            double[] sphere = bite(body);
            this.crater = new Vec3(sphere[0], sphere[1], sphere[2]);
            this.craterRadius = sphere[3];
        } else {
            this.crater = body.torso().getCenter();
            this.craterRadius = 0.0D;
        }
    }

    /**
     * The round bite a punch too big for its body takes out of the top of it, as x, y, z and its radius. Of one that
     * stands it takes all of the head and the top of the trunk and leaves a quarter of the trunk under it, so the legs
     * stand, and the hands hang on below it; of one that does not, it goes through the middle of its back.
     */
    static double[] bite(Anatomy body) {
        AABB torso = body.torso();
        Vec3 middle = torso.getCenter();
        if (body.build() == Build.TALL) {
            AABB top = body.hasHead() ? body.head() : body.core();
            double low = torso.minY + LEFT_OF_TRUNK * torso.getYsize();
            double hx = Math.max(Math.abs(top.minX - middle.x), Math.abs(top.maxX - middle.x));
            double hz = Math.max(Math.abs(top.minZ - middle.z), Math.abs(top.maxZ - middle.z));
            double high = Math.max(top.maxY, low + 0.1D);
            // The centre that has every corner of the top on the sphere, and its foot at {@code low}.
            double y = (hx * hx + hz * hz + high * high - low * low) / (2.0D * (high - low));
            double radius = Math.max(y - low, Math.max(torso.getXsize(), torso.getZsize()) * 0.5D);
            // A little over, so what is on its edge is surely in it.
            return new double[] {middle.x, low + radius, middle.z, radius * GROWN};
        }
        double radius = Math.max(0.2D, Math.max(torso.getXsize(), torso.getZsize()) * 0.42D);
        return new double[] {middle.x, torso.minY + torso.getYsize() * 0.62D + radius * 0.35D, middle.z, radius};
    }

    // ---- the pieces ----

    /** Which piece a point of the body goes with: the head, the bite, or the plug four fingers drove out; else the rest. */
    int piece(Vec3 point, boolean isHead) {
        return switch (show.finisher) {
            case CHOP, KNOCKOFF -> isHead ? 1 : 0;
            case BLOWOUT -> point.distanceToSqr(crater) < craterRadius * craterRadius ? 1 : 0;
            case SPEAR -> !isHead && isPlug(point) ? 1 : 0;
            default -> 0;
        };
    }

    /** When a piece is let go, in ticks after the death. */
    double released(int piece) {
        return switch (show.finisher) {
            case CHOP -> piece == 1 ? 0.0D : 7.0D;
            case KNOCKOFF -> piece == 1 ? 0.0D : 6.0D;
            case BLOWOUT -> piece == 1 ? 0.0D : 9.0D;
            case SPEAR -> piece == 1 ? 0.0D : CARRIED;
            case CLAP -> 1.0D;
            case CRUSH -> 30.0D;
            default -> 0.0D;
        };
    }

    /** When the hands start home, in ticks after the death. */
    double leave() {
        return switch (show.finisher) {
            case SPEAR -> CARRIED + 1.0D;
            case CLAP -> 2.5D;
            case CRUSH -> 4.0D;
            default -> 2.5D;
        };
    }

    /** What a piece is let go with, a tick: a head goes on the way the blow did, a body falls. */
    Vec3 thrown(int piece) {
        double big = Math.min(2.0D, Math.max(body.core().getYsize(), body.core().getXsize()));
        double hard = 0.8D + 0.2D * big;
        return switch (show.finisher) {
            case CHOP -> piece == 1 ? new Vec3(way * 0.44D, 0.2D, 0.04D).scale(hard) : new Vec3(way * 0.04D, 0.0D, 0.02D);
            case KNOCKOFF -> piece == 1 ? new Vec3(0.0D, 0.16D, 0.95D).scale(hard) : new Vec3(0.0D, 0.0D, 0.06D);
            case BLOWOUT -> piece == 1 ? new Vec3(0.0D, 0.08D, 0.5D).scale(hard) : new Vec3(0.0D, 0.0D, 0.03D);
            case SPEAR -> piece == 1 ? new Vec3(0.0D, 0.02D, 0.45D) : new Vec3(way * -0.06D, 0.2D, 0.32D).scale(hard);
            default -> Vec3.ZERO;
        };
    }

    /** How fast a piece turns once it is loose. */
    float spin(int piece) {
        return switch (show.finisher) {
            case CHOP -> piece == 1 ? 0.6F : 0.05F;
            case KNOCKOFF -> piece == 1 ? 0.9F : 0.04F;
            case SPEAR -> piece == 1 ? 0.1F : 0.18F;
            default -> 0.04F;
        };
    }

    /** Where it is open, at a moment. */
    Vec3 wound(int piece, double t) {
        return switch (show.finisher) {
            case CHOP, KNOCKOFF -> body.hasHead() ? show.neck() : body.core().getCenter();
            case BLOWOUT -> crater.subtract(0.0D, craterRadius * 0.92D, 0.0D);
            case SPEAR -> hole().add(0.0D, lift(t), 0.0D);
            default -> bend(body.core().getCenter(), false, t);
        };
    }

    /** 1 for the right hand's blow, -1 for the left's. */
    int hands() {
        return way;
    }

    Vec3 crater() {
        return crater;
    }

    double craterRadius() {
        return craterRadius;
    }

    // ---- four fingers ----

    /** The middle of the hole four fingers make. */
    Vec3 hole() {
        AABB torso = body.torso();
        return torso.getCenter().add(0.0D, torso.getYsize() * 0.05D, 0.0D);
    }

    double holeRadius() {
        AABB torso = body.torso();
        return Math.max(0.1D, Math.min(0.45D, Math.min(torso.getXsize(), torso.getYsize()) * 0.22D));
    }

    double holeDepth() {
        return body.torso().getZsize();
    }

    private boolean isPlug(Vec3 point) {
        Vec3 d = point.subtract(hole());
        return d.x * d.x + d.y * d.y < holeRadius() * holeRadius();
    }

    /** How far a body is carried up on the fingers through it. */
    double lift(double t) {
        if (show.finisher != Finisher.SPEAR) {
            return 0.0D;
        }
        return spearSize() * 0.5D * easeOut(show.after(t) / 4.0D);
    }

    private double spearSize() {
        return Math.max(0.45D, Math.min(3.0D, holeRadius() * 3.6D));
    }

    // ---- the body ----

    Vec3 bend(Vec3 point, boolean isHead, double t) {
        double since = show.after(t);
        return switch (show.finisher) {
            case CHOP -> isHead || since <= 0.0D ? point : FinishShow.about(point, new Vec3(body.torso().getCenter().x, 0.0D, body.torso().getCenter().z),
                    AWAY, -way * 0.12D * easeOut(since / 4.0D));
            case KNOCKOFF -> isHead ? point : point.add(0.0D, 0.0D, 0.2D * easeOut(since / 2.0D));
            case BLOWOUT -> point.add(0.0D, 0.0D, 0.1D * easeOut(since / 2.0D) - 0.06D * smooth((since - 4.0D) / 4.0D));
            case SPEAR -> carried(point, t);
            case CLAP -> clapped(point, t);
            case CRUSH -> crushed(point, t);
            default -> point;
        };
    }

    /** On four fingers through it: up with them, and leaning over them. */
    private Vec3 carried(Vec3 point, double t) {
        double since = show.after(t);
        if (since <= 0.0D) {
            return point;
        }
        Vec3 up = point.add(0.0D, lift(t), 0.0D);
        return FinishShow.about(up, hole().add(0.0D, lift(t), 0.0D), SIDE, way * 0.08D * Math.sin(since * 0.9D) + 0.25D * easeOut(since / 5.0D));
    }

    /** How far the palms have closed: not at all, and then all at once. */
    private double shut(double t) {
        return smooth((t - (show.grip.climax() - RUSH)) / RUSH);
    }

    private Vec3 clapped(Vec3 point, double t) {
        double q = shut(t);
        Vec3 middle = body.whole().getCenter();
        Vec3 d = point.subtract(middle);
        return middle.add(d.x * (1.0D - 0.88D * q), d.y * (1.0D + 0.12D * q), d.z * (1.0D + 0.28D * q));
    }

    /** How far down the fists have pressed it. */
    private double pressed(double t) {
        return easeOut((t - (show.grip.climax() - 0.5D)) / 1.5D);
    }

    private Vec3 crushed(Vec3 point, double t) {
        double q = pressed(t);
        Vec3 middle = body.core().getCenter();
        double wide = 1.0D + 0.8D * q;
        return new Vec3(middle.x + (point.x - middle.x) * wide, point.y * (1.0D - 0.94D * q), middle.z + (point.z - middle.z) * wide);
    }

    // ---- the hands ----

    /** A hand, or null for one that has no part in it. */
    Hand hand(boolean isRight, double t) {
        boolean isStriker = isRight == (way > 0);
        return switch (show.finisher) {
            case CHOP -> isStriker ? chop(t) : null;
            case KNOCKOFF -> isStriker ? jab(t) : null;
            case BLOWOUT -> isStriker ? blow(t) : null;
            case SPEAR -> isStriker ? spear(t) : null;
            case CLAP -> palm(isRight ? -1 : 1, t);
            case CRUSH -> fist(isRight ? -1 : 1, t);
            default -> null;
        };
    }

    /** Where a blow is: drawn back until it is due, and there at the death. */
    private double rushed(double drawn, double at, double t) {
        return Together.rush(drawn, at, (t - (show.grip.climax() - RUSH)) / RUSH);
    }

    /** The edge of the hand, from high on its own side down through the neck and on past it. */
    private Hand chop(double t) {
        AABB head = body.head();
        Vec3 neck = show.neck();
        double size = Math.max(0.45D, Math.min(3.0D, Math.max(head.getYsize(), head.getXsize()) * 2.2D));
        double wide = body.whole().getXsize() * 0.5D;
        Vec3 from = neck.add(-way * (wide + size * 0.9D), size * 0.55D, -0.05D);
        Vec3 past = neck.add(way * (wide + size * 1.0D), -size * 0.25D, 0.0D);
        double since = show.after(t);
        Vec3 edge;
        if (since <= 0.0D) {
            double u = Math.max(0.0D, Math.min(1.0D, (t - (show.grip.climax() - RUSH)) / RUSH));
            edge = from.lerp(neck, u * u);
        } else {
            edge = neck.lerp(past, easeOut(since / 2.0D));
        }
        // Its middle is a little behind the edge that leads.
        Vec3 at = edge.subtract(SIDE.scale(way * size * 0.22D));
        return new Hand(at, UP, AWAY, size, Fingers.KNIFE);
    }

    /** A fist an inch from the face, held there trembling, and then not. */
    private Hand jab(double t) {
        AABB head = body.head();
        double size = Math.max(0.4D, Math.min(2.6D, Math.max(head.getXsize(), head.getYsize()) * 1.7D));
        double contact = head.minZ - size * KNUCKLES;
        double inch = 0.06D + size * 0.06D;
        double since = show.after(t);
        double z = since > 0.0D ? contact + size * 0.3D * easeOut(since / 1.5D)
                : rushed(contact - inch + Math.sin(t * 5.1D) * 0.01D * size, contact, t);
        Vec3 middle = head.getCenter();
        return new Hand(new Vec3(middle.x, middle.y, z), DOWN, AWAY, size, Fingers.curl(1.0F));
    }

    /** A fist too big for the chest it meets, wound back and through where the chest was. */
    private Hand blow(double t) {
        AABB torso = body.torso();
        double size = Math.max(0.5D, Math.min(3.2D, craterRadius * 1.3D));
        double contact = torso.minZ - size * KNUCKLES;
        double drawn = contact - (0.3D + size * 0.25D) * smooth((t - show.grab()) / Math.max(0.5D, show.grip.climax() - RUSH - show.grab()));
        double since = show.after(t);
        double z = since > 0.0D ? contact + (craterRadius + size * 0.2D) * easeOut(since / 1.5D) : rushed(drawn, contact, t);
        return new Hand(new Vec3(crater.x, Math.min(crater.y, torso.maxY), z), DOWN, AWAY, size, Fingers.curl(1.0F));
    }

    /** Four fingers together, thumb up, driven in at the front and out of the back, and the body carried on them. */
    private Hand spear(double t) {
        AABB torso = body.torso();
        double size = spearSize();
        Vec3 hole = hole();
        double ready = torso.minZ - size * 0.8D - 0.2D;
        double through = torso.maxZ - size * 0.15D;
        double since = show.after(t);
        double z;
        if (since <= 0.0D) {
            z = rushed(ready, through, t);
        } else if (since < CARRIED) {
            z = through;
        } else {
            z = Together.mix(through, ready, (since - CARRIED) / 2.0D);
        }
        Vec3 at = new Vec3(hole.x, hole.y + lift(t), z);
        return new Hand(at, SIDE.scale(way), AWAY, size, Fingers.SPEAR);
    }

    /** An open palm to one side, flung wide and brought in on the other. */
    private Hand palm(int side, double t) {
        AABB whole = body.whole();
        Vec3 middle = whole.getCenter();
        double size = Math.max(0.5D, Math.min(3.5D, Math.max(whole.getYsize() * 0.75D, whole.getZsize() * 1.3D)));
        double open = whole.getXsize() * 0.5D + size * 0.9D;
        double met = size * 0.06D;
        double since = show.after(t);
        double x = since > 2.0D ? Together.mix(met, open * 0.6D, (since - 2.0D) / 2.0D) : Together.rush(open, met, shut(t));
        Vec3 at = new Vec3(middle.x + side * x, middle.y, middle.z - size * 0.1D);
        return new Hand(at, SIDE.scale(-side), UP, size, Fingers.curl(0.05F));
    }

    /** Two fists side by side, high over it, and down on it. */
    private Hand fist(int side, double t) {
        AABB whole = body.whole();
        Vec3 middle = whole.getCenter();
        double size = Math.max(0.5D, Math.min(3.5D, Math.max(whole.getXsize(), whole.getZsize()) * 0.9D + 0.2D));
        double high = whole.maxY + size * 1.1D;
        double low = whole.maxY * 0.06D + size * 0.35D;
        double since = show.after(t);
        double y = since > 0.0D ? low : Together.rush(high, low, (t - (show.grip.climax() - 1.8D)) / 1.8D);
        Vec3 at = new Vec3(middle.x + side * size * 0.3D, y, middle.z);
        return new Hand(at, DOWN, AWAY, size, Fingers.curl(1.0F));
    }
}
