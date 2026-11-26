package com.efkrdnz.magical.client.resound;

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

/** The program of a sound that is seen, the skin of the hands that make it, and everything they say. */
class ResoundAssetsTest {
    private static final String ASSETS = "/assets/magical/";
    private static final String PROGRAM = ASSETS + "shaders/core/rendertype_resound";
    private static final String[] SOUNDS = {"snap", "burst", "clap", "thunder", "bounce", "break", "parry", "fork", "ring", "beat", "shatter"};
    private static final String[] SKILLS = {"snap", "perform", "clap", "feedback", "fork", "shatter"};

    @Test
    void everyUniformTheShaderReadsIsDeclared() throws IOException {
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
        }
        for (String name : new String[] {"SoundMode", "SoundTime", "SoundA", "SoundB", "SoundTint"}) {
            assertTrue(declared.contains(name), "the renderer sets " + name);
        }
        assertFalse(read(PROGRAM + ".fsh").contains("GameTime"), "its clock is SoundTime, which wraps where the renderer says");
    }

    @Test
    void theBronzeHandsAreCutAsTheOthersAre() throws IOException {
        BufferedImage hand = image(ASSETS + "textures/entity/kinesis/hand.png");
        BufferedImage bronze = image(ASSETS + "textures/entity/kinesis/hand_resound.png");
        assertEquals(hand.getWidth(), bronze.getWidth());
        for (int x = 0; x < hand.getWidth(); x++) {
            for (int y = 0; y < 20; y++) {
                assertEquals(hand.getRGB(x, y) >>> 24 > 0, bronze.getRGB(x, y) >>> 24 > 0, "the two hands are not cut alike at " + x + ", " + y);
            }
        }
        assertNotNull(image(ASSETS + "textures/gui/sprites/kinesis/hold_resound.png"));
        assertNotNull(image(ASSETS + "textures/gui/sprites/kinesis/stance_resound.png"));
    }

    @Test
    void everySoundIsThereAndEverythingHasItsWords() throws IOException {
        JsonObject sounds = JsonParser.parseString(read(ASSETS + "sounds.json")).getAsJsonObject();
        JsonObject lang = JsonParser.parseString(read(ASSETS + "lang/en_us.json")).getAsJsonObject();
        for (String name : SOUNDS) {
            assertTrue(sounds.has("kinesis.resound_" + name), name);
            assertTrue(lang.has("subtitles.magical.kinesis.resound_" + name), name);
            try (InputStream in = ResoundAssetsTest.class.getResourceAsStream(ASSETS + "sounds/kinesis/resound_" + name + ".ogg")) {
                assertNotNull(in, name);
            }
        }
        for (String skill : SKILLS) {
            for (String part : new String[] {"", ".epithet", ".desc"}) {
                assertTrue(lang.has("skill.magical.resound_" + skill + part), skill + part);
            }
        }
        for (String cup : new String[] {"roar", "shout", "voice", "call", "needle"}) {
            assertTrue(lang.has("message.magical.kinesis.resound.cup." + cup), cup);
        }
        for (String key : new String[] {"", ".parry", ".broke", ".needs_thing", ".note"}) {
            assertTrue(lang.has("message.magical.kinesis.resound" + key), key);
        }
        for (String key : new String[] {"hold.resound", "stance.resound", "stance.resound.1", "stance.resound.2"}) {
            assertTrue(lang.has("hud.magical.kinesis." + key), key);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = ResoundAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return ImageIO.read(in);
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = ResoundAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
