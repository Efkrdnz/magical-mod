package com.efkrdnz.magical.client.renderer.blast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.efkrdnz.magical.magic.blast.BlastLook.Feature;
import com.efkrdnz.magical.magic.blast.BlastSignature.Kind;
import com.efkrdnz.magical.magic.blast.BlastTimeline;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * The air of every magical explosion in view, bent: a pass at {@code AFTER_LEVEL} over a copy of
 * the finished frame ({@link RendScene#frame()}), the way Resound shows a sound. The shock front is
 * a lens - the picture pushed out ahead of it and drawn in behind - an implosion's charge pinches
 * the world toward its heart, a hot fireball shimmers, and a front that runs over the camera
 * ripples the whole screen once. Radiance whites the screen out for anyone facing it with nothing in
 * the way, and a viewer inside a black cloud sees the world dim round them. The frame is copied once
 * for the whole pass, however many blasts are in view.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class BlastShock {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_blast_shock"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);

    static final int SHELL = 0;
    static final int LENS = 1;
    static final int HAZE = 2;
    static final int SCREEN = 3;
    static final int WHITEOUT = 4;
    static final int DIM = 5;
    private static final double FARTHEST = 192.0D;
    private static final int MOST = 12;
    /** The shell's billboard is this much bigger than the shell, so the push ahead of it has room. */
    private static final float SHELL_QUAD = 1.18F;
    private static final double WRAP = 600.0D;

    private BlastShock() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    private record Thing(double far, int mode, float[] a, float[] b, Vec3 centre, float half) {}

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        List<Thing> things = new ArrayList<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof MagicExplosionEntity blast && blast.position().distanceTo(eye) < FARTHEST + blast.timeline().reach()) {
                gather(things, blast, eye, partial, camera);
            }
        }
        if (things.isEmpty()) {
            return;
        }
        double time = minecraft.level.getGameTime() + partial;
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            // At this stage the event's model-view is the projection: the camera is rebuilt from itself.
            modelView.identity().rotate(camera.rotation().conjugate(new Quaternionf()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            List<Thing> nearest = things.stream().sorted(Comparator.comparingDouble(Thing::far)).limit(MOST).toList();
            Vector3f left = new Vector3f(camera.getLeftVector());
            Vector3f up = new Vector3f(camera.getUpVector());
            Vector3f look = new Vector3f(camera.getLookVector());
            // One copy of the frame for the whole pass: a copy per blast was a full-screen blit each.
            int frame = RendScene.frame();
            for (int i = nearest.size() - 1; i >= 0; i--) {
                draw(nearest.get(i), frame, time, left, up, look);
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, type);
        }
    }

    private static void gather(List<Thing> things, MagicExplosionEntity blast, Vec3 eye, float partial, Camera camera) {
        BlastTimeline t = blast.timeline();
        BlastLook look = BlastLook.of(blast.spec().attribute());
        float age = blast.age(partial);
        float size = blast.spec().visualSize();
        Vec3 centre = blast.getPosition(partial);
        double far = centre.distanceTo(eye);
        float[] tint = rgb(look.flame());
        if (age < 0.0F) {
            if (look.has(Feature.LENS)) {
                float k = t.charge(age);
                float half = size * (1.6F + 0.8F * (1.0F - k));
                float dark = look.has(Feature.INVERTED) ? 0.85F * k * k : 0.0F;
                things.add(new Thing(far, LENS, four(0, 0, size * 0.22F * k, (float) far), four(tint[0], tint[1], tint[2], dark), centre, half));
            }
            return;
        }
        float shock = t.shockRadius(age);
        float fade = t.shockFade(age);
        if (fade > 0.01F && shock > 0.1F) {
            float half = shock * SHELL_QUAD;
            float thickness = 0.09F + 0.05F * fade;
            things.add(new Thing(far, SHELL, four(1.0F / SHELL_QUAD, thickness, size * 0.32F * fade, (float) far),
                    four(tint[0], tint[1], tint[2], 0.4F * fade), centre, half));
            // The front running over the camera: the whole screen ripples once.
            double gap = shock - far;
            float band = size * 0.9F + 0.5F;
            if (Math.abs(gap) < band && far < t.shockRadius(t.shockTicks()) + 1.0D) {
                float phase = (float) ((gap / band) * 0.5D + 0.5D);
                float strength = 0.012F * fade * (float) (1.0D - Math.abs(gap) / band);
                things.add(new Thing(-1.0D, SCREEN, four(phase, 0, strength, 0), four(0, 0, 0, 0), eye, 0.0F));
            }
        }
        Kind kind = t.signature().kind();
        if (kind == Kind.RADIANCE) {
            whiteout(things, blast, t, age, eye, centre, far, camera);
        }
        if (t.collapses()) {
            float c = t.collapse(age);
            float hole = size * (0.08F + 0.3F * c * c * (3.0F - 2.0F * c));
            if (c > 0.0F && age < t.snapAge() + 4) {
                // The hole bends the picture round it: strongest just outside its edge.
                float half = hole * 4.0F;
                things.add(new Thing(far - 0.01D, LENS, four(1.0F / 4.0F, half, hole * 1.6F * c, (float) far),
                        four(tint[0], tint[1], tint[2], 0.0F), centre, half));
            }
        }
        if ((t.collapses() && t.smoke(age) > 0.05F) || (kind == Kind.ABYSS && t.lingering(age))) {
            // Inside a black cloud the world goes dim round the viewer.
            double cloud = t.cloudRadius(age) * (t.collapses() ? 0.7D * (1.0D - t.collapse(age)) : 1.0D);
            if (far < cloud) {
                float depth = (float) (1.0D - far / cloud);
                float dim = Math.min(0.75F, depth * 1.2F) * t.smoke(age);
                things.add(new Thing(-2.0D, DIM, four(0, 0, 0, 0), four(0, 0, 0, dim), eye, 0.0F));
            }
        }
        float hot = t.fireballFade(age) * t.heat(age);
        if (hot > 0.05F && age > 1.0F) {
            float radius = t.fireballRadius(age);
            things.add(new Thing(far + 0.01D, HAZE, four(0, 0, radius * 0.07F * hot, (float) far), four(0, 0, 0, 0),
                    centre.add(0.0D, radius * 0.6D, 0.0D), radius * 1.8F));
        }
    }

    /** Radiance: a viewer facing the flash with nothing between sees white; looking away, or behind a wall, much less. */
    private static void whiteout(List<Thing> things, MagicExplosionEntity blast, BlastTimeline t, float age, Vec3 eye, Vec3 centre,
                                 double far, Camera camera) {
        float flash = t.flash(age);
        if (flash <= 0.01F) {
            return;
        }
        double reach = blast.spec().visualSize() * 12.0D + 24.0D;
        if (far > reach) {
            return;
        }
        Vec3 to = centre.subtract(eye).normalize();
        Vector3f look = camera.getLookVector();
        double facing = Math.max(0.0D, to.x * look.x() + to.y * look.y() + to.z * look.z());
        Minecraft minecraft = Minecraft.getInstance();
        boolean hidden = minecraft.level.clip(new ClipContext(eye, centre, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                minecraft.getCameraEntity())).getType() == HitResult.Type.BLOCK;
        double near = 1.0D - far / reach;
        float white = (float) (flash * (0.25D + 0.75D * facing * facing) * near * (hidden ? 0.2D : 1.0D));
        if (white > 0.01F) {
            things.add(new Thing(-3.0D, WHITEOUT, four(0, 0, 0, 0), four(1.0F, 0.97F, 0.86F, Math.min(0.92F, white)), eye, 0.0F));
        }
    }

    private static void draw(Thing thing, int frame, double ticks, Vector3f left, Vector3f up, Vector3f look) {
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (thing.mode() >= SCREEN) {
            // A quad just in front of the lens, wide enough for any field of view.
            Vector3f middle = new Vector3f(look).mul(0.3F);
            corners(builder, middle, left, up, 1.5F);
        } else {
            Vector3f centre = new Vector3f((float) (thing.centre().x - eye.x), (float) (thing.centre().y - eye.y), (float) (thing.centre().z - eye.z));
            float distance = centre.length();
            float half = thing.half();
            if (distance > half * 1.05F) {
                // Pulled toward the eye and shrunk to match, so the ground in front of the centre does not cut it.
                float pull = Math.min(half * 0.9F, distance - 0.4F);
                centre.mul((distance - pull) / distance);
                half = half * (distance - pull) / distance;
            }
            corners(builder, centre, left, up, half);
        }
        MeshData built = builder.build();
        if (built == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (thing.mode() >= SCREEN) {
            RenderSystem.disableDepthTest();
        } else {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, frame);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            built.close();
        } else {
            program.safeGetUniform("BlastMode").set(thing.mode());
            program.safeGetUniform("BlastTime").set((float) (ticks / 20.0D % WRAP));
            program.safeGetUniform("BlastA").set(thing.a()[0], thing.a()[1], thing.a()[2], thing.a()[3]);
            program.safeGetUniform("BlastB").set(thing.b()[0], thing.b()[1], thing.b()[2], thing.b()[3]);
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** A square facing the camera; UV -1..1 with +x the camera's right and +y its up. */
    private static void corners(BufferBuilder builder, Vector3f centre, Vector3f left, Vector3f up, float half) {
        Vector3f right = new Vector3f(left).negate().mul(half);
        Vector3f top = new Vector3f(up).mul(half);
        vertex(builder, new Vector3f(centre).sub(right).sub(top), -1.0F, -1.0F);
        vertex(builder, new Vector3f(centre).add(right).sub(top), 1.0F, -1.0F);
        vertex(builder, new Vector3f(centre).add(right).add(top), 1.0F, 1.0F);
        vertex(builder, new Vector3f(centre).sub(right).add(top), -1.0F, 1.0F);
    }

    private static void vertex(BufferBuilder builder, Vector3f at, float u, float v) {
        builder.addVertex(at.x, at.y, at.z).setUv(u, v).setColor(255, 255, 255, 255);
    }

    private static float[] four(float a, float b, float c, float d) {
        return new float[] {a, b, c, d};
    }

    private static float[] rgb(int color) {
        return new float[] {(color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F};
    }
}
