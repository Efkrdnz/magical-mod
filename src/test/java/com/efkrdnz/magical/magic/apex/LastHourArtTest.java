package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The Last Hour's four drawings, as {@code scripts/last-hour-art.py} writes them: the band with dark
 * lips, a faint fill, a hand that narrows to its tip, and twelve inked numerals no two alike - all
 * pale, so the tint is the only hue.
 */
class LastHourArtTest {
    private static final int CELL = 64;
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;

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
    void theBandHasDarkLipsAndAWhiteBody() throws IOException {
        BufferedImage band = AgesArtTest.load("last_hour_band");
        int last = band.getHeight() - 1;
        assertTrue((band.getRGB(0, 0) & 255) < 60 && (band.getRGB(0, last) & 255) < 60, "the band's lips must be dark");
        assertTrue((band.getRGB(0, band.getHeight() / 2) & 255) > 240, "its body white");
    }

    @Test
    void theFillIsFaint() throws IOException {
        BufferedImage fill = AgesArtTest.load("last_hour_fill");
        double mean = coverage(fill, 0, 0, fill.getWidth(), fill.getHeight() - 3);
        assertTrue(mean > 0.15D && mean < 0.6D, "a sector's floor must be faint, covers " + mean);
    }

    @Test
    void theHandNarrowsToItsTip() throws IOException {
        BufferedImage hand = AgesArtTest.load("last_hour_hand");
        assertEquals(16, hand.getWidth());
        assertEquals(64, hand.getHeight());
        double base = coverage(hand, 0, 4, 16, 8);
        double tip = coverage(hand, 0, 52, 16, 8);
        assertTrue(base > tip * 1.5D, "the hand must narrow from base " + base + " to tip " + tip);
    }

    @Test
    void theNumeralsAreTwelveInkedCellsNoTwoAlike() throws IOException {
        BufferedImage sheet = AgesArtTest.load("last_hour_numerals");
        assertEquals(CELL * COLUMNS, sheet.getWidth());
        assertEquals(CELL * ROWS, sheet.getHeight());
        List<int[]> seen = new ArrayList<>();
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int x0 = (i % COLUMNS) * CELL;
            int y0 = (i / COLUMNS) * CELL;
            double mean = coverage(sheet, x0, y0, CELL, CELL);
            assertTrue(mean >= 0.05D && mean <= 0.7D, "numeral " + (i + 1) + " covers " + mean);
            int[] a = new int[CELL * CELL];
            for (int y = 0; y < CELL; y++) {
                for (int x = 0; x < CELL; x++) {
                    a[y * CELL + x] = sheet.getRGB(x0 + x, y0 + y) & 255;
                }
            }
            for (int[] other : seen) {
                int differ = 0;
                for (int p = 0; p < a.length; p++) {
                    if (Math.abs(a[p] - other[p]) > 48) {
                        differ++;
                    }
                }
                assertTrue(differ > a.length / 40, "numeral " + (i + 1) + " is too like another: " + differ + " pixels differ");
            }
            seen.add(a);
        }
    }

    @Test
    void everyDrawingIsPale() throws IOException {
        for (String name : new String[] {"last_hour_band", "last_hour_fill", "last_hour_hand", "last_hour_numerals"}) {
            AgesArtTest.assertPale(AgesArtTest.load(name), name);
        }
    }
}
