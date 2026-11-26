package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.core.PlateKind;
import java.util.function.IntPredicate;

/**
 * Where a plate's cells are on a flat item's picture, in the picture's own size, y down. A blade or a shaft
 * follows the picture's length, its middle the middle of what is there; a head lies square on the far end,
 * and any other square on all of it.
 * A cell that falls where nothing is drawn is not on the item. Pure.
 */
public final class PlatePlacement {
    /** How much of a sword is grip and guard. */
    private static final float GRIP = 0.30F;
    private static final float BUTT = 0.04F;
    private static final float POINT = 0.02F;
    /** How far along the handle a head begins. */
    private static final float HEAD_FROM = 0.55F;
    private static final int SMOOTHED = 3;

    private final PlateKind plate;
    private final boolean[] on;
    private final float[] centreX;
    private final float[] centreY;
    private final float alongX;
    private final float alongY;
    private final float cell;

    private PlatePlacement(PlateKind plate, float alongX, float alongY, float cell) {
        this.plate = plate;
        this.alongX = alongX;
        this.alongY = alongY;
        this.cell = cell;
        this.on = new boolean[plate.cells()];
        this.centreX = new float[plate.cells()];
        this.centreY = new float[plate.cells()];
    }

    private static boolean alongside(PlateKind plate) {
        return plate == PlateKind.BLADE || plate == PlateKind.SHAFT;
    }

    /**
     * A plate laid by hand: its middle, the way its length goes, and the cells of it that are on the thing.
     */
    static PlatePlacement written(PlateKind plate, float cell, float midX, float midY, float alongX, float alongY, IntPredicate on) {
        PlatePlacement laid = new PlatePlacement(plate, alongX, alongY, cell);
        for (int at = 0; at < plate.cells(); at++) {
            float t = (plate.x(at) - (plate.width() - 1) * 0.5F) * cell;
            float s = (plate.y(at) - (plate.height() - 1) * 0.5F) * cell;
            laid.centreX[at] = midX + alongX * t - alongY * s;
            laid.centreY[at] = midY + alongY * t + alongX * s;
            laid.on[at] = plate.has(plate.x(at), plate.y(at)) && on.test(at);
        }
        return laid;
    }

    /** @param drawn the picture's pixels that are there, row by row; null comes back when there is nowhere to lay it */
    public static PlatePlacement on(PlateKind plate, boolean[] drawn, int width, int height) {
        Picture picture = new Picture(drawn, width, height);
        if (picture.count() < 4) {
            return null;
        }
        if (alongside(plate)) {
            return along(plate, picture);
        }
        float d = (float) Math.sqrt(0.5D);
        float[] span = picture.span(d, -d);
        float from = plate == PlateKind.HEAD ? span[0] + (span[1] - span[0]) * HEAD_FROM : -Float.MAX_VALUE;
        return square(plate, picture, picture.box(d, -d, from));
    }

    /** As large as covers this much of the picture. */
    private static PlatePlacement square(PlateKind plate, Picture picture, float[] box) {
        float cell = Math.max((box[2] - box[0]) / plate.width(), (box[3] - box[1]) / plate.height());
        PlatePlacement laid = new PlatePlacement(plate, 1.0F, 0.0F, cell);
        float midX = (box[0] + box[2]) * 0.5F;
        float midY = (box[1] + box[3]) * 0.5F;
        for (int at = 0; at < plate.cells(); at++) {
            laid.put(at, picture, midX + (plate.x(at) - (plate.width() - 1) * 0.5F) * cell,
                    midY + (plate.y(at) - (plate.height() - 1) * 0.5F) * cell);
        }
        return laid;
    }

    private static PlatePlacement along(PlateKind plate, Picture picture) {
        float[] axis = picture.axis();
        float[] span = picture.span(axis[0], axis[1]);
        float length = span[1] - span[0];
        float from = span[0] + length * (plate == PlateKind.BLADE ? GRIP : BUTT);
        float cell = (span[1] - length * POINT - from) / plate.width();
        float[] spine = spine(plate, picture, axis, from, cell);
        PlatePlacement laid = new PlatePlacement(plate, axis[0], axis[1], cell);
        for (int at = 0; at < plate.cells(); at++) {
            int x = plate.x(at);
            float t = from + (x + 0.5F) * cell;
            float s = spine[x] + (plate.y(at) - (plate.height() - 1) * 0.5F) * cell;
            laid.put(at, picture, axis[0] * t - axis[1] * s, axis[1] * t + axis[0] * s);
        }
        return laid;
    }

    /** The middle of what is there, at every column of the plate. */
    private static float[] spine(PlateKind plate, Picture picture, float[] axis, float from, float cell) {
        float[] found = new float[plate.width()];
        float last = 0.0F;
        for (int x = 0; x < found.length; x++) {
            float middle = picture.middle(axis, from + (x + 0.5F) * cell, last);
            last = Float.isNaN(middle) ? last : middle;
            found[x] = last;
        }
        float[] smooth = new float[found.length];
        for (int x = 0; x < found.length; x++) {
            float sum = 0.0F;
            int count = 0;
            for (int i = Math.max(0, x - SMOOTHED); i <= Math.min(found.length - 1, x + SMOOTHED); i++) {
                sum += found[i];
                count++;
            }
            smooth[x] = sum / count;
        }
        return smooth;
    }

    private void put(int at, Picture picture, float x, float y) {
        centreX[at] = x;
        centreY[at] = y;
        on[at] = picture.at(x, y);
    }

    public PlateKind plate() {
        return plate;
    }

    /** Whether this cell is on the item. */
    public boolean on(int at) {
        return on[at];
    }

    /** One cell's side. */
    public float cell() {
        return cell;
    }

    /** Where this point of a cell is, {@code u} and {@code v} across it from its corner. */
    public float x(int at, float u, float v) {
        return centreX[at] + ((u - 0.5F) * alongX - (v - 0.5F) * alongY) * cell;
    }

    public float y(int at, float u, float v) {
        return centreY[at] + ((u - 0.5F) * alongY + (v - 0.5F) * alongX) * cell;
    }

    public int count() {
        int count = 0;
        for (boolean there : on) {
            count += there ? 1 : 0;
        }
        return count;
    }
}
