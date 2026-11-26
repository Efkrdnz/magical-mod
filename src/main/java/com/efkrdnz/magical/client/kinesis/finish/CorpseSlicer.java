package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.kinesis.finish.CorpseMesh.Face;
import com.efkrdnz.magical.magic.kinesis.finish.Slice;
import com.efkrdnz.magical.magic.kinesis.finish.Slice.Corner;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Cuts what was recorded of a body along planes, and closes each of its parts where it was cut. */
final class CorpseSlicer {
    private static final int WHITE = 0xFFFFFFFF;
    /** What is under the skin, round the rim of a cut. */
    private static final int RIM = 0xFF8C8C8C;
    private static final double INNER = 0.8D;
    /** The inner part lies this far over the rim, and a bone over that. */
    private static final double OVER = 0.003D;
    private static final double BONE = 0.22D;
    private static final int ROUND = 8;
    private static final double LEAST_AREA = 4.0E-4D;

    private final CorpseMesh mesh;
    private final List<Slice> sides;
    private final Matter matter;
    private final Vec3 seat;
    private final List<Face> faces = new ArrayList<>();

    private CorpseSlicer(CorpseMesh mesh, List<Slice> sides, Matter matter, Vec3 seat) {
        this.mesh = mesh;
        this.sides = sides;
        this.matter = matter;
        this.seat = seat;
    }

    /**
     * What there is of it on these sides.
     *
     * @param seat a point well inside of that: what every face of the piece is judged by
     */
    static CorpseMesh piece(CorpseMesh mesh, List<Slice> sides, Matter matter, Vec3 seat) {
        CorpseSlicer slicer = new CorpseSlicer(mesh, sides, matter, seat);
        mesh.faces.forEach(slicer::skin);
        BlockState inside = matter.section();
        if (inside != null) {
            for (Slice side : sides) {
                slicer.caps(side, sprite(inside));
            }
        }
        return new CorpseMesh(slicer.faces, mesh.anatomy, mesh.yaw);
    }

    private static TextureAtlasSprite sprite(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon();
    }

    private void skin(Face face) {
        List<Corner> polygon = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            polygon.add(new Corner(face.at()[i], face.u()[i], face.v()[i]));
        }
        add(kept(polygon), face);
    }

    private List<Corner> kept(List<Corner> polygon) {
        List<Corner> kept = polygon;
        for (Slice side : sides) {
            kept = kept.isEmpty() ? kept : side.keep(kept);
        }
        return kept;
    }

    /** In quads, the last of them doubled up if it has to be. */
    private void add(List<Corner> polygon, Face like) {
        for (int i = 1; i + 1 < polygon.size(); i += 2) {
            Corner[] four = {polygon.getFirst(), polygon.get(i), polygon.get(i + 1), polygon.get(Math.min(i + 2, polygon.size() - 1))};
            Vec3[] at = new Vec3[4];
            float[] u = new float[4];
            float[] v = new float[4];
            for (int k = 0; k < 4; k++) {
                at[k] = four[k].at();
                u[k] = (float) four[k].u();
                v[k] = (float) four[k].v();
            }
            faces.add(new Face(like.type(), at, u, v, like.color(), like.light(), like.normal(), like.isHead(), seat, like.part(), null, like.limb(), like.isOwn()));
        }
    }

    // ---- where it was cut ----

    private void caps(Slice side, TextureAtlasSprite sprite) {
        Map<Integer, List<Vec3>> met = new TreeMap<>();
        boolean isLoose = mesh.faces.stream().noneMatch(face -> face.part() >= 0);
        for (Face face : mesh.faces) {
            if (face.isOwn() || isLoose) {
                meet(side, face, met.computeIfAbsent(face.part(), any -> new ArrayList<>()));
            }
        }
        List<Vec3> most = List.of();
        for (List<Vec3> points : met.values()) {
            List<Vec3> outline = side.outline(points);
            if (area(outline) > LEAST_AREA) {
                cap(side, outline, sprite);
                most = area(outline) > area(most) ? outline : most;
            }
        }
        if (matter.hasSpine() && !most.isEmpty()) {
            bone(side, most);
        }
    }

    private static void meet(Slice side, Face face, List<Vec3> points) {
        for (int i = 0; i < 4; i++) {
            Vec3 here = face.at()[i];
            Vec3 next = face.at()[(i + 1) % 4];
            double a = side.past(here);
            double b = side.past(next);
            if (a * b < 0.0D) {
                points.add(here.lerp(next, a / (a - b)));
            } else if (side.isOn(here)) {
                points.add(here);
            }
        }
    }

    private static Vec3 middle(List<Vec3> outline) {
        Vec3 all = Vec3.ZERO;
        for (Vec3 point : outline) {
            all = all.add(point);
        }
        return all.scale(1.0D / outline.size());
    }

    private static double area(List<Vec3> outline) {
        Vec3 all = Vec3.ZERO;
        for (int i = 1; i + 1 < outline.size(); i++) {
            all = all.add(outline.get(i).subtract(outline.getFirst()).cross(outline.get(i + 1).subtract(outline.getFirst())));
        }
        return all.length() * 0.5D;
    }

    private void cap(Slice side, List<Vec3> outline, TextureAtlasSprite sprite) {
        Vec3 middle = middle(outline);
        Vec3 out = side.normal().scale(-1.0D);
        flat(side, outline, sprite, RIM, middle);
        flat(side, outline.stream().map(point -> middle.lerp(point, INNER).add(out.scale(OVER))).toList(), sprite, WHITE, middle);
    }

    private void bone(Slice side, List<Vec3> outline) {
        Vec3 middle = middle(outline);
        double radius = BONE * Math.sqrt(area(outline) / Math.PI);
        Vec3 a = side.across();
        Vec3 b = side.normal().cross(a);
        List<Vec3> disc = new ArrayList<>();
        for (int i = 0; i < ROUND; i++) {
            double angle = 2.0D * Math.PI * (i + 0.5D) / ROUND;
            disc.add(middle.add(a.scale(Math.cos(angle) * radius)).add(b.scale(Math.sin(angle) * radius)).subtract(side.normal().scale(OVER * 2.0D)));
        }
        flat(side, disc, sprite(Blocks.BONE_BLOCK.defaultBlockState()), WHITE, middle);
    }

    /** A flat piece of one texture, a block of it to a block, with {@code middle} in the middle of it. */
    private void flat(Slice side, List<Vec3> outline, TextureAtlasSprite sprite, int color, Vec3 middle) {
        Vec3 a = side.across();
        Vec3 b = side.normal().cross(a);
        double far = 1.0D;
        for (Vec3 point : outline) {
            far = Math.max(far, 2.0D * Math.max(Math.abs(point.subtract(middle).dot(a)), Math.abs(point.subtract(middle).dot(b))));
        }
        List<Corner> polygon = new ArrayList<>();
        for (Vec3 point : outline) {
            Vec3 off = point.subtract(middle);
            polygon.add(new Corner(point, sprite.getU((float) (0.5D + off.dot(a) / far)), sprite.getV((float) (0.5D + off.dot(b) / far))));
        }
        List<Corner> kept = polygon;
        for (Slice other : sides) {
            kept = other == side || kept.isEmpty() ? kept : other.keep(kept);
        }
        Face like = new Face(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS), null, null, null, color, 0, side.normal().scale(-1.0D), false, seat, -1, null, -1, true);
        add(kept, like);
    }
}
