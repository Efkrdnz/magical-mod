package com.efkrdnz.magical.client.rend;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The world seen from the Rift ({@code rendertype_rift_sight}): one pass over a copy of the finished frame
 * at the end of the level, for as long as the player looking is in a rift, faded in as they step through and
 * out as they leave. Under an Iris pack it works the same, because it reads the frame the pack has finished.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class RiftSightRenderer {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_rift_sight"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    /** Ticks the sight takes to come and to go. */
    private static final float FADE = 12.0F;
    private static final double WRAP = 1200.0D;

    private static float amount;
    private static float lastAmount;

    private RiftSightRenderer() {}

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        lastAmount = amount;
        boolean inside = Minecraft.getInstance().player != null && ClientRift.inside();
        amount = inside ? Math.min(1.0F, amount + 1.0F / FADE) : Math.max(0.0F, amount - 1.0F / FADE);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float seen = lastAmount + (amount - lastAmount) * partial;
        if (seen <= 0.002F) {
            return;
        }
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        builder.addVertex(0.0F, 0.0F, 0.0F).setUv(0.0F, 0.0F).setColor(255, 255, 255, 255);
        builder.addVertex(0.0F, 0.0F, 0.0F).setUv(1.0F, 0.0F).setColor(255, 255, 255, 255);
        builder.addVertex(0.0F, 0.0F, 0.0F).setUv(1.0F, 1.0F).setColor(255, 255, 255, 255);
        builder.addVertex(0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F).setColor(255, 255, 255, 255);
        int frame = RendScene.frame();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, frame);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            builder.buildOrThrow().close();
        } else {
            double ticks = minecraft.level.getGameTime() + partial;
            program.safeGetUniform("RiftTime").set((float) (ticks / 20.0D % WRAP));
            program.safeGetUniform("RiftAmount").set(seen);
            BufferUploader.drawWithShader(builder.buildOrThrow());
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }
}
