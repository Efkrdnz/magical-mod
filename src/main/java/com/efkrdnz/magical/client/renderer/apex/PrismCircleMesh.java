package com.efkrdnz.magical.client.renderer.apex;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Flat geometry for Final Judgement's circles and prism: the plain helpers for vanilla's
 * {@code RenderType.lightning()} (position and colour, additive), the textured ring, ribbon and seal for
 * an entity render type ({@code entityTranslucentEmissive}: real alpha, full bright). The ring, line and quad helpers are copied from
 * {@code JudgementBeamRenderer} rather than moved, so the Tier 4 beam is left exactly as it is; the
 * banded ring and the prism are new.
 *
 * <p>Everything is drawn in the pose's XZ plane at a height {@code y}; the caller rotates the pose so
 * that plane is square to the column's axis.
 */
public final class PrismCircleMesh {
    private PrismCircleMesh() {}

    /** A ring cut into {@code sectors} arcs, each in the colour {@code colourOf} gives its index. */
    public static void bandedRing(VertexConsumer consumer, PoseStack pose, float radius, float thickness, float y, int sectors,
            IntUnaryOperator colourOf, int alpha) {
        int segmentsPerSector = Math.max(2, 48 / Math.max(1, sectors));
        float inner = Math.max(0.01F, radius - thickness);
        float outer = radius + thickness;
        int total = sectors * segmentsPerSector;
        for (int s = 0; s < sectors; s++) {
            int colour = colourOf.applyAsInt(s);
            for (int j = 0; j < segmentsPerSector; j++) {
                int i = s * segmentsPerSector + j;
                float a = Mth.TWO_PI * i / total;
                float b = Mth.TWO_PI * (i + 1) / total;
                quad(consumer, pose,
                        Mth.cos(a) * inner, y, Mth.sin(a) * inner,
                        Mth.cos(a) * outer, y, Mth.sin(a) * outer,
                        Mth.cos(b) * outer, y, Mth.sin(b) * outer,
                        Mth.cos(b) * inner, y, Mth.sin(b) * inner,
                        red(colour), green(colour), blue(colour), alpha);
            }
        }
    }

    public static void ring(VertexConsumer consumer, PoseStack pose, float radius, float thickness, float y, int colour, int alpha) {
        bandedRing(consumer, pose, radius, thickness, y, 1, s -> colour, alpha);
    }

    /** The side walls of a regular prism of {@code sides} sides, vertices at {@code radius}, from {@code yMin} to {@code yMax}. */
    public static void prism(VertexConsumer consumer, PoseStack pose, int sides, float radius, float yMin, float yMax, int colour, int alpha) {
        for (int i = 0; i < sides; i++) {
            float a = Mth.TWO_PI * i / sides;
            float b = Mth.TWO_PI * (i + 1) / sides;
            quad(consumer, pose,
                    Mth.cos(a) * radius, yMin, Mth.sin(a) * radius,
                    Mth.cos(b) * radius, yMin, Mth.sin(b) * radius,
                    Mth.cos(b) * radius, yMax, Mth.sin(b) * radius,
                    Mth.cos(a) * radius, yMax, Mth.sin(a) * radius,
                    red(colour), green(colour), blue(colour), alpha);
        }
    }

    public static void polygon(VertexConsumer consumer, PoseStack pose, int sides, float radius, float thickness, float y, float degreesOffset, int colour, int alpha) {
        int safeSides = Math.max(3, sides);
        float offset = degreesOffset * Mth.DEG_TO_RAD;
        for (int i = 0; i < safeSides; i++) {
            float angleA = offset + Mth.TWO_PI * i / safeSides;
            float angleB = offset + Mth.TWO_PI * (i + 1) / safeSides;
            line(consumer, pose, Mth.cos(angleA) * radius, y, Mth.sin(angleA) * radius, Mth.cos(angleB) * radius, y, Mth.sin(angleB) * radius, thickness, colour, alpha);
        }
    }

    public static void line(VertexConsumer consumer, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2, float thickness, int colour, int alpha) {
        float dx = x2 - x1;
        float dz = z2 - z1;
        float length = Mth.sqrt(dx * dx + dz * dz);
        if (alpha <= 0 || length <= 0.0001F) {
            return;
        }
        float half = thickness * 0.5F;
        float px = -dz / length * half;
        float pz = dx / length * half;
        quad(consumer, pose, x1 - px, y1, z1 - pz, x1 + px, y1, z1 + pz, x2 + px, y2, z2 + pz, x2 - px, y2, z2 - pz,
                red(colour), green(colour), blue(colour), alpha);
    }

    /** Both faces of a quad, so it reads from either side of the plane. */
    public static void quad(VertexConsumer consumer, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4, int red, int green, int blue, int alpha) {
        consumer.addVertex(pose.last(), x1, y1, z1).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x2, y2, z2).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x3, y3, z3).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x4, y4, z4).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x4, y4, z4).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x3, y3, z3).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x2, y2, z2).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), x1, y1, z1).setColor(red, green, blue, alpha);
    }

    /**
     * A textured disc - a square of {@code radius} half-side turned {@code degrees} about the vertical -
     * lying flat at {@code y}, both faces, at full bright. For an entity render type (position, colour,
     * uv, overlay, light, normal): the sky seals.
     */
    public static void seal(VertexConsumer consumer, PoseStack pose, float radius, float y, float degrees,
            int red, int green, int blue, int alpha) {
        float c = Mth.cos(degrees * Mth.DEG_TO_RAD) * radius;
        float s = Mth.sin(degrees * Mth.DEG_TO_RAD) * radius;
        float[][] corners = {{-c + s, -s - c, 0, 0}, {c + s, s - c, 1, 0}, {c - s, s + c, 1, 1}, {-c - s, -s + c, 0, 1}};
        for (int face = 0; face < 2; face++) {
            float normal = face == 0 ? 1.0F : -1.0F;
            for (int k = 0; k < 4; k++) {
                float[] corner = corners[face == 0 ? k : 3 - k];
                consumer.addVertex(pose.last(), corner[0], y, corner[1]).setColor(red, green, blue, alpha)
                        .setUv(corner[2], corner[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0.0F, normal, 0.0F);
            }
        }
    }

    /**
     * A ring cut into {@code sectors} arcs, each in the colour {@code colourOf} gives its index, for an
     * entity render type: u runs round the ring, v from 0 at the inner edge to 1 at the outer, so a
     * strip texture lays its profile across the band. Both faces, full bright.
     */
    public static void texturedRing(VertexConsumer consumer, PoseStack pose, float radius, float thickness, float y, int sectors,
            IntUnaryOperator colourOf, int alpha) {
        int segmentsPerSector = Math.max(2, 48 / Math.max(1, sectors));
        float inner = Math.max(0.01F, radius - thickness);
        float outer = radius + thickness;
        int total = sectors * segmentsPerSector;
        for (int s = 0; s < sectors; s++) {
            int colour = colourOf.applyAsInt(s);
            for (int j = 0; j < segmentsPerSector; j++) {
                int i = s * segmentsPerSector + j;
                float a = Mth.TWO_PI * i / total;
                float b = Mth.TWO_PI * (i + 1) / total;
                float u0 = (float) i / segmentsPerSector;
                float u1 = (float) (i + 1) / segmentsPerSector;
                float[][] corners = {
                    {Mth.cos(a) * inner, Mth.sin(a) * inner, u0, 0.0F},
                    {Mth.cos(a) * outer, Mth.sin(a) * outer, u0, 1.0F},
                    {Mth.cos(b) * outer, Mth.sin(b) * outer, u1, 1.0F},
                    {Mth.cos(b) * inner, Mth.sin(b) * inner, u1, 0.0F}};
                flat(consumer, pose, corners, y, colour, alpha);
            }
        }
    }

    /**
     * A vertical strip from {@code yMin} to {@code yMax}, {@code halfWidth} either side of the axis
     * along ({@code sideX}, {@code sideZ}), for an entity render type: u across, v down its length in
     * turns of {@code repeat} blocks, shifted by {@code scroll}. Both faces, full bright.
     */
    public static void ribbon(VertexConsumer consumer, PoseStack pose, float sideX, float sideZ, float halfWidth,
            float yMin, float yMax, float repeat, float scroll, int red, int green, int blue, int alpha) {
        float x = sideX * halfWidth;
        float z = sideZ * halfWidth;
        float vTop = -yMax / repeat + scroll;
        float vBottom = -yMin / repeat + scroll;
        float[][] corners = {{-x, yMin, -z, 0.0F, vBottom}, {x, yMin, z, 1.0F, vBottom}, {x, yMax, z, 1.0F, vTop}, {-x, yMax, -z, 0.0F, vTop}};
        for (int face = 0; face < 2; face++) {
            for (int k = 0; k < 4; k++) {
                float[] c = corners[face == 0 ? k : 3 - k];
                consumer.addVertex(pose.last(), c[0], c[1], c[2]).setColor(red, green, blue, alpha)
                        .setUv(c[3], c[4]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), sideZ, 0.0F, -sideX);
            }
        }
    }

    private static void flat(VertexConsumer consumer, PoseStack pose, float[][] corners, float y, int colour, int alpha) {
        for (int face = 0; face < 2; face++) {
            float normal = face == 0 ? 1.0F : -1.0F;
            for (int k = 0; k < 4; k++) {
                float[] c = corners[face == 0 ? k : 3 - k];
                consumer.addVertex(pose.last(), c[0], y, c[1]).setColor(red(colour), green(colour), blue(colour), alpha)
                        .setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0.0F, normal, 0.0F);
            }
        }
    }

    public static int alpha(int base, float fade) {
        return Mth.clamp(Math.round(base * fade), 0, 255);
    }

    private static int red(int colour) {
        return colour >> 16 & 255;
    }

    private static int green(int colour) {
        return colour >> 8 & 255;
    }

    private static int blue(int colour) {
        return colour & 255;
    }
}
