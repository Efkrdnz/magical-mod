package com.efkrdnz.magical.inscription.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.Preset;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A folder of designs in a folder of the test's own. */
class DesignFolderTest {
    @TempDir
    Path root;

    private static DesignFile.Entry entry(Preset preset, String about) {
        return new DesignFile.Entry(preset.key(), preset.drawing(), about, List.of("test"));
    }

    @Test
    void savesAndListsByName() {
        DesignFolder folder = new DesignFolder(root.resolve("inscriptions"));
        assertTrue(folder.list().isEmpty(), "no folder yet is nothing to list");
        assertEquals(DesignFolder.Saved.SAVED, folder.save(entry(Preset.SPARK_EDGE, "one"), false).result());
        assertEquals(DesignFolder.Saved.SAVED, folder.save(entry(Preset.BANKED_EDGE, "two"), false).result());
        List<DesignFolder.Listed> listed = folder.list();
        assertEquals(List.of("banked_edge.json", "spark_edge.json"), listed.stream().map(DesignFolder.Listed::file).toList());
        assertEquals(Preset.SPARK_EDGE.drawing(), listed.get(1).entry().drawing());
        assertEquals("one", listed.get(1).entry().about());
        assertEquals("spark_edge", listed.get(1).entry().key());
    }

    @Test
    void doesNotWriteOverAFileUnlessAsked() throws IOException {
        DesignFolder folder = new DesignFolder(root);
        folder.save(entry(Preset.SPARK_EDGE, "first"), false);
        assertTrue(folder.exists("Spark Edge"));
        assertEquals(DesignFolder.Saved.EXISTS, folder.save(entry(Preset.SPARK_EDGE, "second"), false).result());
        assertEquals("first", folder.read("spark_edge.json").entry().about());
        assertEquals(DesignFolder.Saved.SAVED, folder.save(entry(Preset.SPARK_EDGE, "second"), true).result());
        assertEquals("second", folder.read("spark_edge.json").entry().about());
        try (Stream<Path> files = Files.list(root)) {
            assertEquals(1, files.count(), "no temporary file is left");
        }
    }

    @Test
    void passesOverWhatIsNotADesignFile() throws IOException {
        DesignFolder folder = new DesignFolder(root);
        folder.save(entry(Preset.METRONOME, ""), false);
        Files.writeString(root.resolve("notes.txt"), "hello");
        Files.createDirectories(root.resolve("deeper.json"));
        Files.createDirectories(root.resolve("sub"));
        Files.writeString(root.resolve("sub").resolve("hidden.json"), Files.readString(root.resolve("metronome.json")));
        Files.writeString(root.resolve("big.json"), "{\"magical_inscription\":1,\"plate\":\"slab\",\"x\":\"" + "a".repeat(70_000) + "\"}");
        Files.writeString(root.resolve("broken.json"), "{not json");
        List<DesignFolder.Listed> listed = folder.list();
        assertEquals(List.of("big.json", "broken.json", "metronome.json"), listed.stream().map(DesignFolder.Listed::file).toList());
        assertEquals("folder.too_big", listed.get(0).why());
        assertEquals("paste.not_json", listed.get(1).why());
        assertTrue(listed.get(2).ok());
    }

    @Test
    void readsOnlyItsOwnFiles() throws IOException {
        Path inside = root.resolve("in");
        DesignFolder folder = new DesignFolder(inside);
        folder.save(entry(Preset.METRONOME, ""), false);
        Files.writeString(root.resolve("outside.json"), Files.readString(inside.resolve("metronome.json")));
        assertFalse(folder.read("../outside.json").ok());
        assertFalse(folder.read("..\\outside.json").ok());
        assertFalse(folder.read(root.resolve("outside.json").toString()).ok());
        assertFalse(folder.read("metronome").ok(), "only .json");
        assertTrue(folder.read("metronome.json").ok());
    }

    @Test
    void aNameNoFileCanHaveIsNoFileRatherThanAnError() {
        DesignFolder folder = new DesignFolder(root);
        for (String name : new String[] {"a*b.json", "a?b.json", "a<b>.json", "a|b.json", "\"q\".json"}) {
            assertFalse(folder.read(name).ok(), name);
        }
    }

    @Test
    void onlyALowerCaseExtensionIsADesign() throws IOException {
        DesignFolder folder = new DesignFolder(root);
        folder.save(entry(Preset.METRONOME, ""), false);
        Files.writeString(root.resolve("Shout.JSON"), Files.readString(root.resolve("metronome.json")));
        assertEquals(List.of("metronome.json"), folder.names());
    }

    @Test
    void listsNoMoreThanItsCap() throws IOException {
        DesignFolder folder = new DesignFolder(root);
        for (int i = 0; i < DesignFolder.MAX_FILES + 10; i++) {
            Files.writeString(root.resolve(String.format("d%03d.json", i)), "{}");
        }
        assertEquals(DesignFolder.MAX_FILES, folder.list().size());
    }
}
