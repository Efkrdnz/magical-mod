package com.efkrdnz.magical.client;

import com.efkrdnz.magical.client.renderer.FirmamentSkyRenderer;
import com.efkrdnz.magical.tower.floor.firmament.Firmament;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Floor 1's sky effects. The sun and moon are gone ({@link FirmamentSkyRenderer} draws the broken
 * world overhead instead), and the light comes from below: the lower the camera, the more the haze
 * takes the colour of the sea of light.
 */
public final class FirmamentSkyEffects extends DimensionSpecialEffects {
    private static final Vec3 RIFT = new Vec3(0.30D, 0.85D, 0.90D);
    private static final double GLOW_FROM = 420.0;

    public FirmamentSkyEffects() {
        // OVERWORLD, so the sky pass runs and calls renderSky, which draws ours in place of vanilla's.
        super(Float.NaN, false, DimensionSpecialEffects.SkyType.OVERWORLD, false, false);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
            Matrix4f projectionMatrix, Runnable setupFog) {
        FirmamentSkyRenderer.render(level, partialTick);
        return true;
    }

    @Override
    public boolean isSunriseOrSunset(float timeOfDay) {
        return false;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        Minecraft minecraft = Minecraft.getInstance();
        double y = minecraft.gameRenderer.getMainCamera().getPosition().y;
        double t = Math.max(0.0, Math.min(1.0, (GLOW_FROM - y) / (GLOW_FROM - Firmament.SEA_TOP)));
        t = t * t * 0.8;
        return colour.scale(1.0 - t).add(RIFT.scale(t));
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
