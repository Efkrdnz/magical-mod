package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The blade every sword went into: a mesh of any length, banded in the colours of their metals, with a guard and a grip for two hands. */
public final class LongBlade {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/swordhand/long_blade.png");
    private static final float ABOVE = 1.1F;
    private static final float FULLER = 0.33F;
    private static final double DULL = 0.88D;
    /** How much of its colour a band has, and how far one runs into the next. */
    private static final float TINTED = 0.8F;
    private static final double FOOT = 0.1D;
    private static final double POINT = 0.84D;
    /** Below the hands, and between them and the guard, for hands of size 1. */
    private static final double POMMEL = 1.15D;
    private static final double TO_GUARD = 0.42D;

    private final PoseStack.Pose pose;
    private final VertexConsumer to;
    private final Vec3 along;
    private final Vec3 edge;
    private final Vec3 flat;
    private final int light;

    private LongBlade(PoseStack.Pose pose, VertexConsumer to, Vec3 along, Vec3 edge, int light) {
        this.pose = pose;
        this.to = to;
        this.along = along;
        this.edge = edge;
        this.flat = along.cross(edge);
        this.light = light;
    }

    /**
     * With the upper hand at the origin of the pose.
     *
     * @param length from there to the point
     * @param width  from edge to edge at its widest
     * @param hand   how big the hands on it are
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 along, Vec3 edge, double length, double width, double hand, int[] tints, int light) {
        LongBlade blade = new LongBlade(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), along, edge, light);
        double foot = foot(hand);
        blade.hilt(hand, width, foot);
        if (length > foot + 0.1D) {
            blade.steel(foot, length, width, tints);
        }
    }

    // ---- the steel ----

    /** Where the steel begins, from a hand of that size. */
    public static double foot(double hand) {
        return TO_GUARD * hand;
    }

    public static double wide(double u) {
        double in = Mth.clamp(u / FOOT, 0.0D, 1.0D);
        double root = 0.3D + 0.7D * in * in * (3.0D - 2.0D * in);
        if (u < POINT) {
            return root * (1.0D - 0.32D * u / POINT);
        }
        double v = (u - POINT) / (1.0D - POINT);
        return 0.68D * Math.sqrt(Math.max(0.0D, 1.0D - v)) * (1.0D - 0.35D * v);
    }

    private void steel(double foot, double length, double width, int[] tints) {
        int pieces = Mth.clamp((int) Math.ceil((length - foot) * 1.1D), 14, 56);
        double repeats = 1.0D / Math.max(1.2D, width * 2.2D);
        for (int i = 0; i < pieces; i++) {
            double a = i / (double) pieces;
            double b = (i + 1) / (double) pieces;
            ring(foot, length, width, a, b, repeats, tint(tints, a), tint(tints, b));
        }
    }

    private static int tint(int[] tints, double u) {
        double at = u * tints.length - 0.5D;
        int low = Mth.clamp((int) Math.floor(at), 0, tints.length - 1);
        int high = Math.min(low + 1, tints.length - 1);
        double mix = Mth.clamp((at - Math.floor(at) - 0.35D) / 0.3D, 0.0D, 1.0D);
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double channel = Mth.lerp(mix, tints[low] >> shift & 255, tints[high] >> shift & 255);
            out |= (int) (DULL * Mth.lerp(TINTED, 255.0D, channel)) << shift;
        }
        return out;
    }

    private void ring(double foot, double length, double width, double a, double b, double repeats, int tintA, int tintB) {
        double da = foot + (length - foot) * a;
        double db = foot + (length - foot) * b;
        double wa = wide(a) * width * 0.5D;
        double wb = wide(b) * width * 0.5D;
        float va = (float) (da * repeats);
        float vb = (float) (db * repeats);
        for (int side = -1; side <= 1; side += 2) {
            double ta = side * wa * 0.2D;
            double tb = side * wb * 0.2D;
            for (int half = -1; half <= 1; half += 2) {
                // From the edge up to the shoulder.
                Vec3 bevel = flat.scale(side * 0.97D).add(edge.scale(half * 0.28D));
                corner(da, half * wa, 0.0D, half < 0 ? 0.0F : 0.5F, va, tintA, bevel);
                corner(db, half * wb, 0.0D, half < 0 ? 0.0F : 0.5F, vb, tintB, bevel);
                corner(db, half * wb * FULLER, tb, half < 0 ? 0.25F - 0.25F * FULLER : 0.25F + 0.25F * FULLER, vb, tintB, bevel);
                corner(da, half * wa * FULLER, ta, half < 0 ? 0.25F - 0.25F * FULLER : 0.25F + 0.25F * FULLER, va, tintA, bevel);
                // And down into the hollow.
                Vec3 hollow = flat.scale(side * 0.9D).subtract(edge.scale(half * 0.44D));
                corner(da, half * wa * FULLER, ta, half < 0 ? 0.25F - 0.25F * FULLER : 0.25F + 0.25F * FULLER, va, tintA, hollow);
                corner(db, half * wb * FULLER, tb, half < 0 ? 0.25F - 0.25F * FULLER : 0.25F + 0.25F * FULLER, vb, tintB, hollow);
                corner(db, 0.0D, tb * 0.62D, 0.25F, vb, tintB, hollow);
                corner(da, 0.0D, ta * 0.62D, 0.25F, va, tintA, hollow);
            }
        }
    }

    // ---- the hilt ----

    private void hilt(double hand, double width, double foot) {
        double wide = 0.5D * hand + 0.05D * width;
        double thick = 0.09D * hand + 0.006D * width;
        box(foot - thick, foot + thick, wide, 0.085D * hand, 0.5F, 0.75F);
        box(-POMMEL * hand, foot - thick, 0.07D * hand, 0.06D * hand, 0.75F, 1.0F);
        box(-POMMEL * hand - 0.2D * hand, -POMMEL * hand, 0.12D * hand, 0.11D * hand, 0.5F, 0.75F);
    }

    /** From one place along it to another, so far to either side. */
    private void box(double from, double to, double wide, double deep, float u0, float u1) {
        float v = (float) Math.min(1.0D, (to - from) * 0.8D);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = flat.scale(side);
            quad(from, to, -wide, wide, side * deep, side * deep, u0, u1, v, out);
            Vec3 aside = edge.scale(side);
            quad(from, to, side * wide, side * wide, -deep, deep, u0, u1, v, aside);
            double end = side < 0 ? from : to;
            Vec3 cap = along.scale(side);
            corner(end, -wide, -deep, u0, 0.0F, 0xFFFFFF, cap);
            corner(end, wide, -deep, u1, 0.0F, 0xFFFFFF, cap);
            corner(end, wide, deep, u1, 0.2F, 0xFFFFFF, cap);
            corner(end, -wide, deep, u0, 0.2F, 0xFFFFFF, cap);
        }
    }

    private void quad(double from, double to, double e0, double e1, double f0, double f1, float u0, float u1, float v, Vec3 normal) {
        corner(from, e0, f0, u0, 0.0F, 0xFFFFFF, normal);
        corner(from, e1, f1, u1, 0.0F, 0xFFFFFF, normal);
        corner(to, e1, f1, u1, v, 0xFFFFFF, normal);
        corner(to, e0, f0, u0, v, 0xFFFFFF, normal);
    }

    private void corner(double far, double aside, double out, float u, float v, int rgb, Vec3 normal) {
        Vec3 at = along.scale(far).add(edge.scale(aside)).add(flat.scale(out));
        // Lit as the weapons are: half from above.
        double y = normal.y + ABOVE;
        float length = (float) Math.max(1.0E-4D, Math.sqrt(normal.x * normal.x + y * y + normal.z * normal.z));
        Vector3f lit = pose.transformNormal((float) normal.x / length, (float) y / length, (float) normal.z / length, new Vector3f());
        to.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(0xFF000000 | rgb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(lit.x, lit.y, lit.z);
    }
}
