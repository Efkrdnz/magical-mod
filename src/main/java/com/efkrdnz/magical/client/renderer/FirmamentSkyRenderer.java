package com.efkrdnz.magical.client.renderer;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Torn Firmament's sky, drawn the way the vanilla sun and moon are: textured quads added onto
 * the dark, from {@code scripts/firmament_sky.py}. Overhead hangs the broken world the land was
 * torn from, lit from below by the rift, shards flaking off it and drifting away; a seam of light
 * runs across the sky; and the stars stand everywhere but behind the world.
 */
public final class FirmamentSkyRenderer {
    private static final ResourceLocation PLANET = texture("firmament_planet");
    private static final ResourceLocation SHARDS = texture("firmament_shards");
    private static final ResourceLocation SEAM = texture("firmament_seam");
    private static final ResourceLocation STAR = texture("firmament_star");
    private static final float DISTANCE = 100.0F;
    private static final float PLANET_SIZE = 28.0F;
    private static final Vector3f PLANET_AT = new Vector3f(-0.42F, 0.72F, -0.55F).normalize();
    /** The seam is a great circle through this axis. */
    private static final Vector3f SEAM_AXIS = new Vector3f(0.55F, 0.35F, 0.76F).normalize();
    private static final int SEAM_SEGMENTS = 48;
    private static final float SEAM_SPAN = (float) Math.toRadians(150.0);
    private static final int STAR_COUNT = 900;
    private static final int FLAKES = 7;
    /** Ticks for one shard to drift off the world and fade. */
    private static final float FLAKE_PERIOD = 6000.0F;
    private static float[] stars;

    private FirmamentSkyRenderer() {}

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/environment/" + name + ".png");
    }

    public static void render(ClientLevel level, float partialTick) {
        // Identity, as vanilla's sky pass draws: the shader's ModelViewMat already holds the camera's
        // rotation, and multiplying the model-view in here would turn the sky twice.
        PoseStack pose = new PoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float time = (level.getGameTime() % 240000L) + partialTick;
        Matrix4f matrix = pose.last().pose();

        stars(matrix, buffers.getBuffer(RenderType.celestial(STAR)), time);
        buffers.endBatch(RenderType.celestial(STAR));
        seam(matrix, buffers.getBuffer(RenderType.celestial(SEAM)), time);
        buffers.endBatch(RenderType.celestial(SEAM));
        planet(matrix, buffers.getBuffer(RenderType.celestial(PLANET)), time);
        buffers.endBatch(RenderType.celestial(PLANET));
        flakes(matrix, buffers.getBuffer(RenderType.celestial(SHARDS)), time);
        buffers.endBatch(RenderType.celestial(SHARDS));
    }

    private static void planet(Matrix4f matrix, VertexConsumer consumer, float time) {
        // It turns, very slowly.
        float spin = time * 0.00002F;
        billboard(matrix, consumer, PLANET_AT, PLANET_SIZE, spin, 0, 0, 1, 1, ARGB.white(1.0F));
    }

    private static void flakes(Matrix4f matrix, VertexConsumer consumer, float time) {
        Vector3f right = new Vector3f();
        Vector3f up = new Vector3f();
        basis(PLANET_AT, right, up);
        for (int k = 0; k < FLAKES; k++) {
            float life = ((time / FLAKE_PERIOD) + k / (float) FLAKES) % 1.0F;
            // The flakes leave from the torn bite, up and to the right of the world's face.
            double angle = Math.toRadians(35 + k * 9.0);
            float reach = (0.95F + life * 0.9F) * PLANET_SIZE / DISTANCE;
            Vector3f at = new Vector3f(PLANET_AT)
                    .add(new Vector3f(right).mul((float) Math.cos(angle) * reach))
                    .add(new Vector3f(up).mul((float) Math.sin(angle) * reach))
                    .normalize();
            float fade = Math.min(1.0F, life * 6.0F) * (1.0F - life);
            float size = 4.0F + (k % 3) * 2.0F;
            float u = (k % 2) * 0.5F;
            float v = ((k / 2) % 2) * 0.5F;
            billboard(matrix, consumer, at, size, time * 0.0004F * (k + 1), u, v, u + 0.5F, v + 0.5F, ARGB.white(fade));
        }
    }

    private static void seam(Matrix4f matrix, VertexConsumer consumer, float time) {
        Vector3f a = new Vector3f();
        Vector3f b = new Vector3f();
        basis(SEAM_AXIS, a, b);
        float flicker = 0.78F + 0.22F * (float) Math.sin(time * 0.031) * (float) Math.sin(time * 0.0073 + 1.3);
        int colour = ARGB.white(flicker);
        float half = 2.6F;
        for (int s = 0; s < SEAM_SEGMENTS; s++) {
            float t0 = -SEAM_SPAN / 2 + SEAM_SPAN * s / SEAM_SEGMENTS;
            float t1 = -SEAM_SPAN / 2 + SEAM_SPAN * (s + 1) / SEAM_SEGMENTS;
            Vector3f p0 = arc(a, b, t0);
            Vector3f p1 = arc(a, b, t1);
            Vector3f w = new Vector3f(SEAM_AXIS).mul(half);
            float u0 = s / (float) SEAM_SEGMENTS;
            float u1 = (s + 1) / (float) SEAM_SEGMENTS;
            vertex(matrix, consumer, new Vector3f(p0).sub(w), u0, 0, colour);
            vertex(matrix, consumer, new Vector3f(p1).sub(w), u1, 0, colour);
            vertex(matrix, consumer, new Vector3f(p1).add(w), u1, 1, colour);
            vertex(matrix, consumer, new Vector3f(p0).add(w), u0, 1, colour);
        }
    }

    private static Vector3f arc(Vector3f a, Vector3f b, float angle) {
        return new Vector3f(a).mul((float) Math.cos(angle) * DISTANCE).add(new Vector3f(b).mul((float) Math.sin(angle) * DISTANCE));
    }

    private static void stars(Matrix4f matrix, VertexConsumer consumer, float time) {
        float[] field = starField();
        for (int i = 0; i < field.length; i += 6) {
            Vector3f at = new Vector3f(field[i], field[i + 1], field[i + 2]);
            float twinkle = 0.65F + 0.35F * (float) Math.sin(time * 0.05F + field[i + 5]);
            billboard(matrix, consumer, at, field[i + 3], 0, 0, 0, 1, 1, ARGB.white(field[i + 4] * twinkle));
        }
    }

    /** Directions, sizes, brightness and twinkle phases for the stars, none behind the world. */
    private static float[] starField() {
        if (stars != null) {
            return stars;
        }
        Random random = new Random(0x5EA7L);
        float[] field = new float[STAR_COUNT * 6];
        double hidden = Math.cos(Math.atan((PLANET_SIZE + 4.0F) / DISTANCE));
        int n = 0;
        while (n < STAR_COUNT) {
            Vector3f d = new Vector3f((float) random.nextGaussian(), (float) random.nextGaussian(), (float) random.nextGaussian());
            if (d.lengthSquared() < 1e-4F) {
                continue;
            }
            d.normalize();
            if (d.dot(PLANET_AT) > hidden) {
                continue;
            }
            int i = n * 6;
            field[i] = d.x;
            field[i + 1] = d.y;
            field[i + 2] = d.z;
            field[i + 3] = 0.15F + random.nextFloat() * 0.35F;
            field[i + 4] = 0.35F + random.nextFloat() * 0.65F;
            field[i + 5] = random.nextFloat() * 6.28F;
            n++;
        }
        stars = field;
        return field;
    }

    /** A square facing the camera at direction {@code at} (a unit vector), turned by {@code spin}. */
    private static void billboard(Matrix4f matrix, VertexConsumer consumer, Vector3f at, float size, float spin,
            float u0, float v0, float u1, float v1, int colour) {
        Vector3f right = new Vector3f();
        Vector3f up = new Vector3f();
        basis(at, right, up);
        float c = (float) Math.cos(spin);
        float s = (float) Math.sin(spin);
        Vector3f r = new Vector3f(right).mul(c).add(new Vector3f(up).mul(s)).mul(size);
        Vector3f u = new Vector3f(up).mul(c).sub(new Vector3f(right).mul(s)).mul(size);
        Vector3f centre = new Vector3f(at).mul(DISTANCE);
        vertex(matrix, consumer, new Vector3f(centre).sub(r).sub(u), u0, v1, colour);
        vertex(matrix, consumer, new Vector3f(centre).add(r).sub(u), u1, v1, colour);
        vertex(matrix, consumer, new Vector3f(centre).add(r).add(u), u1, v0, colour);
        vertex(matrix, consumer, new Vector3f(centre).sub(r).add(u), u0, v0, colour);
    }

    /** Two unit vectors at right angles to {@code normal} and to each other. */
    private static void basis(Vector3f normal, Vector3f right, Vector3f up) {
        Vector3f helper = Math.abs(normal.y) < 0.95F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        normal.cross(helper, right).normalize();
        right.cross(normal, up).normalize();
    }

    private static void vertex(Matrix4f matrix, VertexConsumer consumer, Vector3f p, float u, float v, int colour) {
        consumer.addVertex(matrix, p.x, p.y, p.z).setUv(u, v).setColor(colour);
    }
}
