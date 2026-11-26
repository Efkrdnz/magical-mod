package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Slit;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Slit.Sample;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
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

/** The air a blade of Swordhand has gone through, over a copy of the finished frame, as {@code ResoundRenderer} draws a sound. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class SlitRenderer {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_swordhand"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    private static final double FARTHEST = 96.0D;
    /** Where along the blade its slit runs, and how far what is torn reaches to either side, in blades. */
    private static final double POINT = 0.86D;
    private static final double WIDE = 0.26D;

    private SlitRenderer() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
        PartedRenderer.registerShaders(event);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || ClientSwordhand.slits().isEmpty()
                || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        double now = minecraft.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            // At this stage the event's model-view is the projection: the camera is rebuilt from itself.
            modelView.identity().rotate(event.getCamera().rotation().conjugate(new Quaternionf()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            int picture = RendScene.frame();
            for (Slit slit : List.copyOf(ClientSwordhand.slits())) {
                draw(slit, event.getCamera().getPosition(), now, picture);
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, type);
        }
    }

    private static void draw(Slit slit, Vec3 camera, double now, int picture) {
        List<Sample> samples = slit.samples();
        if (samples.size() < 2 || Math.min(samples.get(0).base().distanceTo(camera), samples.get(0).tip().distanceTo(camera)) > FARTHEST) {
            return;
        }
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        int last = samples.size() - 1;
        for (int i = 0; i < last; i++) {
            // How far along the whole cut this is, for the two ends of it to come to a point.
            edge(builder, samples.get(i), samples.get(i + 1), camera, now, i / (float) last, (i + 1) / (float) last);
        }
        Vec3[] across = across(samples, camera);
        for (int i = 0; i < last; i++) {
            line(builder, samples.get(i), samples.get(i + 1), across[i], across[i + 1], camera, now, i / (float) last, (i + 1) / (float) last);
        }
        MeshData built = builder.build();
        if (built == null) {
            return;
        }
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

    private static void edge(BufferBuilder builder, Sample a, Sample b, Vec3 camera, double now, float alongA, float alongB) {
        float ageA = gone(a, now);
        float ageB = gone(b, now);
        if (ageA >= 1.0F && ageB >= 1.0F) {
            return;
        }
        vertex(builder, a.base(), camera, ageA, 0.0F, alongA, false);
        vertex(builder, b.base(), camera, ageB, 0.0F, alongB, false);
        vertex(builder, b.tip(), camera, ageB, 1.0F, alongB, false);
        vertex(builder, a.tip(), camera, ageA, 1.0F, alongA, false);
    }

    /** Whoever swings looks along the sheet a blade sweeps and sees it as a line: the slit is turned to the eye instead. */
    private static void line(BufferBuilder builder, Sample a, Sample b, Vec3 acrossA, Vec3 acrossB, Vec3 camera, double now, float alongA, float alongB) {
        float ageA = gone(a, now);
        float ageB = gone(b, now);
        if (ageA >= 1.0F && ageB >= 1.0F) {
            return;
        }
        vertex(builder, point(a).subtract(acrossA), camera, ageA, 0.0F, alongA, true);
        vertex(builder, point(b).subtract(acrossB), camera, ageB, 0.0F, alongB, true);
        vertex(builder, point(b).add(acrossB), camera, ageB, 1.0F, alongB, true);
        vertex(builder, point(a).add(acrossA), camera, ageA, 1.0F, alongA, true);
    }

    private static Vec3 point(Sample sample) {
        return sample.base().lerp(sample.tip(), POINT);
    }

    private static Vec3[] across(List<Sample> samples, Vec3 camera) {
        Vec3[] ways = new Vec3[samples.size()];
        Vec3 last = new Vec3(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < ways.length; i++) {
            Vec3 here = point(samples.get(i));
            Vec3 along = point(samples.get(Math.min(i + 1, ways.length - 1))).subtract(point(samples.get(Math.max(i - 1, 0))));
            Vec3 way = along.normalize().cross(here.subtract(camera).normalize());
            way = way.lengthSqr() < 1.0E-3D ? last : way.normalize();
            last = way.dot(last) < 0.0D && i > 0 ? way.scale(-1.0D) : way;
            ways[i] = last.scale(samples.get(i).base().distanceTo(samples.get(i).tip()) * WIDE);
        }
        return ways;
    }

    private static float gone(Sample sample, double now) {
        return (float) Mth.clamp((now - sample.time()) / ClientSwordhand.SLIT, 0.0D, 1.0D);
    }

    private static void vertex(BufferBuilder builder, Vec3 at, Vec3 camera, float age, float up, float along, boolean isLine) {
        builder.addVertex((float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z)).setUv(age, up)
                .setColor(Mth.clamp((int) (along * 255.0F), 0, 255), isLine ? 255 : 0, 255, 255);
    }
}
