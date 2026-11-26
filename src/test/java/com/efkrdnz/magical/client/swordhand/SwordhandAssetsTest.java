package com.efkrdnz.magical.client.swordhand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.efkrdnz.magical.magic.kinesis.HandBond;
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

/** The program of a cut in the air, the gauntlets, and everything they say. */
class SwordhandAssetsTest {
    private static final String ASSETS = "/assets/magical/";
    private static final String PROGRAM = ASSETS + "shaders/core/rendertype_swordhand";
    private static final String PICTURE = ASSETS + "shaders/core/rendertype_long_cut";

    @Test
    void everyUniformTheShadersReadIsDeclared() throws IOException {
        declared(PROGRAM);
        declared(PICTURE);
    }

    private static void declared(String program) throws IOException {
        JsonObject json = JsonParser.parseString(read(program + ".json")).getAsJsonObject();
        Set<String> declared = new HashSet<>();
        for (String list : new String[] {"uniforms", "samplers"}) {
            for (JsonElement one : json.getAsJsonArray(list)) {
                declared.add(one.getAsJsonObject().get("name").getAsString());
            }
        }
        for (String file : new String[] {program + ".vsh", program + ".fsh"}) {
            Matcher matcher = Pattern.compile("uniform\\s+\\w+\\s+(\\w+)\\s*;").matcher(read(file));
            while (matcher.find()) {
                assertTrue(declared.contains(matcher.group(1)), file + " reads " + matcher.group(1) + ", which the program does not declare");
            }
        }
        assertFalse(read(program + ".fsh").contains("GameTime"), "a cut is as old as its samples say");
    }

    @Test
    void theGauntletsAreCutAsTheOtherHandsAre() throws IOException {
        BufferedImage hand = image(ASSETS + "textures/entity/kinesis/hand.png");
        BufferedImage steel = image(ASSETS + "textures/entity/kinesis/hand_steel.png");
        assertEquals(hand.getWidth(), steel.getWidth());
        for (int x = 0; x < hand.getWidth(); x++) {
            for (int y = 0; y < 20; y++) {
                assertEquals(hand.getRGB(x, y) >>> 24 > 0, steel.getRGB(x, y) >>> 24 > 0, "the two hands are not cut alike at " + x + ", " + y);
            }
        }
        assertNotNull(image(ASSETS + "textures/gui/sprites/kinesis/stance_swordhand.png"));
    }

    @Test
    void everySoundAndWordIsThere() throws IOException {
        JsonObject sounds = JsonParser.parseString(read(ASSETS + "sounds.json")).getAsJsonObject();
        JsonObject lang = JsonParser.parseString(read(ASSETS + "lang/en_us.json")).getAsJsonObject();
        for (String name : new String[] {"draw", "light", "heavy", "thrust", "part", "string", "loose", "catch", "host", "unison",
                "grow", "fall", "sunder", "shut", "pull", "make", "pin", "unpin"}) {
            assertTrue(sounds.has("kinesis.swordhand_" + name), name);
            assertTrue(lang.has("subtitles.magical.kinesis.swordhand_" + name), name);
            try (InputStream in = SwordhandAssetsTest.class.getResourceAsStream(ASSETS + "sounds/kinesis/swordhand_" + name + ".ogg")) {
                assertNotNull(in, name);
            }
        }
        for (String part : new String[] {"", ".epithet", ".desc"}) {
            for (String skill : HandBond.STEEL.skills()) {
                assertTrue(lang.has("skill.magical." + skill + part), skill + part);
            }
        }
        for (String key : new String[] {"", ".left", ".right", ".host.few", ".cut.resting", ".cut.here", ".draw.sheathed", ".draw.nothing", ".draw.again", ".draw.full",
                ".draw.few", ".pin.none", ".ground"}) {
            assertTrue(lang.has("message.magical.kinesis.swordhand" + key), key);
        }
        for (String key : new String[] {"", ".1", ".2"}) {
            assertTrue(lang.has("hud.magical.kinesis.stance.swordhand" + key), key);
        }
    }

    @Test
    void theGreatBladeIsCutForItsMesh() throws IOException {
        BufferedImage blade = image(ASSETS + "textures/entity/swordhand/long_blade.png");
        assertEquals(blade.getWidth(), blade.getHeight());
        for (int x = 0; x < blade.getWidth(); x++) {
            for (int y = 0; y < blade.getHeight(); y++) {
                assertEquals(255, blade.getRGB(x, y) >>> 24, "the blade is open at " + x + ", " + y);
            }
        }
    }

    @Test
    void aDrawnBowIsTheGamesOwn() throws IOException {
        for (String name : new String[] {"bow_0", "bow_1", "bow_2", "crossbow_0", "crossbow_1", "crossbow_2", "crossbow_loaded"}) {
            JsonObject model = JsonParser.parseString(read(ASSETS + "items/swordhand_" + name + ".json")).getAsJsonObject().getAsJsonObject("model");
            assertTrue(model.get("model").getAsString().startsWith("minecraft:item/"), name);
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = SwordhandAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = SwordhandAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return ImageIO.read(in);
        }
    }
}
