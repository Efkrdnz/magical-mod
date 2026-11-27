package com.efkrdnz.magical.beast.wolf;

/**
 * The Thunderhorn's gauge is the horns themselves: each segment is lit or dark, and every bolt,
 * strike, dash or dodge puts one level out from the tip down. Pure, so the renderer and the tests ask
 * the same arithmetic.
 *
 * <p>A rank's horns have {@link ThunderhornRules#hornLevels} levels, the longest horn's segment count.
 * A shorter horn (the Apex's centre horn, three segments against six) keeps its share:
 * segment {@code k} (1 at the root) of a horn of {@code n} lights when
 * {@code k <= ceil(charges * n / levels)}. A tine is lit with the segment it grows from.
 */
public final class HornGauge {
    private HornGauge() {
    }

    /** How many of a horn's {@code segments} are lit at {@code charges} out of {@code levels}. */
    public static int litSegments(int levels, int charges, int segments) {
        if (levels <= 0 || charges <= 0) {
            return 0;
        }
        int clamped = Math.min(charges, levels);
        return Math.min(segments, (clamped * segments + levels - 1) / levels);
    }

    /** Whether segment {@code k} (1 at the root) of a horn of {@code segments} is lit. */
    public static boolean lit(int levels, int charges, int segments, int k) {
        return k >= 1 && k <= litSegments(levels, charges, segments);
    }

    /**
     * Reads a bone name of the model's horns: {@code horn_<rank>_<left|right|c>_<k>[_tine]}. Returns
     * {@code {rank, k}} or null for any other bone.
     */
    public static int[] parse(String bone) {
        if (!bone.startsWith("horn_")) {
            return null;
        }
        String[] parts = bone.split("_");
        if (parts.length < 4) {
            return null;
        }
        try {
            int rank = Integer.parseInt(parts[1]);
            int k = Integer.parseInt(parts[3]);
            if (parts.length > 5 || (parts.length == 5 && !"tine".equals(parts[4]))) {
                return null;
            }
            return new int[]{rank, k};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
