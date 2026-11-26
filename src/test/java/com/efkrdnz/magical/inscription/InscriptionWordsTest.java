package com.efkrdnz.magical.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Phrase;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Everything the table says has words, and every sentence has as many places as it is given things. */
class InscriptionWordsTest {
    private static final Path MAIN = Project.at("src/main/java/com/efkrdnz/magical");
    private static final Pattern CONSTANT = Pattern.compile("String (?:KEY|WORDS) = \"([a-z_.]+)\"");
    private static final Pattern USE = Pattern.compile("(?:KEY|WORDS) \\+ \"([a-z_0-9.]*[a-z0-9])\"(?! *\\+)");
    private static final Pattern REVIEWED = Pattern.compile("(?:warn|refuse)\\([^,]+, \"([a-z_]+)\"");
    private static final Pattern PLACE = Pattern.compile("%(?:(\\d)\\$)?s");

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(Project.at("src/main/resources/assets/magical/lang/en_us.json"))).getAsJsonObject();
    }

    private static void need(Set<String> keys, String start, Enum<?>[] values) {
        for (Enum<?> value : values) {
            keys.add(start + value.name().toLowerCase(Locale.ROOT));
        }
    }

    private static Set<String> keys() throws IOException {
        Set<String> keys = new TreeSet<>(List.of("inscription.magical.credit", "screen.magical.open_inscription_table"));
        String mark = "inscription.magical.mark.";
        String screen = "screen.magical.inscription.";
        need(keys, mark, MarkKind.values());
        for (MarkKind kind : MarkKind.values()) {
            keys.add(mark + kind.key() + ".desc");
            if (kind.least() != kind.most() && kind != MarkKind.CONDUIT && kind != MarkKind.CASTER) {
                keys.add(screen + "value." + kind.key());
            }
        }
        for (String start : List.of("trigger.", "when.", "unless.")) {
            need(keys, "inscription.magical." + start, Trigger.values());
        }
        need(keys, "inscription.magical.plate.", PlateKind.values());
        need(keys, "inscription.magical.preset.", Preset.values());
        need(keys, "inscription.magical.from.", Spell.From.values());
        need(keys, "inscription.magical.at.", Spell.At.values());
        need(keys, screen + "paste.", DesignText.Problem.values());
        for (String foot : List.of("undo", "redo", "presets", "copy", "paste", "clear", "engrave")) {
            keys.add(screen + "foot." + foot);
            keys.add(screen + "foot." + foot + ".desc");
        }
        String[][] numbered = {{"hint.", "1", "9"}, {"try.", "0", "3"}, {"tab.", "0", "2"}, {"junction.", "0", "3"}, {"gap.", "0", "1"}};
        for (String[] row : numbered) {
            for (int i = Integer.parseInt(row[1]); i <= Integer.parseInt(row[2]); i++) {
                keys.add(screen + row[0] + i);
            }
        }
        for (String tool : List.of("hand", "pen")) {
            keys.add(screen + tool);
            keys.add(screen + tool + ".desc");
        }
        for (Flourish.Edge edge : Flourish.Edge.values()) {
            keys.add(screen + "flourish." + edge.key());
        }
        for (String facing : List.of("east", "south", "west", "north")) {
            keys.add(screen + "facing." + facing);
        }
        return keys;
    }

    private static List<Path> sources() throws IOException {
        List<Path> files = new ArrayList<>();
        for (String folder : List.of("inscription", "client/screen/inscription")) {
            try (Stream<Path> walked = Files.walk(MAIN.resolve(folder))) {
                walked.filter(path -> path.toString().endsWith(".java")).forEach(files::add);
            }
        }
        files.add(MAIN.resolve("client/InscriptionTooltip.java"));
        return files;
    }

    @Test
    void everyRuneOnAPlateHasItsForgeName() throws IOException {
        JsonObject lang = lang();
        for (int i = 0; i < com.efkrdnz.magical.inscription.core.RuneIndex.size(); i++) {
            String key = "forge.magical.glyph." + com.efkrdnz.magical.inscription.core.RuneIndex.id(i);
            assertTrue(lang.has(key), key);
        }
    }

    @Test
    void everythingThatIsSaidHasWords() throws IOException {
        JsonObject lang = lang();
        Set<String> keys = keys();
        for (Path file : sources()) {
            String text = Files.readString(file);
            Matcher constant = CONSTANT.matcher(text);
            String start = constant.find() ? constant.group(1) : "screen.magical.inscription.";
            for (Matcher use = USE.matcher(text); use.find(); ) {
                keys.add(start + use.group(1));
            }
            if (file.endsWith("Review.java")) {
                for (Matcher use = REVIEWED.matcher(text); use.find(); ) {
                    keys.add(start + use.group(1));
                }
            }
        }
        Set<String> missing = new TreeSet<>(keys);
        missing.removeIf(lang::has);
        assertEquals(Set.of(), missing);
    }

    @Test
    void nothingIsWrittenThatIsNeverSaid() throws IOException {
        StringBuilder all = new StringBuilder();
        for (Path file : sources()) {
            all.append(Files.readString(file));
        }
        Set<String> keys = keys();
        Set<String> idle = new TreeSet<>();
        for (String key : lang().keySet()) {
            if ((key.startsWith("inscription.magical.") || key.startsWith("screen.magical.inscription.")) && !keys.contains(key)
                    && !all.toString().contains("\"" + key.substring(key.lastIndexOf('.') + 1) + "\"")
                    && !all.toString().contains(lastTwo(key) + "\"")) {
                idle.add(key);
            }
        }
        assertEquals(Set.of(), idle);
    }

    private static String lastTwo(String key) {
        int last = key.lastIndexOf('.');
        return key.substring(key.lastIndexOf('.', last - 1) + 1);
    }

    @Test
    void everySentenceHasAPlaceForWhatItIsGiven() throws IOException {
        JsonObject lang = lang();
        for (Preset preset : Preset.values()) {
            Circuit circuit = Circuit.compile(preset.drawing().design());
            for (Reading.Line line : Reading.of(circuit)) {
                fits(lang, line.phrase());
            }
            for (Review.Problem problem : Review.of(circuit, null, Review.Book.OPEN)) {
                fits(lang, problem.phrase());
            }
        }
    }

    private static void fits(JsonObject lang, Phrase phrase) {
        assertTrue(lang.has(phrase.key()), phrase.key());
        String text = lang.get(phrase.key()).getAsString();
        int most = 0;
        int plain = 0;
        for (Matcher place = PLACE.matcher(text); place.find(); ) {
            most = Math.max(most, place.group(1) == null ? ++plain : Integer.parseInt(place.group(1)));
        }
        assertTrue(most <= phrase.args().size(), phrase.key() + " has " + most + " places for " + phrase.args().size());
        phrase.args().forEach(arg -> {
            if (arg instanceof Phrase inner) {
                fits(lang, inner);
            }
        });
    }
}
