package com.efkrdnz.magical.magic.primordial;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.MagicTuningStat;
import com.efkrdnz.magical.magic.SkillPerks;
import com.efkrdnz.magical.magic.TuningReadout;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class PrimordialFoundationTest {
    @Test
    void eachPrimordialHasItsOwnTunableCooldown() {
        for (var skill : MagicContent.primordialSkills()) {
            // An ordinary cooldown of two or three minutes, which /magical refill clears.
            assertTrue(skill.baseCooldownTicks() >= 2400 && skill.baseCooldownTicks() <= 3600, skill.id().toString());
            assertTrue(skill.resolve(MagicSkillTuning.DEFAULT).cooldownTicks() > 0, skill.id().toString());
            assertNotEquals(skill.resolve(MagicSkillTuning.DEFAULT).cooldownTicks(),
                    skill.resolve(new MagicSkillTuning(0, 1, 0, 0, 0)).cooldownTicks(), skill.id().toString());
        }
    }

    @Test
    void perksCannotBeEquippedOnAnotherSkillOrFromUnknownIds() {
        ResourceLocation patient = ResourceLocation.fromNamespaceAndPath("magical", "doom_patient");
        assertTrue(SkillPerks.accepts(MagicContent.DOOM.id(), patient));
        assertFalse(SkillPerks.accepts(MagicContent.GENESIS.id(), patient));
        assertFalse(SkillPerks.accepts(MagicContent.DOOM.id(), ResourceLocation.fromNamespaceAndPath("magical", "doom_missing")));
        assertTrue(SkillPerks.accepts(MagicContent.DOOM.id(), SkillPerks.NONE));
        assertEquals(3, SkillPerks.forSkill(MagicContent.DOOM.id()).size());
    }

    @Test
    void perkReadoutTracksTheActualShapeAndSpeed() {
        ResourceLocation spire = ResourceLocation.fromNamespaceAndPath("magical", "genesis_spire");
        String ordinary = TuningReadout.value(MagicContent.GENESIS, MagicSkillTuning.DEFAULT, MagicTuningStat.SIZE);
        String vertical = TuningReadout.value(MagicContent.GENESIS, MagicSkillTuning.DEFAULT, MagicTuningStat.SIZE, spire);
        assertNotEquals(ordinary, vertical);
        // The Spire is a needle field now: its size is how far the field reaches, narrower than the mountain.
        assertEquals(Math.round(PrimordialRules.radius(PrimordialRules.Kind.GENESIS, "spire", 0)) + " m", vertical);
        int normal = PrimordialRules.duration(PrimordialRules.Kind.DAWN, "", 0, 0);
        int fast = PrimordialRules.duration(PrimordialRules.Kind.DAWN, "", 0, 5);
        assertTrue(fast < normal);
        assertEquals(PrimordialRules.OMEN, PrimordialRules.omen(5));
    }
}
