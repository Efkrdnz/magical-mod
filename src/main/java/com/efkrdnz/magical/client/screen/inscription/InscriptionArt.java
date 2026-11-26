package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.core.MaterialRow;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Lines of any width and angle, and the colours of the table. */
final class InscriptionArt {
    static final int SCRIM = 0xA6060B14;
    static final int BRIGHT = 0xFFFFFF;
    static final int NEAR = 0xC9D8E6;
    static final int MUTED = 0x8494A6;
    static final int FAINT = 0x55626F;
    static final int RED = 0xFF6B7B;
    static final int AMBER = 0xFFB86C;
    static final int GOLD = 0xF2C14E;
    /** Elv-ish inlay. */
    static final int GILT = 0xD8B868;
    /** The bottom of a groove and the edge the light catches on. */
    static final int GROOVE = 0x0B0E13;
    private static final float GLOW_WIDE = 3.6F;
    private static final float GLOW_NEAR = 2.0F;

    private InscriptionArt() {
    }

    static boolean in(Rect rect, double x, double y) {
        return x >= rect.x() && y >= rect.y() && x < rect.x() + rect.w() && y < rect.y() + rect.h();
    }

    static int ink(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int from, int to, float t) {
        float k = Mth.clamp(t, 0.0F, 1.0F);
        int r = Math.round(Mth.lerp(k, from >> 16 & 0xFF, to >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(k, from >> 8 & 0xFF, to >> 8 & 0xFF));
        int b = Math.round(Mth.lerp(k, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }

    static int material(MaterialRow row) {
        return switch (row) {
            case PLAIN -> 0x5B4730;
            case STONE -> 0x55565B;
            case IRON -> 0x6E747D;
            case GOLD -> 0x83672B;
            case DIAMOND -> 0x2F6B70;
            case NETHERITE -> 0x463E42;
            case SHELL -> 0x5A5148;
            case SLAB -> 0x5C5E63;
            case CHARM -> 0x5A4B66;
            case CORE -> 0x3F4F5E;
        };
    }

    /** What a practice plate is made of. */
    static int draft(PlateKind kind) {
        return kind.loose() ? 0x4C4F57 : 0x474E59;
    }

    static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 0.01F || argb >>> 24 == 0) {
            return;
        }
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x0, y0, 0.0F);
        pose.mulPose(Axis.ZP.rotation((float) Mth.atan2(dy, dx)));
        pose.translate(-width * 0.3F, -width * 0.5F, 0.0F);
        pose.scale(length + width * 0.6F, width, 1.0F);
        g.fill(0, 0, 1, 1, argb);
        pose.popPose();
    }

    /** A mark's lines as a groove: the far lip catching light, then the dark of it. */
    static void groove(GuiGraphics g, List<float[]> lines, float x, float y, float size, int plate, float alpha) {
        float width = grooveWidth(size);
        float lip = Math.max(0.6F, width * 0.45F);
        for (float[] line : lines) {
            stroke(g, line, x + lip, y + lip, size, width, ink(mix(plate, BRIGHT, 0.35F), alpha * 0.55F));
        }
        for (float[] line : lines) {
            stroke(g, line, x, y, size, width, ink(GROOVE, alpha));
        }
    }

    /** The same lines with charge in them. */
    static void light(GuiGraphics g, List<float[]> lines, float x, float y, float size, int rgb, float alpha) {
        float width = grooveWidth(size);
        for (float[] line : lines) {
            stroke(g, line, x, y, size, width * GLOW_WIDE, ink(rgb, alpha * 0.10F));
        }
        for (float[] line : lines) {
            stroke(g, line, x, y, size, width * GLOW_NEAR, ink(rgb, alpha * 0.28F));
        }
        for (float[] line : lines) {
            stroke(g, line, x, y, size, width, ink(mix(rgb, BRIGHT, 0.45F), alpha));
        }
    }

    static void plain(GuiGraphics g, List<float[]> lines, float x, float y, float size, float width, int argb) {
        for (float[] line : lines) {
            stroke(g, line, x, y, size, width, argb);
        }
    }

    private static void stroke(GuiGraphics g, float[] line, float x, float y, float size, float width, int argb) {
        line(g, x + line[0] * size, y + line[1] * size, x + line[2] * size, y + line[3] * size, width, argb);
    }

    static float grooveWidth(float size) {
        return Math.max(1.0F, size * 0.10F);
    }

    /** A soft spot of light. */
    static void bead(GuiGraphics g, float x, float y, float radius, int rgb, float alpha) {
        spot(g, x, y, radius * 2.2F, ink(rgb, alpha * 0.16F));
        spot(g, x, y, radius * 1.4F, ink(rgb, alpha * 0.40F));
        spot(g, x, y, radius * 0.8F, ink(mix(rgb, BRIGHT, 0.7F), alpha));
    }

    private static void spot(GuiGraphics g, float x, float y, float radius, int argb) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(radius, radius, 1.0F);
        for (int i = 0; i < 2; i++) {
            g.fill(-1, -1, 1, 1, argb);
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            pose.scale(0.92F, 0.92F, 1.0F);
        }
        pose.popPose();
    }

    static void scaledText(GuiGraphics g, Font font, String text, float x, float y, float scale, int argb) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        g.drawString(font, text, 0, 0, argb, true);
        pose.popPose();
    }

    /** Text cut to a width, with dots where it was cut. */
    static String cut(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width(".."))) + "..";
    }
}
