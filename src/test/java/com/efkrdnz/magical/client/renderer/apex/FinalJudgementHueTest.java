package com.efkrdnz.magical.client.renderer.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The seals' colour conversion is written by hand so the client never loads AWT (a risk on macOS,
 * where GLFW owns the main thread). This test may use AWT - it runs headless - and holds the hand
 * version to it over a sweep of the colour cube, so the seals look exactly as they did.
 */
class FinalJudgementHueTest {
    @Test
    void theHandWrittenConversionMatchesAwtEverywhere() {
        for (int r = 0; r < 256; r += 15) {
            for (int g = 0; g < 256; g += 15) {
                for (int b = 0; b < 256; b += 15) {
                    int colour = r << 16 | g << 8 | b;
                    float[] awt = java.awt.Color.RGBtoHSB(r, g, b, null);
                    assertEquals(awt[0], FinalJudgementRenderer.hue(colour), 1.0E-6F, "hue of " + Integer.toHexString(colour));
                    assertEquals(awt[1], FinalJudgementRenderer.saturation(colour), 1.0E-6F, "saturation of " + Integer.toHexString(colour));
                }
            }
        }
    }
}
