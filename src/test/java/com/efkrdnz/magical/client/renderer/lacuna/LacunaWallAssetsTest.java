package com.efkrdnz.magical.client.renderer.lacuna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The globe's wall shader and the art the globe stands on. */
class LacunaWallAssetsTest {
    private static final String SHADER = "/assets/magical/shaders/core/rendertype_lacuna_wall";

    private static String read(String path) throws IOException {
        try (InputStream in = LacunaWallAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("the sky turns on a wrapped clock, a whole number of times before it wraps")
    void theSkyClockWraps() throws IOException {
        assertTrue(read(SHADER + ".json").contains("\"LacunaTime\""), "the definition never declares the clock");
        for (String stage : new String[] {".json", ".vsh", ".fsh"}) {
            assertFalse(read(SHADER + stage).contains("GameTime"), stage + " reads the raw game clock");
        }
        assertTrue(read(SHADER + ".fsh").contains("const float SKY_PERIOD = " + LacunaWall.SKY_PERIOD + ".0;"), "the sky period drifted");
        assertEquals(0, LacunaWall.TIME_WRAP % LacunaWall.SKY_PERIOD);
    }

    @Test
    @DisplayName("the floor is drawn at a block's own resolution")
    void theFloorIsABlock() throws IOException {
        try (InputStream in = LacunaWallAssetsTest.class.getResourceAsStream("/assets/magical/textures/block/lacuna_floor.png")) {
            assertNotNull(in, "no floor texture");
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
            assertEquals(16, image.getWidth());
            assertEquals(16, image.getHeight());
        }
        for (String block : new String[] {"lacuna_floor", "lacuna_shell"}) {
            assertNotNull(read("/assets/magical/blockstates/" + block + ".json"));
            assertNotNull(read("/assets/magical/models/block/" + block + ".json"));
        }
    }

    @Test
    @DisplayName("the Lacuna's skin, its glow and its two items are all on disk at their sizes")
    void theMageAndItsItemsAreDrawn() throws IOException {
        for (String[] row : new String[][] {
                {"/assets/magical/textures/entity/lacuna/lacuna.png", "64"},
                {"/assets/magical/textures/entity/lacuna/lacuna_glow.png", "64"},
                {"/assets/magical/textures/item/hollow_star.png", "16"},
                {"/assets/magical/textures/item/lacuna_heart.png", "16"}}) {
            try (InputStream in = LacunaWallAssetsTest.class.getResourceAsStream(row[0])) {
                assertNotNull(in, "missing " + row[0]);
                java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
                assertEquals(Integer.parseInt(row[1]), image.getWidth(), row[0]);
                assertEquals(Integer.parseInt(row[1]), image.getHeight(), row[0]);
            }
        }
    }
}
