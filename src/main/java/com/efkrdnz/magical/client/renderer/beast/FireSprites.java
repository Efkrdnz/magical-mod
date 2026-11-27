package com.efkrdnz.magical.client.renderer.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.world.phys.Vec3;

/**
 * Fire drawn with fire's own two sprites, the way vanilla draws a burning entity: one upright quad
 * turned about its own vertical toward the eye, full bright. The lion's burning ground, its ring and
 * its ember are all made of these; no block is ever placed.
 */
final class FireSprites {
    private FireSprites() {
    }

    static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffers.getBuffer(Sheets.cutoutBlockSheet());
    }

    /** A flame standing at {@code at} (relative to the pose), {@code width} wide and {@code height} tall. */
    static void flame(PoseStack pose, VertexConsumer out, Vec3 at, Vec3 eye, double width, double height, boolean second, boolean flip) {
        TextureAtlasSprite sprite = (second ? ModelBakery.FIRE_1 : ModelBakery.FIRE_0).sprite();
        Vec3 look = new Vec3(at.x - eye.x, 0, at.z - eye.z);
        Vec3 right = look.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : new Vec3(-look.z, 0, look.x).normalize();
        Vec3 r = right.scale(width * 0.5);
        float u0 = flip ? sprite.getU1() : sprite.getU0();
        float u1 = flip ? sprite.getU0() : sprite.getU1();
        PoseStack.Pose last = pose.last();
        vertex(out, last, at.subtract(r), u0, sprite.getV1());
        vertex(out, last, at.add(r), u1, sprite.getV1());
        vertex(out, last, at.add(r).add(0, height, 0), u1, sprite.getV0());
        vertex(out, last, at.subtract(r).add(0, height, 0), u0, sprite.getV0());
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(-1)
                .setUv(u, v)
                .setUv1(0, 10)
                .setLight(240)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /** A stable hash in [0, 1). */
    static float hash(int seed, int i) {
        int h = seed * 0x9E3779B1 + i * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFF) / 65536.0F;
    }
}
