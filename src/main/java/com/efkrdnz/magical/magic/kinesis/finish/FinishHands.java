package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import com.efkrdnz.magical.magic.kinesis.finish.Finisher.End;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where the hands of a {@link FinishShow} are, and how big: as big as what they have hold of needs. Pure. */
public final class FinishHands {
    private static final double PX = 1.0D / 16.0D;
    /** Where the thumb and the finger of a pinch meet, in the sixteenths of a right hand, and how far apart they are. */
    private static final Vec3 PINCH_AT = new Vec3(-3.4D, 3.06D, -5.6D);
    private static final double PINCH_GAP = 5.8D;
    /** The back of the index finger half way through a flick. */
    private static final Vec3 FLICK_AT = new Vec3(-3.3D, 9.6D, -2.6D);
    private static final Vec3 UP = FinishShow.UP;
    private static final Vec3 DOWN = new Vec3(0.0D, -1.0D, 0.0D);
    private static final Vec3 AWAY = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 LEFT = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 RIGHT = new Vec3(-1.0D, 0.0D, 0.0D);
    private static final float REST = 0.15F;

    /** A hand, as {@code GhostHandRenderer} draws one. */
    public record Hand(Vec3 at, Vec3 palm, Vec3 fingers, double size, Fingers joints) {}

    private final FinishShow show;
    private final Anatomy body;
    private final Grip grip;

    FinishHands(FinishShow show) {
        this.show = show;
        this.body = show.body;
        this.grip = show.grip;
    }

    Hand hand(boolean isRight, boolean isOnly, double t, Vec3 home, double homeSize) {
        // One hand alone does the right one's part, whichever it is.
        boolean isPlaced = show.together != null && !show.isRemote() || show.pierced != null || show.mayhem != null;
        Hand at = isOnly && !isRight && !isPlaced ? mirrored(part(true, t, mirrored(home), homeSize)) : part(isRight, t, home, homeSize);
        if (at == null) {
            return null;
        }
        double here = show.presence(t);
        Fingers joints = t < show.grab() ? Fingers.curl(REST).toward(at.joints(), here)
                : at.joints().toward(Fingers.curl(REST), smooth((t - show.leave()) / 4.0D));
        return new Hand(home.lerp(at.at(), here), at.palm(), at.fingers(), homeSize + (at.size() - homeSize) * here, joints);
    }

    private Hand part(boolean isRight, double t, Vec3 home, double homeSize) {
        return switch (show.finisher) {
            case RIP, DRAW, SNAP -> isRight ? headPinch(t) : hold(t, 0);
            case POP -> isRight ? headFist(t) : null;
            case SPLIT -> headSide(isRight ? -1 : 1, t);
            case FLICK -> isRight ? flick(body.head(), LEFT, t) : hold(t, 0);
            case TOSS -> isRight ? flick(body.core(), UP, t) : null;
            case SQUEEZE -> grip == Grip.BOTH ? palmOn(isRight ? LEFT : RIGHT, t) : isRight ? palmOn(show.isTall ? LEFT : DOWN, t) : null;
            case PINCH -> isRight ? bodyPinch(t) : null;
            case WRING, PULL -> hold(t, isRight ? 1 : 0);
            case REND -> show.isGroup ? raised(isRight ? -1 : 1, t, home, homeSize) : beside(isRight ? -1 : 1, t);
            case CLICK -> isRight ? snapping(t, home, homeSize) : null;
            case WHIRL -> isRight ? stirring(t, home, homeSize) : null;
            case CLASH, KNOCK, MASH, STACK, CLUB -> show.together.hand(isRight, t, home, homeSize);
            case PIERCE, BORE -> show.pierced.hand(isRight, t);
            case CHOP, KNOCKOFF, BLOWOUT, SPEAR, CLAP, CRUSH -> show.mayhem.hand(isRight, t);
            // No hand is on what swords do.
            case FLATTEN, SHEATHE, QUARTER, HEDGEHOG, SEVER, DICE -> null;
            // The strings do it, from the wielder's own hand.
            case UNSTRUNG -> null;
        };
    }

    /** Shut at first, then open, then crooked as what it draws gives. */
    private Fingers opened(double t) {
        Fingers open = Fingers.curl(0.85F).toward(Fingers.curl(0.0F), smooth((t - show.grab() * 0.4D) / show.grab()));
        return open.toward(Fingers.CLAWED, 0.35D * show.work(t) + 0.65D * smooth(show.after(t) / 2.0D));
    }

    /** Drawn outward, a little and then all at once. */
    private double drawn(double t) {
        double u = show.work(t);
        double tremble = u > 0.0D && u < 1.0D ? Math.sin(t * 3.9D) * 0.015D * u : 0.0D;
        return 0.3D * smooth(u) + tremble + 0.55D * FinishShow.easeOut(show.after(t) / 5.0D);
    }

    /** An open palm to one side of a body, clear of everything it has when it is spread. */
    private Hand beside(int side, double t) {
        AABB whole = body.whole();
        double reach = show.torn.reach();
        double size = Math.max(0.5D, Math.min(2.4D, Math.max(whole.getYsize() * 0.34D, reach * 0.42D) + 0.2D));
        double out = reach + size * (0.35D + drawn(t));
        Vec3 middle = body.torso().getCenter();
        Vec3 at = new Vec3(middle.x + side * out, middle.y + show.torn.lift(t), middle.z - size * 0.2D);
        return new Hand(at, new Vec3(-side, 0.0D, 0.0D), UP, size, opened(t));
    }

    /** An open palm raised before the wielder, over however many there are. */
    private Hand raised(int side, double t, Vec3 home, double homeSize) {
        Vec3 at = home.add(side * (0.45D + 0.5D * drawn(t)), 0.46D + 0.16D * smooth(show.work(t)), 0.4D);
        Vec3 palm = new Vec3(-side * 0.3D, 0.0D, 1.0D).normalize();
        return new Hand(at, palm, UP, homeSize * 1.15D, opened(t));
    }

    /** A hand held up, and its fingers snapped. */
    private Hand snapping(double t, Vec3 home, double homeSize) {
        double snap = smooth(t - (grip.climax() - 0.8D));
        // Further out to its own side: what it is done to is between it and the middle of the view.
        Vec3 at = home.add(-0.3D, 0.42D + 0.05D * smooth(show.work(t)) - 0.07D * snap, 0.3D);
        Vec3 palm = new Vec3(0.94D, 0.0D, -0.34D).normalize();
        Vec3 fingers = new Vec3(0.1D + 0.2D * snap, 1.0D, 0.1D + 0.45D * snap).normalize();
        Fingers joints = Fingers.curl(0.3F).toward(Fingers.SNAP_READY, smooth(t / show.grab())).toward(Fingers.SNAPPED, snap);
        return new Hand(at, palm, fingers, Math.max(0.6D, homeSize * 1.3D), joints);
    }

    /** A finger held up, and the air stirred with it. */
    private Hand stirring(double t, Vec3 home, double homeSize) {
        double round = show.torn.whirled(t);
        double wide = 0.09D * smooth(show.work(t) / 0.3D);
        Vec3 at = home.add(-0.2D + Math.sin(round) * wide, 0.42D, 0.3D + Math.cos(round) * wide);
        Vec3 palm = new Vec3(0.55D, 0.15D, 0.82D).normalize();
        Vec3 fingers = new Vec3(Math.sin(round) * 0.35D, 1.0D, 0.15D + Math.cos(round) * 0.35D).normalize();
        Fingers joints = Fingers.curl(0.3F).toward(Fingers.POINTED, smooth(t / show.grab())).toward(Fingers.curl(0.0F), smooth(show.after(t) / 1.5D));
        return new Hand(at, palm, fingers, Math.max(0.6D, homeSize * 1.25D), joints);
    }

    private static Hand mirrored(Hand hand) {
        return hand == null ? null : new Hand(mirrored(hand.at()), mirrored(hand.palm()), mirrored(hand.fingers()), hand.size(), hand.joints());
    }

    private static Vec3 mirrored(Vec3 p) {
        return new Vec3(-p.x, p.y, p.z);
    }

    /** A right hand whose {@code spot} (in its own sixteenths) is at {@code at}. */
    private static Vec3 placed(Vec3 at, Vec3 spot, Vec3 palm, Vec3 fingers, double size) {
        Vec3 z = palm.scale(-1.0D);
        Vec3 y = fingers.subtract(z.scale(fingers.dot(z))).normalize();
        Vec3 x = y.cross(z);
        return at.subtract(x.scale(spot.x * PX * size)).subtract(y.scale(spot.y * PX * size)).subtract(z.scale(spot.z * PX * size));
    }

    /** Thumb on one temple, finger on the other. */
    private Hand headPinch(double t) {
        AABB head = body.head();
        boolean isLaid = show.finisher == Finisher.DRAW;
        boolean isSnap = show.finisher == Finisher.SNAP;
        Vec3 fingers = isLaid ? UP : show.isTall ? LEFT : AWAY;
        double size = Math.max(0.35D, (isLaid ? head.getYsize() : show.isTall ? head.getXsize() : head.getZsize()) * 16.0D / PINCH_GAP);
        Vec3 palm = show.pullWay().scale(-1.0D);
        Vec3 at = head.getCenter().add(show.pullWay().scale(isSnap ? 0.0D : show.tug(t)));
        if (isSnap) {
            fingers = about(fingers, Vec3.ZERO, show.pullWay(), show.twist(t));
        }
        double open = isSnap ? grip.climax() + 3.0D : show.released(1);
        double closed = t < show.grab() ? t / show.grab() : 1.0D - smooth((t - open) / 2.0D);
        return new Hand(placed(at, PINCH_AT, palm, fingers, size), palm, fingers, size, Fingers.PINCH_OPEN.toward(Fingers.PINCH, smooth(closed)));
    }

    /** A hand over the top of a head, shut on it all at once, and on what is left of the neck after. */
    private Hand headFist(double t) {
        AABB head = body.head();
        double q = show.crush(show.work(t));
        double size = Math.max(0.4D, Math.max(head.getXsize(), head.getZsize()) * 1.9D);
        double low = smooth(show.after(t) / 2.0D) * head.getYsize() * 0.6D;
        Vec3 at = head.getCenter().add(0.0D, head.getYsize() * (0.5D - 0.1D * q) + 0.1D * size - low, 0.0D).subtract(AWAY.scale(size * 0.16D));
        double shut = t >= show.released(0) ? 1.0D - smooth((t - show.released(0)) / 2.0D) : 1.0D;
        return new Hand(at, DOWN, AWAY, size, Fingers.curl((float) ((0.1D + 0.36D * smooth(t / show.grab()) + 0.45D * q) * shut)));
    }

    /** A palm on one side of a head, and gone with it as it is peeled. */
    private Hand headSide(int side, double t) {
        AABB head = body.head();
        double size = Math.max(0.4D, Math.max(head.getYsize(), head.getZsize()) * 1.6D);
        double off = head.getXsize() * 0.5D + 0.1D * size;
        Vec3 middle = head.getCenter();
        Vec3 at = show.peeled(new Vec3(middle.x + side * off, middle.y, middle.z - size * 0.16D), side, t);
        Vec3 palm = about(new Vec3(-side, 0.0D, 0.0D), Vec3.ZERO, AWAY, -side * show.lean(middle.y, t));
        double shut = t >= show.released(0) ? 1.0D - smooth((t - show.released(0)) / 2.0D) : smooth(t / show.grab());
        return new Hand(at, palm, AWAY, size, Fingers.curl(0.1F + 0.42F * (float) shut));
    }

    private Hand bodyPinch(double t) {
        AABB whole = body.whole();
        double u = show.work(t);
        double size = Math.max(0.4D, Math.max(whole.getXsize(), 0.25D) * 16.0D / PINCH_GAP);
        Fingers shut = Fingers.PINCH.toward(Fingers.PINCH_SHUT, u * u);
        double closed = show.after(t) > 3.0D ? 0.0D : t / show.grab();
        return new Hand(placed(whole.getCenter(), PINCH_AT, DOWN, LEFT, size), DOWN, LEFT, size, Fingers.PINCH_OPEN.toward(shut, smooth(closed)));
    }

    /** A hand round the part of the body that is {@code piece}. */
    private Hand hold(double t, int piece) {
        double sign = piece == 1 ? 1.0D : -1.0D;
        boolean isHalf = show.finisher.end() == End.HALVES;
        if (!isHalf && (show.isTall || show.finisher == Finisher.DRAW)) {
            return show.isTall ? fist(t) : lying(t);
        }
        Vec3 axis = show.axis();
        AABB torso = body.torso();
        Vec3 middle = torso.getCenter();
        double to = isHalf ? show.cut() + (piece == 1 ? 0.2D : -0.22D) * show.length(body.core()) : middle.dot(axis);
        Vec3 spot = middle.add(axis.scale(to - middle.dot(axis)));
        Vec3 palm = show.isTall ? piece == 1 ? LEFT : RIGHT : DOWN;
        double size = Math.max(0.4D, holdSize(isHalf));
        double half = !show.isTall ? torso.maxY - spot.y : piece == 1 ? middle.x - body.whole().minX : body.whole().maxX - middle.x;
        Vec3 at = spot.subtract(palm.scale(half * 0.92D + 0.1D * size)).subtract(AWAY.scale(size * 0.16D));
        Vec3 fingers = AWAY;
        if (show.finisher == Finisher.WRING) {
            double turned = sign * Math.min(1.5D, show.turn(t)) * 0.3D;
            at = about(at, spot, axis, turned).add(axis.scale(sign * show.apart(t)));
            palm = about(palm, Vec3.ZERO, axis, turned);
            fingers = about(fingers, Vec3.ZERO, axis, turned);
        } else if (show.finisher == Finisher.PULL) {
            at = at.add(axis.scale(sign * show.spread(t)));
        }
        double shut = t >= show.released(piece) ? 1.0D - smooth((t - show.released(piece)) / 2.0D) : smooth(t / show.grab());
        return new Hand(at, palm, fingers, size, Fingers.curl(0.1F + 0.42F * (float) shut));
    }

    /** A hand laid across the front of a trunk, its fingers round the far side of it. */
    private Hand fist(double t) {
        AABB torso = body.torso();
        double size = Math.max(0.4D, Math.max(torso.getXsize() * 1.35D, torso.getYsize() * 0.85D));
        Vec3 middle = torso.getCenter();
        Vec3 at = new Vec3(middle.x + size * 0.2D, middle.y - torso.getYsize() * 0.06D, torso.minZ - size * 0.12D);
        double shut = t >= show.released(0) ? 1.0D - smooth((t - show.released(0)) / 2.0D) : smooth(t / show.grab());
        return new Hand(at, AWAY, RIGHT, size, Fingers.curl(0.08F + 0.5F * (float) shut));
    }

    /** The same on one that lies: from under it, low on the trunk, where its arms are not. */
    private Hand lying(double t) {
        AABB torso = body.torso();
        double size = Math.max(0.4D, Math.max(torso.getYsize() * 1.35D, torso.getXsize() * 0.85D));
        Vec3 at = new Vec3(torso.maxX - torso.getXsize() * 0.3D, torso.getCenter().y - size * 0.2D, torso.minZ - size * 0.12D);
        double shut = t >= show.released(0) ? 1.0D - smooth((t - show.released(0)) / 2.0D) : smooth(t / show.grab());
        return new Hand(at, AWAY, UP, size, Fingers.curl(0.08F + 0.5F * (float) shut));
    }

    private double holdSize(boolean isHalf) {
        AABB torso = body.torso();
        double deep = torso.getZsize();
        if (!show.isTall) {
            return Math.max(deep * 1.5D, torso.getYsize() * 1.3D);
        }
        return Math.max(Math.max(body.whole().getXsize() * 1.15D, torso.getYsize() * 1.35D), deep * 1.6D) * (isHalf ? 0.85D : 1.0D);
    }

    /** A palm on the side of the trunk that {@code palm} looks into, closing on it. */
    private Hand palmOn(Vec3 palm, double t) {
        double q = smooth(show.work(t));
        AABB torso = body.torso();
        boolean isSide = Math.abs(palm.x) > 0.5D;
        double size = Math.max(0.4D, Math.max((isSide ? body.whole().getXsize() : torso.getYsize()) * 1.15D, show.length(torso) * 1.35D));
        Vec3 middle = torso.getCenter();
        double half = !isSide ? torso.maxY - middle.y : palm.x > 0.0D ? middle.x - body.whole().minX : body.whole().maxX - middle.x;
        Vec3 at = middle.subtract(palm.scale(half * (1.0D - 0.55D * q) + 0.1D * size)).subtract(AWAY.scale(size * 0.16D));
        float shut = show.after(t) > 0.0D ? 0.85F : 0.12F + 0.4F * (float) smooth(t / show.grab()) + 0.3F * (float) q;
        return new Hand(at, palm, AWAY, size, Fingers.curl(shut));
    }

    /** The back of a cocked finger against a side of what it is about to send away. */
    private Hand flick(AABB what, Vec3 fingers, double t) {
        Vec3 way = show.flickWay();
        double big = Math.max(what.getXsize(), Math.max(what.getYsize(), what.getZsize()));
        double size = Math.max(0.45D, Math.min(big * 1.7D, big * 0.9D + 0.5D));
        double to = 0.5D / Math.max(1.0E-6D, Math.max(Math.abs(way.x) / what.getXsize(), Math.max(Math.abs(way.y) / what.getYsize(), Math.abs(way.z) / what.getZsize())));
        Vec3 contact = what.getCenter().subtract(way.scale(to));
        Vec3 palm = way.scale(-1.0D);
        double u = show.work(t);
        // Drawn back a little, quivering, and through it as the finger goes.
        double back = u < 1.0D ? size * (0.06D + 0.05D * u) + Math.sin(t * 3.3D) * 0.012D * size * u : size * (0.11D - 0.14D * smooth(show.after(t)));
        Vec3 at = placed(contact, FLICK_AT, palm, fingers, size).subtract(way.scale(back));
        Fingers joints = Fingers.curl(0.2F).toward(Fingers.COCKED, smooth(t / show.grab()));
        double snap = t - (grip.climax() - 0.8D);
        return new Hand(at, palm, fingers, size, snap <= 0.0D ? joints : joints.toward(Fingers.FLICKED, snap));
    }
}
