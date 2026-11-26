package com.efkrdnz.magical.client.fx.primordial;

import net.minecraft.world.phys.Vec3;

/**
 * What every Primordial near this client wants of the screen this frame, gathered from all of them:
 * each effect takes the strongest asked for, the tint and the fog the strongest colour, the lens the
 * one star that looms largest. Rebuilt every frame by PrimordialScreen; read by the post pass, the
 * camera, the fog and the sound duck.
 */
public final class ScreenMix {
    /** A fog distance that pulls nothing in. */
    static final float NO_FOG = 1.0E6F;
    float desaturate;
    float tintR = 1.0F;
    float tintG = 1.0F;
    float tintB = 1.0F;
    float tintAmount;
    float vignette;
    float chroma;
    float invert;
    float whiteout;
    float grain;
    float glitch;
    float tear;
    float wobble;
    float darken;
    float shake;
    float roll;
    float fovKick;
    float fogR;
    float fogG;
    float fogB;
    float fogAmount;
    float duck = 1.0F;
    Vec3 lensAt;
    float lensRadius;
    float lensStrength;
    private float lensWeight;
    Vec3 flareAt;
    float flareStrength;
    float edgeBurn;
    float edgeRot;
    float haze;
    float caustics;
    float fogFar = NO_FOG;
    Vec3 stopAt;
    float stopRadius;
    float stopBelow;
    float stopStrength;

    void reset() {
        desaturate = 0.0F;
        tintR = 1.0F;
        tintG = 1.0F;
        tintB = 1.0F;
        tintAmount = 0.0F;
        vignette = 0.0F;
        chroma = 0.0F;
        invert = 0.0F;
        whiteout = 0.0F;
        grain = 0.0F;
        glitch = 0.0F;
        tear = 0.0F;
        wobble = 0.0F;
        darken = 0.0F;
        shake = 0.0F;
        roll = 0.0F;
        fovKick = 0.0F;
        fogAmount = 0.0F;
        duck = 1.0F;
        lensAt = null;
        lensRadius = 0.0F;
        lensStrength = 0.0F;
        lensWeight = 0.0F;
        flareAt = null;
        flareStrength = 0.0F;
        edgeBurn = 0.0F;
        edgeRot = 0.0F;
        haze = 0.0F;
        caustics = 0.0F;
        fogFar = NO_FOG;
        stopAt = null;
        stopRadius = 0.0F;
        stopBelow = 0.0F;
        stopStrength = 0.0F;
    }

    public void desaturate(float v) { desaturate = Math.max(desaturate, v); }
    public void vignette(float v) { vignette = Math.max(vignette, v); }
    public void chroma(float v) { chroma = Math.max(chroma, v); }
    public void invert(float v) { invert = Math.max(invert, v); }
    public void whiteout(float v) { whiteout = Math.max(whiteout, v); }
    public void grain(float v) { grain = Math.max(grain, v); }
    public void glitch(float v) { glitch = Math.max(glitch, v); }
    public void tear(float v) { tear = Math.max(tear, v); }
    public void wobble(float v) { wobble = Math.max(wobble, v); }
    public void darken(float v) { darken = Math.max(darken, v); }
    /** A steady lean of the camera, degrees; the largest asked for wins. */
    public void roll(float degrees) {
        if (Math.abs(degrees) > Math.abs(roll)) {
            roll = degrees;
        }
    }

    public void shake(float degrees) { shake = Math.max(shake, degrees); }
    public void fovKick(float v) { fovKick = Math.max(fovKick, v); }
    public void edgeBurn(float v) { edgeBurn = Math.max(edgeBurn, v); }
    public void edgeRot(float v) { edgeRot = Math.max(edgeRot, v); }
    public void haze(float v) { haze = Math.max(haze, v); }
    public void caustics(float v) { caustics = Math.max(caustics, v); }
    /** Pulls the fog in to {@code blocks}; the nearest asked for wins. */
    public void fogFar(float blocks) { fogFar = Math.min(fogFar, Math.max(4.0F, blocks)); }

    /** A flare off a light at {@code at}; the strongest one wins. */
    public void flare(Vec3 at, float strength) {
        if (strength > flareStrength) {
            flareAt = at;
            flareStrength = strength;
        }
    }

    /**
     * Before's dome: everything the eye sees inside the hemisphere of {@code radius} round {@code at},
     * cut {@code below} blocks under it, loses its colour; the strongest dome asked for wins.
     */
    public void colourStop(Vec3 at, float radius, float below, float strength) {
        if (strength > stopStrength) {
            stopAt = at;
            stopRadius = radius;
            stopBelow = below;
            stopStrength = strength;
        }
    }

    public void duck(float volume) { duck = Math.min(duck, Math.max(0.05F, volume)); }

    public void tint(float r, float g, float b, float amount) {
        if (amount > tintAmount) {
            tintR = r;
            tintG = g;
            tintB = b;
            tintAmount = amount;
        }
    }

    public void fog(float r, float g, float b, float amount) {
        if (amount > fogAmount) {
            fogR = r;
            fogG = g;
            fogB = b;
            fogAmount = amount;
        }
    }

    /** A lens round {@code at} reaching {@code radius} blocks; the one that looms largest from {@code eye} wins. */
    public void lens(Vec3 at, float radius, float strength, Vec3 eye) {
        double distance = Math.max(1.0D, at.distanceTo(eye));
        float weight = (float) (radius / distance) * strength;
        if (weight > lensWeight) {
            lensWeight = weight;
            lensAt = at;
            lensRadius = radius;
            lensStrength = strength;
        }
    }

    /** Scales every effect on the image, not the sound or the lens, by the player strength setting. */
    void scale(float k) {
        desaturate *= k;
        tintAmount *= k;
        vignette *= k;
        chroma *= k;
        invert *= k;
        whiteout *= k;
        grain *= k;
        glitch *= k;
        tear *= k;
        wobble *= k;
        darken *= k;
        shake *= k;
        roll *= k;
        fovKick *= k;
        fogAmount *= k;
        lensStrength *= k;
        flareStrength *= k;
        edgeBurn *= k;
        edgeRot *= k;
        haze *= k;
        caustics *= k;
        stopStrength *= k;
        if (fogFar < NO_FOG && k < 1.0F) {
            fogFar = k <= 0.0F ? NO_FOG : fogFar / k;
        }
    }

    /** Takes out what moves the picture violently, for reduced motion. */
    void calm() {
        shake *= 0.3F;
        roll *= 0.3F;
        fovKick *= 0.3F;
        invert = 0.0F;
        glitch = 0.0F;
        tear *= 0.3F;
        haze *= 0.3F;
    }

    /** Whether the post pass has anything to do. */
    boolean imageIdle() {
        return desaturate <= 0.001F && tintAmount <= 0.001F && vignette <= 0.001F && chroma <= 0.001F && invert <= 0.001F
                && whiteout <= 0.001F && grain <= 0.001F && glitch <= 0.001F && tear <= 0.001F && wobble <= 0.001F
                && darken <= 0.001F && (lensAt == null || lensStrength <= 0.001F)
                && (flareAt == null || flareStrength <= 0.001F) && edgeBurn <= 0.001F && edgeRot <= 0.001F
                && haze <= 0.001F && caustics <= 0.001F && (stopAt == null || stopStrength <= 0.001F);
    }
}
