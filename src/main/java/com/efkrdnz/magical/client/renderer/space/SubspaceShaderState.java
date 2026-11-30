package com.efkrdnz.magical.client.renderer.space;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderProgram;

/**
 * Binds the subspace shader and hands it the one thing no vertex carries: a clock, in ticks,
 * wrapped on {@link SubspaceGrid#TIME_WRAP}. Read at every draw, so a batch the Iris deferral
 * replays at the end of the frame is handed the same time the frame was drawn at.
 */
public final class SubspaceShaderState extends RenderStateShard.ShaderStateShard {
    public SubspaceShaderState(ShaderProgram program) {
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
        long ticks = minecraft.level.getGameTime() % SubspaceGrid.TIME_WRAP;
        shader.safeGetUniform("SubspaceTime").set(ticks + partialTick);
    }
}
