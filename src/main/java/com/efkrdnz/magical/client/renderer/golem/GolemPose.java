package com.efkrdnz.magical.client.renderer.golem;

/**
 * Where a golem's bones turn, worked out from what it is doing. Pure: no Minecraft in it, so
 * {@code GolemPoseTest} pins every gesture on exact angles.
 *
 * <p>Angles are radians in the model's own space, vanilla's convention (a negative x turn lifts an
 * arm forward and up): the renderer adds them to each bone's rest pose from the export, so a model
 * whose arms already hang forward keeps them there. What is done to a bone is the whole contract
 * with the model; the bone names are in {@link GolemRenderer}.
 *
 * <p>Gestures, in the order they override each other:
 * <ul>
 *   <li><b>walk</b>: legs swing against each other and the arms against the legs, by stride;
 *   <li><b>blow</b>: both arms come down from over the shoulders, an iron golem's swing;
 *   <li><b>cast</b>: both arms reach forward and a little apart while the bolts gather;
 *   <li><b>slam</b>: the arms rise over the head through the windup and come down in its last
 *       {@link #STRIKE} of it, the body pitching forward into the ground it hits.
 * </ul>
 */
public final class GolemPose {
    /** The last share of a slam's windup in which the arms come down. */
    public static final float STRIKE = 0.2F;
    /** Arms over the head at the height of a slam. */
    public static final float RAISED = -2.75F;
    /** Arms brought down past the hips at the end of a slam. */
    public static final float STRUCK = 0.35F;
    /** Arms reaching forward in a cast. */
    public static final float REACH = -1.35F;
    /** A blow: the arms peak over the shoulders a third of the way through, then come down past the hips. */
    public static final float BLOW_PEAK = 0.33F;
    public static final float BLOW_HIGH = -2.0F;
    public static final float BLOW_LOW = 0.4F;
    /** How far a slam pitches the body forward. */
    public static final float LUNGE = 0.32F;

    public float headX;
    public float headY;
    public float bodyX;
    public float armRightX;
    public float armLeftX;
    public float armRightZ;
    public float armLeftZ;
    public float legRightX;
    public float legLeftX;
    /** 0..1 how brightly the runes burn: a resting pulse, all of it at a slam's height or a cast. */
    public float glow;

    /**
     * @param walkPos   the walk animation's position
     * @param walkSpeed its speed, 0..1
     * @param headYaw   the head's turn from the body, degrees
     * @param headPitch the head's pitch, degrees
     * @param blow      0..1 through a blow, 0 when there is none
     * @param cast      0..1 through a cast's gathering, 0 when there is none
     * @param slam      0..1 through a slam's windup, 0 when there is none
     * @param age       ticks, for the resting pulse
     */
    public GolemPose set(float walkPos, float walkSpeed, float headYaw, float headPitch, float blow, float cast, float slam, float age) {
        headY = (float) Math.toRadians(headYaw);
        headX = (float) Math.toRadians(headPitch);
        float swing = (float) Math.cos(walkPos * 0.6662F) * 1.1F * Math.min(1.0F, walkSpeed);
        legRightX = swing;
        legLeftX = -swing;
        armRightX = -swing * 0.8F;
        armLeftX = swing * 0.8F;
        armRightZ = 0.0F;
        armLeftZ = 0.0F;
        bodyX = 0.0F;
        glow = 0.6F + 0.15F * (float) Math.sin(age * 0.12F);
        if (blow > 0.0F) {
            // Over the shoulders for the first third, then down through the target to the hips.
            float down = blow < BLOW_PEAK
                    ? lerp(0.0F, BLOW_HIGH, smooth(blow / BLOW_PEAK))
                    : lerp(BLOW_HIGH, BLOW_LOW, smooth((blow - BLOW_PEAK) / (1.0F - BLOW_PEAK)));
            armRightX = down;
            armLeftX = down;
        }
        if (cast > 0.0F) {
            float k = smooth(Math.min(1.0F, cast * 1.6F));
            armRightX = lerp(armRightX, REACH, k);
            armLeftX = lerp(armLeftX, REACH, k);
            armRightZ = 0.25F * k;
            armLeftZ = -0.25F * k;
            glow = Math.max(glow, 0.6F + 0.4F * k);
        }
        if (slam > 0.0F) {
            float raiseEnd = 1.0F - STRIKE;
            float arms;
            if (slam < raiseEnd) {
                float k = smooth(slam / raiseEnd);
                arms = lerp(armRightX, RAISED, k);
                bodyX = -0.12F * k;
                glow = Math.max(glow, 0.6F + 0.4F * k);
            } else {
                float k = smooth((slam - raiseEnd) / STRIKE);
                arms = lerp(RAISED, STRUCK, k);
                bodyX = lerp(-0.12F, LUNGE, k);
                glow = 1.0F;
            }
            armRightX = arms;
            armLeftX = arms;
            armRightZ = 0.15F;
            armLeftZ = -0.15F;
            legRightX = 0.0F;
            legLeftX = 0.0F;
        }
        return this;
    }

    static float smooth(float x) {
        float t = Math.max(0.0F, Math.min(1.0F, x));
        return t * t * (3.0F - 2.0F * t);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
