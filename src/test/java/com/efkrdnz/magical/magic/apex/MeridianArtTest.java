package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Celestial Meridian's three drawings, as {@code scripts/meridian-art.py} writes them: the sun and the
 * moon at 128, the glyph sheet at 256 by 192 in twelve cells of 64, each line art rather than a filled
 * square or an empty file, pale so the tint is the only hue, and no two glyphs alike.
 */
class MeridianArtTest {
    private static final int CELL = 64;
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;

    private static BufferedImage load(String name) throws IOException {
        try (InputStream in = MeridianArtTest.class.getResourceAsStream("/assets/magical/textures/entity/apex/" + name + ".png")) {
            assertNotNull(in, "missing " + name + ".png");
            return ImageIO.read(in);
        }
    }

    private static double coverage(BufferedImage image, int x0, int y0, int w, int h) {
        double sum = 0.0D;
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                sum += image.getRGB(x, y) >>> 24;
            }
        }
        return sum / (w * h * 255.0D);
    }

    @Test
    void theSunAndTheMoonAreLineArtAtOneTwentyEight() throws IOException {
        for (String name : new String[] {"meridian_sun", "meridian_moon"}) {
            BufferedImage image = load(name);
            assertEquals(128, image.getWidth(), name);
            assertEquals(128, image.getHeight(), name);
            double mean = coverage(image, 0, 0, 128, 128);
            assertTrue(mean >= 0.05D && mean <= 0.6D, name + " covers " + mean);
        }
    }

    @Test
    void theGlyphSheetIsTwelveInkedCells() throws IOException {
        BufferedImage sheet = load("meridian_glyphs");
        assertEquals(CELL * COLUMNS, sheet.getWidth());
        assertEquals(CELL * ROWS, sheet.getHeight());
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            double mean = coverage(sheet, (i % COLUMNS) * CELL, (i / COLUMNS) * CELL, CELL, CELL);
            assertTrue(mean >= 0.03D && mean <= 0.6D, "glyph " + i + " covers " + mean);
        }
    }

    @Test
    void noTwoGlyphsAreAlike() throws IOException {
        BufferedImage sheet = load("meridian_glyphs");
        List<int[]> seen = new ArrayList<>();
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int[] a = new int[CELL * CELL];
            for (int y = 0; y < CELL; y++) {
                for (int x = 0; x < CELL; x++) {
                    a[y * CELL + x] = sheet.getRGB((i % COLUMNS) * CELL + x, (i / COLUMNS) * CELL + y) >>> 24;
                }
            }
            for (int[] other : seen) {
                int differ = 0;
                for (int p = 0; p < a.length; p++) {
                    if (Math.abs(a[p] - other[p]) > 32) {
                        differ++;
                    }
                }
                assertTrue(differ > a.length / 20, "glyph " + i + " is too like another: " + differ + " pixels differ");
            }
            seen.add(a);
        }
    }

    /** The sun and the moon carry a dark outline the tint leaves dark, so the pale blue moon reads on a noon sky. */
    @Test
    void theSunAndTheMoonAreOutlinedDark() throws IOException {
        for (String name : new String[] {"meridian_sun", "meridian_moon"}) {
            BufferedImage image = load(name);
            int dark = 0;
            int light = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) < 160) {
                        continue;
                    }
                    int grey = argb & 255;
                    if (grey < 60) {
                        dark++;
                    } else if (grey > 200) {
                        light++;
                    }
                }
            }
            assertTrue(light > 0 && dark > light / 3, name + " has " + dark + " dark outline pixels for " + light + " lit ones");
        }
    }

    /** The ribbon's strip: dark lips at both edges across v and a body you can see through. */
    @Test
    void theBandHasDarkLipsAndASeeThroughBody() throws IOException {
        BufferedImage band = load("meridian_band");
        int last = band.getHeight() - 1;
        assertTrue((band.getRGB(0, 0) & 255) < 60 && (band.getRGB(0, last) & 255) < 60, "the band's lips are not dark");
        int body = band.getRGB(0, band.getHeight() / 2);
        assertTrue((body & 255) > 240, "the band's body is not white");
        int alpha = body >>> 24;
        assertTrue(alpha >= 100 && alpha <= 200, "the band's body must be see-through, alpha " + alpha);
    }

    @Test
    void everyDrawingIsPaleSoTheTintIsTheOnlyHue() throws IOException {
        for (String name : new String[] {"meridian_sun", "meridian_moon", "meridian_glyphs"}) {
            BufferedImage image = load(name);
            for (int y = 0; y < image.getHeight(); y += 2) {
                for (int x = 0; x < image.getWidth(); x += 2) {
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
    }
}
