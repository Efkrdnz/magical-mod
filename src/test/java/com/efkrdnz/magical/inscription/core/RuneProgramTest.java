package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.forge.chain.ForgeChainCompiler;
import com.efkrdnz.magical.forge.chain.ForgeGrade;
import com.efkrdnz.magical.forge.glyph.ForgeGlyphLibrary;
import com.efkrdnz.magical.forge.glyph.GlyphCategory;
import com.efkrdnz.magical.forge.glyph.GlyphTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Forge runes on a plate: laid as drawn, read back as drawn, and answering the circuit round them. */
class RuneProgramTest {
    /** The plates a forgeable weapon is cut on. */
    private static final PlateKind[] WEAPON_PLATES = {PlateKind.BLADE, PlateKind.HEAD, PlateKind.SHAFT, PlateKind.BOSS};

    private static final List<String> FORMS = List.of("slash", "cleave", "thrust", "spin", "slam", "wave", "rising",
            "flurry", "lunge", "reap", "hook", "plunge");
    private static final List<String> MODIFIERS = List.of("pierce", "reach", "haste", "echo", "seeking", "leech",
            "binding", "brand", "shatter", "guard", "chorus", "tithe", "carry");
    private static final List<String> OPERATORS = List.of("fork", "trigger", "fuse", "wake");
    private static final List<String> ELEMENTS = List.of("frost", "venom", "black_flame", "plasma");

    // ------------------------------------------------------------------ the index

    @Test
    void everyForgeGlyphIsARuneOfItsOwnKind() {
        for (GlyphTemplate glyph : ForgeGlyphLibrary.all()) {
            int index = RuneIndex.of(glyph.id());
            assertTrue(index >= 0, glyph.id() + " is not in the rune index");
            assertEquals(kindOf(glyph.category()), RuneIndex.kind(index), glyph.id());
        }
        for (ForgeGrade grade : ForgeGrade.values()) {
            assertEquals(RuneIndex.Kind.GRADE, RuneIndex.kind(grade.serializedName()), grade.serializedName());
        }
    }

    @Test
    void theIndexNamesEachRuneOnce() {
        for (int i = 0; i < RuneIndex.size(); i++) {
            assertEquals(i, RuneIndex.of(RuneIndex.id(i)), RuneIndex.id(i));
        }
        assertEquals(-1, RuneIndex.of("not_a_rune"));
        assertNull(RuneIndex.kind(RuneIndex.size()));
    }

    // ------------------------------------------------------------------ laid as drawn

    @Test
    void aFreshlyForgedPlateFiresExactlyWhatWasDrawn() {
        List<List<String>> programs = new ArrayList<>(List.of(
                List.of("slash"),
                List.of("reach", "reach", "slash"),
                List.of("pierce", "slash", "echo", "spin"),
                List.of("slash", "pierce"),
                List.of("fork", "slash", "thrust", "haste"),
                List.of("fork", "fork", "slash", "pierce", "thrust", "spin"),
                List.of("slash", "trigger", "thrust", "spin"),
                List.of("fuse", "fuse", "wave", "slam", "wake"),
                List.of("reach", "fork"),
                List.of("slash", "frost", "spin"),
                List.of("slash", "spin", "frost"),
                List.of("frost", "fork", "slash", "spin", "venom", "thrust"),
                List.of("trigger", "wave", "black_flame", "slam"),
                List.of()));
        Random random = new Random(1906);
        for (int i = 0; i < 400; i++) {
            programs.add(randomProgram(random));
        }
        for (PlateKind plate : WEAPON_PLATES) {
            for (List<String> program : programs) {
                Design laid = RuneLayout.lay(plate, "mythic", Optional.of("fire"), Optional.of("keen"), program);
                assertNotNull(laid, plate + " has no room for " + program);
                RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(laid));
                String what = plate + " " + program + " read " + reading.program();
                assertEquals("mythic", reading.grade(), what);
                assertEquals(Optional.of("fire"), reading.element(), what);
                assertEquals(Optional.of("keen"), reading.temper(), what);
                assertEquals(ForgeChainCompiler.compile(program), ForgeChainCompiler.compile(reading.program()), what);
            }
        }
    }

    @Test
    void aFormsOwnCoreIsLaidAfterItAndBurnsOnlyThere() {
        Design laid = RuneLayout.lay(PlateKind.BLADE, "high", Optional.of("fire"), Optional.empty(),
                List.of("slash", "frost", "spin"));
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(laid));
        assertEquals(Optional.of("fire"), reading.element(), "the core before every form is the blade's");
        assertEquals(List.of("slash", "frost", "spin"), reading.program());
        assertEquals(List.of("fire", "frost"), ForgeChainCompiler.compile(reading.program()).formElements("fire"));
    }

    @Test
    void aContactOnAFormsCoreGatesThatCoreAlone() {
        Design design = line(PlateKind.BLADE, rune("high"), rune("fire"), rune("slash"), rune("spin"),
                Mark.contact(Trigger.SNEAK, false, Facing.EAST), rune("frost"), end());
        Circuit circuit = Circuit.compile(design);
        RuneProgram.Reading standing = RuneProgram.read(circuit, CircuitState.fresh(circuit), 0);
        RuneProgram.Reading sneaking = RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.SNEAK.bit());
        assertEquals(List.of("fire", "fire"), ForgeChainCompiler.compile(standing.program()).formElements("fire"));
        assertEquals(List.of("fire", "frost"), ForgeChainCompiler.compile(sneaking.program()).formElements("fire"),
                "the spin burns with frost only while its wielder sneaks");
    }

    @Test
    void aSecondCoreOnOneFormDoesNothing() {
        Design design = line(PlateKind.BLADE, rune("high"), rune("fire"), rune("slash"), rune("frost"), rune("venom"),
                end());
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(design));
        assertEquals(List.of("frost", "slash"), reading.program());
        assertEquals(List.of("venom"), reading.unbound());
        List<String> keys = Review.of(Circuit.compile(design), MaterialRow.NETHERITE, Review.Book.OPEN).stream()
                .map(p -> p.phrase().key()).toList();
        assertTrue(keys.contains("inscription.magical.review.rune_second_core"), keys.toString());
    }

    @Test
    void withNoBladeCoreOnTheLineTheFirstFormsCoreIsTheBlades() {
        Design design = line(PlateKind.BLADE, rune("high"), rune("slash"), rune("frost"), end());
        assertEquals(Optional.of("frost"), RuneProgram.at(Circuit.compile(design)).element());
    }

    @Test
    void aWeaponWithNoTemperIsLaidWithout() {
        Design laid = RuneLayout.lay(PlateKind.BLADE, "crude", Optional.of("frost"), Optional.empty(), List.of("slash"));
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(laid));
        assertEquals(Optional.empty(), reading.temper());
        assertEquals(List.of("slash"), reading.program());
    }

    @Test
    void theLongestChainFitsEveryWeaponPlate() {
        List<String> program = new ArrayList<>();
        program.add("fork");
        for (int i = 0; i < 12; i++) {
            program.add(i % 3 == 0 ? "slash" : "reach");
        }
        for (PlateKind plate : WEAPON_PLATES) {
            assertNotNull(RuneLayout.lay(plate, "divine", Optional.of("plasma"), Optional.of("heft"), program), plate.key());
        }
    }

    // ------------------------------------------------------------------ the circuit round them

    @Test
    void aContactInTheLinkGatesTheRuneBehindIt() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("reach"),
                Mark.contact(Trigger.SNEAK, false, Facing.EAST), rune("reach"), end());
        Circuit circuit = Circuit.compile(design);
        assertEquals(List.of("reach", "slash"), RuneProgram.read(circuit, CircuitState.fresh(circuit), 0).program());
        assertEquals(List.of("reach", "reach", "slash"),
                RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.SNEAK.bit()).program());
    }

    @Test
    void aNormallyClosedContactIsNot() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"),
                Mark.contact(Trigger.SNEAK, true, Facing.EAST), rune("reach"), end());
        Circuit circuit = Circuit.compile(design);
        assertEquals(List.of("reach", "slash"), RuneProgram.read(circuit, CircuitState.fresh(circuit), 0).program());
        assertEquals(List.of("slash"), RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.SNEAK.bit()).program());
    }

    @Test
    void aGatedFormIsAComboStepOnlyWhileItsConditionHolds() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"),
                Mark.contact(Trigger.AIRBORNE, false, Facing.EAST), rune("thrust"), rune("pierce"), end());
        Circuit circuit = Circuit.compile(design);
        assertEquals(List.of("slash"), RuneProgram.read(circuit, CircuitState.fresh(circuit), 0).program());
        assertEquals(List.of("slash", "pierce", "thrust"),
                RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.AIRBORNE.bit()).program());
    }

    @Test
    void aGatedElementLeavesTheWeaponWithoutOne() {
        Design design = line(PlateKind.BLADE, rune("mythic"), Mark.contact(Trigger.NIGHT, false, Facing.EAST),
                rune("fire"), rune("slash"), end());
        Circuit circuit = Circuit.compile(design);
        RuneProgram.Reading day = RuneProgram.read(circuit, CircuitState.fresh(circuit), 0);
        assertEquals(Optional.empty(), day.element());
        assertTrue(!day.hasForm());
        RuneProgram.Reading night = RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.NIGHT.bit());
        assertEquals(Optional.of("fire"), night.element());
        assertEquals(List.of("slash"), night.program());
    }

    @Test
    void aRuneOnABranchBelongsToTheFormBehindIt() {
        // hilt, slash, then a tee: the line runs on to thrust and a branch carries reach down off it.
        PlateKind plate = PlateKind.SHAFT;
        Mark[] marks = new Mark[plate.cells()];
        marks[plate.cell(0, 2)] = rune("high");
        marks[plate.cell(1, 2)] = rune("fire");
        marks[plate.cell(2, 2)] = rune("slash");
        marks[plate.cell(3, 2)] = Mark.conduit(Facing.WEST.bit() | Facing.EAST.bit() | Facing.SOUTH.bit());
        marks[plate.cell(3, 3)] = RuneIndex.mark("reach", Facing.SOUTH);
        marks[plate.cell(3, 4)] = end();
        marks[plate.cell(4, 2)] = rune("thrust");
        marks[plate.cell(5, 2)] = end();
        Circuit circuit = Circuit.compile(Design.of(plate, marks));
        assertEquals(List.of("reach", "slash", "thrust"), RuneProgram.at(circuit).program());
    }

    @Test
    void aBrokenLinkCutsOffEverythingAfterIt() {
        PlateKind plate = PlateKind.BLADE;
        Design laid = RuneLayout.lay(plate, "mythic", Optional.of("fire"), Optional.empty(), List.of("reach", "slash"));
        // Scrape the cell the slash sits in: the reach after it is reached no more.
        int slash = -1;
        for (int cell = 0; cell < plate.cells(); cell++) {
            if (laid.at(cell) != null && laid.at(cell).is(MarkKind.RUNE) && "slash".equals(RuneIndex.id(laid.at(cell).value()))) {
                slash = cell;
            }
        }
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(laid.scrape(slash)));
        assertEquals(List.of(), reading.program());
        assertEquals(Optional.of("fire"), reading.element());
    }

    @Test
    void aModifierWithNoFormBehindItIsUnbound() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("reach"), rune("slash"), end());
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(design));
        assertEquals(List.of("reach"), reading.unbound());
        assertEquals(List.of("slash"), reading.program());
    }

    @Test
    void aPlateWithNoHiltReadsAsNothing() {
        Design design = line(PlateKind.BLADE, rune("fire"), rune("slash"), end());
        RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(design));
        assertNull(reading.grade());
        assertEquals(List.of(), reading.program());
    }

    // ------------------------------------------------------------------ event runes

    @Test
    void everyFormIsTiedToThePressTheForgeFiresItOn() {
        Random random = new Random(52);
        for (int i = 0; i < 600; i++) {
            List<String> program = randomProgram(random);
            int[] places = RuneProgram.topLevelSteps(program);
            com.efkrdnz.magical.forge.chain.ForgeProgram compiled = ForgeChainCompiler.compile(program);
            List<String> forms = program.stream().filter(id -> RuneIndex.kind(id) == RuneIndex.Kind.FORM).toList();
            assertEquals(forms.size(), places.length, program.toString());
            for (int step = 0; step < compiled.length(); step++) {
                List<String> mine = new ArrayList<>();
                for (int form = 0; form < places.length; form++) {
                    if (places[form] == step) {
                        mine.add(forms.get(form));
                    }
                }
                assertEquals(compiled.stepAt(step).forms(), mine, program + " step " + step);
            }
        }
    }

    @Test
    void aTriggerAfterTheLastFormIsAnEventNotAnOperator() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("trigger"),
                Mark.caster(0, VERSE, Facing.EAST), end());
        Circuit circuit = Circuit.compile(design);
        Part trigger = circuit.partAt(PlateKind.BLADE.cell(3, 2));
        assertTrue(circuit.event(trigger));
        RuneProgram.Reading reading = RuneProgram.at(circuit);
        assertEquals(List.of("slash"), reading.program());
        assertEquals(List.of(new RuneProgram.Output(0, RuneProgram.Event.IMPACT, trigger.index())), reading.outputs());
    }

    @Test
    void fusesJoinedEndToEndBurnAsOneStackedFuse() {
        for (int fuses = 1; fuses <= 4; fuses++) {
            Mark[] marks = new Mark[fuses + 5];
            marks[0] = rune("mythic");
            marks[1] = rune("fire");
            marks[2] = rune("slash");
            for (int i = 0; i < fuses; i++) {
                marks[3 + i] = rune("fuse");
            }
            marks[3 + fuses] = Mark.caster(0, VERSE, Facing.EAST);
            marks[4 + fuses] = end();
            RuneProgram.Reading reading = RuneProgram.at(Circuit.compile(line(PlateKind.BLADE, marks)));
            assertEquals(fuses, reading.outputs().size(), fuses + " fuses");
            int expected = new int[] {8, 4, 2, 1}[fuses - 1];
            for (RuneProgram.Output output : reading.outputs()) {
                assertEquals(RuneProgram.Event.TIMER, output.event());
                assertEquals(expected, output.ticks(), "every fuse of a run of " + fuses + " burns together");
            }
        }
    }

    @Test
    void aPartBetweenTwoFusesKeepsThemTwoFuses() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("fuse"),
                Mark.contact(Trigger.SNEAK, false, Facing.EAST), rune("fuse"), Mark.caster(0, VERSE, Facing.EAST), end());
        Circuit circuit = Circuit.compile(design);
        List<RuneProgram.Output> outputs = RuneProgram.read(circuit, CircuitState.fresh(circuit), Trigger.SNEAK.bit()).outputs();
        assertEquals(2, outputs.size());
        for (RuneProgram.Output output : outputs) {
            assertEquals(RuneProgram.Event.FUSE_TICKS, output.ticks());
        }
    }

    @Test
    void aTriggerAndAFuseAreNoStack() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("trigger"), rune("fuse"),
                Mark.caster(0, VERSE, Facing.EAST), end());
        List<RuneProgram.Output> outputs = RuneProgram.at(Circuit.compile(design)).outputs();
        assertEquals(List.of(0, RuneProgram.Event.FUSE_TICKS),
                outputs.stream().map(RuneProgram.Output::ticks).toList(), "a hit, then the fuse's own 8");
    }

    @Test
    void aTriggerBetweenTwoFormsIsStillTheForgesOperator() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("trigger"), rune("thrust"),
                rune("spin"), end());
        Circuit circuit = Circuit.compile(design);
        assertTrue(!circuit.event(circuit.partAt(PlateKind.BLADE.cell(3, 2))));
        assertEquals(List.of("slash", "trigger", "thrust", "spin"), RuneProgram.at(circuit).program());
        assertTrue(RuneProgram.at(circuit).outputs().isEmpty());
    }

    @Test
    void anEventRunePassesChargeOnlyForTheMomentItIsStruck() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("trigger"),
                Mark.caster(0, VERSE, Facing.EAST), end());
        Circuit circuit = Circuit.compile(design);
        Part trigger = circuit.partAt(PlateKind.BLADE.cell(3, 2));
        CircuitState state = CircuitState.fresh(circuit);
        int casts = 0;
        for (int i = 0; i < 20; i++) {
            Engine.Result result = Engine.step(circuit, state, 0);
            casts += (int) result.events().stream().filter(e -> e.type() == StepEvent.Type.CAST).count();
            state = result.state();
        }
        assertEquals(0, casts, "nothing struck, nothing cast");
        state = state.withPulse(trigger.index(), Engine.PULSE_STEPS);
        for (int i = 0; i < 20; i++) {
            Engine.Result result = Engine.step(circuit, state, 0);
            casts += (int) result.events().stream().filter(e -> e.type() == StepEvent.Type.CAST).count();
            state = result.state();
        }
        assertEquals(1, casts, "one strike landing, one cast");
    }

    private static final Spell VERSE = new Spell(Spell.Kind.VERSES, List.of("magical:needle"), Spell.From.PLATE, Spell.At.LOOK);

    // ------------------------------------------------------------------ what the table refuses

    private static final java.util.Map<String, Integer> FORGED = java.util.Map.of("mythic", 1, "fire", 1, "slash", 1, "reach", 2);

    @Test
    void aFreshlyForgedPlateIsRefusedNothing() {
        Design laid = RuneLayout.lay(PlateKind.BLADE, "mythic", Optional.of("fire"), Optional.empty(), List.of("reach", "reach", "slash"));
        assertTrue(!Review.refuses(Review.runes(Circuit.compile(laid), FORGED)));
    }

    @Test
    void aRuneTheWeaponWasNotForgedWithIsRefused() {
        Design design = line(PlateKind.BLADE, rune("mythic"), rune("fire"), rune("slash"), rune("reach"), rune("reach"),
                rune("reach"), end());
        List<Review.Problem> problems = Review.runes(Circuit.compile(design), FORGED);
        assertEquals(1, problems.size());
        assertEquals("inscription.magical.review.rune_not_forged", problems.get(0).phrase().key());
    }

    @Test
    void theHiltTheLastFormAndTheLastElementStay() {
        Design design = line(PlateKind.BLADE, rune("reach"), end());
        List<String> keys = Review.runes(Circuit.compile(design), FORGED).stream().map(p -> p.phrase().key()).toList();
        assertTrue(keys.contains("inscription.magical.review.rune_no_hilt"), keys.toString());
        assertTrue(keys.contains("inscription.magical.review.rune_last_form"), keys.toString());
        assertTrue(keys.contains("inscription.magical.review.rune_last_element"), keys.toString());
    }

    @Test
    void aRuneLeftOffTheLineIsSaidNotRefused() {
        Mark[] marks = new Mark[PlateKind.BLADE.cells()];
        Design laid = RuneLayout.lay(PlateKind.BLADE, "mythic", Optional.of("fire"), Optional.empty(), List.of("slash"));
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = laid.at(cell);
        }
        marks[PlateKind.BLADE.cell(4, 0)] = rune("reach");
        Circuit circuit = Circuit.compile(Design.of(PlateKind.BLADE, marks));
        List<Review.Problem> problems = Review.of(circuit, null, Review.Book.OPEN);
        assertTrue(problems.stream().anyMatch(p -> !p.refused() && p.phrase().key().endsWith("rune_cut_off")), problems.toString());
    }

    // ------------------------------------------------------------------ saved and shared

    @Test
    void runesSurviveTheShareText() {
        Design laid = RuneLayout.lay(PlateKind.HEAD, "master", Optional.of("storm"), Optional.of("heavy"),
                List.of("pierce", "cleave", "trigger", "slam", "guard"));
        Drawing drawing = new Drawing(laid, "", Drawing.LIGHT, Flourish.NONE);
        DesignText.Read read = DesignText.read(DesignText.write(drawing));
        assertEquals(laid, read.drawing().design());
        assertEquals(0, read.dropped());
    }

    @Test
    void anUnnamedRuneIsDroppedNotGuessed() {
        String text = "{\"magical_inscription\": 1, \"plate\": \"blade\", \"rows\": [\"\", \"\", \"#o\"]}";
        DesignText.Read read = DesignText.read(text);
        assertNull(read.drawing().design().at(0, 2));
        assertEquals(1, read.dropped());
    }

    @Test
    void theWheelCannotTurnOneRuneIntoAnother() {
        Mark slash = rune("slash");
        assertEquals(slash, slash.wheel(1));
    }

    // ------------------------------------------------------------------ helpers

    private static RuneIndex.Kind kindOf(GlyphCategory category) {
        return switch (category) {
            case GRADE -> RuneIndex.Kind.GRADE;
            case ELEMENT -> RuneIndex.Kind.ELEMENT;
            case FORM -> RuneIndex.Kind.FORM;
            case TEMPER -> RuneIndex.Kind.TEMPER;
            case MODIFIER -> RuneIndex.Kind.MODIFIER;
            case OPERATOR -> RuneIndex.Kind.OPERATOR;
        };
    }

    private static List<String> randomProgram(Random random) {
        int length = 1 + random.nextInt(13);
        List<String> program = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            int roll = random.nextInt(12);
            List<String> from = roll < 4 ? FORMS : roll < 8 ? MODIFIERS : roll < 10 ? OPERATORS : ELEMENTS;
            program.add(from.get(random.nextInt(from.size())));
        }
        return program;
    }

    private static Mark rune(String id) {
        return RuneIndex.mark(id, Facing.EAST);
    }

    private static Mark end() {
        return Mark.of(MarkKind.END, Facing.EAST, 0);
    }

    /** These marks side by side along the plate's middle row, from its first cell. */
    private static Design line(PlateKind plate, Mark... marks) {
        Mark[] cells = new Mark[plate.cells()];
        int y = plate.height() / 2;
        for (int x = 0; x < marks.length; x++) {
            cells[plate.cell(x, y)] = marks[x];
        }
        return Design.of(plate, cells);
    }
}
