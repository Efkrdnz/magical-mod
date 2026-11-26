package com.efkrdnz.magical.tower.floor.firmament;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Draws the Firmament from above into PNGs, for tuning without a client. Runs only when the
 * environment variable {@code FIRMAMENT_MAP} names an output folder:
 * {@code $env:FIRMAMENT_MAP="build/firmament"; .\gradlew.bat test --tests '*FirmamentMapTest'}.
 */
@EnabledIfEnvironmentVariable(named = "FIRMAMENT_MAP", matches = ".+")
class FirmamentMapTest {
    private static final FirmamentTerrain TERRAIN = FirmamentTerrain.WORLD;

    @Test
    void drawTheWholeTear() throws IOException {
        // From behind the arrival out past the Great Rift, one pixel per 8 blocks.
        int step = 8;
        int minX = -3000;
        int minZ = -3000;
        int size = 1250;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int px = 0; px < size; px++) {
            for (int pz = 0; pz < size; pz++) {
                int x = minX + px * step;
                int z = minZ + pz * step;
                FirmamentTerrain.Land land = TERRAIN.land(x, z);
                image.setRGB(px, pz, land == null ? sea(x, z) : height(land.top(), land.top() - land.bottom()));
            }
        }
        mark(image, (0 - minX) / step, (0 - minZ) / step, 0xFF2020);
        write(image, "tear.png");
    }

    @Test
    void drawEachZoneUpClose() throws IOException {
        Tear tear = TERRAIN.tear();
        draw("plateau.png", 0, 0);
        draw("fractures.png", -1300, 600);
        draw("drift.png", 300, 2500);
        draw("shards.png", (int) (tear.riftX - tear.axisX() * 1300), (int) (tear.riftZ - tear.axisZ() * 1300));
        draw("rift.png", (int) tear.riftX, (int) tear.riftZ);
    }

    private static void draw(String name, int cx, int cz) throws IOException {
        int size = 768;
        int step = 2;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Column column = new Column();
        int minX = cx - size * step / 2;
        int minZ = cz - size * step / 2;
        for (int chunkX = minX; chunkX < minX + size * step; chunkX += 16) {
            for (int chunkZ = minZ; chunkZ < minZ + size * step; chunkZ += 16) {
                FirmamentTerrain.Features features = TERRAIN.features(chunkX, chunkZ);
                for (int dx = 0; dx < 16; dx += step) {
                    for (int dz = 0; dz < 16; dz += step) {
                        int x = (chunkX & ~15) + dx;
                        int z = (chunkZ & ~15) + dz;
                        int px = (x - minX) / step;
                        int pz = (z - minZ) / step;
                        if (px < 0 || pz < 0 || px >= size || pz >= size) {
                            continue;
                        }
                        column.reset();
                        TERRAIN.column(x, z, features, column);
                        int top = column.top();
                        image.setRGB(px, pz, shade(colour(column.get(top)), top));
                    }
                }
            }
        }
        write(image, name);
    }

    private static int sea(int x, int z) {
        return TERRAIN.tear().riftDistance(x, z) < 1 ? 0x0A3A48 : 0x08202C;
    }

    private static int height(int top, int thick) {
        double t = Math.max(0, Math.min(1, (top - 250) / 500.0));
        int r = (int) (60 + 170 * t);
        int g = (int) (70 + 150 * t);
        int b = (int) (90 + 120 * t);
        if (thick < 30) {
            r = r * 3 / 4;
            g = g * 3 / 4;
        }
        return (r << 16) | (g << 8) | b;
    }

    private static int colour(Mat mat) {
        return switch (mat) {
            case STARMOSS -> 0x6E8FB8;
            case GLIMMER_GRASS -> 0x9AC8E8;
            case FROND_UPPER, FROND_LOWER -> 0xC8A0F0;
            case CRYSTAL_SHRUB, RIFT_CRYSTAL -> 0xE0B0FF;
            case WATER -> 0x2A70D0;
            case UPFALL -> 0xFFFFFF;
            case RIFT_LIGHT -> 0x40E0E8;
            case VEINED_STONE, VEINED_DEEPSLATE -> 0x60F0F0;
            case TORN_CRUST, SEAM_STONE -> 0x8A7A92;
            case CALCITE -> 0xDDDDD5;
            case TUFF -> 0x6B6B60;
            case BLACKSTONE, DEEPSLATE, COBBLED_DEEPSLATE -> 0x303038;
            case VEIL_VINE -> 0x70C0A0;
            default -> 0x808080;
        };
    }

    private static int shade(int rgb, int top) {
        double f = top <= Firmament.SEA_TOP ? 0.8 : 0.55 + 0.6 * Math.max(0, Math.min(1, (top - 200) / 700.0));
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * f);
        int g = (int) Math.min(255, ((rgb >> 8) & 255) * f);
        int b = (int) Math.min(255, (rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static void mark(BufferedImage image, int px, int pz, int rgb) {
        for (int d = -4; d <= 4; d++) {
            if (px + d >= 0 && px + d < image.getWidth()) {
                image.setRGB(px + d, pz, rgb);
            }
            if (pz + d >= 0 && pz + d < image.getHeight()) {
                image.setRGB(px, pz + d, rgb);
            }
        }
    }

    private static void write(BufferedImage image, String name) throws IOException {
        File folder = new File(System.getenv("FIRMAMENT_MAP"));
        folder.mkdirs();
        ImageIO.write(image, "png", new File(folder, name));
    }
}
