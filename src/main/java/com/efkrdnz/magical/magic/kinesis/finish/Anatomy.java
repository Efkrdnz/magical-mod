package com.efkrdnz.magical.magic.kinesis.finish;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The shape of a body as it was measured off whatever the game draws for it, in a frame of its own: feet
 * at the origin, y up, z the way it faces, x to its left. {@code head} is null for one that has none.
 *
 * @param whole  everything drawn
 * @param core   the body and head, without limbs
 * @param torso  its biggest part that is neither
 * @param limbs  arms, legs, wings, tails, from the highest down
 */
public record Anatomy(AABB whole, AABB core, AABB torso, AABB head, List<Limb> limbs) {
    /** Of the whole volume; a head that is more of a body than this is the body. */
    private static final double ALL_HEAD = 0.7D;
    private static final double SMALL = 0.95D;

    public enum Build { TALL, LONG }

    /**
     * One limb.
     *
     * @param joint  where it meets the body
     * @param middle of all of it
     * @param thick  across it
     */
    public record Limb(Vec3 joint, Vec3 middle, double thick) {
        public double length() {
            return middle.distanceTo(joint) * 2.0D;
        }
    }

    public Anatomy {
        limbs = List.copyOf(limbs);
    }

    /** One whose limbs are not known. */
    public Anatomy(AABB whole, AABB core, AABB torso, AABB head) {
        this(whole, core, torso, head, List.of());
    }

    public Anatomy with(List<Limb> limbs) {
        return new Anatomy(whole, core, torso, head, limbs);
    }

    /** Nothing of it can be taken off it. */
    public boolean isBare() {
        return head == null && limbs.isEmpty();
    }

    /** Something {@code width} by {@code height} nothing else is known of. */
    public static Anatomy box(double width, double height) {
        double half = width * 0.5D;
        AABB box = new AABB(-half, 0.0D, -half, half, height, half);
        return new Anatomy(box, box, box, null);
    }

    /** What was measured, with a head that is the whole body taken for no head and a torso that is nothing taken for all of it. */
    public static Anatomy measured(AABB whole, AABB core, AABB torso, AABB head) {
        if (head == null) {
            return new Anatomy(whole, core, torso == null ? core : torso, null);
        }
        double skull = volume(head);
        double rest = torso == null ? 0.0D : volume(torso);
        if (skull / Math.max(1.0E-6D, skull + Math.max(rest, volume(core) - skull)) > ALL_HEAD) {
            return new Anatomy(whole, core, torso == null ? core : torso, null);
        }
        AABB body = torso == null || rest < skull * 0.12D ? new AABB(core.minX, core.minY, core.minZ, core.maxX, Math.max(core.minY + 0.05D, Math.min(core.maxY, head.minY)), core.maxZ) : torso;
        return new Anatomy(whole, core, body, head);
    }

    public boolean hasHead() {
        return head != null;
    }

    public Build build() {
        return core.getYsize() >= Math.max(core.getXsize(), core.getZsize()) * 0.95D ? Build.TALL : Build.LONG;
    }

    public boolean isSmall() {
        return Math.max(core.getYsize(), Math.max(core.getXsize(), core.getZsize())) <= SMALL;
    }

    /** Turned about y by a quarter turn or two: boxes stay boxes. */
    public Anatomy turned(double yaw) {
        return mapped(point -> turned(point, yaw));
    }

    /** Moved by anything that keeps its size; a box that is not one any more has one round it. */
    Anatomy mapped(UnaryOperator<Vec3> move) {
        return new Anatomy(mapped(whole, move), mapped(core, move), mapped(torso, move), head == null ? null : mapped(head, move),
                limbs.stream().map(limb -> new Limb(move.apply(limb.joint()), move.apply(limb.middle()), limb.thick())).toList());
    }

    private static AABB mapped(AABB box, UnaryOperator<Vec3> move) {
        AABB all = null;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = move.apply(new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ));
            AABB point = new AABB(corner, corner);
            all = all == null ? point : all.minmax(point);
        }
        return all;
    }

    /** z goes to x as {@code yaw} goes to a quarter turn. */
    public static Vec3 turned(Vec3 p, double yaw) {
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        return new Vec3(p.x * cos + p.z * sin, p.y, p.z * cos - p.x * sin);
    }

    private static double volume(AABB box) {
        return box.getXsize() * box.getYsize() * box.getZsize();
    }
}
