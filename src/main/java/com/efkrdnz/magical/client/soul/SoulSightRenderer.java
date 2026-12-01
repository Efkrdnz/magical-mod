package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Soul Sight as its wielder sees it: the finished frame turned cold and still, then every soul in
 * reach drawn over it as light, through whatever stands between, in the colour of its weight. Both
 * are drawn at the frame's last pass, so a shader pack has had its say first; the souls are drawn
 * there under the camera taken at the sky pass, as {@code DeferredWorldShaders} replays its batches.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class SoulSightRenderer {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_soul_sight"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    /** How clear a soul is through a wall. */
    private static final float ALPHA = 0.9F;
    private static Matrix4f camera;

    private SoulSightRenderer() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void captureCamera(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY && !IrisCompat.isRenderingShadowPass() && ClientSoulSight.showing()) {
            camera = new Matrix4f(event.getModelViewMatrix());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || minecraft.player == null
                || IrisCompat.isRenderingShadowPass() || !ClientSoulSight.showing() || camera == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float much = ClientSoulSight.much(partial);
        if (much <= 0.005F) {
            return;
        }
        float time = (minecraft.level.getGameTime() % 24000L + partial) / 20.0F;
        tint(much, ClientSoulSight.pulse(partial), time);
        souls(event, minecraft, much, partial);
    }

    private static void tint(float much, float pulse, float time) {
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1.0F : 1.0F;
            float y = i < 2 ? -1.0F : 1.0F;
            builder.addVertex(x, y, 0.0F).setUv(x * 0.5F + 0.5F, y * 0.5F + 0.5F).setColor(-1);
        }
        MeshData built = builder.buildOrThrow();
        int frame = RendScene.frame();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, frame);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            built.close();
        } else {
            program.safeGetUniform("SightTime").set(time);
            program.safeGetUniform("Sight").set(much, pulse);
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }

    private static void souls(RenderLevelStageEvent event, Minecraft minecraft, float much, float partial) {
        if (ClientSoulSight.weights().isEmpty()) {
            return;
        }
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType projectionType = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        // A render type that does not test depth leaves the test as it finds it, and the tint left it on.
        RenderSystem.disableDepthTest();
        try {
            modelView.identity().mul(camera);
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            Vec3 eye = event.getCamera().getPosition();
            Entity self = minecraft.getCameraEntity();
            PoseStack pose = new PoseStack();
            float age = minecraft.level.getGameTime() % 24000L + partial;
            for (var entry : ClientSoulSight.weights().int2FloatEntrySet()) {
                if (!(minecraft.level.getEntity(entry.getIntKey()) instanceof LivingEntity body) || !body.isAlive() || body == self) {
                    continue;
                }
                Vec3 feet = body.getPosition(partial).subtract(eye);
                float weight = entry.getFloatValue();
                pose.pushPose();
                pose.translate(feet.x, feet.y, feet.z);
                SoulRenderer.drawSeen(pose, buffers, feet, body,
                        new SoulRenderer.Look(body.getYRot(), age, 0.0F, weight, 0.0F, ALPHA * much, null), partial);
                pose.popPose();
                buffers.endBatch();
            }
        } finally {
            buffers.endBatch();
            RenderSystem.enableDepthTest();
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, projectionType);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSoulSight.clear();
        camera = null;
    }
}
