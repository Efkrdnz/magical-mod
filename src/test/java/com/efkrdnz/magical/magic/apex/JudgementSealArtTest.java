package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Judgement's four seal drawings, as {@code scripts/judgement-seals.py} writes them: each is there,
 * square at 256, line art rather than a filled disc or an empty file, and no two alike.
 */
class JudgementSealArtTest {
    private static final String[] NAMES = {"outer", "star", "inner", "core"};
    private static final int SIDE = 256;

    private static BufferedImage load(String name) throws IOException {
        try (InputStream in = JudgementSealArtTest.class.getResourceAsStream("/assets/magical/textures/entity/apex/judgement_seal_" + name + ".png")) {
            assertNotNull(in, "missing judgement_seal_" + name + ".png");
            return ImageIO.read(in);
        }
    }

    private static int[] alpha(BufferedImage image) {
        int[] out = new int[image.getWidth() * image.getHeight()];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                out[y * image.getWidth() + x] = image.getRGB(x, y) >>> 24;
            }
        }
        return out;
    }

    @Test
    void everySealIsLineArtOnASquareOfTwoFiftySix() throws IOException {
        for (String name : NAMES) {
            BufferedImage image = load(name);
            assertEquals(SIDE, image.getWidth(), name);
            assertEquals(SIDE, image.getHeight(), name);
            double mean = Arrays.stream(alpha(image)).average().orElse(0.0D) / 255.0D;
            assertTrue(mean >= 0.05D && mean <= 0.60D, name + " covers " + mean + " of its square");
        }
    }

    @Test
    void noTwoSealsAreAlike() throws IOException {
        List<int[]> seen = new ArrayList<>();
        for (String name : NAMES) {
            int[] a = alpha(load(name));
            for (int[] other : seen) {
                int differ = 0;
                for (int i = 0; i < a.length; i++) {
                    if (Math.abs(a[i] - other[i]) > 32) {
                        differ++;
                    }
                }
                assertTrue(differ > a.length / 20, name + " is too like another seal: " + differ + " pixels differ");
            }
            seen.add(a);
        }
    }

    /** Every seal carries a dark outline under its strokes, which the tint leaves dark, so it reads on a noon sky. */
    @Test
    void everySealHasADarkOutlineUnderItsStrokes() throws IOException {
        for (String name : NAMES) {
            BufferedImage image = load(name);
            int dark = 0;
            int light = 0;
            for (int y = 0; y < SIDE; y++) {
                for (int x = 0; x < SIDE; x++) {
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
            assertTrue(light > 0 && dark > light / 2, name + " has " + dark + " dark outline pixels for " + light + " stroke pixels");
        }
    }

    /** The rims' strip: a dark lip at both edges across v and a white body between. */
    @Test
    void theBandHasDarkLipsAndAWhiteBody() throws IOException {
        BufferedImage band = loadNamed("judgement_band");
        int last = band.getHeight() - 1;
        assertTrue((band.getRGB(0, 0) & 255) < 60 && (band.getRGB(0, last) & 255) < 60, "the band's lips are not dark");
        assertTrue((band.getRGB(0, band.getHeight() / 2) & 255) > 240, "the band's body is not white");
    }

    /** The pillar's halo fades to nothing at both edges and is brightest in the middle, so the beam has no hard lip. */
    @Test
    void theBeamHaloFadesToNothingAtBothEdges() throws IOException {
        BufferedImage beam = loadNamed("judgement_beam");
        int w = beam.getWidth();
        for (int y = 0; y < beam.getHeight(); y += 4) {
            int left = beam.getRGB(0, y) >>> 24;
            int right = beam.getRGB(w - 1, y) >>> 24;
            int middle = beam.getRGB(w / 2, y) >>> 24;
            assertTrue(left <= 8 && right <= 8, "the halo has a lip at row " + y + ": " + left + ", " + right);
            assertTrue(middle >= 100, "the halo is faint in the middle at row " + y + ": " + middle);
        }
    }

    private static BufferedImage loadNamed(String name) throws IOException {
        try (InputStream in = JudgementSealArtTest.class.getResourceAsStream("/assets/magical/textures/entity/apex/" + name + ".png")) {
            assertNotNull(in, "missing " + name + ".png");
            return ImageIO.read(in);
        }
    }

    @Test
    void theSealsArePaleSoTheTintIsTheOnlyHue() throws IOException {
        for (String name : NAMES) {
            BufferedImage image = load(name);
            for (int y = 0; y < SIDE; y += 3) {
                for (int x = 0; x < SIDE; x += 3) {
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
