package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Before as the client sees it, read off {@link BeforeShape} at this moment (rendertype_before_shell,
 * written through {@link DeepPaint}, which writes this vertex format for the package).
 *
 * <ul>
 *   <li>The dome: a hemisphere cut a little under the centre, nearly invisible - a grey film, its
 *       half-erased script and the seam of light where it meets the ground. It gathers through the
 *       omen and fades as the world comes back.</li>
 *   <li>The front: a band standing on the circle the transmutation has reached, invisible but for the
 *       line where it cuts the ground, so a thin ring of light runs out across the land. Run backward,
 *       rim inward, it is the return.</li>
 * </ul>
 *
 * <p>What is grey is grey because the blocks are; the colour stopping at the dome for an eye outside
 * it is the post pass's ({@code BeforeScreen}).
 */
public final class BeforeRenderer {
    private static final int SEGMENTS = 96;
    private static final int RINGS = 28;
    private static final int FRONT_SEGMENTS = 160;
    /** How far under and over the cast's height the front's band stands, to meet uneven ground. */
    private static final float BAND_FOOT = -12.0F;
    private static final float BAND_TOP = 28.0F;
    private static final float FRONT_FADE = 12.0F;
    private static final float ASH_R = 0xE0 / 255.0F;
    private static final float ASH_G = 0xDF / 255.0F;
    private static final float ASH_B = 0xDB / 255.0F;

    private BeforeRenderer() {}

    /** What a frame of Before needs, copied out of the entity. */
    public static final class Frame {
        BeforeShape shape;
        float t;
    }

    /** Everything the dome may draw on: its hemisphere and the band under it. */
    public static AABB reach(PrimordialEntity cast) {
        double r = cast.before().radius() + 4.0D;
        Vec3 at = cast.position();
        return new AABB(at.x - r, at.y + BAND_FOOT - 2.0D, at.z - r, at.x + r, at.y + r, at.z + r);
    }

    /** The law time this client is at, including the omen as negative ticks. */
    public static float time(PrimordialEntity cast, float partial) {
        return cast.ageAt(cast.level().getGameTime()) + partial;
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        frame.shape = cast.before();
        frame.t = time(cast, partial);
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        BeforeShape shape = frame.shape;
        if (shape == null || frame.t > shape.length() + shape.aftermath()) {
            return;
        }
        DeepPaint paint = new DeepPaint(DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.before()), poseStack.last().pose());
        float dome = (float) shape.dome(frame.t, PrimordialEntity.OMEN);
        if (dome > 0.005F) {
            shell(paint, shape, dome);
        }
        float front = frontStrength(shape, frame.t);
        if (front > 0.005F) {
            band(paint, (float) frontRadius(shape, frame.t), front);
        }
    }

    /** Where the front is drawn: running out while the world turns, running back once the law ends. */
    public static double frontRadius(BeforeShape shape, float t) {
        return t < shape.length() ? shape.front(t) : shape.held(t);
    }

    /** How bright the front is: full while it runs, fading as it settles; Silence's is a ghost of it. */
    public static float frontStrength(BeforeShape shape, float t) {
        float k;
        if (t < 0.0F) {
            k = 0.0F;
        } else if (t < shape.length()) {
            k = 1.0F - Mth.clamp((t - BeforeShape.FRONT_TICKS) / FRONT_FADE, 0.0F, 1.0F);
        } else {
            float s = (float) shape.returned(t);
            k = s >= 1.0F ? 0.0F : 1.0F - Mth.clamp((s - 0.9F) / 0.1F, 0.0F, 1.0F);
        }
        return shape.changes() ? k : k * 0.4F;
    }

    private static void shell(DeepPaint paint, BeforeShape shape, float strength) {
        float r = (float) shape.radius();
        float low = -(float) Math.asin(Math.min(1.0D, BeforeShape.BELOW / shape.radius()));
        float high = Mth.HALF_PI;
        int radius = Mth.clamp(Math.round(r), 1, 1000);
        paint.kind(0, radius).colour(ASH_R, ASH_G, ASH_B, strength);
        for (int i = 0; i < RINGS; i++) {
            float lat0 = Mth.lerp((float) i / RINGS, low, high);
            float lat1 = Mth.lerp((float) (i + 1) / RINGS, low, high);
            for (int j = 0; j < SEGMENTS; j++) {
                float az0 = Mth.TWO_PI * j / SEGMENTS;
                float az1 = Mth.TWO_PI * (j + 1) / SEGMENTS;
                shellVertex(paint, r, az0, lat0);
                shellVertex(paint, r, az1, lat0);
                shellVertex(paint, r, az1, lat1);
                shellVertex(paint, r, az0, lat1);
            }
        }
    }

    private static void shellVertex(DeepPaint paint, float r, float az, float lat) {
        float flat = Mth.cos(lat) * r;
        paint.vertex(Mth.cos(az) * flat, Mth.sin(lat) * r, Mth.sin(az) * flat, az, lat, 0.0F, 0.0F);
    }

    /** The band on the circle of {@code radius}: invisible but where it meets the ground. */
    private static void band(DeepPaint paint, float radius, float strength) {
        if (radius < 0.5F) {
            return;
        }
        paint.kind(1, 0).colour(ASH_R, ASH_G, ASH_B, strength);
        int segments = Mth.clamp((int) (radius * 1.6F), 24, FRONT_SEGMENTS);
        for (int j = 0; j < segments; j++) {
            float a0 = Mth.TWO_PI * j / segments;
            float a1 = Mth.TWO_PI * (j + 1) / segments;
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;
            paint.vertex(x0, BAND_FOOT, z0, a0 * radius, BAND_FOOT, 0.0F, 0.0F);
            paint.vertex(x1, BAND_FOOT, z1, a1 * radius, BAND_FOOT, 0.0F, 0.0F);
            paint.vertex(x1, BAND_TOP, z1, a1 * radius, BAND_TOP, 1.0F, 0.0F);
            paint.vertex(x0, BAND_TOP, z0, a0 * radius, BAND_TOP, 1.0F, 0.0F);
        }
    }
}
