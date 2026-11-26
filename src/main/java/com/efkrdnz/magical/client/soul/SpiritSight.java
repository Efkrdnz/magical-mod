package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.rend.RendScene;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.efkrdnz.magical.client.renderer.iris.IrisCompat;
import com.efkrdnz.magical.client.soul.ClientSpirits.Spirit;
import com.efkrdnz.magical.magic.kinesis.soul.LeavePose;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The world as somebody out of their body sees it: the finished frame, cold and drowned, through one full-screen quad. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class SpiritSight {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_spirit_sight"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);
    private static final float COMES_IN = 8.0F;
    private static final float FLASH = 12.0F;

    private SpiritSight() {}

    static void register(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    public static void registerShaders(RegisterShadersEvent event) {
        register(event);
        SoulRenderTypes.register(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.player == null || IrisCompat.isRenderingShadowPass()) {
            return;
        }
        Spirit spirit = ClientSpirits.of(minecraft.player.getId());
        if (spirit == null || minecraft.getCameraEntity() != minecraft.player) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float age = spirit.age + partial;
        switch (spirit.stage) {
            case DRAWING -> {
                float pull = Mth.clamp((age - 8.0F) / (LeavePose.TICKS - 8.0F), 0.0F, 1.0F);
                draw(0.5F * pull * pull, 0.0F, pull * pull, 0.0F, age);
            }
            case OUT -> draw(0.5F + 0.5F * Mth.clamp(age / COMES_IN, 0.0F, 1.0F), Mth.clamp(1.0F - age / FLASH, 0.0F, 1.0F), 0.0F,
                    torn(minecraft, spirit, partial), age);
            case HOME -> draw(Mth.clamp(1.0F - age / ClientSpirits.HOME_TICKS, 0.0F, 1.0F), Mth.clamp(0.8F - age / FLASH, 0.0F, 1.0F), 0.0F, 0.0F, age);
            default -> { }
        }
    }

    /** How near the end of the cord. */
    private static float torn(Minecraft minecraft, Spirit spirit, float partial) {
        Entity body = minecraft.level.getEntity(spirit.payload.body());
        double apart = body == null ? SoulMath.TETHER : body.getPosition(partial).distanceTo(minecraft.player.getPosition(partial));
        float far = (float) Mth.clamp((apart - SoulMath.TETHER * 0.6D) / (SoulMath.TORN - SoulMath.TETHER * 0.6D), 0.0D, 1.0D);
        float ending = Mth.clamp(1.0F - (spirit.payload.ticks() - spirit.age - partial) / 60.0F, 0.0F, 1.0F);
        return Math.max(far, ending * 0.7F);
    }

    private static void draw(float much, float flash, float pull, float torn, float age) {
        if (much <= 0.005F && flash <= 0.005F) {
            return;
        }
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
            program.safeGetUniform("SightTime").set(age / 20.0F);
            program.safeGetUniform("Sight").set(much, flash, pull, torn);
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }
}
