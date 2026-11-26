package com.efkrdnz.magical.client.resound;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Consumer;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;

/** The one program that shows a sound, over a copy of the finished frame. */
public final class ResoundScene {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_resound"),
            MagicalVertexFormats.POSITION_TEX_COLOR, ShaderDefines.EMPTY);

    static final int SHELL = 0;
    static final int PLATE = 1;
    static final int BALL = 2;
    static final int NEEDLE = 3;
    static final int RING = 4;
    /** Seconds before the clock starts over. */
    private static final double WRAP = 600.0D;

    private ResoundScene() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
    }

    /** What a draw is told, as the shader names it. */
    record Told(int mode, float[] a, float[] b, int rgb) {}

    static void draw(Told told, int frame, double ticks, Consumer<BufferBuilder> mesh) {
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, MagicalVertexFormats.POSITION_TEX_COLOR);
        mesh.accept(builder);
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
        RenderSystem.setShaderTexture(0, frame);
        CompiledShaderProgram program = RenderSystem.setShader(PROGRAM);
        if (program == null) {
            built.close();
        } else {
            program.safeGetUniform("SoundMode").set(told.mode());
            program.safeGetUniform("SoundTime").set((float) (ticks / 20.0D % WRAP));
            program.safeGetUniform("SoundA").set(told.a()[0], told.a()[1], told.a()[2], told.a()[3]);
            program.safeGetUniform("SoundB").set(told.b()[0], told.b()[1], told.b()[2], told.b()[3]);
            program.safeGetUniform("SoundTint").set((told.rgb() >> 16 & 255) / 255.0F, (told.rgb() >> 8 & 255) / 255.0F, (told.rgb() & 255) / 255.0F);
            BufferUploader.drawWithShader(built);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
