package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.incantation.Verse;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Each does what its name says, in the engine. */
class PresetsTest {
    private static Rig rig(Preset preset) {
        return Rig.of(preset.drawing().design());
    }

    private static MaterialRow least(PlateKind plate) {
        return switch (plate) {
            case SHELL -> MaterialRow.SHELL;
            case SLAB -> MaterialRow.SLAB;
            case CHARM -> MaterialRow.CHARM;
            default -> MaterialRow.IRON;
        };
    }

    @Test
    void eachIsReadWholeAndFitsWhatItIsFor() {
        for (Preset preset : Preset.values()) {
            assertEquals(0, preset.dropped(), preset.key());
            Circuit circuit = Circuit.compile(preset.drawing().design());
            List<Review.Problem> problems = Review.of(circuit, least(preset.drawing().design().plate()), Review.Book.OPEN);
            assertTrue(problems.isEmpty(), preset.key() + " " + problems);
            assertFalse(Reading.of(circuit).isEmpty());
            assertEquals(preset.drawing(), DesignText.read(DesignText.write(preset.drawing())).drawing());
        }
    }

    @Test
    void eachVerseIsThereAndPaidForByItsLevel() {
        for (Preset preset : Preset.values()) {
            Design design = preset.drawing().design();
            for (int cell : design.cellsOf(MarkKind.CASTER)) {
                if (design.at(cell).spell().kind() == Spell.Kind.SKILL) {
                    continue;
                }
                int mana = 0;
                for (String id : design.at(cell).spell().ids()) {
                    Verse verse = VerseContent.CATALOGUE.get(ResourceLocation.parse(id));
                    assertNotNull(verse, preset.key() + " " + id);
                    mana += Math.max(0, verse.mana());
                    assertTrue(design.at(cell).value() > 0 || verse.unlimited(), preset.key() + " " + id);
                }
                assertTrue(mana <= SlotLevels.mana(design.at(cell).value()), preset.key() + " costs " + mana);
            }
        }
    }

    @Test
    void aSkillItKeepsIsThereAndOfItsCastersLevel() {
        Mark caster = Preset.KEPT_GLINT.drawing().design().at(PlateKind.SHAFT.cell(14, 2));
        MagicSkillDefinition skill = MagicContent.get(ResourceLocation.parse(caster.spell().ids().getFirst()));
        assertNotNull(skill);
        assertEquals(caster.value(), skill.tier() + 1);
    }

    @Test
    void coldStepWantsBothOfItsReasons() {
        Rig rig = rig(Preset.COLD_STEP).close(Trigger.SNEAK).run(60);
        assertEquals(0, rig.count(StepEvent.Type.LEFT));
        rig.close(Trigger.ENEMY).run(120);
        assertEquals(2, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void steppingStoneIsOneStepAPress() {
        Rig rig = rig(Preset.STEPPING_STONE).run(20);
        for (int press = 1; press <= 2; press++) {
            rig.close(Trigger.BUTTON).run(4).open(Trigger.BUTTON).run(40);
            assertEquals(press, rig.count(StepEvent.Type.CAST));
        }
    }

    @Test
    void keptGlintSpendsASlotAShotWhileTheKeyIsHeld() {
        Rig rig = rig(Preset.KEPT_GLINT).run(20);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        rig.close(Trigger.BUTTON).run(200);
        assertEquals(4, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void sparkEdgeFiresOnASwing() {
        Rig rig = rig(Preset.SPARK_EDGE).run(20);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        rig.tap(Trigger.SWING);
        assertTrue(rig.live(5, 2), "the word lights");
        rig.run(20);
        assertEquals(1, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void fellersEchoAnswersABlowWhileItHasASlot() {
        Rig rig = rig(Preset.FELLERS_ECHO).run(20);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        for (int blow = 1; blow <= 2; blow++) {
            rig.tap(Trigger.STRIKE).run(40);
            assertEquals(blow, rig.count(StepEvent.Type.CAST));
        }
        rig.tap(Trigger.STRIKE).run(40);
        assertEquals(2, rig.count(StepEvent.Type.CAST), "and is empty");
    }

    @Test
    void seekingStaffFiresForAsLongAsTheKeyIsHeld() {
        Rig rig = rig(Preset.SEEKING_STAFF).run(20);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        rig.close(Trigger.BUTTON).run(60);
        int held = rig.count(StepEvent.Type.CAST);
        assertTrue(held >= 8, "only " + held);
        rig.open(Trigger.BUTTON).run(10);
        int after = rig.count(StepEvent.Type.CAST);
        rig.run(60);
        assertEquals(after, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void bankedEdgeSpendsItsThreeSlotsWhileItIsOn() {
        Rig rig = rig(Preset.BANKED_EDGE).run(20);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        rig.close(Trigger.SWITCH).run(2);
        assertTrue(rig.lit(11, 2), "the word lights as the slot goes by");
        rig.run(60);
        assertEquals(3, rig.count(StepEvent.Type.CAST));
        assertEquals(2, rig.events.stream().filter(event -> event.type() == StepEvent.Type.CAST).findFirst().orElseThrow().turns());
    }

    @Test
    void lastDoorOpensOnce() {
        Rig rig = rig(Preset.LAST_DOOR).run(20);
        rig.close(Trigger.LOW).run(100).open(Trigger.LOW).run(20).close(Trigger.LOW).run(100);
        assertEquals(1, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void ringOfAnswerAnswersEachBlowOnce() {
        Rig rig = rig(Preset.RING_OF_ANSWER).run(20);
        for (int blow = 1; blow <= 3; blow++) {
            rig.tap(Trigger.STRUCK).run(40);
            assertEquals(blow, rig.count(StepEvent.Type.CAST));
        }
        rig.tap(Trigger.STRUCK).run(40);
        assertEquals(3, rig.count(StepEvent.Type.CAST), "and is empty");
    }

    @Test
    void slowFruitWaitsForThePinAndTheGrip() {
        Rig rig = rig(Preset.SLOW_FRUIT).close(Trigger.PIN).run(60);
        assertTrue(rig.live(5, 0), "SAFE");
        assertFalse(rig.live(5, 3), "not THROW");
        rig.close(Trigger.BUTTON).open(Trigger.PIN).run(60);
        assertTrue(rig.live(5, 0), "the grip is as good as the pin");
        assertFalse(rig.live(5, 3));
        rig.open(Trigger.BUTTON).run(12);
        assertFalse(rig.live(5, 0));
        assertTrue(rig.live(5, 3), "THROW");
        rig.close(Trigger.BUTTON).run(60);
        assertFalse(rig.live(5, 3), "taking hold of it again stops it");
        assertEquals(0, rig.count(StepEvent.Type.LEFT));
        rig.open(Trigger.BUTTON);
        int steps = rig.until(StepEvent.Type.CAST, 100);
        assertTrue(steps >= 30 && steps <= 42, "two seconds and one: " + steps);
    }

    @Test
    void metronomeKeepsItsBeatWhileItIsStoodOn() {
        Rig rig = rig(Preset.METRONOME).run(100);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        rig.close(Trigger.STEPPED);
        int first = rig.until(StepEvent.Type.CAST, 100);
        int second = rig.until(StepEvent.Type.CAST, 100);
        int third = rig.until(StepEvent.Type.CAST, 100);
        assertEquals(second, third, "a beat");
        assertEquals(6 * Engine.STEPS_A_UNIT + 4, second);
        assertTrue(first > 0);
        rig.open(Trigger.STEPPED).run(10);
        int before = rig.count(StepEvent.Type.CAST);
        rig.run(200);
        assertEquals(before, rig.count(StepEvent.Type.CAST));
    }
}
