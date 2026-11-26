package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.phys.Vec3;

/**
 * Where the ready hands stand and how they are turned. The turning of the frame may lag; the place
 * never does, so a wielder cannot walk out from between them. Pure; {@code ReadyPoseTest} pins it.
 *
 * @param palm    where the palm faces
 * @param fingers where the fingers point
 * @param curl    0 an open hand, 1 a fist
 */
public record ReadyPose(Vec3 palm, Vec3 fingers, float curl) {
    /** Half-life, in ticks, of the lag of the frame. */
    public static final double LAG = 2.4D;
    /** How far a hand is kept off what it would otherwise be inside of. */
    public static final double CLEARANCE = 0.22D;
    /** How far a hand goes out to meet something. */
    public static final double REACH = 1.5D;
    private static final double OUT = 0.95D;
    private static final double AHEAD = 0.4D;
    private static final double SHOULDER_OUT = 0.3D;
    private static final double HELD_OUT = 0.85D;
    private static final double HELD_AHEAD = 1.15D;
    private static final double HEIGHT = 0.74D;
    /** In the wielder's own view: low, at the two edges. */
    private static final double OWN_OUT = 1.02D;
    private static final double OWN_AHEAD = 1.35D;
    private static final double OWN_DOWN = 0.62D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    /** The way a yaw faces, level. */
    public static Vec3 ahead(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
    }

    /** The wielder's right at this yaw. */
    public static Vec3 right(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.cos(angle), 0.0D, -Math.sin(angle));
    }

    /** The post of a hand beside a body this tall. */
    public static Vec3 post(Vec3 feet, double height, float yaw, boolean rightHand) {
        return shoulder(feet, height, yaw, rightHand)
                .add(right(yaw).scale(side(rightHand) * (OUT - SHOULDER_OUT))).add(ahead(yaw).scale(AHEAD));
    }

    /** Where a palm holds what it caught: farther forward, where its wielder sees it. */
    public static Vec3 palm(Vec3 feet, double height, float yaw, boolean rightHand) {
        return shoulder(feet, height, yaw, rightHand)
                .add(right(yaw).scale(side(rightHand) * (HELD_OUT - SHOULDER_OUT))).add(ahead(yaw).scale(HELD_AHEAD));
    }

    /** Where the reach to a post is measured from. */
    public static Vec3 shoulder(Vec3 feet, double height, float yaw, boolean rightHand) {
        return feet.add(0.0D, height * HEIGHT, 0.0D).add(right(yaw).scale(side(rightHand) * SHOULDER_OUT));
    }

    /** The post in the wielder's own first-person view. */
    public static Vec3 ownPost(Vec3 eye, float yaw, float pitch, boolean rightHand) {
        Vec3 look = look(yaw, pitch);
        Vec3 up = right(yaw).cross(look);
        return eye.add(look.scale(OWN_AHEAD)).add(right(yaw).scale(side(rightHand) * OWN_OUT)).subtract(up.scale(OWN_DOWN));
    }

    public static Vec3 look(float yaw, float pitch) {
        double down = Math.toRadians(pitch);
        return ahead(yaw).scale(Math.cos(down)).subtract(0.0D, Math.sin(down), 0.0D);
    }

    /** A hand wanting to be {@code post} blocks from the shoulder, with this much clear before something is hit. */
    public static Vec3 pulledIn(Vec3 shoulder, Vec3 post, double clear) {
        Vec3 way = post.subtract(shoulder);
        double wanted = way.length();
        if (wanted < 1.0E-4D || clear >= wanted) {
            return post;
        }
        return shoulder.add(way.scale(Math.max(0.0D, clear - CLEARANCE) / wanted));
    }

    /** Where a hand meets something {@code from} there: as far off as it reaches, and never at the lens. */
    public static Vec3 meeting(Vec3 centre, Vec3 from) {
        Vec3 way = from.subtract(centre);
        double far = way.length();
        return far < 1.0E-4D ? centre.add(0.0D, 0.0D, REACH) : centre.add(way.scale(REACH / far));
    }

    /** Whether something there is on the wielder's right hand. */
    public static boolean onRight(Vec3 centre, float yaw, Vec3 from) {
        return from.subtract(centre).dot(right(yaw)) >= 0.0D;
    }

    /** How a hand is turned in a stance; {@code look} is the way the frame looks. */
    public static ReadyPose of(HandStance stance, Vec3 look, float yaw, boolean rightHand) {
        Vec3 inward = right(yaw).scale(-side(rightHand));
        return switch (stance) {
            case BRAWL -> new ReadyPose(inward.add(look.scale(-0.35D)).normalize(), UP.add(look.scale(0.5D)), 0.9F);
            case GUARD -> new ReadyPose(look.add(inward.scale(0.35D)).normalize(), UP.add(inward.scale(0.12D)), 0.12F);
            case SKY -> new ReadyPose(UP.add(inward.scale(0.25D)).normalize(), look.subtract(inward.scale(0.3D)), 0.2F);
            // Open a little and pointing ahead, as hands about to take hold of an edge are.
            case REND -> new ReadyPose(inward.add(UP.scale(-0.3D)).normalize(), look.add(UP.scale(0.15D)), 0.35F);
            // Palm up and half open, as hands asking for something are.
            case REAP -> new ReadyPose(UP.scale(0.75D).add(inward.scale(0.55D)).normalize(), look.add(inward.scale(0.2D)), 0.42F);
            // Upright and loose, palm to palm, as hands about to clap are.
            case RESOUND -> new ReadyPose(inward.add(look.scale(0.2D)).normalize(), UP.add(look.scale(0.35D)), 0.22F);
            // Round a grip, the edge ahead and the point up and out.
            case SWORDHAND -> new ReadyPose(inward, look.add(UP.scale(0.3D)), 0.9F);
            // Palm down and reaching, as hands over a puppet are.
            case PUPPETEER -> new ReadyPose(UP.scale(-0.9D).add(inward.scale(0.4D)).normalize(), look.add(UP.scale(0.28D)), 0.2F);
        };
    }

    private static double side(boolean rightHand) {
        return rightHand ? 1.0D : -1.0D;
    }
}
