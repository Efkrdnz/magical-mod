package com.efkrdnz.magical.client.puppet;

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

/** The program of a string, the skin of the hands that have them, and everything they say. */
class PuppetAssetsTest {
    private static final String ASSETS = "/assets/magical/";
    private static final String PROGRAM = ASSETS + "shaders/core/rendertype_strand";

    @Test
    void everyUniformTheShaderReadsIsDeclaredAndItHasNoClock() throws IOException {
        JsonObject json = JsonParser.parseString(read(PROGRAM + ".json")).getAsJsonObject();
        Set<String> declared = new HashSet<>();
        for (String list : new String[] {"uniforms", "samplers"}) {
            for (JsonElement one : json.getAsJsonArray(list)) {
                declared.add(one.getAsJsonObject().get("name").getAsString());
            }
        }
        for (String file : new String[] {PROGRAM + ".vsh", PROGRAM + ".fsh"}) {
            Matcher matcher = Pattern.compile("uniform\\s+\\w+\\s+(\\w+)\\s*;").matcher(read(file));
            while (matcher.find()) {
                assertTrue(declared.contains(matcher.group(1)), file + " reads " + matcher.group(1) + ", which the program does not declare");
            }
            assertFalse(read(file).contains("GameTime"));
        }
    }

    @Test
    void theShaderReachesAsFarAsTheRibbonDoes() throws IOException {
        assertTrue(read(PROGRAM + ".fsh").contains("to / " + StrandRenderer.BESIDE), "the ribbon is " + StrandRenderer.BESIDE + " halves of it to a side");
    }

    @Test
    void theWoodenHandsAreCutAsTheOthersAreAndTheBrassOfAWeightIsThere() throws IOException {
        BufferedImage hand = image(ASSETS + "textures/entity/kinesis/hand.png");
        BufferedImage wood = image(ASSETS + "textures/entity/kinesis/hand_puppet.png");
        assertEquals(hand.getWidth(), wood.getWidth());
        for (int x = 0; x < hand.getWidth(); x++) {
            for (int y = 0; y < 20; y++) {
                assertEquals(hand.getRGB(x, y) >>> 24 > 0, wood.getRGB(x, y) >>> 24 > 0, "the two hands are not cut alike at " + x + ", " + y);
            }
        }
        for (int x = 48; x < 56; x++) {
            for (int y = 48; y < 56; y++) {
                assertEquals(255, wood.getRGB(x, y) >>> 24, "no brass at " + x + ", " + y);
            }
        }
        assertNotNull(image(ASSETS + "textures/gui/sprites/kinesis/stance_puppeteer.png"));
    }

    @Test
    void itIsHeardAndSaid() throws IOException {
        JsonObject sounds = JsonParser.parseString(read(ASSETS + "sounds.json")).getAsJsonObject();
        String lang = read(ASSETS + "lang/en_us.json");
        for (String name : new String[] {"flick", "hook", "reel", "strain", "wire", "snap"}) {
            assertTrue(sounds.has("kinesis.puppet_" + name), name);
            assertNotNull(PuppetAssetsTest.class.getResource(ASSETS + "sounds/kinesis/puppet_" + name + ".ogg"), name);
            assertTrue(lang.contains("\"subtitles.magical.kinesis.puppet_" + name + "\""), name);
        }
        for (String key : new String[] {"skill.magical.puppet_string", "skill.magical.puppet_string.epithet", "skill.magical.puppet_string.desc",
                "skill.magical.puppet_work.desc", "skill.magical.puppet_hang.desc", "skill.magical.puppet_knot.desc", "skill.magical.puppet_cradle.desc", "skill.magical.puppet_giant.desc", "hud.magical.kinesis.hold.puppet",
                "message.magical.kinesis.puppet.no_ground",
                "message.magical.kinesis.puppet", "message.magical.kinesis.pair.mind", "hud.magical.kinesis.stance.puppeteer",
                "hud.magical.kinesis.stance.puppeteer.1", "hud.magical.kinesis.stance.puppeteer.2"}) {
            assertTrue(lang.contains("\"" + key + "\""), key);
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = PuppetAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = PuppetAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return ImageIO.read(in);
        }
    }
}
