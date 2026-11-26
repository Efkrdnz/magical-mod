package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DeepChannels;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * What else the Deep draws, all on its own render type: the serpent's shadow circling under the sea,
 * the ring of teeth closing on the body the server has marked, the Brine Wall's curling wave, and the
 * water standing in Undertow's channels.
 */
final class DeepFigures {
    private static final int SERPENT_SEGMENTS = 48;
    private static final int TEETH = 11;
    private static final int WAVE_SEGMENTS = 160;
    private static final int BACK_POINTS = 8;
    private static final int CURL_POINTS = 5;
    private static final Map<PrimordialEntity, Channels> CHANNELS = new WeakHashMap<>();

    private DeepFigures() {}

    /** Undertow's open cells, sorted by the tick each opens, built once per cast on this client. */
    static final class Channels {
        final int[] x;
        final int[] z;
        final int[] due;
        final float[] bank;

        Channels(DeepShape shape) {
            DeepChannels channels = shape.channels();
            int r = (int) Math.ceil(shape.radius());
            int length = shape.length();
            long[] keys = new long[(2 * r + 1) * (2 * r + 1)];
            int[] cx = new int[keys.length];
            int[] cz = new int[keys.length];
            int[] cdue = new int[keys.length];
            int n = 0;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int open = channels.due(dx, dz, length);
                    if (open < 0) {
                        continue;
                    }
                    cx[n] = dx;
                    cz[n] = dz;
                    cdue[n] = open;
                    keys[n] = ((long) open << 32) | n;
                    n++;
                }
            }
            Arrays.sort(keys, 0, n);
            x = new int[n];
            z = new int[n];
            due = new int[n];
            bank = new float[n];
            for (int i = 0; i < n; i++) {
                int k = (int) keys[i];
                x[i] = cx[k];
                z[i] = cz[k];
                due[i] = cdue[k];
                double d = Math.hypot(cx[k] + 0.5D, cz[k] + 0.5D);
                bank[i] = d < DeepChannels.HEART ? 0.0F : (float) (channels.band(cx[k], cz[k]) / DeepChannels.WIDTH);
            }
        }
    }

    static Channels channels(PrimordialEntity cast) {
        return CHANNELS.computeIfAbsent(cast, c -> new Channels(c.deep()));
    }

    /** The serpent: a long dark ribbon circling under the surface, never wholly in sight. */
    static void serpent(DeepPaint paint, DeepShape shape, float t) {
        float strength = (float) (shape.risen(t) * (1.0D - shape.drained(t))) * 0.55F;
        float ring = (float) shape.extent(t) * 0.5F;
        if (strength <= 0.01F || ring < 8.0F) {
            return;
        }
        float depth = (float) shape.level(t) * 0.3F;
        float length = Math.min(80.0F, ring * 1.7F);
        float head = t * 0.0035F;
        paint.kind(DeepPaint.SERPENT, 0).colour(0.0F, 0.0F, 0.0F, strength);
        for (int i = 0; i < SERPENT_SEGMENTS; i++) {
            serpentQuad(paint, ring, depth, length, head, t, (float) i / SERPENT_SEGMENTS, (float) (i + 1) / SERPENT_SEGMENTS);
        }
    }

    private static void serpentQuad(DeepPaint paint, float ring, float depth, float length, float head, float t, float s0, float s1) {
        float[] a = serpentPoint(ring, depth, length, head, t, s0);
        float[] b = serpentPoint(ring, depth, length, head, t, s1);
        paint.vertex(a[0] - a[3], a[1], a[2] - a[4], s0, -1.0F, 0.0F, 0.0F);
        paint.vertex(a[0] + a[3], a[1], a[2] + a[4], s0, 1.0F, 0.0F, 0.0F);
        paint.vertex(b[0] + b[3], b[1], b[2] + b[4], s1, 1.0F, 0.0F, 0.0F);
        paint.vertex(b[0] - b[3], b[1], b[2] - b[4], s1, -1.0F, 0.0F, 0.0F);
    }

    /** A point along the body ({@code s} 0 at the head): x, y, z and the half-width across it. */
    private static float[] serpentPoint(float ring, float depth, float length, float head, float t, float s) {
        float angle = head - s * length / ring;
        float sway = Mth.sin(s * 9.0F - t * 0.06F) * 3.0F;
        float radius = ring + sway;
        float half = 2.3F * (float) Math.pow(Mth.sin(Mth.PI * Math.min(1.0F, s * 1.25F + 0.04F)), 0.6D);
        float cx = Mth.cos(angle);
        float sz = Mth.sin(angle);
        return new float[] {cx * radius, depth + Mth.sin(s * 12.0F - t * 0.05F) * 1.2F, sz * radius, cx * half, sz * half};
    }

    /** The teeth: a ring of bone closing on the marked body, shutting, and sinking away. */
    static void teeth(DeepPaint paint, DeepRenderer.Frame frame, Vector3f eye) {
        if (!frame.marked) {
            return;
        }
        int age = (int) Math.floor(frame.t);
        float p = Math.floorMod(age + DeepShape.TEETH_LEAD, DeepShape.TEETH_EVERY) + (frame.t - age);
        float lead = DeepShape.TEETH_LEAD;
        if (p > lead + 10.0F) {
            return;
        }
        float close = smooth(Math.min(1.0F, p / lead));
        float rise = smooth(Math.min(1.0F, p / (lead * 0.6F)));
        float sink = p > lead ? (p - lead) / 10.0F : 0.0F;
        float radius = Mth.lerp(close, 3.2F, 0.45F);
        float height = (1.6F + frame.markHeight * 1.4F) * rise;
        float base = frame.markY - 1.6F - sink * 4.0F;
        paint.kind(DeepPaint.BONE, 0).colour(1.0F, 1.0F, 1.0F, 1.0F - sink);
        for (int i = 0; i < TEETH; i++) {
            float a = Mth.TWO_PI * i / TEETH + 0.3F * DoomRenderer.hash(i * 31 + 5);
            float r = radius * (0.85F + 0.3F * DoomRenderer.hash(i * 17 + 3));
            float bx = frame.markX + Mth.cos(a) * r;
            float bz = frame.markZ + Mth.sin(a) * r;
            float h = height * (0.75F + 0.5F * DoomRenderer.hash(i * 13 + 1));
            float tx = frame.markX + Mth.cos(a) * r * (1.0F - 0.6F * close);
            float tz = frame.markZ + Mth.sin(a) * r * (1.0F - 0.6F * close);
            float w = 0.45F;
            tooth(paint, bx, base, bz, tx, base + h, tz, -Mth.sin(a) * w, Mth.cos(a) * w);
            tooth(paint, bx, base, bz, tx, base + h, tz, Mth.cos(a) * w, Mth.sin(a) * w);
        }
        if (p > lead - 2.0F) {
            float bloom = Mth.clamp((p - lead + 2.0F) / 12.0F, 0.0F, 1.0F);
            paint.kind(DeepPaint.INK, 0).colour(0.0F, 0.0F, 0.0F, 1.0F - bloom);
            paint.billboard(eye, new Vector3f(frame.markX, frame.markY + frame.markHeight * 0.5F, frame.markZ), 1.5F + 2.5F * bloom);
        }
    }

    private static void tooth(DeepPaint paint, float bx, float by, float bz, float tx, float ty, float tz, float wx, float wz) {
        paint.vertex(bx - wx, by, bz - wz, -1.0F, 0.0F, 0.0F, 0.0F);
        paint.vertex(bx + wx, by, bz + wz, 1.0F, 0.0F, 0.0F, 0.0F);
        paint.vertex(tx + wx * 0.05F, ty, tz + wz * 0.05F, 0.1F, 1.0F, 0.0F, 0.0F);
        paint.vertex(tx - wx * 0.05F, ty, tz - wz * 0.05F, -0.1F, 1.0F, 0.0F, 0.0F);
    }

    /** The Brine Wall: the back slope the shape gives, a curl over its crest, and its face down to the ground. */
    static void wave(DeepPaint paint, DeepRenderer.Frame frame, DeepShape shape) {
        float t = frame.t;
        float height = (float) shape.wallHeight(t);
        if (height < 0.5F) {
            return;
        }
        float front = (float) shape.wallFront(t);
        int points = BACK_POINTS + CURL_POINTS + 1;
        float[] rs = new float[points];
        float[] ys = new float[points];
        float[] cs = new float[points];
        for (int i = 0; i < BACK_POINTS; i++) {
            float u = 1.0F - (float) i / BACK_POINTS;
            rs[i] = Math.max(0.5F, front - u * (float) DeepShape.WALL_BACK);
            ys[i] = (float) shape.water(rs[i], t);
        }
        float curl = 0.22F * height;
        for (int i = 0; i < CURL_POINTS; i++) {
            float q = (float) i / (CURL_POINTS - 1);
            float theta = q * 130.0F * Mth.DEG_TO_RAD;
            int k = BACK_POINTS + i;
            rs[k] = front + curl * Mth.sin(theta);
            ys[k] = height - curl + curl * Mth.cos(theta);
            cs[k] = 1.0F;
        }
        rs[points - 1] = front + 0.6F;
        ys[points - 1] = 0.0F;
        cs[points - 1] = 0.0F;
        paint.kind(DeepPaint.WAVE, 0).colour(frame.skyR, frame.skyG, frame.skyB, Mth.clamp(height / 6.0F, 0.0F, 1.0F));
        for (int j = 0; j < WAVE_SEGMENTS; j++) {
            float a0 = Mth.TWO_PI * j / WAVE_SEGMENTS;
            float a1 = Mth.TWO_PI * (j + 1) / WAVE_SEGMENTS;
            for (int i = 0; i < points - 1; i++) {
                waveVertex(paint, a0, rs[i], ys[i], height, cs[i], front);
                waveVertex(paint, a1, rs[i], ys[i], height, cs[i], front);
                waveVertex(paint, a1, rs[i + 1], ys[i + 1], height, cs[i + 1], front);
                waveVertex(paint, a0, rs[i + 1], ys[i + 1], height, cs[i + 1], front);
            }
        }
    }

    /** A vertex of the wave; its pattern v is its height as a share of the crest's. */
    private static void waveVertex(DeepPaint paint, float a, float r, float y, float height, float crest, float front) {
        paint.vertex(Mth.cos(a) * r, y, Mth.sin(a) * r, a * front, Mth.clamp(y / height, 0.0F, 1.0F), 0.0F, crest);
    }

    /** Undertow: the water standing in every open channel, foamed at its banks. */
    static void channelWater(DeepPaint paint, DeepRenderer.Frame frame, DeepShape shape, int flags) {
        Channels cells = frame.channels;
        if (cells == null) {
            return;
        }
        float y = (float) DeepShape.CHANNEL_LEVEL + 0.02F;
        float fade = 1.0F - Mth.clamp((frame.t - shape.length()) / 20.0F, 0.0F, 1.0F);
        paint.kind(DeepPaint.SURFACE, flags).colour(frame.skyR, frame.skyG, frame.skyB, fade);
        for (int i = 0; i < cells.due.length && cells.due[i] <= frame.t; i++) {
            float x0 = cells.x[i];
            float z0 = cells.z[i];
            float edge = Math.min(1.0F, cells.bank[i]);
            paint.vertex(x0, y, z0, x0, z0, edge, 0.0F);
            paint.vertex(x0, y, z0 + 1.0F, x0, z0 + 1.0F, edge, 0.0F);
            paint.vertex(x0 + 1.0F, y, z0 + 1.0F, x0 + 1.0F, z0 + 1.0F, edge, 0.0F);
            paint.vertex(x0 + 1.0F, y, z0, x0 + 1.0F, z0, edge, 0.0F);
        }
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}
