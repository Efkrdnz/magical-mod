package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.puppet.ClientPuppets.Cut;
import com.efkrdnz.magical.client.puppet.ClientPuppets.Shown;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.entity.puppet.CradleEntity;
import com.efkrdnz.magical.entity.puppet.GreatPuppetEntity;
import com.efkrdnz.magical.magic.kinesis.puppet.CradleWeb;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandCurve;
import com.efkrdnz.magical.network.StrandsPayload.State;
import com.efkrdnz.magical.network.TiesPayload;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

/** Every string, as a ribbon turned to the eye over a copy of the finished frame: a tight one bends what is beside it. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class StrandRenderer {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_strand"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    private static final double FARTHEST = 128.0D;
    /** Half of one, in blocks, loose and tight, and what it is never under, in pixels. */
    private static final double THICK = 0.021D;
    private static final double THIN = 0.014D;
    private static final double PIXELS = 1.05D;
    /** How far to either side of it there is anything to draw, in its own halves. */
    static final float BESIDE = 9.0F;
    private static final int POINTS = 28;
    private static final int CURLED = 14;
    private static final double SLACKEST = 1.3D;
    private static final double LIGHT_RUNS = 0.45D;
    private static final double LIGHT_WIDE = 0.12D;

    private StrandRenderer() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    /** What there is to say of one to the shader: how tight it is, how lit along it, and how much of it there is. */
    private record Told(double tension, double lit, double litAt, double alpha) {}

    private record Eye(Vec3 at, double pixel) {}

    /** What is on the end of one, and which way it points. */
    public record Weight(Vec3 at, Vec3 way) {}

    public static List<Weight> weights(float partial) {
        List<Weight> all = new ArrayList<>();
        for (int wielder : ClientPuppets.wielders()) {
            for (Shown shown : ClientPuppets.strings(wielder)) {
                Vec3 near = ClientPuppets.tip(wielder, shown.side(), shown.finger(), partial);
                Vec3 far = ClientPuppets.far(wielder, shown, partial);
                if (far.distanceTo(near) > 0.3D) {
                    all.add(new Weight(far, far.subtract(near).normalize()));
                }
            }
        }
        return all;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || ClientPuppets.isEmpty() && !spectacle(minecraft) || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        Camera camera = event.getCamera();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        // Blocks to a pixel, a block away.
        double pixel = 2.0D / (event.getProjectionMatrix().m11() * Math.max(1, minecraft.getMainRenderTarget().height));
        mesh(builder, new Eye(camera.getPosition(), pixel), partial);
        MeshData built = builder.build();
        if (built == null) {
            return;
        }
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            // At this stage the event's model-view is the projection: the camera is rebuilt from itself.
            modelView.identity().rotate(camera.rotation().conjugate(new Quaternionf()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            draw(built, RendScene.frame());
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, type);
        }
    }

    private static void draw(MeshData built, int picture) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, picture);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            built.close();
        } else {
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    // ---- what there is ----

    /** Whether there is a web or a giant to draw strings for. */
    private static boolean spectacle(Minecraft minecraft) {
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof CradleEntity || entity instanceof GreatPuppetEntity) {
                return true;
            }
        }
        return false;
    }

    private static void spectacles(BufferBuilder builder, Eye eye, float partial) {
        for (net.minecraft.world.entity.Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity instanceof CradleEntity cradle) {
                cradle(builder, eye, cradle, partial);
            } else if (entity instanceof GreatPuppetEntity giant) {
                giant(builder, eye, giant, partial);
            }
        }
    }

    /** Ten lines of wire, every point of them where it caught or where it has gone; once snapped, they fall slack and go. */
    private static void cradle(BufferBuilder builder, Eye eye, CradleEntity cradle, float partial) {
        double age = cradle.age(partial);
        double t = Math.min(age, CradleWeb.TICKS);
        double snapped = Mth.clamp((age - CradleWeb.TICKS) / CradleWeb.SNAPPED, 0.0D, 1.0D);
        Told told = new Told(1.0D - snapped, Math.max(0.0D, 1.0D - age / CradleWeb.TICKS), (age * 0.13D) % 1.0D, 1.0D - snapped * snapped);
        for (int line = 0; line < CradleWeb.LINES * 2; line++) {
            Vec3[] points = new Vec3[CradleWeb.POINTS];
            for (int point = 0; point < CradleWeb.POINTS; point++) {
                double u = point / (CradleWeb.POINTS - 1.0D);
                double sag = snapped * snapped * 1.6D * Math.sin(Math.PI * u) + snapped * 0.4D;
                points[point] = cradle.point(line, point, t).add(0.0D, -sag, 0.0D);
            }
            ribbon(builder, eye, points, told);
        }
    }

    /** Twelve strings from the hands in the sky, tight, those that are left. */
    private static void giant(BufferBuilder builder, Eye eye, GreatPuppetEntity giant, float partial) {
        if (giant.plan() == null) {
            return;
        }
        double t = giant.timelineTick() + partial;
        int down = giant.downAt();
        double gone = down < 0 ? 0.0D : Mth.clamp((t - down) / 12.0D, 0.0D, 1.0D);
        if (gone >= 1.0D) {
            return;
        }
        GiantPose.Frame frame = giant.frame(t);
        GiantPose pose = GiantPose.of(giant.boxes(), frame);
        Vec3 base = giant.getPosition(partial);
        double appear = Math.min(1.0D, t / 20.0D);
        for (GiantPose.Thread thread : pose.threads(giant.boxes(), frame, giant.tall())) {
            Vec3 top = GiantPose.world(thread.top(), base, giant.facing());
            Vec3 bottom = GiantPose.world(thread.bottom(), base, giant.facing());
            Vec3[] points = StrandCurve.hung(top, bottom, top.distanceTo(bottom) * (1.0D + 0.04D * gone), POINTS);
            ribbon(builder, eye, points, new Told(1.0D - gone, 0.0D, 0.0D, appear * (1.0D - gone)));
        }
    }

    private static void mesh(BufferBuilder builder, Eye eye, float partial) {
        spectacles(builder, eye, partial);
        for (int wielder : ClientPuppets.wielders()) {
            for (Shown shown : ClientPuppets.strings(wielder)) {
                string(builder, eye, wielder, shown, partial);
            }
        }
        for (List<TiesPayload.Row> rows : ClientPuppets.ties().values()) {
            for (TiesPayload.Row row : rows) {
                tie(builder, eye, row, partial);
            }
        }
        for (Cut cut : ClientPuppets.cuts()) {
            double t = (cut.age()[0] + partial) / ClientPuppets.CURLS;
            double alpha = 1.0D - Mth.clamp((t - 0.6D) / 0.4D, 0.0D, 1.0D);
            Vec3 near = ClientPuppets.tip(cut.wielder(), cut.side(), cut.finger(), partial);
            Told told = new Told(0.0D, Math.max(0.0D, 1.0D - t * 5.0D), 1.0D, alpha);
            ribbon(builder, eye, StrandCurve.curled(near, cut.at(), t, CURLED), told);
            if (ClientPuppets.isThere(cut.end())) {
                ribbon(builder, eye, StrandCurve.curled(ClientPuppets.end(cut.end(), partial), cut.at(), t, CURLED), told);
            }
        }
    }

    private static void string(BufferBuilder builder, Eye eye, int wielder, Shown shown, float partial) {
        if (Minecraft.getInstance().level == null || Minecraft.getInstance().level.getEntity(wielder) == null) {
            return;
        }
        Vec3 near = ClientPuppets.tip(wielder, shown.side(), shown.finger(), partial);
        Vec3 far = ClientPuppets.far(wielder, shown, partial);
        double span = near.distanceTo(far);
        if (span < 0.02D || Math.min(near.distanceTo(eye.at), far.distanceTo(eye.at)) > FARTHEST) {
            return;
        }
        double tension = ClientPuppets.tension(wielder, shown, partial);
        double slack = Math.min(SLACKEST, ClientPuppets.slack(wielder, shown, partial));
        Vec3[] points = StrandCurve.hung(near, far, span * Mth.lerp(tension, slack, 1.0D), POINTS);
        wave(points, shown, far.subtract(near).normalize(), span, tension, partial);
        double lit = shown.lit < ClientPuppets.LIGHTS ? 1.0D - (shown.lit + partial) / ClientPuppets.LIGHTS : 0.0D;
        ribbon(builder, eye, points, new Told(tension, lit, shown.litAt, 1.0D));
    }

    /** A string left tied: from what it hangs from, or between two things; a hand in the air is a cross of wood. */
    private static void tie(BufferBuilder builder, Eye eye, TiesPayload.Row row, float partial) {
        if (!ClientPuppets.isThere(row.from()) || !ClientPuppets.isThere(row.to())) {
            return;
        }
        Vec3 from = ClientPuppets.end(row.from(), partial);
        Vec3 to = ClientPuppets.end(row.to(), partial);
        double span = from.distanceTo(to);
        if (span < 0.02D || Math.min(from.distanceTo(eye.at), to.distanceTo(eye.at)) > FARTHEST) {
            return;
        }
        double tension = Mth.clamp((span / Math.max(0.5D, row.length()) - 0.9D) / 0.07D, 0.0D, 1.0D);
        Vec3[] points = StrandCurve.hung(from, to, Math.max(span, row.length() * Mth.lerp(tension, 1.06D, 1.0D)), POINTS);
        ribbon(builder, eye, points, new Told(tension, 0.0D, 0.0D, 1.0D));
        if (row.inAir()) {
            Told wood = new Told(1.0D, 0.0D, 0.0D, 1.0D);
            double turn = (Minecraft.getInstance().level.getGameTime() + partial) * 0.02D + row.id();
            Vec3 a = new Vec3(Math.cos(turn), 0.0D, Math.sin(turn)).scale(0.45D);
            Vec3 b = new Vec3(-a.z, 0.0D, a.x);
            ribbon(builder, eye, new Vec3[] {from.subtract(a), from, from.add(a)}, wood);
            ribbon(builder, eye, new Vec3[] {from.subtract(b), from, from.add(b)}, wood);
        }
    }

    /** What has been plucked shakes, and what is in the air snakes. */
    private static void wave(Vec3[] points, Shown shown, Vec3 along, double span, double tension, float partial) {
        Vec3 side = along.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(along);
        double age = shown.age + partial;
        double loose = shown.left != null ? 0.5D : shown.row.state() == State.FLYING ? 0.22D : shown.row.state() == State.MISSED ? 0.16D : 0.0D;
        double hum = 0.004D * tension;
        for (int i = 1; i < points.length - 1; i++) {
            double u = i / (points.length - 1.0D);
            double plucked = StrandCurve.plucked(u, shown.plucked + partial, shown.hard * Math.min(1.0D, 0.25D + span * 0.06D));
            double body = Math.sin(Math.PI * u);
            double turn = u * 14.0D - age * 1.9D + shown.finger();
            points[i] = points[i].add(side.scale(plucked + body * (loose * Math.sin(turn) * 0.6D + hum * Math.sin(age * 4.7D + shown.finger() * 2.0D))))
                    .add(up.scale(0.6D * plucked + body * loose * Math.cos(turn) * 0.6D));
        }
    }

    // ---- as a ribbon ----

    private static void ribbon(BufferBuilder builder, Eye eye, Vec3[] points, Told told) {
        double[] run = new double[points.length];
        for (int i = 1; i < points.length; i++) {
            run[i] = run[i - 1] + points[i].distanceTo(points[i - 1]);
        }
        Vec3[] across = across(points, eye.at);
        for (int i = 0; i + 1 < points.length; i++) {
            float a = (float) run[i];
            float b = (float) run[i + 1];
            double ua = i / (points.length - 1.0D);
            double ub = (i + 1) / (points.length - 1.0D);
            Vec3 wa = across[i].scale(half(points[i], eye, told.tension));
            Vec3 wb = across[i + 1].scale(half(points[i + 1], eye, told.tension));
            vertex(builder, points[i].subtract(wa), eye, a, -BESIDE, told, ua);
            vertex(builder, points[i + 1].subtract(wb), eye, b, -BESIDE, told, ub);
            vertex(builder, points[i + 1].add(wb), eye, b, BESIDE, told, ub);
            vertex(builder, points[i].add(wa), eye, a, BESIDE, told, ua);
        }
    }

    /** Half of the whole ribbon there. */
    private static double half(Vec3 at, Eye eye, double tension) {
        return BESIDE * Math.max(Mth.lerp(tension, THICK, THIN), PIXELS * eye.pixel * at.distanceTo(eye.at));
    }

    private static Vec3[] across(Vec3[] points, Vec3 eye) {
        Vec3[] ways = new Vec3[points.length];
        Vec3 last = new Vec3(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < ways.length; i++) {
            Vec3 along = points[Math.min(i + 1, ways.length - 1)].subtract(points[Math.max(i - 1, 0)]);
            Vec3 way = along.normalize().cross(points[i].subtract(eye).normalize());
            way = way.lengthSqr() < 1.0E-4D ? last : way.normalize();
            last = i > 0 && way.dot(last) < 0.0D ? way.scale(-1.0D) : way;
            ways[i] = last;
        }
        return ways;
    }

    private static void vertex(BufferBuilder builder, Vec3 at, Eye eye, float run, float side, Told told, double u) {
        // The light of a cut runs out both ways from where that was.
        double from = Math.abs(u - told.litAt) - (1.0D - told.lit) * LIGHT_RUNS;
        double lit = told.lit * Math.exp(-from * from / (LIGHT_WIDE * LIGHT_WIDE));
        builder.addVertex((float) (at.x - eye.at.x), (float) (at.y - eye.at.y), (float) (at.z - eye.at.z)).setUv(run, side)
                .setColor(Mth.clamp((int) (told.tension * 255.0D), 0, 255), Mth.clamp((int) (lit * 255.0D), 0, 255), 0, Mth.clamp((int) (told.alpha * 255.0D), 0, 255));
    }
}
