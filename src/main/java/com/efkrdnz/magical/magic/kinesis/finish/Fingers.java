package com.efkrdnz.magical.magic.kinesis.finish;

/**
 * The joints of a ghost hand, in radians of bend toward the palm: every finger by itself, forefinger to little finger, and
 * the thumb ({@code thumbOut} away from the hand). Pure.
 */
public record Fingers(float index, float indexTip, float middle, float middleTip, float ring, float ringTip, float little, float littleTip,
        float thumbOut, float thumb, float thumbTip) {
    /** The three after the forefinger all alike. */
    public Fingers(float index, float indexTip, float others, float othersTip, float thumbOut, float thumb, float thumbTip) {
        this(index, indexTip, others, othersTip, others, othersTip, others, othersTip, thumbOut, thumb, thumbTip);
    }

    /** The index curled behind the thumb. */
    public static final Fingers COCKED = new Fingers(1.05F, 1.75F, 1.25F, 1.35F, -0.2F, 1.05F, 0.9F);
    /** And let go. */
    public static final Fingers FLICKED = new Fingers(0.05F, 0.05F, 1.0F, 1.1F, 0.5F, 0.3F, 0.2F);
    public static final Fingers PINCH = new Fingers(0.6F, 1.15F, 0.18F, 0.22F, 0.02F, 1.2F, 0.3F);
    /** Nothing left between them. */
    public static final Fingers PINCH_SHUT = new Fingers(0.95F, 1.35F, 0.2F, 0.25F, 0.02F, 1.0F, 0.75F);
    public static final Fingers PINCH_OPEN = new Fingers(0.25F, 0.5F, 0.12F, 0.15F, 0.25F, 0.75F, 0.15F);
    /** The thumb against the fingers. */
    public static final Fingers SNAP_READY = new Fingers(0.85F, 0.95F, 1.35F, 1.5F, -0.36F, 0.85F, 0.2F);
    /** And past them. */
    public static final Fingers SNAPPED = new Fingers(0.08F, 0.1F, 1.6F, 1.75F, 0.3F, 0.3F, 0.1F);
    /** One of them up. */
    public static final Fingers POINTED = new Fingers(0.05F, 0.05F, 1.5F, 1.65F, -0.15F, 1.1F, 0.8F);
    /** Every finger crooked, the palm still open. */
    public static final Fingers CLAWED = new Fingers(0.35F, 1.1F, 0.35F, 1.1F, 0.75F, 0.5F, 0.6F);

    /** Flat and straight, the thumb in: the edge of it is a blade. */
    public static final Fingers KNIFE = new Fingers(0.04F, 0.04F, 0.06F, 0.05F, -0.25F, 0.55F, 0.35F);
    /** Four fingers straight and close, a little bent at the tips, the thumb along the first. */
    public static final Fingers SPEAR = new Fingers(0.02F, 0.12F, 0.04F, 0.14F, -0.35F, 0.25F, 0.15F);

    /** The old single curl: 0 an open hand, 1 a fist. */
    public static Fingers curl(float curl) {
        return new Fingers(0.08F + 1.45F * curl, 0.10F + 1.55F * curl, 0.08F + 1.45F * curl, 0.10F + 1.55F * curl,
                0.85F * (1.0F - 0.55F * curl), 0.15F + 0.95F * curl, 0.10F + 0.8F * curl);
    }

    public Fingers toward(Fingers to, double t) {
        float u = (float) Math.max(0.0D, Math.min(1.0D, t));
        return new Fingers(mix(index, to.index, u), mix(indexTip, to.indexTip, u), mix(middle, to.middle, u), mix(middleTip, to.middleTip, u),
                mix(ring, to.ring, u), mix(ringTip, to.ringTip, u), mix(little, to.little, u), mix(littleTip, to.littleTip, u),
                mix(thumbOut, to.thumbOut, u), mix(thumb, to.thumb, u), mix(thumbTip, to.thumbTip, u));
    }

    /** One finger of this, 0 the forefinger to 3 the little finger and 4 the thumb, as far toward another hand's as that. */
    public Fingers finger(int which, Fingers to, double t) {
        Fingers all = toward(to, t);
        return new Fingers(which == 0 ? all.index : index, which == 0 ? all.indexTip : indexTip, which == 1 ? all.middle : middle,
                which == 1 ? all.middleTip : middleTip, which == 2 ? all.ring : ring, which == 2 ? all.ringTip : ringTip,
                which == 3 ? all.little : little, which == 3 ? all.littleTip : littleTip, which == 4 ? all.thumbOut : thumbOut,
                which == 4 ? all.thumb : thumb, which == 4 ? all.thumbTip : thumbTip);
    }

    /** How far the near half of a finger is bent, and of its tip against that. */
    public float near(int finger) {
        return switch (finger) {
            case 0 -> index;
            case 1 -> middle;
            case 2 -> ring;
            default -> little;
        };
    }

    public float tip(int finger) {
        return switch (finger) {
            case 0 -> indexTip;
            case 1 -> middleTip;
            case 2 -> ringTip;
            default -> littleTip;
        };
    }

    /** How much of an open hand this is not, for the idle sway of the fingers. */
    public float closed() {
        return Math.min(1.0F, (middle + ring + little) / 4.5F);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
