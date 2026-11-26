package com.efkrdnz.magical.magic.physics;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class SpellNaturesTest {
    @Test
    void everyNamedExceptionIsARealSkill() {
        for (String named : SpellNatures.named()) {
            assertNotNull(MagicContent.get(ResourceLocation.fromNamespaceAndPath("magical", named)),
                    "a typo would leave a skill on its school's default: " + named);
        }
    }

    @Test
    void everySkillIsSomething() {
        for (MagicSkillDefinition skill : MagicContent.allSkills()) {
            assertNotEquals(0, SpellNatures.of(skill.id().getPath(), skill.school()), skill.id().toString());
        }
    }

    @Test
    void theAuthoritiesAreMythicExceptSound() {
        for (MagicSkillDefinition skill : MagicContent.authoritySkills()) {
            int natures = SpellNatures.of(skill.id().getPath(), skill.school());
            String path = skill.id().getPath();
            if (path.equals("song") || path.equals("riff")) {
                assertEquals(SpellNature.SOUND.bit(), natures, path);
            } else {
                assertTrue(SpellNature.MYTHIC.in(natures), "a law of one Authority does not bind another: " + path);
            }
        }
    }

    @Test
    void theFireSchoolBurnsUnlessItIsSomethingElse() {
        assertEquals(SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT), SpellNatures.of("wildfire", MagicSchool.FIRE));
        assertFalse(SpellNature.COMBUSTION.in(SpellNatures.of("fallen_sun", MagicSchool.FIRE)), "plasma, not a flame");
        assertFalse(SpellNature.COMBUSTION.in(SpellNatures.of("anvil_fall", MagicSchool.FIRE)), "an anvil");
        assertEquals(SpellNature.SOUND.bit(), SpellNatures.of("bloodshout", MagicSchool.FIRE));
    }
}
