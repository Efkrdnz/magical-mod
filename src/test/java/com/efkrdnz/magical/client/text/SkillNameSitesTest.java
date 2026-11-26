package com.efkrdnz.magical.client.text;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every skill name a screen draws goes through {@link SkillNameText}, read straight off the source.
 *
 * <p>A name written as {@code Component.translatable(skill.nameKey())} looks right in every capture
 * until the day its skill declares a style, and then it is the one place the style does not reach.
 * Nothing at runtime can tell a plain name from a forgotten one, so this counts the calls instead:
 * outside {@code SkillNameText} a client file may say {@code nameKey()} only as often as the table
 * below allows, and each entry there names what it is the name of. Most are not skills at all -
 * classes, passives, races, stances. The skills among them are the ones the plan keeps plain on
 * purpose: a hold wheel's own modes, the spell a counter prompt answers, and the class tree, race
 * and Grimoire lines.
 */
class SkillNameSitesTest {

    private static final String CLIENT_PACKAGE = "src/main/java/com/efkrdnz/magical/client";

    private static final int MAX_DEPTH_TO_PROJECT_ROOT = 6;

    private static final Pattern NAME_KEY = Pattern.compile("\\bnameKey\\(\\)");

    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);

    private static final Pattern LINE_COMMENT = Pattern.compile("//[^\\n]*");

    /** File under {@code client/}, then how many {@code nameKey()} calls it may make, then what they name. */
    private static final Map<String, Allowed> ALLOWED = new TreeMap<>(Map.ofEntries(
            allow("BlackFlamesInput.java", 2, "a hidden-tier hold wheel: its own header and its modes"),
            allow("ClientCounterPrompt.java", 2, "a passive counter, and the incoming spell the prompt answers"),
            allow("ClientUnwakingEncounter.java", 1, "the boss's phase"),
            allow("SoulVowInput.java", 1, "an Authority hold wheel's header"),
            allow("SpaceOffenseInput.java", 2, "an Authority hold wheel: its header and its modes"),
            allow("SwordStanceOverlay.java", 1, "a sword stance"),
            allow("screen/ClassSelectScreen.java", 2, "a class, and the skills it grants"),
            allow("screen/ClassTreeScreen.java", 5, "classes, their pools, and the skills and passives they grant"),
            allow("screen/CodexPassiveRows.java", 1, "a passive"),
            allow("screen/GreedVaultScreen.java", 1, "a passive in the vault's shop"),
            allow("screen/MagicPyramidScreen.java", 9, "sub-skill tuning rows (their own palette), passives, classes and perk names"),
            allow("screen/RaceSelectScreen.java", 2, "a race, and its starter skill"),
            allow("screen/TrainingDummyScreen.java", 1, "a passive on the dummy's passive tab"),
            allow("screen/creator/FormulaListPanel.java", 1, "the class a formula needs"),
            allow("screen/forge/ForgeGlyphCodexPanel.java", 1, "a forge glyph fusion"),
            allow("screen/grimoire/GrimoireScreen.java", 1, "the Grimoire's slot tabs"),
            allow("screen/sacrifice/BloodSacrificeScreen.java", 1, "a boon or a price"),
            allow("screen/sword/SwordRackScreen.java", 1, "a sword stance"),
            allow("tooltip/SmithsRead.java", 1, "a weapon archetype")));

    @Test
    void everySkillNameOnAScreenGoesThroughSkillNameText() throws IOException {
        Path root = clientRoot();
        List<String> problems = new ArrayList<>();
        Map<String, Integer> found = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String relative = root.relativize(file).toString().replace('\\', '/');
                if (relative.equals("text/SkillNameText.java")) {
                    continue;
                }
                int calls = count(code(file));
                if (calls > 0) {
                    found.put(relative, calls);
                }
            }
        }
        for (Map.Entry<String, Integer> entry : found.entrySet()) {
            Allowed allowed = ALLOWED.get(entry.getKey());
            if (allowed == null) {
                problems.add(entry.getKey() + " writes " + entry.getValue() + " name(s) with nameKey(); a skill's goes through SkillNameText");
            } else if (entry.getValue() > allowed.calls()) {
                problems.add(entry.getKey() + " writes " + entry.getValue() + " names with nameKey() where " + allowed.calls()
                        + " are allowed (" + allowed.what() + "); a new skill name goes through SkillNameText");
            } else if (entry.getValue() < allowed.calls()) {
                problems.add(entry.getKey() + " now writes " + entry.getValue() + " names with nameKey(); lower its allowance from " + allowed.calls());
            }
        }
        for (String file : ALLOWED.keySet()) {
            if (!found.containsKey(file)) {
                problems.add(file + " writes no names with nameKey() any more; drop it from the allowance");
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private record Allowed(int calls, String what) {}

    private static Map.Entry<String, Allowed> allow(String file, int calls, String what) {
        return Map.entry(file, new Allowed(calls, what));
    }

    private static int count(String code) {
        Matcher matcher = NAME_KEY.matcher(code);
        int calls = 0;
        while (matcher.find()) {
            calls++;
        }
        return calls;
    }

    private static String code(Path file) throws IOException {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        return LINE_COMMENT.matcher(BLOCK_COMMENT.matcher(source).replaceAll("")).replaceAll("");
    }

    private static Path clientRoot() {
        Path at = Path.of("").toAbsolutePath();
        for (int up = 0; at != null && up < MAX_DEPTH_TO_PROJECT_ROOT; up++, at = at.getParent()) {
            Path client = at.resolve(CLIENT_PACKAGE);
            if (Files.isDirectory(client)) {
                return client;
            }
        }
        throw new AssertionError("could not find " + CLIENT_PACKAGE + " above " + Path.of("").toAbsolutePath());
    }
}
