package com.efkrdnz.magical.client.rend;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The finished frame as a texture, and the one program that reads it. A fresh copy is taken before each
 * thing is drawn, so one behind another is seen through it.
 */
public final class RendScene {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_rend"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);

    static final int CRACK = 0;
    static final int OPENING = 1;
    static final int SHARDS = 2;
    static final int WALL = 3;
    /** Seconds the light inside runs before it starts over. */
    private static final double WRAP = 1200.0D;

    private static TextureTarget copy;

    private RendScene() {}

    static void register(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    /** What a draw is told: four numbers each, as the shader names them. */
    record Told(int mode, float[] a, float[] b, float[] c, Vec3 eye) {
        static final float[] NONE = {0.0F, 0.0F, 0.0F, 0.0F};

        static Told shards() {
            return new Told(SHARDS, NONE, NONE, NONE, new Vec3(0.0D, 0.0D, -1.0D));
        }
    }

    static void draw(Told told, double ticks, VertexFormat.Mode mode, Consumer<BufferBuilder> mesh) {
        BufferBuilder builder = Tesselator.getInstance().begin(mode, MagicalVertexFormats.POSITION_TEX_COLOR);
        mesh.accept(builder);
        MeshData built = builder.build();
        if (built == null) {
            return;
        }
        take();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            built.close();
        } else {
            program.safeGetUniform("RendMode").set(told.mode());
            program.safeGetUniform("RendTime").set((float) (ticks / 20.0D % WRAP));
            program.safeGetUniform("RendA").set(told.a()[0], told.a()[1], told.a()[2], told.a()[3]);
            program.safeGetUniform("RendB").set(told.b()[0], told.b()[1], told.b()[2], told.b()[3]);
            program.safeGetUniform("RendC").set(told.c()[0], told.c()[1], told.c()[2], told.c()[3]);
            program.safeGetUniform("RendEye").set((float) told.eye().x, (float) told.eye().y, (float) told.eye().z);
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** The frame as it is now, as a texture. */
    public static int frame() {
        take();
        return copy.getColorTextureId();
    }

    private static void take() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) {
            copy = new TextureTarget(main.width, main.height, false);
        } else if (copy.width != main.width || copy.height != main.height) {
            copy.resize(main.width, main.height);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(false);
    }
}
