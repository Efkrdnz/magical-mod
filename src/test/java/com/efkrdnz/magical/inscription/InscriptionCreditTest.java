package com.efkrdnz.magical.inscription;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The system is Gorilla of Destiny's, used with their leave for as long as it is said wherever it is used. */
class InscriptionCreditTest {
    private static final String NAME = "Gorilla of Destiny";
    private static final String SYSTEM = "Arcane Engineering";

    private static void credits(String file) throws IOException {
        String text = Files.readString(Project.at(file));
        assertTrue(text.contains(NAME) && text.contains(SYSTEM), file + " has to credit " + NAME);
    }

    @Test
    void theCreditIsInTheGameAndInEveryFileThatSaysWhatThisIs() throws IOException {
        credits("src/main/resources/assets/magical/lang/en_us.json");
        credits("src/main/templates/META-INF/neoforge.mods.toml");
        credits("README.md");
        credits("CLAUDE.md");
        credits("docs/superpowers/specs/2026-11-25-inscription-table-design.md");
        credits("src/main/java/com/efkrdnz/magical/client/screen/inscription/InscriptionTableScreen.java");
    }

    @Test
    void theScreenAndTheTooltipBothSayIt() throws IOException {
        String client = "src/main/java/com/efkrdnz/magical/client/";
        assertTrue(Files.readString(Project.at(client + "InscriptionTooltip.java")).contains("\"inscription.magical.credit\""));
        assertTrue(Files.readString(Project.at(client + "screen/inscription/TableChrome.java")).contains("say(CREDIT_KEY)"));
    }

    @Test
    void theCreditInTheModsFileIsNotCommentedOut() throws IOException {
        assertTrue(Files.readAllLines(Project.at("src/main/templates/META-INF/neoforge.mods.toml")).stream()
                .anyMatch(line -> line.startsWith("credits=") && line.contains(NAME)));
    }
}
