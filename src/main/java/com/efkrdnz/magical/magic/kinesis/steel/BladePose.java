package com.efkrdnz.magical.magic.kinesis.steel;

import net.minecraft.world.phys.Vec3;

/**
 * Where a hand of Swordhand is and how the weapon in it lies, in the wielder's own frame: x to their right, y up, z
 * the way they look, from the eye. The weapon grows to the size it hits at on the way out and is small again at
 * rest. At the tick a swing lands its point is at the end of its reach, straight ahead. Pure; {@code BladePoseTest}
 * pins it.
 *
 * @param blade  the way the point is, from the grip
 * @param edge   the way the edge is, square to it
 * @param hand   how big the hand is
 * @param length of the weapon from the grip, or of a bow from end to end
 * @param closed 0 an open hand, 1 a fist
 * @param held   whether the weapon is in it
 * @param weight 0 as it stands ready, 1 wholly in the motion
 */
public record BladePose(Vec3 at, Vec3 blade, Vec3 edge, double hand, double length, double closed, boolean held, double weight) {
    private static final Vec3 AHEAD = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final double LARGEST = 1.9D;
    /** Ticks a swing goes on past its blow, and then stays. */
    private static final double THROUGH = 1.6D;
    private static final double STAY = 0.8D;
    static final double FIST = 0.95D;
    private static final double OPEN = 0.15D;
    private static final double TAKEN = 9.0D;
    private static final double LIFTS = 5.0D;
    private static final double THROWN = 2.0D;
    /** How far a pole that is raised has grown, two that are crossed overhead, and two palms on an edge. */
    private static final double RAISED = 0.4D;
    private static final double HAILED = 0.35D;
    private static final double CLAPPED = 0.22D;
    /** Ticks a command is held out. */
    private static final double POINTS = 5.0D;

    /**
     * @param home  where the hand stands ready
     * @param rest  how big it is there
     * @param blade how long the weapon is at its full size
     * @param reach from the eye to its point when it lands
     * @param mark  where a blow on the ground falls
     * @param drawn how far a bow is drawn
     */
    public record Frame(Vec3 home, double rest, double blade, double reach, double total, Vec3 mark, double drawn) {}

    /** A swing round a pivot before the wielder: {@code across} is the way of +90 degrees, and it lands at {@code hits}. */
    record Arc(Vec3 across, double from, double hits, double to) {}

    record Key(Vec3 at, Vec3 blade, Vec3 edge) {
        Key toward(Key other, double u) {
            return new Key(at.lerp(other.at, u), turned(blade, other.blade, u), turned(edge, other.edge, u));
        }
    }

    public static BladePose of(Cut cut, WeaponKind kind, double t, Frame f, boolean rightHand) {
        double side = rightHand ? 1.0D : -1.0D;
        Key rest = rest(kind, f, side);
        return switch (cut) {
            case NONE -> made(rest, f, 0.0D, FIST, true);
            case TAKE -> take(rest, f, t, side);
            case RAISE -> made(rest.toward(raised(side), smooth(t / LIFTS)), f, RAISED * smooth(t / LIFTS), FIST, true);
            case HURL -> hurl(rest, f, t, side);
            case AIM -> made(rest.toward(aimed(kind, f, side), smooth(t / LIFTS)), f, smooth(t / LIFTS), FIST, true);
            case STRING -> made(rest.toward(string(kind, f, side), smooth(t / LIFTS)), f, 0.45D * smooth(t / LIFTS), 0.8D, false);
            case LOOSE -> loose(rest, kind, f, t, side);
            case HAIL -> made(rest.toward(hailed(side), smooth(t / LIFTS)), f, HAILED * smooth(t / LIFTS), FIST, true);
            case COMMAND -> command(rest, f, t, side);
            case GROW -> grown(rest, f, t, side);
            // Where these are is EdgePose's to say.
            case FINISH -> made(rest, f, 0.0D, FIST, true);
            // Where these are is the renderer's to say: on the blade, and under the other.
            case FALL, FOLLOW -> made(rest, f, 0.0D, FIST, false);
            case CATCH -> caught(rest, f, t, side);
            case LUNGE, THRUST -> thrust(rest, cut, f, t, side);
            case FLURRY -> t < cut.lands() + Cut.AGAIN * 0.5D ? swing(rest, cut, f, t, side, cut.lands(), arc(cut, f, side), null)
                    : swing(rest, cut, f, t, side, cut.lands() + Cut.AGAIN, second(side), at(second(side), second(side).from(), f, side));
            default -> swing(rest, cut, f, t, side, cut.lands(), arc(cut, f, side), null);
        };
    }

    /** How the weapon is carried between swings. */
    static Key rest(WeaponKind kind, Frame f, double side) {
        Vec3 blade = switch (kind) {
            case POLE -> new Vec3(side * 0.22D, 0.72D, 0.66D);
            case AXE, MACE -> new Vec3(side * 0.16D, 0.97D, 0.16D);
            case GREAT -> new Vec3(side * 0.42D, 0.86D, 0.3D);
            case TWIN -> new Vec3(-side * 0.15D, 0.6D, 0.78D);
            case BOW -> new Vec3(side * 0.2D, 0.95D, 0.25D);
            case CROSSBOW -> new Vec3(side * 0.6D, 0.6D, 0.5D);
            default -> new Vec3(side * 0.3D, 0.82D, 0.48D);
        };
        return new Key(f.home(), blade.normalize(), AHEAD.add(0.0D, -0.4D, 0.0D));
    }

    private static Arc arc(Cut cut, Frame f, double side) {
        return switch (cut) {
            case RISING -> new Arc(new Vec3(side * 0.35D, -1.0D, 0.0D).normalize(), 68.0D, 0.0D, -84.0D);
            case SWEEP -> new Arc(new Vec3(side, 0.08D, 0.0D).normalize(), 92.0D, 0.0D, -92.0D);
            case CHOP -> new Arc(new Vec3(side * 0.12D, 1.0D, 0.0D).normalize(), 96.0D, 0.0D, -40.0D);
            case FLURRY -> new Arc(new Vec3(side * 0.95D, 0.25D, 0.0D).normalize(), 62.0D, 0.0D, -56.0D);
            case SLAM -> {
                Vec3 way = f.mark() == null ? new Vec3(0.0D, -0.7D, 0.7D) : f.mark().subtract(pivot(f, side));
                double down = -Math.toDegrees(Math.atan2(-way.y, Math.max(0.3D, way.z)));
                yield new Arc(new Vec3(side * 0.1D, 1.0D, 0.0D).normalize(), 98.0D, Math.min(-12.0D, down), Math.min(-12.0D, down));
            }
            default -> new Arc(new Vec3(side * 0.92D, 0.38D, 0.0D).normalize(), 76.0D, 0.0D, -62.0D);
        };
    }

    /** The way back of a flurry. */
    private static Arc second(double side) {
        return new Arc(new Vec3(-side * 0.95D, 0.3D, 0.0D).normalize(), 56.0D, 0.0D, -66.0D);
    }

    private static Vec3 pivot(Frame f, double side) {
        // Far enough out that no part of a swing is at the eyes, and under them, or its flat would never be seen.
        return new Vec3(side * 0.05D * f.blade(), -0.22D - 0.035D * f.blade(), 0.85D + 0.14D * f.blade());
    }

    static Key at(Arc arc, double degrees, Frame f, double side) {
        double angle = Math.toRadians(degrees);
        Vec3 blade = AHEAD.scale(Math.cos(angle)).add(arc.across().scale(Math.sin(angle)));
        Vec3 moving = AHEAD.scale(Math.sin(angle)).subtract(arc.across().scale(Math.cos(angle)));
        Vec3 pivot = pivot(f, side);
        return new Key(pivot.add(blade.scale(Math.max(0.2D, f.reach() - f.blade() - pivot.z))), blade, moving);
    }

    private static BladePose swing(Key rest, Cut cut, Frame f, double t, double side, double lands, Arc arc, Key before) {
        double wound = Math.max(1.0D, lands - 1.7D);
        Key from = at(arc, arc.from(), f, side);
        if (before != null && t < wound) {
            return made(before, f, 1.0D, FIST, true);
        }
        if (t < wound) {
            double u = smooth(t / wound);
            return made(rest.toward(from, u), f, u, FIST, true);
        }
        if (t < lands) {
            double u = (t - wound) / (lands - wound);
            return made(at(arc, arc.from() + (arc.hits() - arc.from()) * u * u, f, side), f, 1.0D, FIST, true);
        }
        double stays = lands + THROUGH + (cut == Cut.SLAM ? 4.0D * STAY : STAY);
        if (t < stays) {
            double v = Math.min(1.0D, (t - lands) / THROUGH);
            return made(at(arc, arc.hits() + (arc.to() - arc.hits()) * v * (2.0D - v), f, side), f, 1.0D, FIST, true);
        }
        double u = smooth((t - stays) / Math.max(1.0D, f.total() - stays));
        return made(at(arc, arc.to(), f, side).toward(rest, u), f, 1.0D - u, FIST, true);
    }

    private static BladePose thrust(Key rest, Cut cut, Frame f, double t, double side) {
        Vec3 out = new Vec3(side, 0.0D, 0.0D);
        // Beside the eyes and under them: what there is of the weapon behind the hand is never at the lens.
        Vec3 from = new Vec3(side * 1.0D, -0.6D, 0.9D);
        Vec3 to = new Vec3(side * 0.6D, -0.5D, Math.max(0.9D, f.reach() - f.blade()));
        Vec3 point = new Vec3(0.0D, -0.05D, f.reach());
        Key back = new Key(from, point.subtract(from), out);
        Key far = new Key(to, point.subtract(to), out);
        double lands = cut.lands();
        double wound = lands * 0.5D;
        if (t < wound) {
            double u = smooth(t / wound);
            return made(rest.toward(back, u), f, 0.6D * u, FIST, true);
        }
        if (t < lands + THROUGH) {
            double u = Math.min(1.0D, (t - wound) / (lands - wound));
            return made(back.toward(far, u * u), f, 0.6D + 0.4D * u, FIST, true);
        }
        double u = smooth((t - lands - THROUGH) / Math.max(1.0D, f.total() - lands - THROUGH));
        return made(far.toward(rest, u), f, 1.0D - u, FIST, true);
    }

    /** From over the shoulder. */
    private static BladePose take(Key rest, Frame f, double t, double side) {
        Key behind = new Key(new Vec3(side * 0.7D, 0.45D, 0.1D), new Vec3(side * 0.25D, -0.5D, -0.83D).normalize(), UP);
        Key over = new Key(new Vec3(side * 0.95D, 0.35D, 0.75D), new Vec3(side * 0.25D, 0.95D, -0.15D).normalize(), AHEAD);
        double u = Math.max(0.0D, Math.min(1.0D, t / TAKEN));
        Key key = u < 0.5D ? behind.toward(over, smooth(u * 2.0D)) : over.toward(rest, smooth(u * 2.0D - 1.0D));
        return made(key, f, 0.35D * Math.sin(Math.PI * u), FIST, true);
    }

    private static Key raised(double side) {
        return new Key(new Vec3(side * 1.35D, 0.5D, 1.0D), new Vec3(-side * 0.1D, -0.02D, 1.0D).normalize(), new Vec3(side, 0.0D, 0.0D));
    }

    private static BladePose hurl(Key rest, Frame f, double t, double side) {
        Key from = raised(side);
        Key gone = new Key(new Vec3(side * 0.9D, 0.1D, 2.6D), AHEAD, new Vec3(side, 0.0D, 0.0D));
        if (t < THROWN) {
            return made(from.toward(gone, t / THROWN), f, RAISED + (0.7D - RAISED) * t / THROWN, FIST, true);
        }
        double u = smooth((t - THROWN) / Math.max(1.0D, f.total() - THROWN));
        return made(gone.toward(rest, u), f, 0.7D * (1.0D - u), OPEN, false);
    }

    private static Key hailed(double side) {
        return new Key(new Vec3(side * 0.75D, -0.28D, 2.0D), new Vec3(-side * 0.6D, 0.8D, 0.05D).normalize(), AHEAD);
    }

    /** One over the other on the grip of what they raise. */
    private static BladePose grown(Key rest, Frame f, double t, double side) {
        LongPose pose = LongPose.grown(t, f.drawn());
        double hand = LongPose.hand(f.drawn());
        double u = smooth(t / LIFTS);
        BladePose made = made(rest.toward(new Key(side > 0.0D ? pose.grip() : pose.second(hand), pose.blade(), pose.edge()), u), f, 0.0D, FIST, false);
        return new BladePose(made.at(), made.blade(), made.edge(), f.rest() + (hand - f.rest()) * u, made.length(), FIST, false, u);
    }

    private static BladePose command(Key rest, Frame f, double t, double side) {
        Key from = hailed(side);
        Key out = new Key(new Vec3(side * 1.05D, -0.62D, 2.1D), new Vec3(-side * 0.16D, 0.08D, 1.0D).normalize(), new Vec3(0.0D, -1.0D, 0.0D));
        double lands = Cut.COMMAND.lands();
        if (t < lands) {
            double u = t / lands;
            return made(from.toward(out, u * u), f, HAILED + (0.6D - HAILED) * u, FIST, true);
        }
        double u = smooth((t - lands - POINTS) / Math.max(1.0D, f.total() - lands - POINTS));
        return made(out.toward(rest, u), f, 0.6D * (1.0D - u), FIST, true);
    }

    /** The hands alone: what they hold hangs where it is at rest. */
    private static BladePose caught(Key rest, Frame f, double t, double side) {
        Vec3 up = new Vec3(0.0D, 0.82D, 0.57D);
        Key apart = new Key(GuestPose.PALMS.add(side * 0.95D, 0.1D, -0.1D), new Vec3(0.0D, -0.57D, 0.82D), up);
        Key shut = new Key(GuestPose.PALMS.add(side * 0.05D, 0.0D, 0.0D), new Vec3(0.0D, -0.57D, 0.82D), up);
        Key shoved = new Key(new Vec3(side * 0.34D, -0.05D, 2.5D), new Vec3(side, 0.0D, 0.0D), UP);
        double lands = Cut.CATCH.lands();
        if (t < lands) {
            double u = t / lands;
            Key on = u < 0.5D ? rest.toward(apart, smooth(u * 2.0D)) : apart.toward(shut, Math.pow(u * 2.0D - 1.0D, 2.0D));
            return made(on, f, CLAPPED * u, OPEN * 0.3D, false);
        }
        double shake = t < GuestPose.HELD ? 0.02D * Math.sin(t * 4.1D) * (GuestPose.HELD - t) / GuestPose.HELD : 0.0D;
        if (t < GuestPose.HELD) {
            return made(new Key(shut.at().add(0.0D, shake, 0.0D), shut.blade(), shut.edge()), f, CLAPPED, OPEN * 0.3D, false);
        }
        double pushed = GuestPose.HELD + 2.0D;
        if (t < pushed) {
            double u = (t - GuestPose.HELD) / 2.0D;
            return made(shut.toward(shoved, u * (2.0D - u)), f, CLAPPED, OPEN * 0.3D, false);
        }
        double u = smooth((t - pushed - 2.0D) / Math.max(1.0D, f.total() - pushed - 2.0D));
        return made(shoved.toward(rest, u), f, CLAPPED * (1.0D - u), OPEN + (FIST - OPEN) * u, false);
    }

    /** Out ahead of the wielder, on its own side. */
    private static Vec3 bow(WeaponKind kind, Frame f, double side) {
        // A crossbow lies flat: it is held low enough for its back to be seen.
        double low = kind == WeaponKind.CROSSBOW ? -0.5D - 0.16D * f.blade() : -0.12D;
        return new Vec3(side * (kind == WeaponKind.CROSSBOW ? 0.25D : 0.35D + 0.1D * f.blade()), low, 1.7D + 0.4D * f.blade());
    }

    private static Key aimed(WeaponKind kind, Frame f, double side) {
        Vec3 along = kind == WeaponKind.CROSSBOW ? new Vec3(side, 0.06D, 0.0D) : new Vec3(side * 0.14D, 1.0D, 0.0D);
        return new Key(bow(kind, f, side), along.normalize(), AHEAD);
    }

    /** How far behind a bow its string is, drawn so far. */
    public static double string(Frame f) {
        return 0.12D * f.blade() * (0.4D + 1.6D * f.drawn());
    }

    private static Key string(WeaponKind kind, Frame f, double side) {
        // The bow is in the other hand.
        return new Key(bow(kind, f, -side).add(0.0D, 0.0D, -string(f) - 0.1D), aimed(kind, f, -side).blade(), AHEAD);
    }

    private static BladePose loose(Key rest, WeaponKind kind, Frame f, double t, double side) {
        double u = smooth((t - 3.0D) / Math.max(1.0D, f.total() - 3.0D));
        double kick = t < 3.0D ? 0.12D * f.blade() * Math.sin(Math.PI * t / 3.0D) : 0.0D;
        Key key = aimed(kind, f, side);
        return made(new Key(key.at().add(0.0D, 0.0D, -kick), key.blade(), key.edge()).toward(rest, u), f, 1.0D - u, FIST, true);
    }

    static BladePose made(Key key, Frame f, double weight, double closed, boolean held) {
        Vec3 blade = unit(key.blade(), AHEAD);
        Vec3 edge = key.edge().subtract(blade.scale(key.edge().dot(blade)));
        edge = edge.lengthSqr() < 1.0E-6D ? unit(blade.cross(new Vec3(1.0D, 0.0D, 0.0D)), UP) : edge.normalize();
        double small = small(f);
        double hand = Math.max(f.rest(), Math.min(LARGEST, 0.26D * f.blade()));
        return new BladePose(key.at(), blade, edge, f.rest() + (hand - f.rest()) * weight, small + (f.blade() - small) * weight, closed, held, weight);
    }

    /** How long the weapon is at rest. */
    static double small(Frame f) {
        return Math.min(f.blade(), 0.95D + 0.11D * f.blade());
    }

    /** Round from one way to another, not through the middle: two that are opposite go by way of up. */
    private static Vec3 turned(Vec3 a, Vec3 b, double u) {
        Vec3 from = unit(a, AHEAD);
        Vec3 to = unit(b, AHEAD);
        double dot = from.dot(to);
        if (dot < -0.97D) {
            return u < 0.5D ? turned(from, UP, u * 2.0D) : turned(UP, to, u * 2.0D - 1.0D);
        }
        if (dot > 0.9995D) {
            return unit(from.lerp(to, u), AHEAD);
        }
        double angle = Math.acos(dot);
        return from.scale(Math.sin((1.0D - u) * angle) / Math.sin(angle)).add(to.scale(Math.sin(u * angle) / Math.sin(angle)));
    }

    private static Vec3 unit(Vec3 way, Vec3 otherwise) {
        return way.lengthSqr() < 1.0E-8D ? otherwise : way.normalize();
    }

    static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}
