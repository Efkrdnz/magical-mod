package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.efkrdnz.magical.magic.incantation.Verse;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Every shipped example, read as a data pack reads it and run in the engine: whole, said, paid for,
 * fit for the item it is cut into, and doing what its own {@code check} says.
 */
class ExampleCatalogueTest {
    private static final String FOLDER = "/data/magical/inscription_designs";

    private record Shipped(DesignFile.Entry entry, String check) {
    }

    private static Map<String, Shipped> shipped() {
        Map<String, Shipped> out = new TreeMap<>();
        try (Stream<Path> files = Files.list(folder())) {
            for (Path path : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String key = path.getFileName().toString().replace(".json", "");
                String text = Files.readString(path, StandardCharsets.UTF_8);
                DesignFile.Read read = DesignFile.read(key, text);
                assertTrue(read.ok(), key + " " + read.problem());
                assertEquals(0, read.dropped(), key + " drops cells");
                JsonElement check = JsonParser.parseString(text).getAsJsonObject().get("check");
                assertNotNull(check, key + " has no check");
                out.put(key, new Shipped(read.entry(), check.getAsString()));
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return out;
    }

    /** The shipped folder, found the way the game finds it: on the class path. */
    private static Path folder() {
        try {
            return Path.of(ExampleCatalogueTest.class.getResource(FOLDER).toURI());
        } catch (java.net.URISyntaxException | NullPointerException e) {
            throw new AssertionError("no " + FOLDER + " on the class path", e);
        }
    }

    @Test
    void thereAreEnoughAndEveryGroupHasSome() {
        Map<String, Shipped> all = shipped();
        assertTrue(all.size() >= 50, "only " + all.size());
        long lessons = all.values().stream().filter(s -> s.entry().tags().contains(Examples.START_HERE)).count();
        assertEquals(8, lessons);
        for (PlateKind plate : PlateKind.values()) {
            assertTrue(all.values().stream().anyMatch(s -> s.entry().plate() == plate), "nothing on a " + plate);
        }
        for (PlateKind worn : List.of(PlateKind.HELM, PlateKind.CHEST, PlateKind.LEGS, PlateKind.BOOTS)) {
            assertTrue(all.values().stream().filter(s -> s.entry().plate() == worn).count() >= 4, worn + " wants four");
        }
    }

    @Test
    void theWildCircuitsComeFirstAndCoverEveryPlate() {
        List<DesignFile.Entry> sorted = new ArrayList<>();
        for (Shipped each : shipped().values()) {
            sorted.add(each.entry());
        }
        sorted.sort(Examples.ORDER);
        long wild = sorted.stream().filter(entry -> entry.tags().contains(Examples.WILD)).count();
        assertTrue(wild >= 30, "only " + wild + " wild circuits");
        for (int i = 0; i < wild; i++) {
            assertTrue(sorted.get(i).tags().contains(Examples.WILD), "a tame design among the first: " + sorted.get(i).key());
        }
        for (PlateKind plate : PlateKind.values()) {
            assertTrue(sorted.stream().anyMatch(entry -> entry.plate() == plate && entry.tags().contains(Examples.WILD)),
                    "no wild circuit on a " + plate);
        }
    }

    @Test
    void eachIsNamedSaidAndTagged() {
        Set<String> names = new HashSet<>();
        for (Map.Entry<String, Shipped> each : shipped().entrySet()) {
            DesignFile.Entry entry = each.getValue().entry();
            assertFalse(entry.drawing().name().isEmpty(), each.getKey());
            assertTrue(names.add(entry.drawing().name()), "two called " + entry.drawing().name());
            assertFalse(entry.about().isEmpty(), each.getKey());
            assertFalse(entry.tags().isEmpty(), each.getKey());
            assertTrue(each.getKey().matches("[a-z0-9_]+"), each.getKey());
        }
    }

    @Test
    void eachPresetIsShippedAsItIsWritten() {
        Map<String, Shipped> all = shipped();
        for (Preset preset : Preset.values()) {
            Shipped shipped = all.get(preset.key());
            assertNotNull(shipped, preset.key());
            assertEquals(preset.drawing(), shipped.entry().drawing(), preset.key());
        }
    }

    @Test
    void eachFitsItsItemAndIsPaidFor() {
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, Shipped> each : shipped().entrySet()) {
            Design design = each.getValue().entry().drawing().design();
            Circuit circuit = Circuit.compile(design);
            List<Review.Problem> problems = Review.of(circuit, Examples.material(design.plate()), Review.Book.OPEN);
            if (!problems.isEmpty()) {
                wrong.add(each.getKey() + " " + problems.stream().map(p -> p.phrase().key() + "@" + p.cell()).toList());
            }
            for (int cell : design.cellsOf(MarkKind.CASTER)) {
                Mark caster = design.at(cell);
                if (caster.spell().kind() == Spell.Kind.SKILL) {
                    continue;
                }
                int mana = 0;
                for (String id : caster.spell().ids()) {
                    Verse verse = VerseContent.CATALOGUE.get(ResourceLocation.parse(id));
                    if (verse == null) {
                        wrong.add(each.getKey() + " no verse " + id);
                        continue;
                    }
                    mana += Math.max(0, verse.mana());
                    if (caster.value() == 0 && !verse.unlimited()) {
                        wrong.add(each.getKey() + " puts " + id + " in a cantrip");
                    }
                }
                if (mana > SlotLevels.mana(caster.value())) {
                    wrong.add(each.getKey() + " costs " + mana + " at " + caster.value());
                }
            }
        }
        if (!wrong.isEmpty()) {
            fail(String.join("\n", wrong));
        }
    }

    @Test
    void eachDoesWhatItsCheckSays() {
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, Shipped> each : shipped().entrySet()) {
            String failure = run(Rig.of(each.getValue().entry().drawing().design()), each.getValue().check());
            if (failure != null) {
                wrong.add(each.getKey() + ": " + failure);
            }
        }
        if (!wrong.isEmpty()) {
            fail(String.join("\n", wrong));
        }
    }

    /**
     * {@code run:N} steps, {@code close:T}, {@code open:T}, {@code tap:T} a moment, {@code cast:N} and
     * {@code cast>=N} for every cast so far, {@code new:N} and {@code new>=N} since the last count.
     */
    private static String run(Rig rig, String check) {
        int counted = 0;
        for (String token : check.trim().split("\\s+")) {
            int colon = token.indexOf(':');
            int at = token.indexOf(">=");
            String word = at > 0 ? token.substring(0, at) : token.substring(0, colon);
            String arg = at > 0 ? token.substring(at + 2) : token.substring(colon + 1);
            int casts = rig.count(StepEvent.Type.CAST);
            switch (word) {
                case "run" -> rig.run(Integer.parseInt(arg));
                case "close" -> rig.close(trigger(arg));
                case "open" -> rig.open(trigger(arg));
                case "tap" -> rig.tap(trigger(arg));
                case "cast", "new" -> {
                    int seen = word.equals("cast") ? casts : casts - counted;
                    int wanted = Integer.parseInt(arg);
                    boolean ok = at > 0 ? seen >= wanted : seen == wanted;
                    if (!ok) {
                        return token + " but " + seen + " (" + rig.count(StepEvent.Type.BURST) + " burst, "
                                + rig.count(StepEvent.Type.FIZZLE) + " fizzled)";
                    }
                    counted = casts;
                }
                default -> throw new IllegalArgumentException(token);
            }
        }
        return null;
    }

    private static Trigger trigger(String key) {
        Trigger trigger = Trigger.byKey(key);
        assertNotNull(trigger, key);
        return trigger;
    }
}
