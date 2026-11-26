package com.efkrdnz.magical.client.inscription;

/** Which pixels of a flat item's picture are there, in the picture's own size: 0 to 1 across, y down. */
final class Picture {
    private final boolean[] drawn;
    private final int width;
    private final int height;

    Picture(boolean[] drawn, int width, int height) {
        this.drawn = drawn;
        this.width = width;
        this.height = height;
    }

    int count() {
        int count = 0;
        for (boolean there : drawn) {
            count += there ? 1 : 0;
        }
        return count;
    }

    boolean at(float x, float y) {
        int px = (int) Math.floor(x * width);
        int py = (int) Math.floor(y * height);
        return px >= 0 && py >= 0 && px < width && py < height && drawn[py * width + px];
    }

    private interface Each {
        void pixel(float x, float y);
    }

    private void each(Each each) {
        for (int i = 0; i < drawn.length; i++) {
            if (drawn[i]) {
                each.pixel((i % width + 0.5F) / width, (i / width + 0.5F) / height);
            }
        }
    }

    /** The way its length goes, from the hand outward: a held picture's hand is at its lower left. */
    float[] axis() {
        double[] sum = new double[5];
        each((x, y) -> {
            sum[0] += x;
            sum[1] += y;
        });
        int count = count();
        double mx = sum[0] / count;
        double my = sum[1] / count;
        each((x, y) -> {
            sum[2] += (x - mx) * (x - mx);
            sum[3] += (x - mx) * (y - my);
            sum[4] += (y - my) * (y - my);
        });
        double angle = 0.5D * Math.atan2(2.0D * sum[3], sum[2] - sum[4]);
        float dx = (float) Math.cos(angle);
        float dy = (float) Math.sin(angle);
        return dx - dy < 0.0F ? new float[] {-dx, -dy} : new float[] {dx, dy};
    }

    /** From where to where it goes along this way. */
    float[] span(float dx, float dy) {
        float[] span = {Float.MAX_VALUE, -Float.MAX_VALUE};
        each((x, y) -> {
            float t = x * dx + y * dy;
            span[0] = Math.min(span[0], t);
            span[1] = Math.max(span[1], t);
        });
        return span;
    }

    /** The box round what lies further along this way than {@code from}: x0 y0 x1 y1. */
    float[] box(float dx, float dy, float from) {
        float[] box = {1.0F, 1.0F, 0.0F, 0.0F};
        float px = 0.5F / width;
        float py = 0.5F / height;
        each((x, y) -> {
            if (x * dx + y * dy >= from) {
                box[0] = Math.min(box[0], x - px);
                box[1] = Math.min(box[1], y - py);
                box[2] = Math.max(box[2], x + px);
                box[3] = Math.max(box[3], y + py);
            }
        });
        return box;
    }

    /** The middle of the thickest run across this way at {@code t}, the one nearest {@code near} of equals; NaN for none. */
    float middle(float[] axis, float t, float near) {
        float step = 0.25F / Math.max(width, height);
        float best = Float.NaN;
        float thickest = 0.0F;
        float start = Float.NaN;
        for (float s = -1.5F; s <= 1.5F; s += step) {
            boolean there = at(axis[0] * t - axis[1] * s, axis[1] * t + axis[0] * s);
            if (there && Float.isNaN(start)) {
                start = s;
            } else if (!there && !Float.isNaN(start)) {
                float thick = s - start;
                float middle = (s + start) * 0.5F;
                boolean better = thick > thickest + step || Math.abs(thick - thickest) <= step && Math.abs(middle - near) < Math.abs(best - near);
                if (better) {
                    best = middle;
                    thickest = thick;
                }
                start = Float.NaN;
            }
        }
        return best;
    }
}
