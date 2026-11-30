package com.efkrdnz.magical.client.renderer.lacuna;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderProgram;

/** Binds the globe's wall shader and hands it a clock wrapped on {@link LacunaWall#TIME_WRAP}. */
public final class LacunaShaderState extends RenderStateShard.ShaderStateShard {
    public LacunaShaderState(ShaderProgram program) {
        super(program);
    }

    @Override
    public void setupRenderState() {
        super.setupRenderState();
        CompiledShaderProgram shader = RenderSystem.getShader();
        Minecraft minecraft = Minecraft.getInstance();
        if (shader == null || minecraft.level == null) {
            return;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long ticks = minecraft.level.getGameTime() % LacunaWall.TIME_WRAP;
        shader.safeGetUniform("LacunaTime").set(ticks + partialTick);
    }
}
