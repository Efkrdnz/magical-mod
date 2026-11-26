package com.efkrdnz.magical.client.renderer;

import com.efkrdnz.magical.block.VeilFaces;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Binds the Nebula Veil shader and hands it what vertices cannot carry, read fresh at every draw:
 * the player's eyes relative to the camera (so the veil swells and ripples toward the player, not
 * toward a third-person camera) and a clock wrapped on {@link VeilFaces#TIME_WRAP}. The screen
 * size the nebula is read against is one of vanilla's own uniforms.
 */
final class NebulaVeilShaderState extends RenderStateShard.ShaderStateShard {
    NebulaVeilShaderState(ShaderProgram program) {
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
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Player player = minecraft.player;
        if (player != null) {
            Vec3 eyes = player.getEyePosition(partialTick).subtract(camera);
            shader.safeGetUniform("VeilFocus").set((float) eyes.x, (float) eyes.y, (float) eyes.z, 1.0F);
        } else {
            shader.safeGetUniform("VeilFocus").set(0.0F, 0.0F, 0.0F, 0.0F);
        }
        long ticks = minecraft.level.getGameTime() % VeilFaces.TIME_WRAP;
        shader.safeGetUniform("VeilTime").set(ticks + partialTick);
    }
}
