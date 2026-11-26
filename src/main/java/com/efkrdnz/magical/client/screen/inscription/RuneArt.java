package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.RuneGlow;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * A forge rune on the table's plate: not a groove the hand cut but something laid there by the forge, so it
 * burns. Its colour drifts ({@link RuneGlow}), it breathes, a faint aura stands round its cell, and two motes
 * circle it. Charge reaching it makes all of it brighter, and an event rune struck by its strike flares.
 */
final class RuneArt {
    private static final float AURA_WIDE = 0.34F;
    private static final float MOTE = 0.07F;
    private static final float ORBIT = 0.44F;

    private RuneArt() {
    }

    /** The clock the runes shine by, in ticks: the wall clock, so they shimmer on a paused screen too. */
    static double now() {
        boolean reduced = MagicalClientConfig.SPEC.isLoaded() && MagicalClientConfig.REDUCED_MOTION.get();
        return RuneGlow.time(Util.getMillis() / 50.0D, reduced);
    }

    /**
     * @param lit   whether the hilt's charge reaches it now
     * @param flare whether it is an event rune passing charge this moment
     */
    static void draw(GuiGraphics g, List<float[]> lines, float x, float y, float cell, Mark mark, int at, boolean lit,
            boolean flare, float alpha) {
        double t = now();
        int rgb = RuneGlow.colour(mark.value(), t, at);
        float breath = RuneGlow.breath(t, at);
        float strength = (flare ? 1.0F : lit ? 0.85F : 0.55F) * (0.75F + 0.25F * breath);
        aura(g, x, y, cell, rgb, alpha * strength * (flare ? 0.34F : 0.16F));
        neon(g, lines, x, y, cell, rgb, alpha * strength);
        if (flare) {
            neon(g, lines, x, y, cell, InscriptionArt.mix(rgb, 0xFFFFFF, 0.5F), alpha * 0.7F);
        }
        if (cell >= 10.0F) {
            for (int mote = 0; mote < 2; mote++) {
                float turn = RuneGlow.orbit(t, at, mote) * Mth.TWO_PI;
                float mx = x + cell * (0.5F + ORBIT * Mth.cos(turn));
                float my = y + cell * (0.5F + ORBIT * Mth.sin(turn));
                float size = Math.max(1.0F, cell * MOTE);
                g.fill(Math.round(mx - size), Math.round(my - size), Math.round(mx + size), Math.round(my + size),
                        InscriptionArt.ink(InscriptionArt.mix(rgb, 0xFFFFFF, 0.5F), alpha * strength * 0.8F));
            }
        }
    }

    /** Lines as a neon tube: a wide haze, a strong body in the rune's own colour, a thin white-hot heart. */
    private static void neon(GuiGraphics g, List<float[]> lines, float x, float y, float cell, int rgb, float alpha) {
        float width = InscriptionArt.grooveWidth(cell);
        float[][] layers = {{3.0F, 0.18F, 0.0F}, {1.7F, 0.40F, 0.0F}, {1.0F, 1.0F, 0.12F}, {0.45F, 0.9F, 0.75F}};
        for (float[] layer : layers) {
            int ink = InscriptionArt.ink(InscriptionArt.mix(rgb, 0xFFFFFF, layer[2]), alpha * layer[1]);
            for (float[] line : lines) {
                InscriptionArt.line(g, x + line[0] * cell, y + line[1] * cell, x + line[2] * cell, y + line[3] * cell,
                        Math.max(1.0F, width * layer[0]), ink);
            }
        }
    }

    /** A soft square of light standing round the cell, widest where it is faintest. */
    private static void aura(GuiGraphics g, float x, float y, float cell, int rgb, float alpha) {
        float wide = cell * AURA_WIDE;
        float[][] edges = {{0.1F, 0.1F, 0.9F, 0.1F}, {0.9F, 0.1F, 0.9F, 0.9F}, {0.9F, 0.9F, 0.1F, 0.9F}, {0.1F, 0.9F, 0.1F, 0.1F}};
        for (float[] edge : edges) {
            InscriptionArt.line(g, x + edge[0] * cell, y + edge[1] * cell, x + edge[2] * cell, y + edge[3] * cell, wide,
                    InscriptionArt.ink(rgb, alpha * 0.5F));
            InscriptionArt.line(g, x + edge[0] * cell, y + edge[1] * cell, x + edge[2] * cell, y + edge[3] * cell, wide * 0.45F,
                    InscriptionArt.ink(rgb, alpha));
        }
    }
}
