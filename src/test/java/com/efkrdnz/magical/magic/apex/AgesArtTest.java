package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Ten Thousand Years' wave strip, as {@code scripts/ages-art.py} writes it: 32 square, clear at both
 * edges across v, a dark lip behind the front and a pale body ahead of it, and no hue of its own.
 */
class AgesArtTest {
    static BufferedImage load(String name) throws IOException {
        try (InputStream in = AgesArtTest.class.getResourceAsStream("/assets/magical/textures/entity/apex/" + name + ".png")) {
            assertNotNull(in, "missing " + name + ".png");
            return ImageIO.read(in);
        }
    }

    static void assertPale(BufferedImage image, String name) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) < 40) {
                    continue;
                }
                int r = (argb >>> 16) & 255;
                int g = (argb >>> 8) & 255;
                int b = argb & 255;
                assertTrue(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 4, name + " carries a hue at " + x + "," + y);
            }
        }
    }

    @Test
    void theWaveIsADarkLipThenPaleDust() throws IOException {
        BufferedImage wave = load("ten_thousand_years_wave");
        assertEquals(32, wave.getWidth());
        assertEquals(32, wave.getHeight());
        assertTrue((wave.getRGB(5, 0) >>> 24) == 0 && (wave.getRGB(5, 31) >>> 24) == 0, "both edges across v must be clear");
        int lip = wave.getRGB(5, 7);
        assertTrue((lip >>> 24) > 120 && (lip & 255) < 90, "behind the front lies a dark lip");
        int body = wave.getRGB(5, 16);
        assertTrue((body >>> 24) > 120 && (body & 255) > 190, "ahead of it, pale dust");
        assertPale(wave, "ten_thousand_years_wave");
    }
}
