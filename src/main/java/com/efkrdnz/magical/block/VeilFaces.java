package com.efkrdnz.magical.block;

import net.minecraft.core.Direction;
import org.joml.Vector3f;

/**
 * The geometry a Nebula Veil face is drawn with, kept apart from the renderer so it can be
 * pinned without a level: which two world axes span each face, where its four corners sit,
 * which of its edges are open, and how the face's normal rides in a colour byte to the shader.
 */
public final class VeilFaces {
    /**
     * The shader's noise lattice wraps on this many layer units, and its clouds drift exactly
     * this far over one {@link #TIME_WRAP}, so the clock wrapping never shows. The fragment
     * shader states it as well.
     */
    public static final double PERIOD = 2048.0D;

    /**
     * The shader's clock, in ticks, wraps on this. The clouds drift exactly one PERIOD per wrap
     * and the heartbeat divides it, so the wrap is invisible too.
     */
    public static final long TIME_WRAP = 192000L;

    private VeilFaces() {}

    /** The first axis across a face, always pointing positive, so UVs agree across a wall. */
    public static Direction uAxis(Direction face) {
        return face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
    }

    /** The second axis across a face: up on a side, south on a top or a bottom. */
    public static Direction vAxis(Direction face) {
        return face.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
    }

    /** Corner {@code i} of four, walked (0,0), (1,0), (1,1), (0,1) in face UV. */
    public static float cornerU(int i) {
        return i == 1 || i == 2 ? 1.0F : 0.0F;
    }

    public static float cornerV(int i) {
        return i >= 2 ? 1.0F : 0.0F;
    }

    /**
     * Which of the four corners is drawn {@code n}-th, so every face winds counter-clockwise seen
     * from outside the cube and back faces can be culled. Walking (0,0), (1,0), (1,1), (0,1) is
     * counter-clockwise about u x v, which points out of half the faces and into the other half;
     * those are walked the other way.
     */
    public static int drawOrder(Direction face, int n) {
        return windsOutward(face) ? n : (4 - n) % 4;
    }

    /** Whether u x v points out of the face, the way its normal does. */
    static boolean windsOutward(Direction face) {
        Direction u = uAxis(face);
        Direction v = vAxis(face);
        int x = u.getStepY() * v.getStepZ() - u.getStepZ() * v.getStepY();
        int y = u.getStepZ() * v.getStepX() - u.getStepX() * v.getStepZ();
        int z = u.getStepX() * v.getStepY() - u.getStepY() * v.getStepX();
        return x * face.getStepX() + y * face.getStepY() + z * face.getStepZ() > 0;
    }

    /** Corner {@code i} of a face in block-local coordinates, on the face's own side of the cube. */
    public static Vector3f corner(Direction face, int i) {
        Vector3f point = new Vector3f();
        float plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
        set(point, face.getAxis(), plane);
        set(point, uAxis(face).getAxis(), cornerU(i));
        set(point, vAxis(face).getAxis(), cornerV(i));
        return point;
    }

    /**
     * One bit per edge of a face that does not run on into more veil: bit 0 the low-u edge,
     * 1 high-u, 2 low-v, 3 high-v. The shader lights a rim along the set ones, so a wall of
     * veil glows round its outline and not along every seam inside it.
     */
    public static int edgeMask(boolean openLowU, boolean openHighU, boolean openLowV, boolean openHighV) {
        return (openLowU ? 1 : 0) | (openHighU ? 2 : 0) | (openLowV ? 4 : 0) | (openHighV ? 8 : 0);
    }

    /** The face normal as an 8-bit colour, {@code 0.5 + 0.5n} per channel. */
    public static int[] encodeNormal(Direction face) {
        return new int[] {channel(face.getStepX()), channel(face.getStepY()), channel(face.getStepZ())};
    }

    private static int channel(int step) {
        return step > 0 ? 255 : step < 0 ? 0 : 128;
    }

    private static void set(Vector3f point, Direction.Axis axis, float value) {
        switch (axis) {
            case X -> point.x = value;
            case Y -> point.y = value;
            case Z -> point.z = value;
        }
    }
}
