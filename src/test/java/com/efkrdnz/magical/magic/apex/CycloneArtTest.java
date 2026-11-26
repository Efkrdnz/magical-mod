package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The Cyclone streak sheet, as {@code scripts/cyclone-art.py} writes it: 64 by 32, grey, with alpha in every band. */
class CycloneArtTest {

    @Test
    void theStreakSheetIsSixtyFourByThirtyTwoGreyWithAlphaInEveryBand() throws IOException {
        BufferedImage image;
        try (InputStream in = CycloneArtTest.class.getResourceAsStream("/assets/magical/textures/entity/apex/cyclone_streak.png")) {
            assertNotNull(in, "missing cyclone_streak.png");
            image = ImageIO.read(in);
        }
        assertEquals(64, image.getWidth());
        assertEquals(32, image.getHeight());
        assertTrue(image.getColorModel().hasAlpha(), "the sheet carries no alpha");
        int[][] bands = {{0, 16}, {16, 24}, {24, 32}};
        for (int[] band : bands) {
            int seen = 0;
            int clear = 0;
            for (int y = band[0]; y < band[1]; y++) {
                for (int x = 0; x < 64; x++) {
                    int argb = image.getRGB(x, y);
                    int alpha = argb >>> 24;
                    seen += alpha > 0 ? 1 : 0;
                    clear += alpha < 255 ? 1 : 0;
                    int r = (argb >> 16) & 255;
                    int g = (argb >> 8) & 255;
                    int b = argb & 255;
                    assertTrue(alpha == 0 || r == g && g == b, "a tinted pixel at " + x + "," + y);
                }
            }
            assertTrue(seen > 0, "band " + band[0] + " is empty");
            assertTrue(clear > 0, "band " + band[0] + " is solid; it must be see-through somewhere");
        }
    }
}
