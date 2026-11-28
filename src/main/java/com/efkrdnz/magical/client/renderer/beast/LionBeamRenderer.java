package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.lion.SolarBeams;
import com.efkrdnz.magical.entity.beast.LionBeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * An Ashmane's beams, additive on {@code MagicalRenderTypes.lionBeam()} (lightning's blend, no depth write). Every band is drawn soft:
 * full at its spine and nothing at its edges, so layers of it read as light rather than as glass.
 *
 * <ul>
 * <li>The Sun Lance, charging: a sun growing in the jaws, and a thread of dashes running out to where
 * it will burn - solid once the aim has frozen. Firing: a white-hot core in an orange body in a red
 * halo, two strands twisting round it, rings running out along it, a flare at the jaws and one where
 * it strikes.</li>
 * <li>A Corona Ray: a zig-zag from the jaws to its tip, thickening and straightening as it charges,
 * a coal at the tip; once locked it burns whiter and flickers.</li>
 * </ul>
 */
public class LionBeamRenderer extends EntityRenderer<LionBeamEntity, LionBeamRenderer.State> {
    static final int HALO = 0xFF3A00;
    static final int BODY = 0xFF8A14;
    static final int CORE = 0xFFF3CF;
    static final int WHITE = 0xFFFDF6;

    public static final class State extends EntityRenderState {
        Vec3 from = Vec3.ZERO;
        Vec3 tip = Vec3.ZERO;
        LionBeamEntity.Kind kind = LionBeamEntity.Kind.LANCE;
        LionBeamEntity.Phase phase = LionBeamEntity.Phase.CHARGE;
        float charge;
        float width;
        float phaseTicks;
        float age;
        boolean struck;
        int index;
        int id;
    }

    public LionBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LionBeamEntity beam, State state, float partialTick) {
        super.extractRenderState(beam, state, partialTick);
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        state.from = beam.fromAt(partialTick).subtract(origin);
        state.tip = beam.tipAt(partialTick).subtract(origin);
        state.kind = beam.kind();
        state.phase = beam.phase();
        state.charge = beam.charge();
        state.width = beam.width();
        state.phaseTicks = beam.phaseTicks(partialTick);
        state.age = beam.age() + partialTick;
        state.struck = beam.struck();
        state.index = beam.index();
        state.id = beam.getId();
    }

    @Override
    protected AABB getBoundingBoxForCulling(LionBeamEntity beam) {
        return new AABB(beam.from(), beam.tip()).inflate(2.5);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        VertexConsumer out = buffers.getBuffer(com.efkrdnz.magical.client.renderer.MagicalRenderTypes.lionBeam());
        Matrix4f m = pose.last().pose();
        if (state.kind == LionBeamEntity.Kind.LANCE) {
            if (state.phase == LionBeamEntity.Phase.CHARGE) {
                chargingLance(m, out, state, eye);
            } else {
                firingLance(m, out, state, eye);
            }
        } else {
            ray(m, out, state, eye);
        }
    }

    // ------------------------------------------------------------------ the Sun Lance

    private static void chargingLance(Matrix4f m, VertexConsumer out, State s, Vec3 eye) {
        float w = s.width;
        float c = s.charge;
        // The sun in the jaws, breathing faster as it fills.
        float breathe = 1.0F + 0.1F * (float) Math.sin(s.age * (0.6 + 1.4 * c));
        float r = w * (0.35F + 1.5F * c) * breathe;
        sun(m, out, s.from, eye, r, c);
        // The thread: dashes running out to the tip, solid and hotter once the aim has frozen.
        Vec3 axis = s.tip.subtract(s.from);
        double length = axis.length();
        if (length < 0.2) {
            return;
        }
        Vec3 dir = axis.scale(1.0 / length);
        boolean frozen = c > 0.8F;
        float thread = 0.035F + 0.05F * c;
        if (frozen) {
            soft(m, out, new Vec3[]{s.from, s.tip}, eye, thread * 3.0F, HALO, 0.35F);
            soft(m, out, new Vec3[]{s.from, s.tip}, eye, thread, CORE, 0.8F);
        } else {
            double dash = 0.7;
            double slide = (s.age * 0.35) % dash;
            for (double d = slide; d < length; d += dash) {
                double end = Math.min(length, d + dash * 0.55);
                Vec3 a = s.from.add(dir.scale(d));
                Vec3 b = s.from.add(dir.scale(end));
                soft(m, out, new Vec3[]{a, b}, eye, thread * 2.5F, BODY, 0.25F + 0.4F * c);
            }
        }
        if (s.struck) {
            disc(m, out, s.tip, eye, 0.2F + 0.35F * c, HALO, frozen ? 0.8F : 0.4F);
        }
    }

    private static void firingLance(Matrix4f m, VertexConsumer out, State s, Vec3 eye) {
        Vec3 axis = s.tip.subtract(s.from);
        double length = axis.length();
        if (length < 0.05) {
            return;
        }
        Vec3 dir = axis.scale(1.0 / length);
        // It comes out of the jaws fat and settles.
        float flare = 1.0F + 0.9F * (float) Math.max(0.0, 1.0 - s.phaseTicks / 4.0);
        float w = s.width * flare * (1.0F + 0.06F * (float) Math.sin(s.age * 2.1));
        Vec3[] spine = bent(s.from, s.tip, eye, s.id, s.age, SolarBeams.LANCE_BEND);
        soft(m, out, spine, eye, w * 5.0F, HALO, 0.4F);
        soft(m, out, spine, eye, w * 2.4F, BODY, 0.85F);
        soft(m, out, spine, eye, w * 1.1F, CORE, 1.0F);
        soft(m, out, spine, eye, w * 0.55F, WHITE, 1.0F);
        // Two strands twisting about the beam.
        Vec3 u = across(dir);
        Vec3 v = dir.cross(u).normalize();
        int steps = Math.max(4, (int) Math.ceil(length / 0.35));
        for (int strand = 0; strand < 2; strand++) {
            Vec3[] coil = new Vec3[steps + 1];
            for (int i = 0; i <= steps; i++) {
                double d = length * i / steps;
                double a = d * 1.6 - s.age * 0.9 + strand * Math.PI;
                double rad = w * 0.95 * Math.min(1.0, d / 0.8);
                coil[i] = s.from.add(dir.scale(d)).add(u.scale(Math.cos(a) * rad)).add(v.scale(Math.sin(a) * rad));
            }
            soft(m, out, coil, eye, w * 0.4F, BODY, 0.7F);
        }
        // Rings running out along it.
        double spacing = 2.2;
        double run = (s.age * 0.8) % spacing;
        for (double d = run; d < length; d += spacing) {
            float fade = (float) Math.min(1.0, (length - d) / 2.0);
            ring(m, out, s.from.add(dir.scale(d)), dir, eye, w * (1.3F + 0.25F * (float) (d / length)), w * 0.25F, BODY, 0.55F * fade);
        }
        // Flares at both ends.
        disc(m, out, s.from, eye, w * 3.2F, HALO, 0.6F);
        disc(m, out, s.from, eye, w * 1.6F, CORE, 1.0F);
        if (s.struck) {
            disc(m, out, s.tip, eye, w * 4.5F, HALO, 0.75F);
            disc(m, out, s.tip, eye, w * 2.2F, CORE, 1.0F);
            for (int i = 0; i < 5; i++) {
                long seed = s.id * 131L + ((long) s.age / 2) * 7 + i;
                Vec3 d = new Vec3(SolarBeams.hash(seed, 1), SolarBeams.hash(seed, 2), SolarBeams.hash(seed, 3));
                if (d.lengthSqr() > 1.0E-3) {
                    Vec3 end = s.tip.add(d.normalize().scale(w * (2.5 + 2.0 * Math.abs(SolarBeams.hash(seed, 4)))));
                    soft(m, out, new Vec3[]{s.tip, end}, eye, w * 0.5F, BODY, 0.8F);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the Corona Rays

    private static void ray(Matrix4f m, VertexConsumer out, State s, Vec3 eye) {
        double length = s.tip.distanceTo(s.from);
        boolean locked = s.phase == LionBeamEntity.Phase.LOCK;
        float c = s.charge;
        float w = s.width * (0.7F + 0.7F * c) * (locked ? 1.25F : 1.0F);
        float flicker = locked ? 0.8F + 0.2F * (float) Math.sin(s.age * 2.7 + s.index) : 1.0F;
        if (length >= 0.1) {
            Vec3[] spine = bent(s.from, s.tip, eye, s.id * 17L + s.index, s.age, SolarBeams.rayBend(c));
            soft(m, out, spine, eye, w * 4.0F, HALO, 0.35F * flicker);
            soft(m, out, spine, eye, w * 1.8F, BODY, 0.8F * flicker);
            soft(m, out, spine, eye, w * 0.7F, locked ? WHITE : CORE, 1.0F);
        }
        // The coal at its tip, and the light where it leaves the jaws.
        float coal = w * (2.0F + 1.5F * c) * (locked ? 1.4F : 1.0F);
        disc(m, out, s.tip, eye, coal * 1.8F, HALO, 0.5F * flicker);
        disc(m, out, s.tip, eye, coal, locked ? WHITE : CORE, 0.95F);
        disc(m, out, s.from, eye, w * 2.2F, BODY, 0.5F);
    }

    // ------------------------------------------------------------------ drawing

    /** A sun: a wide halo, a body, a white heart; brighter the fuller it is. */
    private static void sun(Matrix4f m, VertexConsumer out, Vec3 at, Vec3 eye, float r, float fill) {
        disc(m, out, at, eye, r * 2.8F, HALO, 0.25F + 0.35F * fill);
        disc(m, out, at, eye, r * 1.5F, BODY, 0.55F + 0.35F * fill);
        disc(m, out, at, eye, r * 0.7F, CORE, 1.0F);
        disc(m, out, at, eye, r * 0.35F, WHITE, 1.0F);
    }

    /** The points of a beam from {@code a} to {@code b}, bent off its chord in a zig-zag turned to the eye. */
    private static Vec3[] bent(Vec3 a, Vec3 b, Vec3 eye, long seed, double t, double amplitude) {
        double length = a.distanceTo(b);
        int n = SolarBeams.segments(length);
        Vec3 axis = b.subtract(a).normalize();
        Vec3 side = axis.cross(eye.subtract(a.add(b).scale(0.5)));
        side = side.lengthSqr() < 1.0E-8 ? across(axis) : side.normalize();
        Vec3 up = side.cross(axis).normalize();
        Vec3[] points = new Vec3[n + 1];
        for (int k = 0; k <= n; k++) {
            double[] off = SolarBeams.bend(k, n, seed, t, amplitude);
            points[k] = a.lerp(b, k / (double) n).add(side.scale(off[0])).add(up.scale(off[1]));
        }
        return points;
    }

    private static Vec3 across(Vec3 axis) {
        return Math.abs(axis.y) < 0.9 ? axis.cross(new Vec3(0, 1, 0)).normalize() : axis.cross(new Vec3(1, 0, 0)).normalize();
    }

    /** A band along {@code points}, turned to the eye, full at its spine and nothing at its edges. */
    static void soft(Matrix4f m, VertexConsumer out, Vec3[] points, Vec3 eye, float width, int rgb, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        // One edge per point, shared by the two segments that meet there: an edge per segment left a
        // wedge at every bend where the glow did not reach, and it read as a dark seam.
        int n = points.length;
        Vec3[] sides = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 tangent = points[Math.min(n - 1, i + 1)].subtract(points[Math.max(0, i - 1)]);
            Vec3 side = tangent.cross(eye.subtract(points[i]));
            sides[i] = side.lengthSqr() < 1.0E-10 ? null : side.normalize().scale(width * 0.5);
        }
        for (int i = 0; i < n - 1; i++) {
            Vec3 p0 = points[i];
            Vec3 p1 = points[i + 1];
            Vec3 s0 = sides[i];
            Vec3 s1 = sides[i + 1];
            if (s0 == null || s1 == null) {
                continue;
            }
            for (int half = -1; half <= 1; half += 2) {
                Vec3 e0 = p0.add(s0.scale(half));
                Vec3 e1 = p1.add(s1.scale(half));
                vertex(out, m, p0, r, g, b, alpha);
                vertex(out, m, e0, r, g, b, 0.0F);
                vertex(out, m, e1, r, g, b, 0.0F);
                vertex(out, m, p1, r, g, b, alpha);
            }
        }
    }

    /** A disc of light turned to the eye: full at its middle, nothing at its rim. */
    static void disc(Matrix4f m, VertexConsumer out, Vec3 at, Vec3 eye, float radius, int rgb, float alpha) {
        if (alpha <= 0.01F || radius <= 1.0E-3F) {
            return;
        }
        Vec3 look = eye.subtract(at);
        if (look.lengthSqr() < 1.0E-6) {
            return;
        }
        look = look.normalize();
        Vec3 right = across(look);
        Vec3 up = look.cross(right).normalize();
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        int segments = 14;
        for (int i = 0; i < segments; i++) {
            double a0 = 2 * Math.PI * i / segments;
            double a1 = 2 * Math.PI * (i + 1) / segments;
            Vec3 p0 = at.add(right.scale(Math.cos(a0) * radius)).add(up.scale(Math.sin(a0) * radius));
            Vec3 p1 = at.add(right.scale(Math.cos(a1) * radius)).add(up.scale(Math.sin(a1) * radius));
            vertex(out, m, at, r, g, b, alpha);
            vertex(out, m, p0, r, g, b, 0.0F);
            vertex(out, m, p1, r, g, b, 0.0F);
            vertex(out, m, at, r, g, b, alpha);
        }
    }

    /** A ring about {@code axis} through {@code at}, drawn as a soft band turned to the eye. */
    private static void ring(Matrix4f m, VertexConsumer out, Vec3 at, Vec3 axis, Vec3 eye, float radius, float width, int rgb, float alpha) {
        Vec3 u = across(axis);
        Vec3 v = axis.cross(u).normalize();
        int segments = 16;
        Vec3[] loop = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double a = 2 * Math.PI * i / segments;
            loop[i] = at.add(u.scale(Math.cos(a) * radius)).add(v.scale(Math.sin(a) * radius));
        }
        soft(m, out, loop, eye, width, rgb, alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, Vec3 p, float r, float g, float b, float a) {
        out.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }
}
