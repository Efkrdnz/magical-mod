package com.efkrdnz.magical.client.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** A uniform the program does not declare is set to nothing without a word, so the three files are read against each other. */
class RendShaderAssetsTest {
    private static final String PROGRAM = "/assets/magical/shaders/core/rendertype_rend";

    @Test
    void everyUniformTheShaderReadsIsDeclared() throws IOException {
        JsonObject json = JsonParser.parseString(read(PROGRAM + ".json")).getAsJsonObject();
        Set<String> declared = new HashSet<>();
        for (JsonElement uniform : json.getAsJsonArray("uniforms")) {
            declared.add(uniform.getAsJsonObject().get("name").getAsString());
        }
        for (JsonElement sampler : json.getAsJsonArray("samplers")) {
            declared.add(sampler.getAsJsonObject().get("name").getAsString());
        }
        for (String file : new String[] {PROGRAM + ".vsh", PROGRAM + ".fsh"}) {
            Matcher matcher = Pattern.compile("uniform\\s+\\w+\\s+(\\w+)\\s*;").matcher(read(file));
            while (matcher.find()) {
                assertTrue(declared.contains(matcher.group(1)), file + " reads " + matcher.group(1) + ", which the program does not declare");
            }
        }
        for (String name : new String[] {"RendMode", "RendTime", "RendA", "RendB", "RendC", "RendEye"}) {
            assertTrue(declared.contains(name), "the renderer sets " + name);
        }
    }

    @Test
    void theInsideIsPurpleBlueGreenAndPink() throws IOException {
        String shader = read(PROGRAM + ".fsh");
        for (String hue : new String[] {"vec3 purple", "vec3 blue", "vec3 green", "vec3 pink"}) {
            assertTrue(shader.contains(hue), "the waves have lost their " + hue);
        }
        assertFalse(shader.contains("GameTime"), "its clock is RendTime, which wraps where the renderer says");
    }

    @Test
    void theGlassHandsHaveTheirSkinAndTheirArm() throws IOException {
        BufferedImage hand = image("/assets/magical/textures/entity/kinesis/hand.png");
        BufferedImage glass = image("/assets/magical/textures/entity/kinesis/hand_rend.png");
        assertEquals(hand.getWidth(), glass.getWidth());
        assertEquals(hand.getHeight(), glass.getHeight());
        for (int x = 0; x < hand.getWidth(); x++) {
            for (int y = 0; y < 20; y++) {
                assertEquals(hand.getRGB(x, y) >>> 24 > 0, glass.getRGB(x, y) >>> 24 > 0, "the two hands are not cut alike at " + x + ", " + y);
            }
        }
        assertTrue(glass.getRGB(4, 20) >>> 24 > 180, "the arm is solid at the wrist");
        assertTrue(glass.getRGB(4, 63) >>> 24 < 16, "and gone at the shoulder");
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = RendShaderAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return ImageIO.read(in);
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = RendShaderAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
