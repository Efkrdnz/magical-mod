package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

/** About, tags and file names: cleaned on the way in, kept on the way round. */
class DesignFileTest {
    private static final String TEXT = """
            {"magical_inscription": 1, "name": "Night Lamp", "about": "  A light\\n  over your head ",
             "tags": ["Helmet", "Night Light", "helmet", "", "x_y!z"], "check": "run:1", "plate": "helm", "rows": []}
            """;

    @Test
    void aboutAndTagsAreReadCleaned() {
        DesignFile.Read read = DesignFile.read("night_lamp", TEXT);
        assertTrue(read.ok());
        assertEquals("A light over your head", read.entry().about());
        assertEquals(List.of("helmet", "night-light", "x-yz"), read.entry().tags());
        assertEquals(PlateKind.HELM, read.entry().plate());
        assertEquals("Night Lamp", read.entry().name());
    }

    @Test
    void writingKeepsEverythingAndPutsWhatIsSaidAfterTheName() {
        for (Preset preset : Preset.values()) {
            DesignFile.Entry entry = new DesignFile.Entry(preset.key(), preset.drawing(), "what it does", List.of("a", "b-c"));
            String text = DesignFile.write(entry);
            DesignFile.Read back = DesignFile.read(preset.key(), text);
            assertTrue(back.ok(), preset.key());
            assertEquals(0, back.dropped(), preset.key());
            assertEquals(entry, back.entry(), preset.key());
            List<String> keys = JsonParser.parseString(text).getAsJsonObject().keySet().stream().toList();
            assertEquals(List.of(DesignText.KEY, "name", "about", "tags"), keys.subList(0, 4), preset.key());
        }
    }

    @Test
    void anUnnamedDesignSaysItsPieceAfterTheVersion() {
        Drawing drawing = new Drawing(Design.empty(PlateKind.CHARM), "", Drawing.LIGHT);
        String text = DesignFile.write(new DesignFile.Entry("x", drawing, "hi", List.of()));
        List<String> keys = JsonParser.parseString(text).getAsJsonObject().keySet().stream().toList();
        assertEquals(List.of(DesignText.KEY, "about", "plate"), keys.subList(0, 3));
        assertEquals("x", DesignFile.read("x", text).entry().name());
    }

    @Test
    void aboutAndTagsAreCapped() {
        assertEquals(DesignFile.MAX_ABOUT, DesignFile.about("a".repeat(200)).length());
        StringBuilder tags = new StringBuilder("[");
        for (int i = 0; i < 20; i++) {
            tags.append(i == 0 ? "" : ",").append("\"t").append(i).append("\"");
        }
        assertEquals(DesignFile.MAX_TAGS, DesignFile.tags(JsonParser.parseString(tags + "]")).size());
        assertEquals(DesignFile.MAX_TAG, DesignFile.tag("x".repeat(60)).length());
        assertTrue(DesignFile.tags(JsonParser.parseString("\"not a list\"")).isEmpty());
    }

    @Test
    void aBrokenFileSaysWhy() {
        assertEquals(DesignText.Problem.NOT_JSON, DesignFile.read("x", "{nope").problem());
        assertEquals(DesignText.Problem.NOT_A_DESIGN, DesignFile.read("x", "{\"about\":\"hi\"}").problem());
        assertFalse(DesignFile.read("x", "").ok());
    }

    @Test
    void fileNamesAreSafe() {
        assertEquals("night_lamp", DesignFile.fileName("Night Lamp"));
        assertEquals("fellers_echo", DesignFile.fileName("Feller's Echo"));
        assertEquals("design", DesignFile.fileName("../../.."));
        assertEquals("design", DesignFile.fileName(""));
        assertEquals("design", DesignFile.fileName(null));
        assertEquals("_con", DesignFile.fileName("C:o\\n"), "a name Windows keeps for a device");
        assertEquals("_nul", DesignFile.fileName("NUL"));
        assertEquals("_com1", DesignFile.fileName("com1"));
        assertEquals("console", DesignFile.fileName("Console"));
        assertEquals("a_b", DesignFile.fileName("a/ . /b"));
        String longName = DesignFile.fileName("word ".repeat(30));
        assertTrue(longName.length() <= DesignFile.MAX_FILE_NAME);
        assertFalse(longName.endsWith("_"));
        assertTrue(DesignFile.fileName("Ünïcödé ✦").matches("[a-z0-9_-]+"));
    }
}
