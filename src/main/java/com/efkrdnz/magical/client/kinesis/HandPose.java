package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;

/**
 * How the ghost hands are set round what they hold, so the Hold can be read off the hands. Pure.
 *
 * @param curl    0 an open hand, 1 a fist
 * @param gap     how far the palm stands off, as a share of the width of what is held
 * @param twist   how far the hand is turned about its palm, in radians; the other hand turns the other way
 * @param tremble how hard it shakes, as a share of its size
 */
record HandPose(float curl, float gap, float twist, float tremble) {
    private static final float CLENCH_TICKS = 20.0F;
    private static final float KNOCK_APART = 7.0F;

    /** At rest, with nothing at work. */
    static HandPose of(KinesisHold hold) {
        return switch (hold) {
            case CAST -> new HandPose(0.16F, 0.55F, 0.0F, 0.0F);
            case WRING -> new HandPose(0.50F, 0.48F, 0.75F, 0.0F);
            case CRUSH -> new HandPose(0.42F, 0.50F, 0.0F, 0.0F);
            case DRAIN -> new HandPose(0.22F, 0.68F, -0.35F, 0.0F);
            case RAM -> new HandPose(0.92F, 0.62F, 0.0F, 0.0F);
            case REND -> new HandPose(0.06F, 0.58F, -0.15F, 0.0F);
            case REAP -> new HandPose(0.34F, 0.60F, 0.3F, 0.0F);
            case RESOUND -> new HandPose(0.14F, 0.60F, 0.0F, 0.0F);
            case SWORDHAND -> new HandPose(0.58F, 0.46F, 0.5F, 0.0F);
            case PUPPET -> new HandPose(0.30F, 0.52F, -0.45F, 0.0F);
        };
    }

    /** {@code t} ticks into a phase. */
    static HandPose of(KinesisHold hold, Phase phase, float t) {
        HandPose rest = of(hold);
        return switch (phase) {
            case CLENCH -> {
                float squeeze = Math.min(1.0F, t / CLENCH_TICKS);
                yield new HandPose(0.42F + 0.435F * squeeze, 0.50F - 0.22F * squeeze, 0.0F, 0.02F * squeeze);
            }
            case WHIRL -> new HandPose(0.78F, 0.45F, 0.0F, 0.0F);
            case SHAKE -> new HandPose(0.62F, 0.44F, 0.75F + 0.5F * (float) Math.sin(t * 1.9F), 0.05F);
            case DRINK_LIFE, DRINK_MANA -> new HandPose(0.30F + 0.10F * (float) Math.sin(t * 0.5F), 0.66F, -0.35F, 0.008F);
            case KNOCK -> new HandPose(0.92F, t < KNOCK_APART ? 0.8F : 0.42F, 0.0F, 0.0F);
            case BATTER -> new HandPose(0.95F, 0.5F, 0.0F, 0.0F);
            // Kneaded: the hands go round it against each other, and in.
            case ANIMATE -> new HandPose(0.42F + 0.1F * (float) Math.sin(t * 0.8F), 0.58F - 0.2F * Math.min(1.0F, t / 30.0F), 0.3F + 0.9F * (float) Math.sin(t * 0.45F), 0.015F);
            case EXCHANGE -> new HandPose(0.5F, 0.55F, 0.3F, 0.02F * Math.min(1.0F, t / 8.0F));
            default -> rest;
        };
    }
}
