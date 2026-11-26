package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Slit;
import com.efkrdnz.magical.entity.steel.LongCutEntity;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.kinesis.steel.PartedPicture;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The picture, cut in two by a Long Cut for whoever is in its plane ({@link PartedPicture}); whoever is beside it sees what its blade swept, as any swing's. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PartedRenderer {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_long_cut"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    private static final double FARTHEST = 260.0D;
    /** Nearer to its plane than this, the sheet it swept is only a line. */
    private static final double BESIDE = 5.0D;
    private static final double STEP = 0.25D;
    private static final double BASE = 0.3D;

    private static final Map<Integer, Slit> SWEPT = new HashMap<>();

    private PartedRenderer() {}

    static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    static void clear() {
        SWEPT.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        SWEPT.keySet().removeIf(id -> minecraft.level.getEntity(id) == null);
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LongCutEntity cut && cut.cut() != null) {
                LongCut falling = cut.cut();
                Vec3 camera = event.getCamera().getPosition();
                if (camera.distanceTo(falling.feet()) < FARTHEST) {
                    if (Math.abs(falling.across(camera)) > BESIDE) {
                        sweep(cut, falling, minecraft.level.getGameTime() + partial, cut.falling(partial));
                    }
                    part(event, falling, cut.falling(partial));
                }
            }
        }
    }

    private static void sweep(LongCutEntity cut, LongCut falling, double now, double t) {
        double from = falling.hangs() + LongCut.FALL * 0.35D;
        if (t < from || t > falling.lands() + 1.5D) {
            return;
        }
        Slit slit = SWEPT.computeIfAbsent(cut.getId(), id -> ClientSwordhand.slit());
        for (double at = slit.seenTo < 0.0D ? from : slit.seenTo + STEP; at <= Math.min(t, falling.lands()); at += STEP) {
            Vec3 blade = falling.blade(at);
            slit.add(now - (t - at), falling.grip(at).add(blade.scale(falling.length() * BASE)), falling.grip(at).add(blade.scale(falling.length())));
            slit.seenTo = at;
        }
    }

    private static void part(RenderLevelStageEvent event, LongCut falling, double t) {
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PartedPicture picture = PartedPicture.of(falling, t, falling.across(eye), MagicalClientConfig.current().reducedMotion());
        if (picture.seen() <= 0.005D) {
            return;
        }
        Matrix4f back = new Matrix4f(event.getProjectionMatrix()).rotate(camera.rotation().conjugate(new Quaternionf())).invert();
        Vector3f look = camera.getLookVector();
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        corner(builder, back, look, 0.0F, 0.0F);
        corner(builder, back, look, 1.0F, 0.0F);
        corner(builder, back, look, 1.0F, 1.0F);
        corner(builder, back, look, 0.0F, 1.0F);
        int frame = RendScene.frame();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, frame);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            builder.buildOrThrow().close();
        } else {
            Vec3 side = falling.side();
            Vec3 grip = falling.grip(falling.lands());
            Vec3 point = falling.grip(t).add(falling.blade(t).scale(falling.length()));
            double tip = Math.atan2(point.y - eye.y, falling.along(point) - falling.along(eye));
            program.safeGetUniform("CutSide").set((float) side.x, (float) side.y, (float) side.z);
            program.safeGetUniform("CutWay").set((float) falling.way().x, 0.0F, (float) falling.way().z);
            program.safeGetUniform("CutFan").set((float) (falling.along(grip) - falling.along(eye)), (float) (grip.y - eye.y), (float) falling.length(),
                    (float) falling.across(eye));
            program.safeGetUniform("CutOpen").set((float) picture.slide(), (float) picture.gap(), (float) picture.bright(), (float) falling.charge());
            program.safeGetUniform("CutSeen").set((float) picture.seen(), t < falling.lands() ? (float) tip : -4.0F, 0.0F, 0.0F);
            BufferUploader.drawWithShader(builder.buildOrThrow());
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** The way this corner of the screen looks, so long that it is at depth 1: what is between two of them is then right too. */
    private static void corner(BufferBuilder builder, Matrix4f back, Vector3f look, float u, float v) {
        Vector4f far = back.transform(new Vector4f(u * 2.0F - 1.0F, v * 2.0F - 1.0F, 1.0F, 1.0F));
        Vector3f way = new Vector3f(far.x, far.y, far.z).div(far.w);
        way.div(Math.max(1.0E-4F, way.dot(look)));
        builder.addVertex(way.x, way.y, way.z).setUv(u, v).setColor(255, 255, 255, 255);
    }
}
