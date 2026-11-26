package com.efkrdnz.magical.magic.kinesis.puppet;

import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/**
 * Where every part of the Great Puppet is, and where its twelve strings run, at a moment: asked by the server for where
 * a fist lands and where a string can be cut, and by the client for what it draws. Everything is in the plan's own
 * frame, +x to its left, +z ahead, y up from its soles; {@link #world} turns it to the world. Pure; {@code GiantPoseTest}.
 */
public record GiantPose(Map<Part, Limb> limbs, double lean, double sink) {
    /** A part's joint, and where its length now points. */
    public record Limb(Vec3 pivot, Vec3 dir, double length) {
        public Vec3 along(double share) {
            return pivot.add(dir.scale(length * share));
        }
    }

    /** One of its strings, from a finger of a hand in the sky to the part it holds. */
    public record Thread(int index, Part part, boolean leftHand, Vec3 top, Vec3 bottom) {}

    public enum Action {
        NONE(0, 0), SLAM_LEFT(18, 9), SLAM_RIGHT(18, 9), GRAB_LEFT(0, 6), GRAB_RIGHT(0, 6), THROW_LEFT(10, 5), THROW_RIGHT(10, 5),
        STAMP(20, 10), FALL(30, 22);

        private final int ticks;
        private final int lands;

        Action(int ticks, int lands) {
            this.ticks = ticks;
            this.lands = lands;
        }

        /** Ticks it takes; 0 is for as long as the button is down. */
        public int ticks() {
            return ticks;
        }

        public int lands() {
            return lands;
        }

        /** Of the left hand, or of the right, or of neither. */
        public int side() {
            return switch (this) {
                case SLAM_LEFT, GRAB_LEFT, THROW_LEFT -> 1;
                case SLAM_RIGHT, GRAB_RIGHT, THROW_RIGHT -> -1;
                default -> 0;
            };
        }
    }

    /**
     * What it is doing.
     *
     * @param rise   0 as it begins to come up, 1 stood
     * @param stride how far into a step, in radians, and {@code striding} how much it is walking at all
     * @param reach  where the arm acting reaches to, in its own frame; null for nothing in particular
     * @param cut    a bit for each of the twelve strings that is gone
     */
    public record Frame(double age, double rise, double stride, double striding, Action action, double actionAge, Vec3 reach, int cut) {}

    public static final int THREADS = 12;
    /** How high over its head the hands in the sky are, and how long each of them is. */
    public static final double SKY = 10.0D;
    public static final double HAND = 14.0D;
    private static final Vec3 DOWN = new Vec3(0.0D, -1.0D, 0.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    /** Which part each string is in, and where along it. */
    private static final Part[] PART = {Part.HEAD, Part.TRUNK, Part.LEFT_ARM, Part.LEFT_ARM, Part.LEFT_ARM, Part.RIGHT_ARM, Part.RIGHT_ARM,
            Part.RIGHT_ARM, Part.LEFT_LEG, Part.LEFT_LEG, Part.RIGHT_LEG, Part.RIGHT_LEG};
    private static final double[] ALONG = {1.0D, 1.0D, 0.15D, 0.55D, 0.95D, 0.15D, 0.55D, 0.95D, 0.45D, 0.95D, 0.45D, 0.95D};

    /** The box each part fills, measured once of a plan: low corner and size. */
    public record Box(double x0, double y0, double z0, double x1, double y1, double z1) {
        double midX() {
            return (x0 + x1) * 0.5D;
        }

        double midZ() {
            return (z0 + z1) * 0.5D;
        }
    }

    public static Map<Part, Box> boxes(GolemPlan plan) {
        Map<Part, Box> boxes = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE;
            double x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
            for (Cell cell : plan.cells()) {
                if (cell.part() == part) {
                    x0 = Math.min(x0, cell.x());
                    y0 = Math.min(y0, cell.y());
                    z0 = Math.min(z0, cell.z());
                    x1 = Math.max(x1, cell.x() + 1.0D);
                    y1 = Math.max(y1, cell.y() + 1.0D);
                    z1 = Math.max(z1, cell.z() + 1.0D);
                }
            }
            if (x1 > x0) {
                boxes.put(part, new Box(x0, y0, z0, x1, y1, z1));
            }
        }
        return boxes;
    }

    /** The arm on its left, +x, or on its right. */
    public static Part arm(Map<Part, Box> boxes, boolean left) {
        Box a = boxes.get(Part.LEFT_ARM);
        Box b = boxes.get(Part.RIGHT_ARM);
        if (a == null || b == null) {
            return left ? Part.LEFT_ARM : Part.RIGHT_ARM;
        }
        boolean aIsLeft = a.midX() > b.midX();
        return left == aIsLeft ? Part.LEFT_ARM : Part.RIGHT_ARM;
    }

    /** Whether every string of a part is gone, so that it hangs. */
    public static boolean hangs(Part part, int cut) {
        boolean any = false;
        for (int i = 0; i < THREADS; i++) {
            if (PART[i] == part) {
                any = true;
                if ((cut & 1 << i) == 0) {
                    return false;
                }
            }
        }
        return any;
    }

    /** Whether it has come down: eight strings gone, or both the head's and the trunk's. */
    public static boolean fallen(int cut) {
        return Integer.bitCount(cut & (1 << THREADS) - 1) >= 8 || (cut & 1) != 0 && (cut & 2) != 0;
    }

    public static GiantPose of(Map<Part, Box> boxes, Frame frame) {
        Map<Part, Limb> limbs = new EnumMap<>(Part.class);
        double rise = clamp(frame.rise());
        double crouch = 1.0D - smooth(rise);
        double step = Math.sin(frame.stride()) * 0.45D * frame.striding();
        double bob = Math.sin(frame.age() * 0.07D) * 0.04D;
        for (Map.Entry<Part, Box> entry : boxes.entrySet()) {
            Part part = entry.getKey();
            Box box = entry.getValue();
            boolean hangs = hangs(part, frame.cut());
            Vec3 pivot;
            Vec3 dir;
            double length;
            switch (part) {
                case HEAD -> {
                    pivot = new Vec3(box.midX(), box.y0(), box.midZ());
                    dir = hangs ? new Vec3(0.0D, 0.55D, 0.8D) : new Vec3(0.0D, 1.0D, 0.25D * crouch);
                    length = box.y1() - box.y0();
                }
                case TRUNK -> {
                    pivot = new Vec3(box.midX(), box.y0(), box.midZ());
                    dir = new Vec3(0.0D, 1.0D, 0.3D * crouch + (hangs ? 0.45D : 0.0D));
                    length = box.y1() - box.y0();
                }
                case LEFT_LEG, RIGHT_LEG -> {
                    pivot = new Vec3(box.midX(), box.y1(), box.midZ());
                    double sign = (part == Part.LEFT_LEG) == (box.midX() > 0.0D) ? 1.0D : -1.0D;
                    double kick = frame.action() == Action.STAMP && box.midX() < 0.0D ? stamp(frame.actionAge()) : 0.0D;
                    dir = hangs ? new Vec3(0.0D, -1.0D, 0.1D) : new Vec3(0.0D, -1.0D, sign * step + 0.7D * crouch + kick);
                    length = box.y1() - box.y0();
                }
                default -> {
                    pivot = new Vec3(box.midX(), box.y1(), box.midZ());
                    boolean onLeft = box.midX() > 0.0D;
                    dir = hangs ? new Vec3(onLeft ? 0.05D : -0.05D, -1.0D, 0.0D)
                            : arm(frame, onLeft, pivot, new Vec3(onLeft ? 0.12D : -0.12D, -1.0D, -0.6D * step + bob));
                    length = box.y1() - box.y0();
                }
            }
            limbs.put(part, new Limb(pivot, dir.normalize(), length));
        }
        double lean = frame.action() == Action.FALL ? Math.PI * 0.5D * smooth(frame.actionAge() / frame.action().lands()) : 0.0D;
        double sink = 0.25D * crouch;
        return new GiantPose(limbs, lean, sink);
    }

    private static double stamp(double age) {
        if (age < 8.0D) {
            return 1.4D * smooth(age / 8.0D);
        }
        return 1.4D * (1.0D - smooth((age - 8.0D) / 2.0D));
    }

    /** An arm: hanging on its strings, or doing what it was told. */
    private static Vec3 arm(Frame frame, boolean onLeft, Vec3 pivot, Vec3 rest) {
        Action action = frame.action();
        if (action.side() == 0 || action.side() > 0 != onLeft) {
            return action == Action.FALL ? new Vec3(0.0D, 0.2D, 1.0D) : rest;
        }
        Vec3 to = frame.reach() == null ? new Vec3(0.0D, -0.4D, 1.0D) : frame.reach().subtract(pivot);
        to = to.lengthSqr() < 1.0E-6D ? rest : to.normalize();
        double t = frame.actionAge();
        Vec3 raised = new Vec3(onLeft ? 0.1D : -0.1D, 0.9D, -0.35D).normalize();
        return switch (action) {
            case SLAM_LEFT, SLAM_RIGHT -> t < 6.0D ? lerp(rest, raised, smooth(t / 6.0D))
                    : t < action.lands() ? lerp(raised, to, smooth((t - 6.0D) / (action.lands() - 6.0D)))
                    : lerp(to, rest, smooth((t - action.lands() - 4.0D) / 5.0D));
            case GRAB_LEFT, GRAB_RIGHT -> lerp(rest, to, smooth(t / action.lands()));
            case THROW_LEFT, THROW_RIGHT -> lerp(to, new Vec3(0.0D, 0.6D, 1.0D).normalize(), smooth(t / action.lands()));
            default -> rest;
        };
    }

    /** Which way a part points as it was built: the head and the trunk up from their joints, the limbs down. */
    public static Vec3 rest(Part part) {
        return part == Part.HEAD || part == Part.TRUNK ? UP : DOWN;
    }

    /** Where a point of a part, as it was built, is now, in its own frame. */
    public Vec3 place(Part part, Vec3 built) {
        Limb limb = limbs.get(part);
        if (limb == null) {
            return leant(built);
        }
        return leant(limb.pivot().add(turned(rest(part), limb.dir(), built.subtract(limb.pivot()))));
    }

    /** {@code v} turned as {@code from} is turned to {@code to}, both of them unit. */
    public static Vec3 turned(Vec3 from, Vec3 to, Vec3 v) {
        Vec3 axis = from.cross(to);
        double sin = axis.length();
        double cos = from.dot(to);
        if (sin < 1.0E-9D) {
            // Already so, or the other way: half a turn about x.
            return cos > 0.0D ? v : new Vec3(v.x, -v.y, -v.z);
        }
        Vec3 k = axis.scale(1.0D / sin);
        return v.scale(cos).add(k.cross(v).scale(sin)).add(k.scale(k.dot(v) * (1.0D - cos)));
    }

    /** Where a fist is, in its own frame. */
    public Vec3 fist(Part arm) {
        Limb limb = limbs.get(arm);
        return limb == null ? Vec3.ZERO : leant(limb.along(1.0D));
    }

    /** Its strings, those that are left, in its own frame. */
    public List<Thread> threads(Map<Part, Box> boxes, Frame frame, double tall) {
        List<Thread> threads = new ArrayList<>(THREADS);
        for (int i = 0; i < THREADS; i++) {
            if ((frame.cut() & 1 << i) != 0) {
                continue;
            }
            Limb limb = limbs.get(PART[i]);
            if (limb == null) {
                continue;
            }
            Vec3 bottom = leant(limb.along(ALONG[i]));
            Box box = boxes.get(PART[i]);
            boolean leftHand = PART[i] == Part.HEAD ? false : PART[i] == Part.TRUNK || box.midX() > 0.0D;
            threads.add(new Thread(i, PART[i], leftHand, finger(leftHand, i % 5, frame, tall), bottom));
        }
        return threads;
    }

    /** Where the wrist of a hand in the sky is, and so where its fingers are. */
    public static Vec3 hand(boolean left, Frame frame, double tall) {
        double pull = frame.action().side() == (left ? 1 : -1) ? Math.sin(Math.PI * clamp(frame.actionAge() / Math.max(1, frame.action().lands()))) * 2.5D : 0.0D;
        double sway = Math.sin(frame.age() * 0.05D + (left ? 0.0D : 1.3D)) * 0.6D;
        double up = tall + SKY + HAND * 0.5D - (1.0D - smooth(clamp(frame.rise()))) * 6.0D;
        return new Vec3((left ? 1.0D : -1.0D) * (HAND * 0.45D + sway), up + pull, sway * 0.5D);
    }

    private static Vec3 finger(boolean left, int finger, Frame frame, double tall) {
        Vec3 wrist = hand(left, frame, tall);
        double across = (finger - 2.0D) * HAND * 0.1D * (left ? 1.0D : -1.0D);
        return wrist.add(across, -HAND * 0.45D, 0.0D);
    }

    /** Fallen forward about its soles, as far as it has gone, and sunk as it crouches coming up. */
    public Vec3 leant(Vec3 local) {
        double c = Math.cos(lean);
        double s = Math.sin(lean);
        double y = local.y * c - local.z * s;
        double z = local.y * s + local.z * c;
        return new Vec3(local.x, y - sink * 4.0D, z);
    }

    /** From its own frame to the world, about where it stands, turned as it faces. */
    public static Vec3 world(Vec3 local, Vec3 at, float yawDegrees) {
        return at.add(local.yRot((float) Math.toRadians(-yawDegrees)));
    }

    /** From the world to its own frame. */
    public static Vec3 local(Vec3 world, Vec3 at, float yawDegrees) {
        return world.subtract(at).yRot((float) Math.toRadians(yawDegrees));
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double u) {
        return a.lerp(b, clamp(u));
    }

    private static double clamp(double u) {
        return Math.max(0.0D, Math.min(1.0D, u));
    }

    private static double smooth(double u) {
        double v = clamp(u);
        return v * v * (3.0D - 2.0D * v);
    }
}
