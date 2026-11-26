package com.efkrdnz.magical.client.particle;

import com.efkrdnz.magical.inscription.core.Draconic;
import com.efkrdnz.magical.particle.DraconicRingOptions;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A spell's name in Draconic, hung where it was cast: the ring, its start, its partings and each letter in
 * its circle, drawn as flat lines in the plane its face looks out of. It inks on, turns a sixth of the way
 * round clockwise and is gone in {@link Draconic#LIFE} ticks. Full bright, no depth written.
 *
 * <p>The caster's own ring, seen from inside arm's length, is drawn small: at the hand it would be the
 * whole view.
 */
public final class DraconicRingParticle extends Particle {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final float LINE = 0.032F;
    private static final float GLOW = 2.4F;
    /** Scratch for one segment at a time: a ring is hundreds of them a frame. */
    private final Vector3f a = new Vector3f();
    private final Vector3f b = new Vector3f();
    private final Vector3f along = new Vector3f();
    private final Vector3f side = new Vector3f();
    private final Vector3f reach = new Vector3f();
    private static final double NEAR = 1.6D;
    private static final float NEAR_SHARE = 0.12F;

    private final List<float[]> lines;
    private final float radius;
    private final Vector3f face;
    private final Vector3f up;
    private final Vector3f right;
    private final int core;
    private final int glow;

    private DraconicRingParticle(ClientLevel level, double x, double y, double z, DraconicRingOptions options) {
        super(level, x, y, z);
        this.lines = Draconic.ring(options.word());
        this.radius = options.radius();
        this.face = new Vector3f(options.dx(), options.dy(), options.dz());
        Vector3f upright = new Vector3f(0.0F, 1.0F, 0.0F);
        if (Math.abs(face.y) > 0.98F) {
            upright.set(0.0F, 0.0F, -1.0F);
        }
        this.up = upright.sub(new Vector3f(face).mul(upright.dot(face))).normalize();
        this.right = new Vector3f(face).cross(up).normalize();
        this.core = mix(options.colour(), 0xFFFFFF, 0.55F);
        this.glow = options.colour();
        this.lifetime = Draconic.LIFE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime || lines.isEmpty()) {
            remove();
        }
    }

    /** Never on a sheet: see {@link #renderCustom}. */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        return new AABB(x, y, z, x, y, z).inflate(radius * 1.3F);
    }

    /** How much of it is there: inked on over three ticks, gone over the last six. */
    static float shown(float t) {
        float in = Mth.clamp(t * Draconic.LIFE / 3.0F, 0.0F, 1.0F);
        float out = Mth.clamp((1.0F - t) * Draconic.LIFE / 6.0F, 0.0F, 1.0F);
        return Math.min(in, out);
    }

    @Override
    public void renderCustom(PoseStack poses, MultiBufferSource buffers, Camera camera, float partial) {
        float t = Mth.clamp((age + partial) / lifetime, 0.0F, 1.0F);
        float alpha = shown(t);
        if (alpha <= 0.01F) {
            return;
        }
        Vec3 eye = camera.getPosition();
        float cx = (float) (Mth.lerp(partial, xo, x) - eye.x);
        float cy = (float) (Mth.lerp(partial, yo, y) - eye.y);
        float cz = (float) (Mth.lerp(partial, zo, z) - eye.z);
        double away = Math.sqrt(cx * cx + cy * cy + cz * cz);
        float size = radius * (0.9F + 0.1F * t);
        if (away < NEAR && !camera.isDetached()) {
            size = Math.min(size, (float) away * NEAR_SHARE);
        }
        float turn = (float) Math.toRadians(Draconic.TURN * (1.0F - (1.0F - t) * (1.0F - t)));
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        PoseStack.Pose pose = poses.last();
        for (int pass = 0; pass < 2; pass++) {
            float width = size * LINE * (pass == 0 ? GLOW : 1.0F);
            int argb = Math.round(alpha * (pass == 0 ? 0.16F : 0.95F) * 255.0F) << 24 | (pass == 0 ? glow : core);
            for (float[] line : lines) {
                for (int i = 0; i + 3 < line.length; i += 2) {
                    segment(out, pose, cx, cy, cz, size, cos, sin, line[i], line[i + 1], line[i + 2], line[i + 3], width, argb);
                }
            }
        }
    }

    private void segment(VertexConsumer out, PoseStack.Pose pose, float cx, float cy, float cz, float size, float cos, float sin,
            float x0, float y0, float x1, float y1, float width, int argb) {
        Vector3f a = place(this.a, cx, cy, cz, size, cos, sin, x0, y0);
        Vector3f b = place(this.b, cx, cy, cz, size, cos, sin, x1, y1);
        Vector3f along = this.along.set(b).sub(a);
        float length = along.length();
        if (length < 1.0E-5F) {
            return;
        }
        along.div(length);
        Vector3f side = this.side.set(face).cross(along).mul(width * 0.5F);
        Vector3f reach = this.reach.set(along).mul(width * 0.5F);
        a.sub(reach);
        b.add(reach);
        vertex(out, pose, a.x + side.x, a.y + side.y, a.z + side.z, argb);
        vertex(out, pose, b.x + side.x, b.y + side.y, b.z + side.z, argb);
        vertex(out, pose, b.x - side.x, b.y - side.y, b.z - side.z, argb);
        vertex(out, pose, a.x - side.x, a.y - side.y, a.z - side.z, argb);
    }

    /** A point of the ring, turned, in the plane of its face: x along {@link #right}, y down along -{@link #up}. */
    private Vector3f place(Vector3f into, float cx, float cy, float cz, float size, float cos, float sin, float x, float y) {
        float u = (x * cos - y * sin) * size;
        float v = (x * sin + y * cos) * size;
        return into.set(cx + right.x * u - up.x * v, cy + right.y * u - up.y * v, cz + right.z * u - up.z * v);
    }

    private void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, int argb) {
        out.addVertex(pose, x, y, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, face.x, face.y, face.z);
    }

    private static int mix(int from, int to, float k) {
        int r = Math.round(Mth.lerp(k, from >> 16 & 0xFF, to >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(k, from >> 8 & 0xFF, to >> 8 & 0xFF));
        int b = Math.round(Mth.lerp(k, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }

    public static final class Provider implements ParticleProvider<DraconicRingOptions> {
        @Override
        public Particle createParticle(DraconicRingOptions options, ClientLevel level, double x, double y, double z, double xd, double yd,
                double zd) {
            return options.word().isEmpty() || Minecraft.getInstance().options.particles().get().getId() >= 2 ? null
                    : new DraconicRingParticle(level, x, y, z, options);
        }
    }
}
