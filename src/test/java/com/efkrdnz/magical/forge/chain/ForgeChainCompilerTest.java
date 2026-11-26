package com.efkrdnz.magical.forge.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.efkrdnz.magical.forge.ForgeModifierKind;
import com.efkrdnz.magical.forge.ModifierStack;
import com.efkrdnz.magical.forge.glyph.ForgeGlyphLibrary;
import com.efkrdnz.magical.forge.glyph.GlyphCategory;
import com.efkrdnz.magical.forge.glyph.GlyphTemplate;

class ForgeChainCompilerTest {

    @Test
    void aModifierAttachesOnlyToTheFormDrawnAfterIt() {
        ForgeProgram compiled = ForgeChainCompiler.compile(
                List.of("pierce", "slash", "thrust", "haste", "spin"));

        assertEquals(3, compiled.length(), "one step per form, however the modifiers were interleaved");
        assertEquals(List.of("slash", "thrust", "spin"),
                compiled.steps().stream().map(ForgeStep::leadForm).toList());

        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.PIERCE), "pierce lands on the slash");
        assertFalse(compiled.stepAt(1).mods().has(ForgeModifierKind.PIERCE), "and is consumed there");
        assertTrue(compiled.stepAt(2).mods().has(ForgeModifierKind.HASTE), "haste lands on the spin");
        assertFalse(compiled.stepAt(1).mods().has(ForgeModifierKind.HASTE));
        assertTrue(compiled.stepAt(1).mods().isEmpty(), "the thrust was drawn bare");
    }

    @Test
    void drawOrderChangesTheWeapon() {
        ForgeProgram before = ForgeChainCompiler.compile(List.of("pierce", "slash", "spin"));
        ForgeProgram after = ForgeChainCompiler.compile(List.of("slash", "pierce", "spin"));

        assertNotEquals(before, after, "pierce-slash-spin is not the same weapon as slash-pierce-spin");
        assertTrue(before.stepAt(0).mods().has(ForgeModifierKind.PIERCE));
        assertTrue(after.stepAt(1).mods().has(ForgeModifierKind.PIERCE));
    }

    @Test
    void severalModifiersBeforeOneFormAllLandOnIt() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("pierce", "haste", "slash", "spin"));

        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.PIERCE));
        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.HASTE));
        assertTrue(compiled.stepAt(1).mods().isEmpty());
    }

    @Test
    void aModifierDrawnAfterTheLastFormWrapsRoundToTheFirstStep() {
        // The combo wraps after the finisher, so the last rune sits just before the first one. A
        // trailing rune that attached to nothing would still be charged for.
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("slash", "spin", "leech"));

        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.LEECH));
        assertFalse(compiled.stepAt(1).mods().has(ForgeModifierKind.LEECH));
    }

    @Test
    void trailingModifiersStackOntoWhatTheFirstStepAlreadyCarries() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("pierce", "slash", "spin", "pierce"));
        assertEquals(2, compiled.stepAt(0).mods().stacks(ForgeModifierKind.PIERCE));
    }

    /**
     * A weapon forged before programs existed kept no draw order, so it must still resolve the way
     * it always did: every modifier on every form. If this fails, weapons players already own have
     * quietly changed.
     */
    @Test
    void aWeaponWithoutAStoredProgramKeepsWholeWeaponModifiers() {
        ForgeProgram legacy = ForgeChainCompiler.fromLegacy(
                List.of("slash", "cleave"), List.of("pierce", "leech"));

        ModifierStack both = ModifierStack.of(List.of(ForgeModifierKind.PIERCE, ForgeModifierKind.LEECH));
        assertEquals(2, legacy.length());
        assertEquals(both, legacy.stepAt(0).mods());
        assertEquals(both, legacy.stepAt(1).mods(), "every step carries the whole weapon modifiers");
    }

    @Test
    void repeatedModifiersBeforeOneFormStackOnIt() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("pierce", "pierce", "slash"));
        assertEquals(2, compiled.stepAt(0).mods().stacks(ForgeModifierKind.PIERCE));
    }

    @Test
    void unknownRunesAreSkippedRatherThanFailingTheChain() {
        // A weapon forged by a newer build can name a rune this one has never heard of.
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("slash", "wormhole", "pierce"));

        assertEquals(1, compiled.length());
        assertEquals("slash", compiled.stepAt(0).leadForm());
        // The pierce trails the only form, so it wraps onto it.
        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.PIERCE));
    }

    @Test
    void aChainWithNoFormsCompilesToNothingRatherThanThrowing() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("pierce", "haste"));
        assertTrue(compiled.isEmpty());
        assertSame(0, compiled.length());
    }

    @Test
    void stepAtClampsInsteadOfRunningOffTheEnd() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("slash", "spin"));
        assertEquals("slash", compiled.stepAt(-1).leadForm());
        assertEquals("spin", compiled.stepAt(99).leadForm(), "a stale index resolves, it does not throw");
    }

    @Test
    void aPlainStepIsNeitherForkedNorCarryingAPayload() {
        ForgeStep step = ForgeChainCompiler.compile(List.of("slash")).stepAt(0);
        assertEquals(1, step.width());
        assertFalse(step.isForked());
        assertTrue(step.payload().isEmpty());
    }

    // --- fork ---------------------------------------------------------------------------------

    @Test
    void aForkBindsTheNextTwoFormsIntoOnePress() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("fork", "slash", "spin", "thrust"));

        assertEquals(2, compiled.length(), "the forked pair is one press, the thrust is another");
        assertEquals(List.of("slash", "spin"), compiled.stepAt(0).forms());
        assertTrue(compiled.stepAt(0).isForked());
        assertEquals(2, compiled.stepAt(0).width());
        assertEquals(List.of("thrust"), compiled.stepAt(1).forms());
        assertFalse(compiled.stepAt(1).isForked());
    }

    @Test
    void stackedForksBindThreeThenFour() {
        assertEquals(3, ForgeChainCompiler
                .compile(List.of("fork", "fork", "slash", "spin", "thrust")).stepAt(0).width());
        assertEquals(4, ForgeChainCompiler
                .compile(List.of("fork", "fork", "fork", "slash", "spin", "thrust", "cleave"))
                .stepAt(0).width());
    }

    @Test
    void aForkNeverBindsMoreThanFourForms() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of(
                "fork", "fork", "fork", "fork", "fork",
                "slash", "spin", "thrust", "cleave", "slam"));

        assertEquals(ForgeChainCompiler.MAX_FORK_WIDTH, compiled.stepAt(0).width());
        assertEquals(2, compiled.length(), "the fifth form starts a press of its own");
    }

    @Test
    void aModifierBeforeAForkAttachesToTheWholeGroup() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("pierce", "fork", "slash", "spin"));

        assertTrue(compiled.stepAt(0).mods().has(ForgeModifierKind.PIERCE));
        assertEquals(2, compiled.stepAt(0).width());
    }

    @Test
    void aForkShortOfFormsStillFiresWhatItGot() {
        // The grammar refuses a trailing operator, but a chain read from a weapon forged by
        // another build might still arrive this way, and it must not lose the form.
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("fork", "slash"));

        assertEquals(1, compiled.length());
        assertEquals(List.of("slash"), compiled.stepAt(0).forms());
    }

    // --- triggers -----------------------------------------------------------------------------

    @Test
    void aTriggerNestsTheFormAfterTheCarrierInsideIt() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("trigger", "wave", "slam", "spin"));

        assertEquals(2, compiled.length(), "the slam is the payload, not a press of its own");
        ForgeStep carrier = compiled.stepAt(0);
        assertEquals("wave", carrier.leadForm());
        assertTrue(carrier.payload().isPresent());
        assertEquals(TriggerKind.IMPACT, carrier.payload().get().kind());
        assertEquals("slam", carrier.payload().get().step().leadForm());
        assertEquals("spin", compiled.stepAt(1).leadForm());
    }

    @Test
    void wakeFiresThePayloadWhenTheCarrierExpiresRatherThanOnImpact() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("wake", "wave", "slam"));

        assertEquals(TriggerKind.EXPIRY, compiled.stepAt(0).payload().get().kind());
    }

    @Test
    void fuseFiresThePayloadOnAClock() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("fuse", "wave", "slam"));
        Payload payload = compiled.stepAt(0).payload().get();

        assertEquals(TriggerKind.TIMER, payload.kind());
        assertEquals(Payload.BASE_TIMER_TICKS, payload.delayTicks());
    }

    @Test
    void aStackedFuseBurnsFaster() {
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("fuse", "fuse", "wave", "slam"));

        assertTrue(compiled.stepAt(0).payload().get().delayTicks() < Payload.BASE_TIMER_TICKS);
    }

    @Test
    void aPayloadCarriesTheModifiersDrawnBeforeIt() {
        ForgeProgram compiled = ForgeChainCompiler.compile(
                List.of("trigger", "wave", "pierce", "slam"));

        ForgeStep payload = compiled.stepAt(0).payload().get().step();
        assertTrue(payload.mods().has(ForgeModifierKind.PIERCE));
        assertTrue(compiled.stepAt(0).mods().isEmpty(), "the carrier was drawn bare");
    }

    @Test
    void aTriggerCanCarryAForkedGroup() {
        ForgeProgram compiled = ForgeChainCompiler.compile(
                List.of("fork", "trigger", "wave", "cleave", "slam"));

        ForgeStep carrier = compiled.stepAt(0);
        assertEquals(List.of("wave", "cleave"), carrier.forms());
        assertEquals("slam", carrier.payload().get().step().leadForm());
    }

    @Test
    void aTriggerWithNoPayloadFormLeavesTheCarrierAlone() {
        // The grammar refuses a trailing operator, but a chain from another build may still arrive
        // this way and must not lose the carrier.
        ForgeProgram compiled = ForgeChainCompiler.compile(List.of("trigger", "wave"));

        assertEquals(1, compiled.length());
        assertEquals("wave", compiled.stepAt(0).leadForm());
        assertTrue(compiled.stepAt(0).payload().isEmpty());
    }

    /**
     * The compiler maps a modifier glyph id onto its kind by name, because it has to stay free of
     * the Minecraft-side registry that holds the full definition. That is only safe while the two
     * sets of words agree, so pin them.
     */
    @Test
    void everyModifierGlyphIdNamesAModifierKind() {
        List<String> glyphIds = new ArrayList<>();
        for (GlyphTemplate template : ForgeGlyphLibrary.all()) {
            if (template.category() == GlyphCategory.MODIFIER) {
                glyphIds.add(template.id());
            }
        }
        assertEquals(ForgeModifierKind.values().length, glyphIds.size(),
                "a modifier glyph exists for every kind and no more");
        for (String id : glyphIds) {
            ForgeProgram compiled = ForgeChainCompiler.compile(List.of(id, "slash"));
            assertFalse(compiled.stepAt(0).mods().isEmpty(),
                    id + " is a modifier glyph but compiles to no modifier kind");
        }
    }

    // --- a core of a form's own ----------------------------------------------------------------

    @Test
    void aCoreInTheRunIsTheNextStepsOwn() {
        ForgeProgram program = ForgeChainCompiler.compile(List.of("slash", "frost", "pierce", "spin"));

        assertEquals(java.util.Optional.empty(), program.stepAt(0).element());
        assertEquals(java.util.Optional.of("frost"), program.stepAt(1).element());
        assertTrue(program.stepAt(1).mods().has(ForgeModifierKind.PIERCE));
        assertEquals(List.of("fire", "frost"), program.formElements("fire"));
    }

    @Test
    void aFusedCoreIsACoreToo() {
        assertTrue(ForgeChainCompiler.isElement("black_flame"));
        assertTrue(ForgeChainCompiler.isElement("frost"));
        assertFalse(ForgeChainCompiler.isElement("slash"));
        assertEquals(java.util.Optional.of("black_flame"),
                ForgeChainCompiler.compile(List.of("black_flame", "slash")).stepAt(0).element());
    }

    @Test
    void aCoreLeftAtTheEndGoesToTheFirstStepWhenItHasNone() {
        assertEquals(java.util.Optional.of("frost"),
                ForgeChainCompiler.compile(List.of("slash", "spin", "frost")).stepAt(0).element());
        ForgeProgram taken = ForgeChainCompiler.compile(List.of("venom", "slash", "spin", "frost"));
        assertEquals(java.util.Optional.of("venom"), taken.stepAt(0).element(), "the first held wins");
        assertEquals(java.util.Optional.empty(), taken.stepAt(1).element());
    }

    @Test
    void aPayloadBurnsWithItsOwnCore() {
        ForgeProgram program = ForgeChainCompiler.compile(List.of("trigger", "wave", "frost", "slam"));

        assertEquals(1, program.length());
        assertEquals(java.util.Optional.empty(), program.stepAt(0).element());
        assertEquals(java.util.Optional.of("frost"), program.stepAt(0).payload().get().step().element());
        assertEquals(List.of("fire", "frost"), program.formElements("fire"));
    }

    @Test
    void theClashIsTheSecondCoreOnOneStep() {
        assertEquals(-1, ForgeChainCompiler.elementClash(List.of("slash", "frost", "spin", "venom")));
        assertEquals(3, ForgeChainCompiler.elementClash(List.of("frost", "slash", "spin", "venom")));
        assertEquals(2, ForgeChainCompiler.elementClash(List.of("frost", "pierce", "venom", "slash")));
        assertEquals(3, ForgeChainCompiler.elementClash(List.of("fork", "slash", "frost", "venom", "spin")));
        assertEquals(-1, ForgeChainCompiler.elementClash(List.of("fork", "slash", "spin", "frost")),
                "a core left at the end goes to a first step that has none");
    }
}
