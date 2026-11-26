package com.efkrdnz.magical.magic.kinesis.puppet;

import java.util.Locale;

/**
 * How the limbs of a body on strings go: worked, its arms up on their strings and its knees lifted in turn, the head
 * hung; hung up, kicking; jerked, flung out. Given as the turn a part is drawn toward and how far it is taken over from
 * what the body itself would do. Pure; {@code LimbSwingTest} pins it.
 */
public final class LimbSwing {
    public enum Kind { ARM, LEG, WING, TAIL, HEAD, OTHER }

    public enum Mode { WORKED, SLACK, HUNG, JERKED }

    /**
     * A part drawn toward {@code x} about its own side-to-side axis by {@code weight} of the way, and turned outward by
     * {@code z} on top of that.
     */
    public record Turn(float x, float z, float weight) {
        public static final Turn NONE = new Turn(0.0F, 0.0F, 0.0F);

        public float x(float own) {
            return own + (x - own) * weight;
        }
    }

    private LimbSwing() {}

    /** What a part is, read off its name. */
    public static Kind kind(String path) {
        String leaf = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (leaf.contains("arm") && !leaf.contains("armor") && !leaf.contains("armour") || leaf.contains("hand")) {
            return Kind.ARM;
        }
        if (leaf.contains("leg") || leaf.contains("foot") || leaf.contains("thigh") || leaf.contains("paw") || leaf.contains("hoof") || leaf.contains("haunch")) {
            return Kind.LEG;
        }
        if (leaf.contains("wing")) {
            return Kind.WING;
        }
        if (leaf.contains("tail")) {
            return Kind.TAIL;
        }
        return Kind.OTHER;
    }

    /** -1 for a part on the body's left, 1 its right, 0 for neither. */
    public static int side(String path) {
        String leaf = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return leaf.contains("left") ? -1 : leaf.contains("right") ? 1 : 0;
    }

    /** Where in its swing a part is begun: left and right in turn, front and hind a quarter apart. */
    public static float phase(String path) {
        String leaf = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        float phase = side(path) > 0 ? (float) Math.PI : 0.0F;
        return leaf.contains("hind") || leaf.contains("back") ? phase + (float) Math.PI * 0.5F : phase;
    }

    /** {@code age} ticks into what is done to it, {@code into} 0 to 1 of how far it has come. */
    public static Turn turn(Kind kind, int side, float phase, Mode mode, float age, float into) {
        float u = Math.max(0.0F, Math.min(1.0F, into));
        return switch (mode) {
            case WORKED -> worked(kind, side, phase, age, u);
            case SLACK -> scaled(worked(kind, side, phase, age, 1.0F), 1.0F - u);
            case HUNG -> hung(kind, side, phase, age);
            case JERKED -> jerked(kind, side, u);
        };
    }

    private static Turn worked(Kind kind, int side, float phase, float age, float u) {
        return switch (kind) {
            // Up on their strings, bobbing as the fingers over them do.
            case ARM -> new Turn(-2.6F + 0.35F * (float) Math.sin(age * 0.5F + phase), side * 0.5F * u, 0.9F * u);
            // The knees go up in turn, and drop.
            case LEG -> new Turn(-0.95F * (float) Math.max(0.0D, Math.sin(age * 0.42F + phase)), 0.0F, 0.85F * u);
            case WING -> new Turn(0.0F, side * (0.5F + 0.3F * (float) Math.sin(age * 0.6F + phase)) * u, 0.0F);
            case TAIL -> new Turn(0.4F * (float) Math.sin(age * 0.6F), 0.0F, 0.5F * u);
            // It hangs its head, nodding.
            case HEAD -> new Turn(0.45F + 0.12F * (float) Math.sin(age * 0.3F), 0.0F, 0.6F * u);
            case OTHER -> Turn.NONE;
        };
    }

    private static Turn hung(Kind kind, int side, float phase, float age) {
        return switch (kind) {
            case ARM -> new Turn(0.15F * (float) Math.sin(age * 0.7F + phase), side * (0.15F + 0.25F * (float) Math.abs(Math.sin(age * 0.5F + phase))), 0.9F);
            // Kicking.
            case LEG -> new Turn(0.8F * (float) Math.sin(age * 0.9F + phase), 0.0F, 0.9F);
            case WING -> new Turn(0.0F, side * 0.9F * (float) Math.abs(Math.sin(age * 0.8F)), 0.0F);
            case TAIL -> new Turn(0.6F * (float) Math.sin(age * 1.1F), 0.0F, 0.7F);
            case HEAD -> new Turn(0.35F, 0.0F, 0.5F);
            case OTHER -> Turn.NONE;
        };
    }

    private static Turn jerked(Kind kind, int side, float u) {
        float flung = (float) Math.sin(Math.PI * u);
        return switch (kind) {
            case ARM -> new Turn(-3.0F, side * 0.6F * flung, 0.95F);
            case LEG -> new Turn(-0.4F * flung, side * 0.35F * flung, 0.9F);
            case WING -> new Turn(0.0F, side * 1.0F * flung, 0.0F);
            case TAIL -> new Turn(-0.8F * flung, 0.0F, 0.8F);
            case HEAD -> new Turn(-0.5F * flung, 0.0F, 0.8F);
            case OTHER -> Turn.NONE;
        };
    }

    private static Turn scaled(Turn turn, float by) {
        return new Turn(turn.x(), turn.z() * by, turn.weight() * by);
    }
}
