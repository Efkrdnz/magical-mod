package com.efkrdnz.magical.magic.kinesis.finish;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * What a part of a model is, read off its name: {@code /body/head/left_ear}. Models are written by many
 * hands, so this asks for the plain word first and for what people write instead after it. Pure;
 * {@code PartNamesTest} pins it.
 */
public final class PartNames {
    /** Not a head at all. */
    public static final int NO_HEAD = Integer.MAX_VALUE;

    private static final Set<String> WORN = Set.of("headwear", "headband", "headlight", "headdress", "headgear", "headphone");
    private static final String[] MEANS_HEAD = {"skull", "cranium", "noggin", "face", "kopf", "tete", "cabeza", "kafa"};
    private static final String[] NEARLY_HEAD = {"neck", "snout", "muzzle", "jaw", "beak"};
    private static final String[] TRIMMING = {"ear", "nose", "horn", "beak", "antler", "antenna", "feeler", "mane", "hat", "tusk", "whisker",
            "hair", "jaw", "snout", "brow", "eye", "crest", "fin", "tooth", "teeth", "crown", "helmet", "wattle", "redthing", "gill", "tendril", "tentacle", "tassel", "beard"};
    private static final Set<String> FACE = Set.of("ear", "nose", "beak", "mouth", "muzzle", "snout", "jaw", "antler", "tusk", "whisker", "wattle",
            "horn", "eye", "eyebrow", "brow", "eyelid", "feeler", "antenna", "thing");
    private static final String[] LIMB = {"arm", "leg", "wing", "tail", "claw", "foot", "hand", "limb", "tentacle", "fin", "paw", "hoof", "feet",
            "haunch", "thigh", "tip"};

    private PartNames() {}

    /** How sure the name is of being a head: 0 the surest, {@link #NO_HEAD} not one. The best tier a model has is its head. */
    public static int headTier(String path) {
        int best = NO_HEAD;
        for (String segment : path.split("/")) {
            best = Math.min(best, tierOf(plain(segment)));
        }
        return best;
    }

    private static int tierOf(String name) {
        if (name.isEmpty() || WORN.stream().anyMatch(name::contains) || name.contains("forehead")) {
            return NO_HEAD;
        }
        if (name.equals("head") || name.equals("heads")) {
            return 0;
        }
        if (name.contains("head")) {
            return 1;
        }
        if (any(name, MEANS_HEAD)) {
            return 2;
        }
        return any(name, NEARLY_HEAD) ? 3 : NO_HEAD;
    }

    /** Something that stands out of a head and says nothing about how big the head is. */
    public static boolean isTrimming(String path) {
        return any(plain(path.substring(path.lastIndexOf('/') + 1)), TRIMMING) && tierOf(plain(path.substring(path.lastIndexOf('/') + 1))) != 0;
    }

    /** A part of a face, whatever it hangs from: a model with a head has it on its head. Whole words, or a rear leg is an ear. */
    public static boolean isFace(String path) {
        String leaf = path.substring(path.lastIndexOf('/') + 1).replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        for (String word : leaf.split("[^a-z]+")) {
            if (FACE.contains(word) || word.endsWith("s") && FACE.contains(word.substring(0, word.length() - 1))) {
                return true;
            }
        }
        return false;
    }

    /** A part that stays whole when a body is torn at the middle. */
    public static boolean isLimb(String path) {
        return limbOf(path) != null;
    }

    /** The limb a part is of - a sleeve's is its arm - or null. */
    public static String limbOf(String path) {
        String[] segments = path.split("/");
        for (int i = 0; i < segments.length; i++) {
            // Armour is not an arm.
            if (any(plain(segments[i]).replaceAll("armou?r", ""), LIMB)) {
                return String.join("/", Arrays.copyOf(segments, i + 1));
            }
        }
        return null;
    }

    private static String plain(String segment) {
        return segment.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    private static boolean any(String name, String[] words) {
        for (String word : words) {
            if (name.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
