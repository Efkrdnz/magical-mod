package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Limb;
import com.efkrdnz.magical.magic.kinesis.finish.FinishShow;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher.End;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What shows of the inside of a body, on its stage. */
final class FinishCores {
    /** Blocks of what is inside, down the edge of a half. */
    private static final int SEAM_PIECES = 7;
    private static final int BALL_LEAST = 10;
    private static final int BALL_EACH = 4;
    private static final double GOLDEN = Math.PI * (3.0D - Math.sqrt(5.0D));
    private static final int RING = 22;
    private static final int RIBS = 4;

    private final FinishShow show;
    private final Anatomy body;
    private final Matter matter;

    FinishCores(FinishShow show, Matter matter) {
        this.show = show;
        this.body = show.body();
        this.matter = matter;
    }

    /** In the wounds of a piece at a moment; {@code hasPopped} is which pieces have come off. */
    List<Core> of(int piece, double t, boolean[] hasPopped) {
        if (matter.core() == null) {
            return List.of();
        }
        if (show.isTorn()) {
            return roots(piece, t, hasPopped);
        }
        return switch (show.finisher().end()) {
            case HALVES -> show.finisher() == Finisher.SPLIT ? seam(piece, t) : List.of(half(piece, t));
            case HEAD, POP -> neck(piece, t);
            case LUMP -> ball(t);
            case HOLE -> piece == 0 ? tunnel(t) : List.of();
            case CRATER -> piece == 0 ? crater() : List.of();
            default -> List.of();
        };
    }

    private Core half(int piece, double t) {
        AABB torso = body.torso();
        boolean isUp = Math.abs(show.axis().y) > 0.5D;
        double shrink = 0.5D;
        Vec3 flat = isUp ? new Vec3(torso.getXsize() * shrink, 0.08D, torso.getZsize() * shrink) : new Vec3(torso.getYsize() * shrink, 0.08D, torso.getZsize() * shrink);
        return new Core(matter.core(), show.wound(piece, t).add(show.axis().scale(piece == 1 ? 0.03D : -0.03D)), show.axis(), flat);
    }

    private List<Core> neck(int piece, double t) {
        if (show.finisher().end() == End.POP && piece != 0) {
            return List.of();
        }
        List<Core> cores = new ArrayList<>();
        Vec3 wound = show.wound(piece, t);
        AABB head = body.head();
        double wide = Math.min(head.getXsize(), Math.min(head.getYsize(), head.getZsize())) * 0.55D;
        cores.add(new Core(matter.core(), wound.add(show.pullWay().scale(piece == 1 ? -0.02D : 0.0D)), show.pullWay(), new Vec3(wide, 0.09D, wide)));
        if (piece == 1 && matter.hasSpine() && show.finisher().isRip()) {
            double along = show.finisher() == Finisher.DRAW ? head.getXsize() : head.getYsize();
            double length = Math.min(along * 0.95D, wide * 3.0D);
            cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), wound.subtract(show.pullWay().scale(length * 0.5D)), show.pullWay(),
                    new Vec3(wide * 0.3D, length, wide * 0.3D)));
        }
        return cores;
    }

    /** At the root of a piece that has come off, or wherever one has come off the trunk. */
    private List<Core> roots(int piece, double t, boolean[] hasPopped) {
        List<Core> cores = new ArrayList<>();
        for (int i = 1; i < hasPopped.length; i++) {
            if (!hasPopped[i] || piece != 0 && piece != i) {
                continue;
            }
            AABB head = body.head();
            Limb limb = i == 1 ? null : body.limbs().get(i - 2);
            double wide = limb == null ? Math.min(head.getXsize(), Math.min(head.getYsize(), head.getZsize())) * 0.5D : limb.thick() * 0.66D;
            Vec3 way = show.way(i, t);
            Vec3 at = piece == 0 ? show.stump(i, t) : show.wound(i, t);
            cores.add(new Core(matter.core(), at.subtract(way.scale(wide * (limb == null ? 0.1D : 0.3D))), way, new Vec3(wide, limb == null ? 0.1D : wide, wide)));
            if (matter.hasSpine() && piece != 0) {
                double length = limb == null ? wide * 2.2D : wide * 1.1D;
                cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), at.subtract(way.scale(wide * 0.5D + length * 0.5D)), way,
                        new Vec3(wide * 0.36D, length, wide * 0.36D)));
            }
        }
        return cores;
    }

    /** Down the edge of a half, as far as it has come away: flesh, and on one of them the spine. */
    private List<Core> seam(int piece, double t) {
        List<Core> cores = new ArrayList<>();
        int side = piece == 1 ? -1 : 1;
        AABB torso = body.torso();
        double low = torso.minY;
        double step = (body.head().maxY - 0.02D - low) / SEAM_PIECES;
        for (int i = 0; i < SEAM_PIECES; i++) {
            double y = low + step * (i + 0.5D);
            if (y < show.front(t)) {
                continue;
            }
            AABB here = y > body.head().minY ? body.head() : torso;
            double lean = show.lean(y, t);
            Vec3 axis = new Vec3(side * Math.sin(lean), Math.cos(lean), 0.0D);
            Vec3 at = new Vec3(torso.getCenter().x + side * 0.02D, y, here.getCenter().z);
            cores.add(new Core(matter.core(), show.peeled(at, side, t), axis, new Vec3(0.05D, step * 1.04D, here.getZsize() * 0.8D)));
            if (piece == 0 && matter.hasSpine() && here == torso) {
                cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), show.peeled(at.add(-side * 0.035D, 0.0D, 0.0D), side, t), axis,
                        new Vec3(0.06D, step * 0.8D, 0.08D)));
            }
        }
        return cores;
    }

    /** All over a lump, through the skins of it: every body has its share of them, and of some the bones stick out. */
    private List<Core> ball(double t) {
        double grown = FinishShow.smooth((show.packed(t) - 0.4D) / 0.5D);
        List<Core> cores = new ArrayList<>();
        Vec3 heart = show.heart(t);
        if (grown <= 0.0D) {
            return cores;
        }
        int count = show.among().count();
        int all = BALL_LEAST + BALL_EACH * count;
        double radius = show.ball(t);
        double size = radius * 0.52D * grown;
        for (int i = show.among().at(); i < all; i += count) {
            double y = 1.0D - 2.0D * (i + 0.5D) / all;
            double flat = Math.sqrt(1.0D - y * y);
            Vec3 way = new Vec3(Math.cos(i * GOLDEN) * flat, y, Math.sin(i * GOLDEN) * flat);
            cores.add(new Core(matter.core(), heart.add(way.scale(radius * 0.76D)), way, new Vec3(size, size * 0.8D, size)));
            if (matter.hasSpine() && i % 3 == 0) {
                cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), heart.add(way.scale(radius)), way.add(0.3D, 0.0D, 0.2D).normalize(),
                        new Vec3(size * 0.22D, size * 1.1D, size * 0.22D)));
            }
        }
        return cores;
    }

    /** The floor of a bite out of a body: what is left of the trunk is closed over with what was in it, and the spine stands up out of it. */
    private List<Core> crater() {
        List<Core> cores = new ArrayList<>();
        AABB torso = body.torso();
        Vec3 bite = show.crater();
        double radius = show.craterRadius();
        double floor = Math.max(torso.minY + 0.02D, bite.y - radius * 0.97D);
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        cores.add(new Core(matter.core(), new Vec3(bite.x, floor + 0.03D, torso.getCenter().z), up,
                new Vec3(torso.getXsize() * 0.86D, 0.06D, torso.getZsize() * 0.86D)));
        if (matter.hasSpine()) {
            double length = Math.min(radius * 0.5D, torso.getYsize() * 0.45D);
            cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), new Vec3(bite.x, floor + length * 0.5D, torso.getCenter().z + torso.getZsize() * 0.2D), up,
                    new Vec3(0.07D, length, 0.07D)));
        }
        return cores;
    }

    /** Round the inside of a hole, with what is left of the ribs. */
    private List<Core> tunnel(double t) {
        List<Core> cores = new ArrayList<>();
        double radius = show.holeRadius();
        double deep = show.holeDepth();
        double thick = 2.0D * Math.PI * radius / RING * 1.4D;
        Vec3 along = show.way(0, t);
        Vec3 across = new Vec3(along.z, 0.0D, -along.x);
        Vec3 middle = show.wound(0, t);
        for (int i = 0; i < RING; i++) {
            double angle = 2.0D * Math.PI * i / RING;
            Vec3 out = across.scale(Math.cos(angle)).add(0.0D, Math.sin(angle), 0.0D);
            cores.add(new Core(matter.core(), middle.add(out.scale(radius + thick * 0.2D)), along, new Vec3(thick, deep * 0.94D, thick)));
        }
        for (int i = 0; i < RIBS && matter.hasSpine(); i++) {
            double angle = Math.PI * (0.2D + 0.5D * i);
            Vec3 out = across.scale(Math.cos(angle)).add(0.0D, Math.sin(angle), 0.0D);
            cores.add(new Core(Blocks.BONE_BLOCK.defaultBlockState(), middle.add(out.scale(radius * 0.86D)).add(along.scale(deep * (i % 2 == 0 ? 0.2D : -0.25D))), out,
                    new Vec3(radius * 0.2D, radius * 0.5D, radius * 0.2D)));
        }
        return cores;
    }
}
