package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher.End;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One finisher on one body: where the hands are ({@link FinishHands}) and what has become of the body at a
 * moment of it, on a stage with its feet at the origin, x to the wielder's left, y up and z away from them.
 * Everything is measured off the body, so the same few shapes fit a spider's head and a giant's. Pure;
 * {@code FinishShowTest} pins it.
 */
public final class FinishShow {
    static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final Vec3 SIDE = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 FRONT = new Vec3(0.0D, 0.0D, 1.0D);
    private static final double KICK = 0.42D;
    private static final double TWIST = 4.4D;
    /** Radians a head is turned the wrong way before it is snapped, and then the right one. */
    private static final double WIND = 0.4D;
    private static final double SNAPPED = 3.0D;
    /** Radians the top of a half has curled over by the time it is off. */
    private static final double PEEL = 1.35D;

    final Finisher finisher;
    final Anatomy body;
    final Grip grip;
    final boolean isTall;
    /** One of several. */
    final boolean isGroup;
    final Among among;
    /** Null for one the hands are on. */
    final Torn torn;
    /** Null for one that dies by itself. */
    final Together together;
    /** Null for one with no hole in it. */
    final Pierced pierced;
    /** Null for one no sword has cut. */
    final Sliced sliced;
    /** Null for one no swords are in. */
    final Hedgehog hedgehog;
    /** Null for one that is no blow of Mayhem's, and for the fist through something broad, which is {@link #pierced}. */
    final Mayhem mayhem;
    /** The hands that dealt it ({@code HandPair}), which a blow of Mayhem goes the way of. */
    int hands;
    private final Vec3 pull;
    /** Where all of them meet, and the wielder's eyes, on this one's stage at the moment. */
    Vec3 meet;
    Vec3 viewer;

    public FinishShow(Finisher finisher, Anatomy body, Grip grip) {
        this(finisher, body, grip, Among.ALONE);
    }

    /** {@code body} is set the way its {@link Staging} says. */
    public FinishShow(Finisher finisher, Anatomy body, Grip grip, Among among) {
        this(finisher, body, grip, among, null);
    }

    /** {@code severed} is what a wire did to it, null for what no wire did. */
    public FinishShow(Finisher finisher, Anatomy body, Grip grip, Among among, Severed severed) {
        this(finisher, body, grip, among, severed, 0);
    }

    /** {@code hands} are those that dealt the blow ({@code HandPair}); none is the right. */
    public FinishShow(Finisher finisher, Anatomy body, Grip grip, Among among, Severed severed, int hands) {
        this.hands = hands;
        this.finisher = finisher;
        this.body = body;
        this.grip = grip;
        this.isTall = body.build() == Build.TALL;
        this.among = among;
        this.isGroup = among.isGroup();
        this.meet = body.core().getCenter();
        this.viewer = meet.subtract(0.0D, 0.0D, 3.0D);
        this.torn = finisher.end() == End.LIMBS ? new Torn(this) : null;
        this.together = Together.of(this);
        this.pierced = finisher == Finisher.PIERCE || finisher == Finisher.BORE ? new Pierced(this) : null;
        this.mayhem = finisher.isMayhem() && finisher != Finisher.BORE ? new Mayhem(this) : null;
        this.sliced = finisher.end() == End.SLICES ? new Sliced(this, severed) : null;
        this.hedgehog = finisher == Finisher.HEDGEHOG ? new Hedgehog(this) : null;
        this.pull = pull();
    }

    /** The bodies of a group move as their wielder looks about, each with its stage: where they meet has to be said again. */
    public void stand(Vec3 meet, Vec3 viewer) {
        this.meet = meet;
        this.viewer = viewer;
    }

    public Finisher finisher() {
        return finisher;
    }

    public Anatomy body() {
        return body;
    }

    public Vec3 pullWay() {
        return pull;
    }

    /** One hand, or null for one that has no part in this; {@code home} is where it stands when it is not at work. */
    public FinishHands.Hand hand(boolean isRight, boolean isOnly, double t, Vec3 home, double homeSize) {
        return new FinishHands(this).hand(isRight, isOnly, t, home, homeSize);
    }

    /** Out of the body and along the head: up for a man, forward for a spider, up and forward for a horse. */
    private Vec3 pull() {
        if (torn != null) {
            return torn.way(1);
        }
        if (!body.hasHead() || isTall) {
            return UP;
        }
        Vec3 way = body.head().getCenter().subtract(body.torso().getCenter());
        Vec3 flat = new Vec3(way.x, Math.max(0.0D, way.y), 0.0D);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(-1.0D, 0.0D, 0.0D) : flat.normalize();
    }

    // ---- the clock ----

    double grab() {
        return grip == Grip.WIRE || grip == Grip.STRUNG || grip == Grip.WEB ? 0.0D : grip.isMayhem() ? 1.0D : grip == Grip.ONE ? 4.0D : grip.isSteel() ? 5.0D : 7.0D;
    }

    /** 0 as the hands have closed, 1 at the death. */
    public double work(double t) {
        return clamp((t - grab()) / (grip.climax() - grab()));
    }

    /** When a piece stops being held, in ticks: {@code piece} 1 is the head, or the upper or front half. */
    public double released(int piece) {
        if (torn != null) {
            return torn.released(piece);
        }
        if (mayhem != null) {
            return grip.climax() + mayhem.released(piece);
        }
        if (together != null) {
            return grip.climax() + together.released(piece);
        }
        if (pierced != null) {
            return grip.climax() + pierced.released(piece);
        }
        if (sliced != null) {
            return grip.climax() + sliced.released(piece);
        }
        return grip.climax() + switch (finisher) {
            case RIP, DRAW -> piece == 1 ? 11.0D : 6.0D;
            case FLICK -> piece == 1 ? 0.0D : 7.0D;
            case POP -> piece == 1 ? 0.0D : grip == Grip.ONE ? 4.5D : 7.0D;
            case WRING, PULL, SPLIT, SNAP -> 7.0D;
            case FLATTEN -> 34.0D;
            default -> 0.0D;
        };
    }

    /** When the hands start back. */
    public double leave() {
        if (mayhem != null) {
            return grip.climax() + mayhem.leave();
        }
        if (together != null) {
            return grip.climax() + together.leave();
        }
        if (pierced != null) {
            return grip.climax() + pierced.leave();
        }
        if (sliced != null) {
            return grip.climax() + sliced.leave();
        }
        boolean isShort = grip == Grip.ONE && (finisher == Finisher.POP || finisher == Finisher.CLICK || finisher == Finisher.WHIRL);
        return grip.climax() + (finisher.isRip() ? 11.0D : finisher == Finisher.REND ? 9.5D : isShort ? 5.5D : 8.0D);
    }

    /** How far the hands are from where they stand at rest: 0 there, 1 at work. */
    public double presence(double t) {
        return smooth(t / grab()) * (1.0D - smooth((t - leave()) / Math.max(1.0D, grip.total() - leave())));
    }

    double after(double t) {
        return Math.max(0.0D, t - grip.climax());
    }

    // ---- one that is taken apart ----

    /** What the pieces of a body that is cut are on the sides of; none of one that is not. */
    public List<Slice> sides(int piece) {
        return sliced == null ? List.of() : sliced.sides(piece);
    }

    public boolean isSliced() {
        return sliced != null;
    }

    /** A point well inside of a piece of one that is cut. */
    public Vec3 seat(int piece) {
        return sliced.seat(piece);
    }

    /** Along a cut, in so many points. */
    public List<Vec3> seam(int cut, int points) {
        return sliced.seam(cut, points);
    }

    /** So many swords are for this body, of so many in all. */
    public void armed(int count, int all, double length) {
        if (hedgehog != null) {
            hedgehog.armed(count, all, length);
        }
    }

    public Hedgehog hedgehog() {
        return hedgehog;
    }

    /** Whether the hands are not on it: they are the wielder's, wherever it is. */
    public boolean isRemote() {
        return torn != null && (isGroup || finisher == Finisher.CLICK || finisher == Finisher.WHIRL || finisher == Finisher.UNSTRUNG) || finisher == Finisher.MASH;
    }

    /** When something is struck before the climax, in ticks. */
    public double[] beats() {
        double[] beats = together != null ? together.beats() : sliced != null ? sliced.beats() : hedgehog != null ? hedgehog.beats() : new double[0];
        for (int i = 0; i < beats.length; i++) {
            beats[i] = grab() + beats[i] * (grip.climax() - grab());
        }
        return beats;
    }

    /** The middle of the body, wherever it has been brought. */
    public Vec3 middle(double t) {
        Vec3 middle = body.core().getCenter();
        if (mayhem != null) {
            return mayhem.bend(middle, false, t);
        }
        return torn != null ? torn.middle(t) : together != null ? together.bend(middle, false, t) : hedgehog != null ? middle.add(hedgehog.jolt(t)) : middle;
    }

    /** And of its head. */
    public Vec3 headMiddle(double t) {
        Vec3 middle = body.hasHead() ? body.head().getCenter() : body.core().getCenter();
        return together == null ? middle : together.bend(middle, true, t);
    }

    /** What the whole of a body is let go with, a tick. */
    public Vec3 sent() {
        return together == null ? Vec3.ZERO : together.thrown();
    }

    /** Of a ball of bodies: how much of one it is, and half of it across. */
    public double packed(double t) {
        return together instanceof Mash mash ? mash.packed(t) : 0.0D;
    }

    public double ball(double t) {
        return together instanceof Mash mash ? mash.radius(t) : 0.0D;
    }

    public Vec3 meet() {
        return meet;
    }

    /** Where the bodies of a group have been brought to. */
    public Vec3 heart(double t) {
        return together == null ? meet : together.heart(t);
    }

    public Among among() {
        return among;
    }

    /** The middle of a hole, half of it across and how deep it is. */
    public Vec3 hole() {
        return pierced != null ? pierced.middle() : mayhem != null && finisher == Finisher.SPEAR ? mayhem.hole() : middle(0.0D);
    }

    public double holeRadius() {
        return pierced != null ? pierced.radius() : mayhem != null && finisher == Finisher.SPEAR ? mayhem.holeRadius() : 0.0D;
    }

    public double holeDepth() {
        return pierced != null ? pierced.deep() : mayhem != null && finisher == Finisher.SPEAR ? mayhem.holeDepth() : 0.0D;
    }

    /** Whether it is a blow of Mayhem, but for the fist through something broad. */
    public boolean isMayhem() {
        return mayhem != null;
    }

    /** What a piece of a blow of Mayhem is let go with, a tick, and how fast it turns. */
    public Vec3 loosed(int piece) {
        return mayhem == null ? Vec3.ZERO : mayhem.thrown(piece);
    }

    public float spin(int piece) {
        return mayhem == null ? 0.05F : mayhem.spin(piece);
    }

    /** The middle of the round bite a punch has taken out of it, and its radius: nothing, of one with none. */
    public Vec3 crater() {
        return mayhem == null ? middle(0.0D) : mayhem.crater();
    }

    public double craterRadius() {
        return mayhem == null ? 0.0D : mayhem.craterRadius();
    }

    /** How far up it has been carried, on the fingers through it. */
    public double carried(double t) {
        return mayhem == null ? 0.0D : mayhem.lift(t);
    }

    public boolean isTorn() {
        return torn != null;
    }

    /** How many pieces there may be. */
    public int pieces() {
        return torn != null ? torn.pieces() : sliced != null ? sliced.pieces() : 2;
    }

    /** Whether one of a torn body is there to come off it. */
    public boolean comesOff(int piece) {
        return torn != null && piece > 0 && torn.has(piece);
    }

    /** When a piece of a torn body comes off it. */
    public double popped(int piece) {
        return torn == null ? grip.climax() : torn.popped(piece);
    }

    /** How far a torn body has been brought off the ground. */
    public double lift(double t) {
        return torn == null ? 0.0D : torn.lift(t);
    }

    /** The way it goes. */
    public Vec3 way(int piece, double t) {
        if (mayhem != null) {
            return finisher == Finisher.SPEAR || finisher == Finisher.BLOWOUT || finisher == Finisher.KNOCKOFF ? FRONT : finisher == Finisher.CHOP ? SIDE.scale(mayhem.hands()) : pull;
        }
        return torn != null ? torn.way(piece, t) : sliced != null ? sliced.cuts().getFirst().normal() : pierced != null ? pierced.way(new Vec3(0.0D, 0.0D, 1.0D), t) : pull;
    }

    /** And what with, a tick. */
    public Vec3 thrown(int piece, double t) {
        if (mayhem != null) {
            return mayhem.thrown(piece);
        }
        return torn != null ? torn.thrown(piece, t) : sliced != null ? sliced.thrown(piece, t) : Vec3.ZERO;
    }

    /** Where in the trunk it was. */
    public Vec3 stump(int piece, double t) {
        return torn == null ? wound(0, t) : torn.stump(piece, t);
    }

    /** Which piece a point of the body goes with; {@code limb} is which limb it is of, -1 for none. */
    public int piece(Vec3 anchor, boolean isHead, int limb) {
        if (mayhem != null) {
            return mayhem.piece(anchor, isHead);
        }
        if (pierced != null) {
            return !isHead && limb < 0 && pierced.isPlug(anchor) ? 1 : 0;
        }
        if (sliced != null) {
            return sliced.piece(anchor);
        }
        return torn == null ? piece(anchor, isHead) : torn.piece(isHead, limb);
    }

    /** {@link #bend(Vec3, Vec3, boolean, double)} of a point that may be of a limb. */
    public Vec3 bend(Vec3 point, Vec3 anchor, boolean isHead, int limb, double t) {
        return torn != null ? torn.bend(point, limb, isHead, t) : pierced != null ? pierced.bend(point, isHead, limb, t)
                : mayhem != null ? mayhem.bend(point, isHead, t) : bend(point, anchor, isHead, t);
    }

    // ---- the body ----

    /** The axis a body is wrung about and pulled along. */
    public Vec3 axis() {
        return isTall ? UP : new Vec3(-1.0D, 0.0D, 0.0D);
    }

    /** Where a body is parted, along {@link #axis}. */
    public double cut() {
        AABB torso = body.torso();
        if (isTall) {
            return torso.minY + torso.getYsize() * 0.42D;
        }
        double back = body.core().maxX;
        double front = body.hasHead() ? Math.min(back, body.head().maxX) : body.core().minX;
        return -(front + back) * 0.5D;
    }

    /** How far past the cut a point is: the upper or the front half is past it. */
    public double past(Vec3 point) {
        return point.dot(axis()) - cut();
    }

    /** Which piece a point of the body goes with. */
    public int piece(Vec3 anchor, boolean isHead) {
        return switch (finisher.end()) {
            case HEAD, POP -> isHead ? 1 : 0;
            case HALVES -> finisher == Finisher.SPLIT ? anchor.x < seam() ? 1 : 0 : past(anchor) >= 0.0D ? 1 : 0;
            default -> 0;
        };
    }

    /** Where a wound opens, at a moment before it is let go: the stump of {@code piece}. */
    public Vec3 wound(int piece, double t) {
        if (mayhem != null) {
            return mayhem.wound(piece, t);
        }
        if (torn != null) {
            return torn.root(piece, t);
        }
        if (together != null) {
            boolean isNeck = finisher.end() == End.POP;
            return together.bend(isNeck ? ownNeck() : body.core().getCenter(), false, t);
        }
        if (pierced != null) {
            return pierced.bend(pierced.middle(), false, -1, t);
        }
        if (sliced != null) {
            return sliced.wound(piece, t);
        }
        if (hedgehog != null) {
            return middle(t);
        }
        Vec3 middle = body.torso().getCenter();
        if (finisher == Finisher.SPLIT) {
            return new Vec3(middle.x + (piece == 1 ? -1.0D : 1.0D) * parted(t), after(t) > 0.0D ? middle.y : front(t), middle.z);
        }
        if (finisher.end() == End.HALVES) {
            Vec3 at = middle.add(axis().scale(cut() - middle.dot(axis())));
            return at.add(axis().scale((piece == 1 ? 1.0D : -1.0D) * (finisher == Finisher.PULL ? spread(t) : apart(t))));
        }
        if (finisher.end() != End.HEAD && finisher.end() != End.POP && finisher.end() != End.LIMP) {
            return middle;
        }
        Vec3 neck = neck();
        return piece == 1 && finisher.isRip() ? neck.add(pull.scale(tug(t))) : neck;
    }

    /** Where the head meets the body. */
    public Vec3 neck() {
        if (torn != null) {
            return torn.neck();
        }
        AABB head = body.head();
        double half = Math.abs(pull.x) * head.getXsize() * 0.5D + Math.abs(pull.y) * head.getYsize() * 0.5D;
        return head.getCenter().subtract(pull.scale(half));
    }

    /** {@link #neck}, of a body that may have no head. */
    Vec3 ownNeck() {
        return body.hasHead() ? neck() : body.core().getCenter();
    }

    /**
     * A point of the body at a moment before its piece was let go. {@code anchor} is the point itself for
     * the trunk, and the middle of a limb or a head for anything that keeps its shape; for a body that is
     * split it is what {@link #piece} was asked of, since a seam goes through heads as well.
     */
    public Vec3 bend(Vec3 point, Vec3 anchor, boolean isHead, double t) {
        double u = work(t);
        return switch (finisher) {
            case RIP, DRAW -> isHead ? ripped(point, t) : point;
            case POP -> isHead ? crushed(point, u) : about(point, neck(), FRONT, hang(t));
            case SPLIT -> peeled(point, anchor.x < seam() ? -1 : 1, t);
            case SNAP -> isHead ? snapped(point, t) : point;
            case FLICK, TOSS -> point;
            case SQUEEZE -> squeezed(point, u);
            case PINCH -> pinched(point, u);
            case WRING -> wrung(point, anchor, t);
            case PULL -> stretched(point, anchor, t);
            case FLATTEN -> flattened(point, t);
            case REND, CLICK, WHIRL, UNSTRUNG -> torn.bend(point, -1, isHead, t);
            case CLASH, KNOCK, MASH, STACK, CLUB -> together.bend(point, isHead, t);
            case PIERCE, BORE -> pierced.bend(point, isHead, -1, t);
            case CHOP, KNOCKOFF, BLOWOUT, SPEAR, CLAP, CRUSH -> mayhem.bend(point, isHead, t);
            case SHEATHE, QUARTER, SEVER, DICE -> sliced.bend(point, anchor, t);
            case HEDGEHOG -> point.add(hedgehog.jolt(t));
        };
    }

    /** A point of a limb that swings from {@code pivot}: a body kicks from the moment it is held until just before it dies. */
    public Vec3 kicked(Vec3 point, Vec3 pivot, int limb, double t) {
        double work = work(t);
        double alive = smooth(t / grab()) * (1.0D - smooth((work - 0.85D) / 0.15D));
        // What has been cut does not know it yet, and stands.
        if (alive <= 0.0D || finisher == Finisher.FLATTEN || sliced != null || grip.isMayhem()) {
            return point;
        }
        double angle = Math.sin(t * 0.85D + limb * 2.1D) * KICK * alive;
        return about(point, pivot, finisher == Finisher.DRAW ? UP : isTall ? SIDE : FRONT, angle);
    }

    /** How far off its neck a head is. */
    double tug(double t) {
        double u = work(t);
        double size = Math.max(body.head().getYsize(), 0.2D);
        double tremble = u > 0.0D && u < 1.0D ? Math.sin(t * 4.1D) * 0.025D * size * u : 0.0D;
        return size * 0.16D * u * u + tremble + size * 1.15D * easeOut(after(t) / 5.0D);
    }

    private Vec3 ripped(Vec3 point, double t) {
        double u = work(t);
        double roll = Math.sin(u * Math.PI * 3.0D) * 0.5D * u + after(t) * 0.02D;
        return about(point, body.head().getCenter(), pull, roll).add(pull.scale(tug(t)));
    }

    /** How far shut the hand is on a head it crushes: not at all, and then altogether. */
    double crush(double u) {
        return smooth((u - 0.78D) / 0.22D);
    }

    private Vec3 crushed(Vec3 point, double u) {
        Vec3 middle = body.head().getCenter();
        double q = crush(u);
        Vec3 d = point.subtract(middle);
        return middle.add(d.x * (1.0D - 0.42D * q), d.y * (1.0D - 0.2D * q), d.z * (1.0D - 0.42D * q));
    }

    /** How a body hangs by its head: a long one drops its hind end, and either swings. */
    private double hang(double t) {
        double held = smooth(t / grab());
        return Math.sin(t * 0.55D) * 0.09D * held - (isTall ? 0.0D : 0.85D * held);
    }

    /** How far round a head is. */
    double twist(double t) {
        double u = work(t);
        return -WIND * smooth(u / 0.8D) + SNAPPED * smooth((u - 0.86D) / 0.14D);
    }

    private Vec3 snapped(Vec3 point, double t) {
        Vec3 turned = about(point, body.head().getCenter(), pull, twist(t));
        return about(turned, neck(), FRONT, (isTall ? 0.5D : 0.25D) * easeOut((after(t) - 3.0D) / 4.0D));
    }

    /** The plane a body is split on. */
    private double seam() {
        return body.torso().getCenter().x;
    }

    /** How far down the split has come. */
    public double front(double t) {
        double top = body.core().maxY;
        return top - (top - body.torso().minY) * smooth((work(t) - 0.08D) / 0.92D);
    }

    private double parted(double t) {
        return after(t) > 0.0D ? apart(t) * 0.5D : 0.0D;
    }

    /** How much a half is curled, in radians a block: never tighter than it is wide. */
    private double curl() {
        double wide = Math.max(0.1D, body.whole().getXsize() * 0.5D);
        return Math.min(PEEL / Math.max(0.2D, body.core().maxY - body.torso().minY), 0.8D / wide);
    }

    /** How far over a half is at a height, from the split on up. */
    public double lean(double y, double t) {
        return curl() * Math.max(0.0D, y - front(t));
    }

    /** A point of the half that is to the {@code side}, curled away from the other as far as the split has come. */
    public Vec3 peeled(Vec3 point, int side, double t) {
        double front = front(t);
        double lean = lean(point.y, t);
        double out = (point.x - seam()) * side;
        double x = out;
        double y = point.y;
        if (lean > 0.0D) {
            double radius = 1.0D / curl();
            x = (1.0D - Math.cos(lean)) * radius + out * Math.cos(lean);
            y = front + Math.sin(lean) * radius - out * Math.sin(lean);
        }
        return new Vec3(seam() + side * (x + parted(t)), y, point.z);
    }

    private Vec3 squeezed(Vec3 point, double u) {
        Vec3 middle = body.torso().getCenter();
        Vec3 axis = axis();
        double off = point.subtract(middle).dot(axis);
        double near = off / (Math.max(0.1D, length(body.torso())) * 0.42D);
        double shape = Math.exp(-near * near);
        double q = smooth(u) + Math.sin(u * 40.0D) * 0.02D * u;
        double radial = 1.0D - 0.55D * q * shape + 0.3D * q * (1.0D - shape);
        Vec3 line = middle.add(axis.scale(off));
        return line.add(point.subtract(line).scale(radial)).add(axis.scale(off * 0.22D * q));
    }

    private Vec3 pinched(Vec3 point, double u) {
        Vec3 middle = body.whole().getCenter();
        double q = u * u;
        Vec3 d = point.subtract(middle);
        return middle.add(d.x * (1.0D - 0.75D * q), d.y * (1.0D + 0.35D * q), d.z * (1.0D + 0.35D * q));
    }

    /** Radians the upper half has turned, at the end of which it has parted from the lower. */
    double turn(double t) {
        return TWIST * Math.pow(work(t), 1.6D);
    }

    double apart(double t) {
        return length(body.core()) * 0.3D * easeOut(after(t) / 5.0D);
    }

    private double side(Vec3 anchor, double wide, double t) {
        return after(t) > 0.0D ? Math.signum(past(anchor) + 1.0E-9D) : soft(past(anchor) / wide);
    }

    /** A point, and the waist it is part of drawn in by {@code thin}. */
    private Vec3 waisted(Vec3 point, double wide, double thin) {
        double own = past(point) / wide;
        Vec3 line = line(point);
        return line.add(point.subtract(line).scale(1.0D - thin * Math.exp(-own * own * 3.0D)));
    }

    private Vec3 line(Vec3 point) {
        Vec3 middle = body.torso().getCenter();
        return middle.add(axis().scale(point.subtract(middle).dot(axis())));
    }

    private Vec3 wrung(Vec3 point, Vec3 anchor, double t) {
        double wide = Math.max(0.15D, length(body.core()) * 0.28D);
        Vec3 turned = about(waisted(point, wide, 0.4D * work(t)), line(point), axis(), side(anchor, wide, t) * turn(t) * 0.5D);
        return turned.add(axis().scale(Math.signum(past(anchor) + 1.0E-9D) * apart(t)));
    }

    private Vec3 stretched(Vec3 point, Vec3 anchor, double t) {
        double wide = Math.max(0.15D, length(body.core()) * 0.3D);
        return waisted(point, wide, 0.45D * work(t)).add(axis().scale(side(anchor, wide, t) * spread(t)));
    }

    /** How far each half has been drawn from where it was. */
    double spread(double t) {
        double u = work(t);
        double tremble = u > 0.0D && u < 1.0D ? Math.sin(t * 4.3D) * 0.015D * u : 0.0D;
        return length(body.core()) * 0.14D * u * u + tremble + apart(t);
    }

    private Vec3 flattened(Vec3 point, double t) {
        double q = easeOut(t / 2.0D);
        Vec3 middle = body.core().getCenter();
        double wide = 1.0D + 0.75D * q;
        return new Vec3(middle.x + (point.x - middle.x) * wide, point.y * (1.0D - 0.94D * q), middle.z + (point.z - middle.z) * wide);
    }

    /** Where a flicked thing goes. */
    public Vec3 flickWay() {
        if (finisher == Finisher.TOSS) {
            return new Vec3(0.12D, 0.42D, 0.9D).normalize();
        }
        return new Vec3(isTall ? 0.28D : -0.15D, 0.34D, 0.9D).normalize();
    }

    // ---- arithmetic ----

    double length(AABB box) {
        return isTall ? box.getYsize() : box.getXsize();
    }

    static Vec3 about(Vec3 point, Vec3 centre, Vec3 axis, double angle) {
        Vec3 d = point.subtract(centre);
        double cos = Math.cos(angle);
        return centre.add(d.scale(cos)).add(axis.cross(d).scale(Math.sin(angle))).add(axis.scale(axis.dot(d) * (1.0D - cos)));
    }

    private static double soft(double v) {
        double c = Math.max(-1.0D, Math.min(1.0D, v));
        return c * (1.5D - 0.5D * c * c);
    }

    private static double clamp(double u) {
        return Math.max(0.0D, Math.min(1.0D, u));
    }

    public static double smooth(double u) {
        double t = clamp(u);
        return t * t * (3.0D - 2.0D * t);
    }

    static double easeOut(double u) {
        double t = clamp(u);
        return 1.0D - (1.0D - t) * (1.0D - t);
    }
}
